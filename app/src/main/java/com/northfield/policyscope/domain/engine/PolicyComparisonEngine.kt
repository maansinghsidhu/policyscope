package com.northfield.policyscope.domain.engine

import com.northfield.policyscope.domain.model.BundleAnalysis
import com.northfield.policyscope.domain.model.ClaimScenarioType
import com.northfield.policyscope.domain.model.ClaimWaterfallResult
import com.northfield.policyscope.domain.model.CoverageGapFlag
import com.northfield.policyscope.domain.model.CoverageMatrixRow
import com.northfield.policyscope.domain.model.DeductibleType
import com.northfield.policyscope.domain.model.GapCode
import com.northfield.policyscope.domain.model.GapSeverity
import com.northfield.policyscope.domain.model.MatrixRowType
import com.northfield.policyscope.domain.model.PolicyCategory
import com.northfield.policyscope.domain.model.PolicyProfile
import com.northfield.policyscope.domain.model.RoofSettlement
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

object PolicyComparisonEngine {

    private const val MIN_ROOF_DEPRECIATION = 0.10
    private const val MAX_ROOF_DEPRECIATION = 0.65
    private const val ANNUAL_ROOF_DEPRECIATION_RATE = 0.035
    private const val RECOMMENDED_LIABILITY_FLOOR = 300_000.0
    private const val RECOMMENDED_JEWELRY_FLOOR = 2_500.0
    private const val RECOMMENDED_UM_FLOOR = 100_000.0
    private const val BUNDLE_DISCOUNT_RATE = 0.14

    fun computeEffectiveDeductible(
        policy: PolicyProfile,
        scenario: ClaimScenarioType,
    ): Double =
        when (scenario) {
            ClaimScenarioType.ROOF_HAIL ->
                if (policy.deductibleType == DeductibleType.PERCENTAGE_DWELLING &&
                    policy.dwellingCoverageAUsd > 0.0 &&
                    policy.windHailPercent > 0.0
                ) {
                    (policy.dwellingCoverageAUsd * (policy.windHailPercent / 100.0)).coerceAtLeast(0.0)
                } else {
                    policy.flatDeductibleUsd.coerceAtLeast(0.0)
                }
            ClaimScenarioType.AUTO_COLLISION -> policy.autoCollisionDeductibleUsd.coerceAtLeast(0.0)
            ClaimScenarioType.UNINSURED_MOTORIST -> (policy.autoCompDeductibleUsd * 0.5).coerceAtLeast(0.0)
            ClaimScenarioType.WATER_BACKUP,
            ClaimScenarioType.KITCHEN_FIRE,
            -> policy.flatDeductibleUsd.coerceAtLeast(0.0)
        }

