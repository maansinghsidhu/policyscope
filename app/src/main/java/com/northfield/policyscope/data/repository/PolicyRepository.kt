package com.northfield.policyscope.data.repository

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.northfield.policyscope.data.local.PolicyDao
import com.northfield.policyscope.data.local.PolicyDatabase
import com.northfield.policyscope.data.local.PolicyEntityMapper
import com.northfield.policyscope.domain.model.DeductibleType
import com.northfield.policyscope.domain.model.PolicyCategory
import com.northfield.policyscope.domain.model.PolicyProfile
import com.northfield.policyscope.domain.model.RenewalRecord
import com.northfield.policyscope.domain.model.RoofSettlement
import com.northfield.policyscope.widget.PolicyWatchGlanceWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

class PolicyRepository(
    private val context: Context,
    private val dao: PolicyDao = PolicyDatabase.getInstance(context).policyDao(),
) {
    val policiesFlow: Flow<List<PolicyProfile>> =
        dao.observePolicies().map { list ->
            list.map(PolicyEntityMapper::toDomain)
        }

    suspend fun ensureSeeded() {
        withContext(Dispatchers.IO) {
            if (dao.countPolicies() == 0) {
                val now = System.currentTimeMillis()
                val today = LocalDate.now()
                val seeds = buildStarterPolicies(today, now)
                dao.upsertPolicies(seeds.map(PolicyEntityMapper::toEntity))
                refreshWidgetSafe()
            }
        }
    }

    suspend fun savePolicy(policy: PolicyProfile) {
        withContext(Dispatchers.IO) {
            val stamped = policy.copy(updatedAtEpochMs = System.currentTimeMillis())
            dao.upsertPolicy(PolicyEntityMapper.toEntity(stamped))
            refreshWidgetSafe()
        }
    }

    suspend fun savePoliciesBatch(policies: List<PolicyProfile>) {
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            dao.upsertPolicies(policies.map { PolicyEntityMapper.toEntity(it.copy(updatedAtEpochMs = now)) })
            refreshWidgetSafe()
        }
    }

    suspend fun deletePolicy(policyId: String) {
        withContext(Dispatchers.IO) {
            dao.deletePolicyById(policyId)
            refreshWidgetSafe()
        }
    }

    suspend fun getPoliciesSnapshot(): List<PolicyProfile> =
        withContext(Dispatchers.IO) {
            dao.getAllPolicies().map(PolicyEntityMapper::toDomain)
        }

    private suspend fun refreshWidgetSafe() {
        runCatching {
            PolicyWatchGlanceWidget().updateAll(context.applicationContext)
        }
    }

    private fun buildStarterPolicies(
        today: LocalDate,
        now: Long,
    ): List<PolicyProfile> =
        listOf(
            PolicyProfile(
                id = "beacon_ho3",
                carrierName = "Beacon Mutual HO-3",
                policyNumber = "BM-884210",
                category = PolicyCategory.HOMEOWNERS,
                annualPremiumUsd = 1_940.0,
                renewalEpochDay = today.plusDays(42).toEpochDay(),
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
                notes = "2% wind/hail deductible + ACV roof schedule; no Water Backup rider.",
                renewalHistory = listOf(
                    RenewalRecord(2024, 1_580.0),
                    RenewalRecord(2025, 1_760.0),
                    RenewalRecord(2026, 1_940.0),
                ),
                updatedAtEpochMs = now + 3L,
            ),
            PolicyProfile(
                id = "harborshield_ho3",
                carrierName = "HarborShield Premier",
                policyNumber = "HS-409112",
                category = PolicyCategory.HOMEOWNERS,
                annualPremiumUsd = 2_290.0,
                renewalEpochDay = today.plusDays(88).toEpochDay(),
                dwellingCoverageAUsd = 440_000.0,
                otherStructuresBUsd = 44_000.0,
                personalPropertyCUsd = 264_000.0,
                lossOfUseDUsd = 110_000.0,
                liabilityCoverageEUsd = 500_000.0,
                medicalPaymentsFUsd = 10_000.0,
                deductibleType = DeductibleType.FLAT_DOLLAR,
                flatDeductibleUsd = 1_000.0,
                windHailPercent = 0.0,
                roofSettlement = RoofSettlement.RCV,
                roofAgeYears = 12,
                jewelrySubLimitUsd = 5_000.0,
                electronicsSubLimitUsd = 10_000.0,
                waterBackupSubLimitUsd = 15_000.0,
                ordinanceOrLawPercent = 25.0,
                autoCompDeductibleUsd = 500.0,
                autoCollisionDeductibleUsd = 500.0,
                uninsuredMotoristLimitUsd = 250_000.0,
                hasGapLoanCoverage = true,
                hasEquipmentBreakdown = true,
                notes = "Full RCV roof, $1k flat deductible, $15k Water Backup + 25% Ordinance.",
                renewalHistory = listOf(
                    RenewalRecord(2024, 2_010.0),
                    RenewalRecord(2025, 2_140.0),
                    RenewalRecord(2026, 2_290.0),
                ),
                updatedAtEpochMs = now + 2L,
            ),
            PolicyProfile(
                id = "apex_auto",
                carrierName = "Apex Auto Shield",
                policyNumber = "AX-99104",
                category = PolicyCategory.AUTO,
                annualPremiumUsd = 1_460.0,
                renewalEpochDay = today.plusDays(19).toEpochDay(),
                dwellingCoverageAUsd = 38_000.0,
                otherStructuresBUsd = 0.0,
                personalPropertyCUsd = 5_000.0,
                lossOfUseDUsd = 1_500.0,
                liabilityCoverageEUsd = 250_000.0,
                medicalPaymentsFUsd = 5_000.0,
                deductibleType = DeductibleType.FLAT_DOLLAR,
                flatDeductibleUsd = 500.0,
                windHailPercent = 0.0,
                roofSettlement = RoofSettlement.RCV,
                roofAgeYears = 0,
                jewelrySubLimitUsd = 0.0,
                electronicsSubLimitUsd = 1_000.0,
                waterBackupSubLimitUsd = 0.0,
                ordinanceOrLawPercent = 0.0,
                autoCompDeductibleUsd = 250.0,
                autoCollisionDeductibleUsd = 500.0,
                uninsuredMotoristLimitUsd = 100_000.0,
                hasGapLoanCoverage = true,
                hasEquipmentBreakdown = false,
                notes = "Auto Comp $250 / Collision $500 + Loan GAP + $100k UM/UIM.",
                renewalHistory = listOf(
                    RenewalRecord(2024, 1_280.0),
                    RenewalRecord(2025, 1_390.0),
                    RenewalRecord(2026, 1_460.0),
                ),
                updatedAtEpochMs = now + 1L,
            ),
        )
}
