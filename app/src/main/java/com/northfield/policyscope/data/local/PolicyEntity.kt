package com.northfield.policyscope.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.northfield.policyscope.domain.model.DeductibleType
import com.northfield.policyscope.domain.model.PolicyCategory
import com.northfield.policyscope.domain.model.PolicyProfile
import com.northfield.policyscope.domain.model.RenewalRecord
import com.northfield.policyscope.domain.model.RoofSettlement
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "policies")
data class PolicyEntity(
    @PrimaryKey val id: String,
    val carrierName: String,
    val policyNumber: String,
    val category: String,
    val annualPremiumUsd: Double,
    val renewalEpochDay: Long,
    val dwellingCoverageAUsd: Double,
    val otherStructuresBUsd: Double,
    val personalPropertyCUsd: Double,
    val lossOfUseDUsd: Double,
    val liabilityCoverageEUsd: Double,
    val medicalPaymentsFUsd: Double,
    val deductibleType: String,
    val flatDeductibleUsd: Double,
    val windHailPercent: Double,
    val roofSettlement: String,
    val roofAgeYears: Int,
    val jewelrySubLimitUsd: Double,
    val electronicsSubLimitUsd: Double,
    val waterBackupSubLimitUsd: Double,
    val ordinanceOrLawPercent: Double,
    val autoCompDeductibleUsd: Double,
    val autoCollisionDeductibleUsd: Double,
    val uninsuredMotoristLimitUsd: Double,
    val hasGapLoanCoverage: Boolean,
    val hasEquipmentBreakdown: Boolean,
    val notes: String,
    val renewalHistoryJson: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "saved_scenarios")
data class ClaimScenarioEntity(
    @PrimaryKey val id: String,
    val title: String,
    val scenarioType: String,
    val simulatedLossUsd: Double,
    val policyAId: String,
    val policyBId: String,
    val updatedAtEpochMs: Long,
)

object PolicyEntityMapper {
    private val json = Json { ignoreUnknownKeys = true }

    fun toDomain(entity: PolicyEntity): PolicyProfile {
        val history =
            runCatching {
                if (entity.renewalHistoryJson.isBlank()) {
                    emptyList()
                } else {
                    json.decodeFromString<List<RenewalRecord>>(entity.renewalHistoryJson)
                }
            }.getOrDefault(emptyList())

        return PolicyProfile(
            id = entity.id,
            carrierName = entity.carrierName,
            policyNumber = entity.policyNumber,
            category = runCatching { PolicyCategory.valueOf(entity.category) }
                .getOrDefault(PolicyCategory.HOMEOWNERS),
            annualPremiumUsd = entity.annualPremiumUsd,
            renewalEpochDay = entity.renewalEpochDay,
            dwellingCoverageAUsd = entity.dwellingCoverageAUsd,
            otherStructuresBUsd = entity.otherStructuresBUsd,
            personalPropertyCUsd = entity.personalPropertyCUsd,
            lossOfUseDUsd = entity.lossOfUseDUsd,
            liabilityCoverageEUsd = entity.liabilityCoverageEUsd,
            medicalPaymentsFUsd = entity.medicalPaymentsFUsd,
            deductibleType = runCatching { DeductibleType.valueOf(entity.deductibleType) }
                .getOrDefault(DeductibleType.FLAT_DOLLAR),
            flatDeductibleUsd = entity.flatDeductibleUsd,
            windHailPercent = entity.windHailPercent,
            roofSettlement = runCatching { RoofSettlement.valueOf(entity.roofSettlement) }
                .getOrDefault(RoofSettlement.RCV),
            roofAgeYears = entity.roofAgeYears,
            jewelrySubLimitUsd = entity.jewelrySubLimitUsd,
            electronicsSubLimitUsd = entity.electronicsSubLimitUsd,
            waterBackupSubLimitUsd = entity.waterBackupSubLimitUsd,
            ordinanceOrLawPercent = entity.ordinanceOrLawPercent,
            autoCompDeductibleUsd = entity.autoCompDeductibleUsd,
            autoCollisionDeductibleUsd = entity.autoCollisionDeductibleUsd,
            uninsuredMotoristLimitUsd = entity.uninsuredMotoristLimitUsd,
            hasGapLoanCoverage = entity.hasGapLoanCoverage,
            hasEquipmentBreakdown = entity.hasEquipmentBreakdown,
            notes = entity.notes,
            renewalHistory = history,
            updatedAtEpochMs = entity.updatedAtEpochMs,
        )
    }

    fun toEntity(model: PolicyProfile): PolicyEntity =
        PolicyEntity(
            id = model.id,
            carrierName = model.carrierName,
            policyNumber = model.policyNumber,
            category = model.category.name,
            annualPremiumUsd = model.annualPremiumUsd,
            renewalEpochDay = model.renewalEpochDay,
            dwellingCoverageAUsd = model.dwellingCoverageAUsd,
            otherStructuresBUsd = model.otherStructuresBUsd,
            personalPropertyCUsd = model.personalPropertyCUsd,
            lossOfUseDUsd = model.lossOfUseDUsd,
            liabilityCoverageEUsd = model.liabilityCoverageEUsd,
            medicalPaymentsFUsd = model.medicalPaymentsFUsd,
            deductibleType = model.deductibleType.name,
            flatDeductibleUsd = model.flatDeductibleUsd,
            windHailPercent = model.windHailPercent,
            roofSettlement = model.roofSettlement.name,
            roofAgeYears = model.roofAgeYears,
            jewelrySubLimitUsd = model.jewelrySubLimitUsd,
            electronicsSubLimitUsd = model.electronicsSubLimitUsd,
            waterBackupSubLimitUsd = model.waterBackupSubLimitUsd,
            ordinanceOrLawPercent = model.ordinanceOrLawPercent,
            autoCompDeductibleUsd = model.autoCompDeductibleUsd,
            autoCollisionDeductibleUsd = model.autoCollisionDeductibleUsd,
            uninsuredMotoristLimitUsd = model.uninsuredMotoristLimitUsd,
            hasGapLoanCoverage = model.hasGapLoanCoverage,
            hasEquipmentBreakdown = model.hasEquipmentBreakdown,
            notes = model.notes,
            renewalHistoryJson = json.encodeToString(model.renewalHistory),
            updatedAtEpochMs = model.updatedAtEpochMs,
        )
}