    fun simulateClaimWaterfall(
        policy: PolicyProfile,
        scenario: ClaimScenarioType,
        grossLossUsd: Double,
    ): ClaimWaterfallResult {
        val loss = grossLossUsd.coerceAtLeast(0.0)
        val limitCap = resolveScenarioLimit(policy, scenario)
        if (loss == 0.0) {
            return ClaimWaterfallResult(
                policyId = policy.id,
                carrierName = policy.carrierName,
                grossClaimLossUsd = 0.0,
                appliedDeductibleUsd = 0.0,
                depreciationHaircutUsd = 0.0,
                subLimitUncoveredUsd = 0.0,
                policyLimitCapUsd = limitCap,
                netCarrierPayoutUsd = 0.0,
                totalOutOfPocketUsd = 0.0,
                effectiveCoverageRatio = 1f,
                isAcvApplied = false,
                isPercentageDeductible = false,
            )
        }

        val rawDeductible = computeEffectiveDeductible(policy, scenario)
        val isPercentage = scenario == ClaimScenarioType.ROOF_HAIL &&
            policy.deductibleType == DeductibleType.PERCENTAGE_DWELLING &&
            policy.windHailPercent > 0.0

        val appliedDeductible = min(loss, rawDeductible)
        val lossAfterDeductible = (loss - appliedDeductible).coerceAtLeast(0.0)
        val isAcvApplied = scenario == ClaimScenarioType.ROOF_HAIL &&
            policy.roofSettlement == RoofSettlement.ACV_SCHEDULE
        val depRate = (policy.roofAgeYears * ANNUAL_ROOF_DEPRECIATION_RATE)
            .coerceIn(MIN_ROOF_DEPRECIATION, MAX_ROOF_DEPRECIATION)
        val depreciationHaircut = if (isAcvApplied) lossAfterDeductible * depRate else 0.0

        val postDepEligible = (lossAfterDeductible - depreciationHaircut).coerceAtLeast(0.0)
        val cappedCarrierPayout = min(postDepEligible, limitCap).coerceAtLeast(0.0)
        val subLimitUncovered = (postDepEligible - cappedCarrierPayout).coerceAtLeast(0.0)
        val totalOutOfPocket = (loss - cappedCarrierPayout).coerceIn(0.0, loss)

        return ClaimWaterfallResult(
            policyId = policy.id,
            carrierName = policy.carrierName,
            grossClaimLossUsd = loss,
            appliedDeductibleUsd = appliedDeductible,
            depreciationHaircutUsd = depreciationHaircut,
            subLimitUncoveredUsd = subLimitUncovered,
            policyLimitCapUsd = limitCap,
            netCarrierPayoutUsd = cappedCarrierPayout,
            totalOutOfPocketUsd = totalOutOfPocket,
            effectiveCoverageRatio = (cappedCarrierPayout / loss).toFloat().coerceIn(0f, 1f),
            isAcvApplied = isAcvApplied,
            isPercentageDeductible = isPercentage,
        )
    }

    private fun resolveScenarioLimit(
        policy: PolicyProfile,
        scenario: ClaimScenarioType,
    ): Double =
        when (scenario) {
            ClaimScenarioType.ROOF_HAIL ->
                if (policy.category == PolicyCategory.RENTERS) 0.0 else policy.dwellingCoverageAUsd
            ClaimScenarioType.WATER_BACKUP -> policy.waterBackupSubLimitUsd.coerceAtLeast(0.0)
            ClaimScenarioType.KITCHEN_FIRE -> {
                val ordLawBonus = policy.dwellingCoverageAUsd * (policy.ordinanceOrLawPercent / 100.0)
                (policy.dwellingCoverageAUsd + policy.personalPropertyCUsd + ordLawBonus).coerceAtLeast(0.0)
            }
            ClaimScenarioType.AUTO_COLLISION ->
                if (policy.hasGapLoanCoverage) {
                    max(policy.dwellingCoverageAUsd, 65_000.0)
                } else {
                    policy.dwellingCoverageAUsd.coerceAtLeast(0.0)
                }
            ClaimScenarioType.UNINSURED_MOTORIST -> policy.uninsuredMotoristLimitUsd.coerceAtLeast(0.0)
        }

    fun buildComparisonMatrix(
        policyA: PolicyProfile,
        policyB: PolicyProfile,
        policyC: PolicyProfile?,
        scenario: ClaimScenarioType,
        grossLossUsd: Double,
    ): List<CoverageMatrixRow> =
        buildCoreCoverageRows(policyA, policyB, policyC, scenario, grossLossUsd) +
            buildEndorsementRows(policyA, policyB, policyC) +
            buildAutoAndSublimitRows(policyA, policyB, policyC)

