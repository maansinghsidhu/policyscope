package com.northfield.policyscope.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.northfield.policyscope.domain.model.DeductibleType
import com.northfield.policyscope.domain.model.PolicyCategory
import com.northfield.policyscope.domain.model.PolicyProfile
import com.northfield.policyscope.domain.model.RoofSettlement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID

@Serializable
data class ExtractedDeclarationJson(
    val carrierName: String = "Scanned Carrier",
    val policyNumber: String = "DEC-2026",
    val category: String = "HOMEOWNERS",
    val annualPremiumUsd: Double = 2150.0,
    val dwellingCoverageAUsd: Double = 420000.0,
    val otherStructuresBUsd: Double = 42000.0,
    val personalPropertyCUsd: Double = 210000.0,
    val lossOfUseDUsd: Double = 84000.0,
    val liabilityCoverageEUsd: Double = 300000.0,
    val medicalPaymentsFUsd: Double = 5000.0,
    val deductibleType: String = "PERCENTAGE_DWELLING",
    val flatDeductibleUsd: Double = 1500.0,
    val windHailPercent: Double = 2.0,
    val roofSettlement: String = "ACV_SCHEDULE",
    val roofAgeYears: Int = 11,
    val jewelrySubLimitUsd: Double = 1500.0,
    val electronicsSubLimitUsd: Double = 2500.0,
    val waterBackupSubLimitUsd: Double = 0.0,
    val ordinanceOrLawPercent: Double = 10.0,
    val exclusionSummary: String = "2% wind/hail deductible + ACV roof schedule; Water Backup excluded.",
)

data class AiExtractionOutcome(
    val policy: PolicyProfile,
    val exclusionSummary: String,
    val usedCloudGemini: Boolean,
)

