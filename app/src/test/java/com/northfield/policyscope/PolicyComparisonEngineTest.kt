package com.northfield.policyscope

import com.northfield.policyscope.domain.engine.PolicyComparisonEngine
import com.northfield.policyscope.domain.model.ClaimScenarioType
import com.northfield.policyscope.domain.model.DeductibleType
import com.northfield.policyscope.domain.model.GapCode
import com.northfield.policyscope.domain.model.PolicyCategory
import com.northfield.policyscope.domain.model.PolicyProfile
import com.northfield.policyscope.domain.model.RoofSettlement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PolicyComparisonEngineTest {

    private val percentageAcvPolicy = PolicyProfile(
        id = "p_acv",
        carrierName = "Beacon Mutual",
        policyNumber = "BM-100",
        category = PolicyCategory.HOMEOWNERS,
        annualPremiumUsd = 1_900.0,
        renewalEpochDay = 20_500L,
        dwellingCoverageAUsd = 420_000.0,
        otherStructuresBUsd = 42_000.0,
        personalPropertyCUsd = 210_000.0,
        lossOfUseDUsd = 84_000.0,
        liabilityCoverageEUsd = 300_000.0,
        medicalPaymentsFUsd = 5_000.0,
        deductibleType = DeductibleType.PERCENTAGE_DWELLING,
        flatDeductibleUsd = 2_500.0,
        windHailPercent = 2.0,
        roofSettlement = RoofSettlement.ACV_SCHEDULE,
        roofAgeYears = 12,
        jewelrySubLimitUsd = 1_500.0,
        electronicsSubLimitUsd = 2_500.0,
        waterBackupSubLimitUsd = 0.0,
        ordinanceOrLawPercent = 10.0,
        autoCompDeductibleUsd = 500.0,
        autoCollisionDeductibleUsd = 1_000.0,
        uninsuredMotoristLimitUsd = 50_000.0,
        hasGapLoanCoverage = false,
        hasEquipmentBreakdown = false,
    )

    private val flatRcvPolicy = percentageAcvPolicy.copy(
        id = "p_rcv",
        carrierName = "HarborShield Premier",
        policyNumber = "HS-200",
        annualPremiumUsd = 2_300.0,
        deductibleType = DeductibleType.FLAT_DOLLAR,
        flatDeductibleUsd = 1_000.0,
        windHailPercent = 0.0,
        roofSettlement = RoofSettlement.RCV,
        waterBackupSubLimitUsd = 15_000.0,
        jewelrySubLimitUsd = 5_000.0,
        ordinanceOrLawPercent = 25.0,
    )

    @Test
    fun roofHailClaimComputesPercentageDeductibleAndAcvDepreciation() {
        val resultAcv = PolicyComparisonEngine.simulateClaimWaterfall(
            policy = percentageAcvPolicy,
            scenario = ClaimScenarioType.ROOF_HAIL,
            grossLossUsd = 18_000.0,
        )
        val resultRcv = PolicyComparisonEngine.simulateClaimWaterfall(
            policy = flatRcvPolicy,
            scenario = ClaimScenarioType.ROOF_HAIL,
            grossLossUsd = 18_000.0,
        )

        // 2% of 420,000 = 8,400 deductible; remaining 9,600 * 42% (12y * 3.5%) = 4,032 haircut
        assertEquals(8_400.0, resultAcv.appliedDeductibleUsd, 0.01)
        assertEquals(4_032.0, resultAcv.depreciationHaircutUsd, 0.01)
        assertEquals(5_568.0, resultAcv.netCarrierPayoutUsd, 0.01)
        assertEquals(12_432.0, resultAcv.totalOutOfPocketUsd, 0.01)

        // Flat $1,000 RCV: net payout $17,000, OOP $1,000
        assertEquals(1_000.0, resultRcv.appliedDeductibleUsd, 0.01)
        assertEquals(0.0, resultRcv.depreciationHaircutUsd, 0.01)
        assertEquals(17_000.0, resultRcv.netCarrierPayoutUsd, 0.01)
        assertEquals(1_000.0, resultRcv.totalOutOfPocketUsd, 0.01)

        // Strict conservation of claim dollars
        assertEquals(
            18_000.0,
            resultAcv.netCarrierPayoutUsd + resultAcv.totalOutOfPocketUsd,
            0.01,
        )
    }

    @Test
    fun waterBackupExclusionCausesZeroCarrierPayout() {
        val excluded = PolicyComparisonEngine.simulateClaimWaterfall(
            policy = percentageAcvPolicy,
            scenario = ClaimScenarioType.WATER_BACKUP,
            grossLossUsd = 12_000.0,
        )
        assertEquals(0.0, excluded.netCarrierPayoutUsd, 0.01)
        assertEquals(12_000.0, excluded.totalOutOfPocketUsd, 0.01)

        val covered = PolicyComparisonEngine.simulateClaimWaterfall(
            policy = flatRcvPolicy,
            scenario = ClaimScenarioType.WATER_BACKUP,
            grossLossUsd = 12_000.0,
        )
        assertEquals(11_000.0, covered.netCarrierPayoutUsd, 0.01)
        assertEquals(1_000.0, covered.totalOutOfPocketUsd, 0.01)
    }

    @Test
    fun zeroAndHugeLossBoundariesPreserveConservation() {
        val zero = PolicyComparisonEngine.simulateClaimWaterfall(
            policy = flatRcvPolicy,
            scenario = ClaimScenarioType.KITCHEN_FIRE,
            grossLossUsd = 0.0,
        )
        assertEquals(0.0, zero.netCarrierPayoutUsd, 0.01)
        assertEquals(0.0, zero.totalOutOfPocketUsd, 0.01)

        val huge = PolicyComparisonEngine.simulateClaimWaterfall(
            policy = flatRcvPolicy,
            scenario = ClaimScenarioType.KITCHEN_FIRE,
            grossLossUsd = 1_500_000.0,
        )
        assertEquals(
            1_500_000.0,
            huge.netCarrierPayoutUsd + huge.totalOutOfPocketUsd,
            0.01,
        )
    }

    @Test
    fun detectCoverageGapsFlagsAcvPercentageAndMissingWaterBackup() {
        val gaps = PolicyComparisonEngine.detectCoverageGaps(listOf(percentageAcvPolicy))
        val codes = gaps.map { it.code }
        assertTrue(GapCode.PERCENTAGE_WIND_HAIL_EXPOSURE in codes)
        assertTrue(GapCode.ACV_ROOF_DEPRECIATION in codes)
        assertTrue(GapCode.MISSING_WATER_BACKUP in codes)
        assertTrue(GapCode.LOW_JEWELRY_SUBLIMIT in codes)
    }

    @Test
    fun buildComparisonMatrixProducesThirdColumnOnlyWhenPolicyCPresent() {
        val twoCol = PolicyComparisonEngine.buildComparisonMatrix(
            policyA = percentageAcvPolicy,
            policyB = flatRcvPolicy,
            policyC = null,
            scenario = ClaimScenarioType.ROOF_HAIL,
            grossLossUsd = 18_000.0,
        )
        assertTrue(twoCol.isNotEmpty())
        assertTrue(twoCol.all { it.policyCValue == null })

        val threeCol = PolicyComparisonEngine.buildComparisonMatrix(
            policyA = percentageAcvPolicy,
            policyB = flatRcvPolicy,
            policyC = flatRcvPolicy.copy(id = "p_3", carrierName = "Third Carrier"),
            scenario = ClaimScenarioType.ROOF_HAIL,
            grossLossUsd = 18_000.0,
        )
        assertTrue(threeCol.all { it.policyCValue != null })
    }

    @Test
    fun bundleAnalyzerComputesMultiCarrierDiscount() {
        val auto = percentageAcvPolicy.copy(
            id = "auto_1",
            carrierName = "Apex Auto",
            category = PolicyCategory.AUTO,
            annualPremiumUsd = 1_400.0,
            uninsuredMotoristLimitUsd = 100_000.0,
        )
        val bundle = PolicyComparisonEngine.analyzeHomeAutoBundle(flatRcvPolicy, auto)
        assertNotNull(bundle)
        assertEquals(3_700.0, bundle!!.combinedAnnualPremiumUsd, 0.01)
        assertTrue(bundle.estimatedMultiPolicySavingsUsd > 400.0)
        assertTrue(bundle.liabilityAlignmentOk)
    }
}