    private fun buildCoreCoverageRows(
        policyA: PolicyProfile,
        policyB: PolicyProfile,
        policyC: PolicyProfile?,
        scenario: ClaimScenarioType,
        grossLossUsd: Double,
    ): List<CoverageMatrixRow> {
        val simA = simulateClaimWaterfall(policyA, scenario, grossLossUsd)
        val simB = simulateClaimWaterfall(policyB, scenario, grossLossUsd)
        val simC = policyC?.let { simulateClaimWaterfall(it, scenario, grossLossUsd) }
        val oopDiff = abs(simA.totalOutOfPocketUsd - simB.totalOutOfPocketUsd)
        val oopSeverity = when {
            oopDiff >= 3_000.0 -> GapSeverity.CRITICAL
            oopDiff >= 750.0 -> GapSeverity.WARNING
            else -> GapSeverity.OPTIMAL
        }

        return listOf(
            CoverageMatrixRow(
                rowType = MatrixRowType.ANNUAL_PREMIUM,
                policyAValue = formatCurrency(policyA.annualPremiumUsd),
                policyBValue = formatCurrency(policyB.annualPremiumUsd),
                policyCValue = policyC?.let { formatCurrency(it.annualPremiumUsd) },
                deltaBadge = formatSignedDelta(policyB.annualPremiumUsd - policyA.annualPremiumUsd),
                severity = if (abs(policyB.annualPremiumUsd - policyA.annualPremiumUsd) > 600) {
                    GapSeverity.WARNING
                } else {
                    GapSeverity.OPTIMAL
                },
            ),
            CoverageMatrixRow(
                rowType = MatrixRowType.SIMULATED_OUT_OF_POCKET,
                policyAValue = formatCurrency(simA.totalOutOfPocketUsd),
                policyBValue = formatCurrency(simB.totalOutOfPocketUsd),
                policyCValue = simC?.let { formatCurrency(it.totalOutOfPocketUsd) },
                deltaBadge = formatSignedDelta(simA.totalOutOfPocketUsd - simB.totalOutOfPocketUsd),
                severity = oopSeverity,
            ),
            numericRow(
                MatrixRowType.DWELLING_OR_VEHICLE,
                policyA.dwellingCoverageAUsd,
                policyB.dwellingCoverageAUsd,
                policyC?.dwellingCoverageAUsd,
                50_000.0,
            ),
            numericRow(
                MatrixRowType.PERSONAL_PROPERTY,
                policyA.personalPropertyCUsd,
                policyB.personalPropertyCUsd,
                policyC?.personalPropertyCUsd,
                25_000.0,
            ),
            numericRow(
                MatrixRowType.LOSS_OF_USE,
                policyA.lossOfUseDUsd,
                policyB.lossOfUseDUsd,
                policyC?.lossOfUseDUsd,
                15_000.0,
            ),
            numericRow(
                MatrixRowType.PERSONAL_LIABILITY,
                policyA.liabilityCoverageEUsd,
                policyB.liabilityCoverageEUsd,
                policyC?.liabilityCoverageEUsd,
                100_000.0,
            ),
            numericRow(
                MatrixRowType.MEDICAL_PAYMENTS,
                policyA.medicalPaymentsFUsd,
                policyB.medicalPaymentsFUsd,
                policyC?.medicalPaymentsFUsd,
                2_000.0,
            ),
        )
    }

