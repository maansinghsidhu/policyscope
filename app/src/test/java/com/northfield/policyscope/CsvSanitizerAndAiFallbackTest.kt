package com.northfield.policyscope

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.northfield.policyscope.data.ai.PolicyAiExtractor
import com.northfield.policyscope.domain.export.CsvSanitizer
import com.northfield.policyscope.domain.model.DeductibleType
import com.northfield.policyscope.domain.model.PolicyCategory
import com.northfield.policyscope.domain.model.PolicyProfile
import com.northfield.policyscope.domain.model.RoofSettlement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CsvSanitizerAndAiFallbackTest {

    @Test
    fun csvSanitizerEscapesFormulaInjectionPrefixes() {
        assertEquals("\"'=cmd|' /C calc'!A0\"", CsvSanitizer.sanitizeCell("=cmd|' /C calc'!A0"))
        assertEquals("\"'+SUM(A1:A2)\"", CsvSanitizer.sanitizeCell("+SUM(A1:A2)"))
        assertEquals("\"'-100\"", CsvSanitizer.sanitizeCell("-100"))
        assertEquals("\"'@IMPORT\"", CsvSanitizer.sanitizeCell("@IMPORT"))
        assertEquals("\"'\\tTAB\"", CsvSanitizer.sanitizeCell("\tTAB"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun boundedJsonImportRejectsOversizedPayloads() {
        val giant = "a".repeat(600_000)
        CsvSanitizer.parsePoliciesJsonBounded(giant)
    }

    @Test(expected = IllegalArgumentException::class)
    fun boundedJsonImportRejectsExcessivePolicyCount() {
        val sample = PolicyProfile(
            id = "p",
            carrierName = "Carrier",
            policyNumber = "1",
            category = PolicyCategory.HOMEOWNERS,
            annualPremiumUsd = 1000.0,
            renewalEpochDay = 20_000L,
            dwellingCoverageAUsd = 300_000.0,
            otherStructuresBUsd = 30_000.0,
            personalPropertyCUsd = 150_000.0,
            lossOfUseDUsd = 60_000.0,
            liabilityCoverageEUsd = 300_000.0,
            medicalPaymentsFUsd = 5_000.0,
            deductibleType = DeductibleType.FLAT_DOLLAR,
            flatDeductibleUsd = 1_000.0,
            windHailPercent = 0.0,
            roofSettlement = RoofSettlement.RCV,
            roofAgeYears = 5,
            jewelrySubLimitUsd = 2_500.0,
            electronicsSubLimitUsd = 5_000.0,
            waterBackupSubLimitUsd = 10_000.0,
            ordinanceOrLawPercent = 10.0,
            autoCompDeductibleUsd = 500.0,
            autoCollisionDeductibleUsd = 500.0,
            uninsuredMotoristLimitUsd = 100_000.0,
            hasGapLoanCoverage = false,
            hasEquipmentBreakdown = true,
        )
        val many = (1..30).map { sample.copy(id = "p_$it") }
        val encoded = CsvSanitizer.exportPoliciesJson(many)
        CsvSanitizer.parsePoliciesJsonBounded(encoded)
    }

    @Test
    fun offlineDeterministicExtractorParsesDwellingAndWindHailPercent() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val extractor = PolicyAiExtractor(app)
        val outcome = extractor.extractDeterministicOffline(
            uri = null,
            rawText = "Travelers HO-3 Dwelling $500,000 Wind Hail 2.5% ACV roof",
        )
        assertEquals("Travelers Quote", outcome.policy.carrierName)
        assertEquals(500_000.0, outcome.policy.dwellingCoverageAUsd, 0.01)
        assertEquals(2.5, outcome.policy.windHailPercent, 0.01)
        assertTrue(!outcome.usedCloudGemini)
    }
}
