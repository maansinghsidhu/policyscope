package com.northfield.policyscope.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class PolicyCategory {
    HOMEOWNERS,
    RENTERS,
    AUTO,
}

@Serializable
enum class DeductibleType {
    FLAT_DOLLAR,
    PERCENTAGE_DWELLING,
}

@Serializable
enum class RoofSettlement {
    RCV,
    ACV_SCHEDULE,
}

@Serializable
enum class ClaimScenarioType {
    ROOF_HAIL,
    WATER_BACKUP,
    KITCHEN_FIRE,
    AUTO_COLLISION,
    UNINSURED_MOTORIST,
}

enum class GapSeverity {
    CRITICAL,
    WARNING,
    OPTIMAL,
}

@Serializable
data class RenewalRecord(
    val year: Int,
    val annualPremiumUsd: Double,
)

@Serializable
data class PolicyProfile(
    val id: String,
    val carrierName: String,
    val policyNumber: String,
    val category: PolicyCategory,
    val annualPremiumUsd: Double,
    val renewalEpochDay: Long,
    val dwellingCoverageAUsd: Double,
    val otherStructuresBUsd: Double,
    val personalPropertyCUsd: Double,
    val lossOfUseDUsd: Double,
    val liabilityCoverageEUsd: Double,
    val medicalPaymentsFUsd: Double,
    val deductibleType: DeductibleType,
    val flatDeductibleUsd: Double,
    val windHailPercent: Double,
    val roofSettlement: RoofSettlement,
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
    val notes: String = "",
    val renewalHistory: List<RenewalRecord> = emptyList(),
    val updatedAtEpochMs: Long = 0L,
)

data class ClaimWaterfallResult(
    val policyId: String,
    val carrierName: String,
    val grossClaimLossUsd: Double,
    val appliedDeductibleUsd: Double,
    val depreciationHaircutUsd: Double,
    val subLimitUncoveredUsd: Double,
    val policyLimitCapUsd: Double,
    val netCarrierPayoutUsd: Double,
    val totalOutOfPocketUsd: Double,
    val effectiveCoverageRatio: Float,
    val isAcvApplied: Boolean,
    val isPercentageDeductible: Boolean,
)

enum class MatrixRowType {
    ANNUAL_PREMIUM,
    DWELLING_OR_VEHICLE,
    OTHER_STRUCTURES,
    PERSONAL_PROPERTY,
    LOSS_OF_USE,
    PERSONAL_LIABILITY,
    MEDICAL_PAYMENTS,
    WIND_HAIL_DEDUCTIBLE,
    ROOF_SETTLEMENT,
    WATER_BACKUP,
    ORDINANCE_LAW,
    JEWELRY_SUBLIMIT,
    ELECTRONICS_SUBLIMIT,
    AUTO_COMP_COLLISION,
    UNINSURED_MOTORIST,
    GAP_LOAN_COVERAGE,
    SIMULATED_OUT_OF_POCKET,
}

data class CoverageMatrixRow(
    val rowType: MatrixRowType,
    val policyAValue: String,
    val policyBValue: String,
    val policyCValue: String? = null,
    val deltaBadge: String,
    val severity: GapSeverity,
)

enum class GapCode {
    PERCENTAGE_WIND_HAIL_EXPOSURE,
    ACV_ROOF_DEPRECIATION,
    MISSING_WATER_BACKUP,
    LOW_JEWELRY_SUBLIMIT,
    LOW_LIABILITY_LIMIT,
    MISSING_ORDINANCE_OR_LAW,
    MISSING_AUTO_GAP_COVERAGE,
    LOW_UNINSURED_MOTORIST,
}

data class CoverageGapFlag(
    val id: String,
    val carrierName: String,
    val code: GapCode,
    val severity: GapSeverity,
    val estimatedRiskUsd: Double,
)

data class BundleAnalysis(
    val homeCarrier: String,
    val autoCarrier: String,
    val combinedAnnualPremiumUsd: Double,
    val estimatedMultiPolicySavingsUsd: Double,
    val liabilityAlignmentOk: Boolean,
)