    private fun buildEndorsementRows(
        policyA: PolicyProfile,
        policyB: PolicyProfile,
        policyC: PolicyProfile?,
    ): List<CoverageMatrixRow> {
        val dedA = computeEffectiveDeductible(policyA, ClaimScenarioType.ROOF_HAIL)
        val dedB = computeEffectiveDeductible(policyB, ClaimScenarioType.ROOF_HAIL)
        val dedC = policyC?.let { computeEffectiveDeductible(it, ClaimScenarioType.ROOF_HAIL) }
        val roofCritical = policyA.roofSettlement != policyB.roofSettlement ||
            policyA.roofSettlement == RoofSettlement.ACV_SCHEDULE
        val waterMissing = min(policyA.waterBackupSubLimitUsd, policyB.waterBackupSubLimitUsd) <= 0.0
        val ordWarning = min(policyA.ordinanceOrLawPercent, policyB.ordinanceOrLawPercent) < 10.0

        return listOf(
            CoverageMatrixRow(
                rowType = MatrixRowType.WIND_HAIL_DEDUCTIBLE,
                policyAValue = formatDeductibleCell(policyA, dedA),
                policyBValue = formatDeductibleCell(policyB, dedB),
                policyCValue = policyC?.let { formatDeductibleCell(it, dedC ?: 0.0) },
                deltaBadge = formatSignedDelta(dedA - dedB),
                severity = if (abs(dedA - dedB) >= 3_000.0) GapSeverity.CRITICAL else GapSeverity.OPTIMAL,
            ),
            CoverageMatrixRow(
                rowType = MatrixRowType.ROOF_SETTLEMENT,
                policyAValue = formatRoofCell(policyA),
                policyBValue = formatRoofCell(policyB),
                policyCValue = policyC?.let { formatRoofCell(it) },
                deltaBadge = if (policyA.roofSettlement != policyB.roofSettlement) "ACV/RCV" else "=",
                severity = if (roofCritical) GapSeverity.CRITICAL else GapSeverity.OPTIMAL,
            ),
            CoverageMatrixRow(
                rowType = MatrixRowType.WATER_BACKUP,
                policyAValue = formatSubLimitOrExcluded(policyA.waterBackupSubLimitUsd),
                policyBValue = formatSubLimitOrExcluded(policyB.waterBackupSubLimitUsd),
                policyCValue = policyC?.let { formatSubLimitOrExcluded(it.waterBackupSubLimitUsd) },
                deltaBadge = formatSignedDelta(policyB.waterBackupSubLimitUsd - policyA.waterBackupSubLimitUsd),
                severity = if (waterMissing) GapSeverity.CRITICAL else GapSeverity.OPTIMAL,
            ),
            CoverageMatrixRow(
                rowType = MatrixRowType.ORDINANCE_LAW,
                policyAValue = "${policyA.ordinanceOrLawPercent.toInt()}%",
                policyBValue = "${policyB.ordinanceOrLawPercent.toInt()}%",
                policyCValue = policyC?.let { "${it.ordinanceOrLawPercent.toInt()}%" },
                deltaBadge = "${(policyB.ordinanceOrLawPercent - policyA.ordinanceOrLawPercent).toInt()}%",
                severity = if (ordWarning) GapSeverity.WARNING else GapSeverity.OPTIMAL,
            ),
        )
    }

    private fun buildAutoAndSublimitRows(
        policyA: PolicyProfile,
        policyB: PolicyProfile,
        policyC: PolicyProfile?,
    ): List<CoverageMatrixRow> {
        val autoDiff = abs(policyA.autoCollisionDeductibleUsd - policyB.autoCollisionDeductibleUsd)
        val gapMissing = !policyA.hasGapLoanCoverage || !policyB.hasGapLoanCoverage
        return listOf(
            numericRow(
                MatrixRowType.JEWELRY_SUBLIMIT,
                policyA.jewelrySubLimitUsd,
                policyB.jewelrySubLimitUsd,
                policyC?.jewelrySubLimitUsd,
                1_500.0,
            ),
            numericRow(
                MatrixRowType.ELECTRONICS_SUBLIMIT,
                policyA.electronicsSubLimitUsd,
                policyB.electronicsSubLimitUsd,
                policyC?.electronicsSubLimitUsd,
                2_000.0,
            ),
            CoverageMatrixRow(
                rowType = MatrixRowType.AUTO_COMP_COLLISION,
                policyAValue = formatAutoPair(policyA),
                policyBValue = formatAutoPair(policyB),
                policyCValue = policyC?.let(::formatAutoPair),
                deltaBadge = formatSignedDelta(policyA.autoCollisionDeductibleUsd - policyB.autoCollisionDeductibleUsd),
                severity = if (autoDiff >= 500.0) GapSeverity.WARNING else GapSeverity.OPTIMAL,
            ),
            numericRow(
                MatrixRowType.UNINSURED_MOTORIST,
                policyA.uninsuredMotoristLimitUsd,
                policyB.uninsuredMotoristLimitUsd,
                policyC?.uninsuredMotoristLimitUsd,
                50_000.0,
            ),
            CoverageMatrixRow(
                rowType = MatrixRowType.GAP_LOAN_COVERAGE,
                policyAValue = if (policyA.hasGapLoanCoverage) "Included" else "Excluded",
                policyBValue = if (policyB.hasGapLoanCoverage) "Included" else "Excluded",
                policyCValue = policyC?.let { if (it.hasGapLoanCoverage) "Included" else "Excluded" },
                deltaBadge = if (policyA.hasGapLoanCoverage != policyB.hasGapLoanCoverage) "GAP" else "=",
                severity = if (gapMissing) GapSeverity.WARNING else GapSeverity.OPTIMAL,
            ),
        )
    }