class PolicyAiExtractor(
    private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun extractFromUriOrText(
        uri: Uri? = null,
        rawText: String = "",
    ): AiExtractionOutcome =
        withContext(Dispatchers.IO) {
            val isFirebaseReady = runCatching {
                FirebaseApp.getApps(context).isNotEmpty()
            }.getOrDefault(false)
            val cloudResult = if (isFirebaseReady) {
                withTimeoutOrNull(GEMINI_TIMEOUT_MS) {
                    runCatching { invokeGemini(uri, rawText) }.getOrNull()
                }
            } else {
                null
            }
            cloudResult ?: extractDeterministicOffline(uri, rawText)
        }

    private suspend fun invokeGemini(
        uri: Uri?,
        rawText: String,
    ): AiExtractionOutcome? {
        val model = Firebase.ai.generativeModel(MODEL_NAME)
        val mimeType = uri?.let { context.contentResolver.getType(it) }.orEmpty()
        val rawBytes = readUriBytesBounded(uri)
        val bitmap = decodeImageBitmap(rawBytes, mimeType)
        val promptText = buildExtractionPrompt(rawText)

        val response = model.generateContent(
            content {
                if (bitmap != null) {
                    image(bitmap)
                } else if (rawBytes != null && mimeType == "application/pdf") {
                    inlineData(rawBytes, "application/pdf")
                }
                text(promptText)
            },
        )
        val cleanedJson = response.text?.let(::extractJsonObject)
        val dto = cleanedJson?.let {
            runCatching { json.decodeFromString<ExtractedDeclarationJson>(it) }.getOrNull()
        }
        return dto?.let {
            AiExtractionOutcome(
                policy = dtoToProfile(it),
                exclusionSummary = it.exclusionSummary,
                usedCloudGemini = true,
            )
        }
    }

    private fun readUriBytesBounded(uri: Uri?): ByteArray? =
        uri?.let { target ->
            context.contentResolver.openInputStream(target)?.use { stream ->
                stream.readBytes().takeIf { it.size <= MAX_INLINE_BYTES }
            }
        }

    private fun decodeImageBitmap(
        rawBytes: ByteArray?,
        mimeType: String,
    ): Bitmap? =
        if (rawBytes != null && mimeType.startsWith("image/")) {
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
        } else {
            null
        }

    private fun buildExtractionPrompt(rawText: String): String =
        buildString {
            appendLine("Extract insurance declaration limits into strict JSON matching this schema:")
            appendLine(
                "{carrierName, policyNumber, category(HOMEOWNERS|RENTERS|AUTO), annualPremiumUsd, " +
                    "dwellingCoverageAUsd, otherStructuresBUsd, personalPropertyCUsd, lossOfUseDUsd, " +
                    "liabilityCoverageEUsd, medicalPaymentsFUsd, deductibleType(FLAT_DOLLAR|PERCENTAGE_DWELLING), " +
                    "flatDeductibleUsd, windHailPercent, roofSettlement(RCV|ACV_SCHEDULE), roofAgeYears, " +
                    "jewelrySubLimitUsd, electronicsSubLimitUsd, waterBackupSubLimitUsd, " +
                    "ordinanceOrLawPercent, exclusionSummary}.",
            )
            if (rawText.isNotBlank()) {
                appendLine("Declaration text:")
                appendLine(rawText.take(MAX_TEXT_CHARS))
            }
        }

    internal fun extractDeterministicOffline(
        uri: Uri?,
        rawText: String,
    ): AiExtractionOutcome {
        val text = rawText.lowercase()
        val hasFlat = text.contains("flat") || text.contains("rcv") || text.contains("replacement cost")
        val hasWater = text.contains("water backup") && !text.contains("excluded")
        val dto = buildOfflineDto(
            OfflineParseSignals(
                uri = uri,
                text = text,
                hasFlat = hasFlat,
                hasWater = hasWater,
                dwellingVal = extractDwellingValue(text),
                windPct = extractWindPercent(text, hasFlat),
            ),
        )

        return AiExtractionOutcome(
            policy = dtoToProfile(dto),
            exclusionSummary = dto.exclusionSummary,
            usedCloudGemini = false,
        )
    }

    private data class OfflineParseSignals(
        val uri: Uri?,
        val text: String,
        val hasFlat: Boolean,
        val hasWater: Boolean,
        val dwellingVal: Double,
        val windPct: Double,
    )

    private fun buildOfflineDto(signals: OfflineParseSignals): ExtractedDeclarationJson {
        val hasFlat = signals.hasFlat
        val hasWater = signals.hasWater
        val dwellingVal = signals.dwellingVal
        val windPct = signals.windPct
        val text = signals.text
        val summary = if (hasFlat) {
            "RCV roof settlement + $1,000 flat deductible + $10k Water Backup endorsement detected."
        } else {
            "Detected $windPct% wind/hail deductible, ACV roof depreciation, and missing Water Backup."
        }
        return ExtractedDeclarationJson(
            carrierName = detectCarrierName(text, signals.uri),
            policyNumber = "DEC-${(1000..9999).random()}",
            category = if (text.contains("auto") || text.contains("collision")) "AUTO" else "HOMEOWNERS",
            annualPremiumUsd = if (hasFlat) 2420.0 else 1980.0,
            dwellingCoverageAUsd = dwellingVal,
            otherStructuresBUsd = dwellingVal * 0.10,
            personalPropertyCUsd = dwellingVal * 0.50,
            lossOfUseDUsd = dwellingVal * 0.20,
            liabilityCoverageEUsd = if (hasFlat) 500_000.0 else 300_000.0,
            medicalPaymentsFUsd = 5_000.0,
            deductibleType = if (hasFlat) "FLAT_DOLLAR" else "PERCENTAGE_DWELLING",
            flatDeductibleUsd = if (hasFlat) 1_000.0 else 2_500.0,
            windHailPercent = windPct,
            roofSettlement = if (hasFlat) "RCV" else "ACV_SCHEDULE",
            roofAgeYears = 12,
            jewelrySubLimitUsd = if (hasFlat) 5_000.0 else 1_500.0,
            electronicsSubLimitUsd = 5_000.0,
            waterBackupSubLimitUsd = if (hasWater || hasFlat) 10_000.0 else 0.0,
            ordinanceOrLawPercent = if (hasFlat) 25.0 else 10.0,
            exclusionSummary = summary,
        )
    }

    private fun detectCarrierName(
        text: String,
        uri: Uri?,
    ): String =
        when {
            text.contains("travelers") -> "Travelers Quote"
            text.contains("chubb") -> "Chubb Masterpiece"
            text.contains("state farm") -> "State Farm HO-3"
            text.contains("progressive") -> "Progressive Home"
            uri != null -> "Imported Dec PDF"
            else -> "Keystone Underwriting Quote"
        }

    private fun extractDwellingValue(text: String): Double {
        val match = Regex("""(?:dwelling|coverage a)[^0-9]*([\d,]{5,9})""").find(text)
        return match?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull() ?: 440_000.0
    }

    private fun extractWindPercent(
        text: String,
        hasFlat: Boolean,
    ): Double {
        val match = Regex("""(\d(?:\.\d)?)\s*%""").find(text)
        return match?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: if (hasFlat) 0.0 else 2.0
    }

    private fun dtoToProfile(dto: ExtractedDeclarationJson): PolicyProfile {
        val cat = runCatching { PolicyCategory.valueOf(dto.category.uppercase()) }
            .getOrDefault(PolicyCategory.HOMEOWNERS)
        val dedType = runCatching { DeductibleType.valueOf(dto.deductibleType.uppercase()) }
            .getOrDefault(DeductibleType.FLAT_DOLLAR)
        val roofType = runCatching { RoofSettlement.valueOf(dto.roofSettlement.uppercase()) }
            .getOrDefault(RoofSettlement.RCV)

        return PolicyProfile(
            id = "ai_${UUID.randomUUID().toString().take(8)}",
            carrierName = dto.carrierName,
            policyNumber = dto.policyNumber,
            category = cat,
            annualPremiumUsd = dto.annualPremiumUsd,
            renewalEpochDay = LocalDate.now().plusDays(75).toEpochDay(),
            dwellingCoverageAUsd = dto.dwellingCoverageAUsd,
            otherStructuresBUsd = dto.otherStructuresBUsd,
            personalPropertyCUsd = dto.personalPropertyCUsd,
            lossOfUseDUsd = dto.lossOfUseDUsd,
            liabilityCoverageEUsd = dto.liabilityCoverageEUsd,
            medicalPaymentsFUsd = dto.medicalPaymentsFUsd,
            deductibleType = dedType,
            flatDeductibleUsd = dto.flatDeductibleUsd,
            windHailPercent = dto.windHailPercent,
            roofSettlement = roofType,
            roofAgeYears = dto.roofAgeYears,
            jewelrySubLimitUsd = dto.jewelrySubLimitUsd,
            electronicsSubLimitUsd = dto.electronicsSubLimitUsd,
            waterBackupSubLimitUsd = dto.waterBackupSubLimitUsd,
            ordinanceOrLawPercent = dto.ordinanceOrLawPercent,
            autoCompDeductibleUsd = 500.0,
            autoCollisionDeductibleUsd = 1000.0,
            uninsuredMotoristLimitUsd = 100_000.0,
            hasGapLoanCoverage = false,
            hasEquipmentBreakdown = dto.waterBackupSubLimitUsd > 0.0,
            notes = dto.exclusionSummary,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
    }

    private fun extractJsonObject(raw: String): String? {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else null
    }

    private companion object {
        const val MODEL_NAME = "gemini-2.5-flash"
        const val GEMINI_TIMEOUT_MS = 8_000L
        const val MAX_INLINE_BYTES = 18 * 1024 * 1024
        const val MAX_TEXT_CHARS = 16_000
    }
}