    fun detectCoverageGaps(policies: List<PolicyProfile>): List<CoverageGapFlag> =
        policies.flatMap { policy ->
            detectPropertyGaps(policy) + detectAutoAndLiabilityGaps(policy)
        }.sortedBy { it.severity.ordinal }

    private fun detectPropertyGaps(p: PolicyProfile): List<CoverageGapFlag> {
        val flags = mutableListOf<CoverageGapFlag>()
        if (p.deductibleType == DeductibleType.PERCENTAGE_DWELLING && p.windHailPercent >= 1.5) {
            val exposure = p.dwellingCoverageAUsd * (p.windHailPercent / 100.0)
            flags += CoverageGapFlag(
                id = "${p.id}_pct_deductible",
                carrierName = p.carrierName,
                code = GapCode.PERCENTAGE_WIND_HAIL_EXPOSURE,
                severity = GapSeverity.CRITICAL,
                estimatedRiskUsd = exposure,
            )
        }
        if (p.category == PolicyCategory.HOMEOWNERS && p.roofSettlement == RoofSettlement.ACV_SCHEDULE) {
            val dep = (p.roofAgeYears * ANNUAL_ROOF_DEPRECIATION_RATE)
                .coerceIn(MIN_ROOF_DEPRECIATION, MAX_ROOF_DEPRECIATION)
            flags += CoverageGapFlag(
                id = "${p.id}_acv_roof",
                carrierName = p.carrierName,
                code = GapCode.ACV_ROOF_DEPRECIATION,
                severity = GapSeverity.CRITICAL,
                estimatedRiskUsd = 18_000.0 * dep,
            )
        }
        if (p.category != PolicyCategory.AUTO && p.waterBackupSubLimitUsd <= 0.0) {
            flags += CoverageGapFlag(
                id = "${p.id}_water_backup",
                carrierName = p.carrierName,
                code = GapCode.MISSING_WATER_BACKUP,
                severity = GapSeverity.CRITICAL,
                estimatedRiskUsd = 12_500.0,
            )
        }
        if (p.category != PolicyCategory.AUTO && p.jewelrySubLimitUsd < RECOMMENDED_JEWELRY_FLOOR) {
            flags += CoverageGapFlag(
                id = "${p.id}_jewelry_cap",
                carrierName = p.carrierName,
                code = GapCode.LOW_JEWELRY_SUBLIMIT,
                severity = GapSeverity.WARNING,
                estimatedRiskUsd = RECOMMENDED_JEWELRY_FLOOR - p.jewelrySubLimitUsd,
            )
        }
        if (p.category == PolicyCategory.HOMEOWNERS && p.ordinanceOrLawPercent < 10.0) {
            flags += CoverageGapFlag(
                id = "${p.id}_ordinance_law",
                carrierName = p.carrierName,
                code = GapCode.MISSING_ORDINANCE_OR_LAW,
                severity = GapSeverity.WARNING,
                estimatedRiskUsd = p.dwellingCoverageAUsd * 0.10,
            )
        }
        return flags
    }

    private fun detectAutoAndLiabilityGaps(p: PolicyProfile): List<CoverageGapFlag> {
        val flags = mutableListOf<CoverageGapFlag>()
        if (p.liabilityCoverageEUsd < RECOMMENDED_LIABILITY_FLOOR) {
            flags += CoverageGapFlag(
                id = "${p.id}_low_liability",
                carrierName = p.carrierName,
                code = GapCode.LOW_LIABILITY_LIMIT,
                severity = GapSeverity.WARNING,
                estimatedRiskUsd = RECOMMENDED_LIABILITY_FLOOR - p.liabilityCoverageEUsd,
            )
        }
        if (p.category == PolicyCategory.AUTO && !p.hasGapLoanCoverage) {
            flags += CoverageGapFlag(
                id = "${p.id}_auto_gap",
                carrierName = p.carrierName,
                code = GapCode.MISSING_AUTO_GAP_COVERAGE,
                severity = GapSeverity.WARNING,
                estimatedRiskUsd = 4_500.0,
            )
        }
        if (p.category == PolicyCategory.AUTO && p.uninsuredMotoristLimitUsd < RECOMMENDED_UM_FLOOR) {
            flags += CoverageGapFlag(
                id = "${p.id}_low_um",
                carrierName = p.carrierName,
                code = GapCode.LOW_UNINSURED_MOTORIST,
                severity = GapSeverity.CRITICAL,
                estimatedRiskUsd = RECOMMENDED_UM_FLOOR - p.uninsuredMotoristLimitUsd,
            )
        }
        return flags
    }

    fun analyzeHomeAutoBundle(
        homePolicy: PolicyProfile?,
        autoPolicy: PolicyProfile?,
    ): BundleAnalysis? {
        if (homePolicy == null || autoPolicy == null) return null
        val combined = homePolicy.annualPremiumUsd + autoPolicy.annualPremiumUsd
        val sameCarrier = homePolicy.carrierName.equals(autoPolicy.carrierName, ignoreCase = true)
        val estimatedDiscount = if (sameCarrier) 0.0 else combined * BUNDLE_DISCOUNT_RATE
        val liabilityOk = homePolicy.liabilityCoverageEUsd >= RECOMMENDED_LIABILITY_FLOOR &&
            autoPolicy.uninsuredMotoristLimitUsd >= RECOMMENDED_UM_FLOOR
        return BundleAnalysis(homePolicy.carrierName, autoPolicy.carrierName, combined, estimatedDiscount, liabilityOk)
    }

    private fun numericRow(
        rowType: MatrixRowType,
        valA: Double,
        valB: Double,
        valC: Double?,
        criticalThreshold: Double,
    ): CoverageMatrixRow {
        val diff = abs(valA - valB)
        return CoverageMatrixRow(
            rowType = rowType,
            policyAValue = formatCurrency(valA),
            policyBValue = formatCurrency(valB),
            policyCValue = valC?.let { formatCurrency(it) },
            deltaBadge = formatSignedDelta(valB - valA),
            severity = when {
                diff >= criticalThreshold -> GapSeverity.CRITICAL
                diff > 0.0 -> GapSeverity.WARNING
                else -> GapSeverity.OPTIMAL
            },
        )
    }

    private fun formatAutoPair(policy: PolicyProfile): String =
        "${formatCurrency(policy.autoCompDeductibleUsd)} / ${formatCurrency(policy.autoCollisionDeductibleUsd)}"

    private fun formatDeductibleCell(
        policy: PolicyProfile,
        effectiveUsd: Double,
    ): String =
        if (policy.deductibleType == DeductibleType.PERCENTAGE_DWELLING) {
            "${policy.windHailPercent}% (${formatCurrency(effectiveUsd)})"
        } else {
            formatCurrency(effectiveUsd)
        }

    private fun formatRoofCell(policy: PolicyProfile): String =
        if (policy.roofSettlement == RoofSettlement.ACV_SCHEDULE) "ACV (${policy.roofAgeYears}y)" else "RCV (100%)"

    private fun formatSubLimitOrExcluded(amount: Double): String =
        if (amount <= 0.0) "Excluded" else formatCurrency(amount)

    fun formatCurrency(amount: Double): String {
        val rounded = amount.roundToLong()
        val formatted = "%,d".format(java.util.Locale.US, abs(rounded))
        return if (rounded < 0) "-$$formatted" else "$$formatted"
    }

    fun formatSignedDelta(delta: Double): String {
        val rounded = delta.roundToLong()
        return when {
            rounded > 0L -> "+${formatCurrency(rounded.toDouble())}"
            rounded < 0L -> formatCurrency(rounded.toDouble())
            else -> "$0"
        }
    }
}
