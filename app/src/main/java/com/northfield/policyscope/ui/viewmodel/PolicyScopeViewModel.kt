package com.northfield.policyscope.ui.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.northfield.policyscope.data.ai.PolicyAiExtractor
import com.northfield.policyscope.data.billing.BillingManager
import com.northfield.policyscope.data.billing.BillingUiState
import com.northfield.policyscope.data.billing.PlanSku
import com.northfield.policyscope.data.prefs.UserPreferences
import com.northfield.policyscope.data.prefs.UserPreferencesRepository
import com.northfield.policyscope.data.repository.PolicyRepository
import com.northfield.policyscope.data.sync.CloudSyncRepository
import com.northfield.policyscope.data.sync.CloudSyncResult
import com.northfield.policyscope.domain.engine.PolicyComparisonEngine
import com.northfield.policyscope.domain.export.BrokerPacketPdfGenerator
import com.northfield.policyscope.domain.export.BrokerPacketRequest
import com.northfield.policyscope.domain.export.CsvSanitizer
import com.northfield.policyscope.domain.model.BundleAnalysis
import com.northfield.policyscope.domain.model.ClaimScenarioType
import com.northfield.policyscope.domain.model.ClaimWaterfallResult
import com.northfield.policyscope.domain.model.CoverageGapFlag
import com.northfield.policyscope.domain.model.CoverageMatrixRow
import com.northfield.policyscope.domain.model.PolicyCategory
import com.northfield.policyscope.domain.model.PolicyProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class WorkspaceTab {
    MATRIX,
    SIMULATOR,
    CHECKLIST,
}

data class TransientUiState(
    val isLoading: Boolean = true,
    val isAiExtracting: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val proPreviewOverride: Boolean? = null,
    val aiStatusMessage: String? = null,
    val syncStatusMessage: String? = null,
    val pendingSharedUri: Uri? = null,
    val errorMessage: String? = null,
)

data class PolicyScopeUiState(
    val isLoading: Boolean = true,
    val policies: List<PolicyProfile> = emptyList(),
    val policyA: PolicyProfile? = null,
    val policyB: PolicyProfile? = null,
    val policyC: PolicyProfile? = null,
    val selectedScenario: ClaimScenarioType = ClaimScenarioType.ROOF_HAIL,
    val simulatedLossUsd: Double = 18_000.0,
    val waterfallA: ClaimWaterfallResult? = null,
    val waterfallB: ClaimWaterfallResult? = null,
    val matrixRows: List<CoverageMatrixRow> = emptyList(),
    val gapFlags: List<CoverageGapFlag> = emptyList(),
    val bundleAnalysis: BundleAnalysis? = null,
    val checkedGapIds: Set<String> = emptySet(),
    val isProActive: Boolean = false,
    val debugProPreviewEnabled: Boolean = false,
    val dynamicColorEnabled: Boolean = false,
    val billingState: BillingUiState = BillingUiState(),
    val signedInEmail: String? = null,
    val lastSyncedEpochMs: Long = 0L,
    val isAiExtracting: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val aiStatusMessage: String? = null,
    val syncStatusMessage: String? = null,
    val pendingSharedUri: Uri? = null,
    val errorMessage: String? = null,
)

class PolicyScopeViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: PolicyRepository = PolicyRepository(application),
    private val prefsRepo: UserPreferencesRepository = UserPreferencesRepository(application),
    private val billingManager: BillingManager = BillingManager(application),
    private val aiExtractor: PolicyAiExtractor = PolicyAiExtractor(application),
    private val cloudSync: CloudSyncRepository = CloudSyncRepository(application),
) : AndroidViewModel(application) {

    private val transientState = MutableStateFlow(TransientUiState())

    val uiState: StateFlow<PolicyScopeUiState> =
        combine(
            repository.policiesFlow,
            prefsRepo.preferencesFlow,
            billingManager.billingState,
            transientState,
        ) { policies, prefs, billing, transient ->
            buildUiState(policies, prefs, billing, transient)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = PolicyScopeUiState(),
        )

    init {
        billingManager.startConnection()
        viewModelScope.launch {
            runCatching { repository.ensureSeeded() }
                .onFailure { err ->
                    transientState.update { it.copy(errorMessage = err.localizedMessage) }
                }
            transientState.update { it.copy(isLoading = false) }
        }
    }

    fun onResume() {
        billingManager.onResumeReconcile()
    }

    fun selectScenario(scenario: ClaimScenarioType) {
        val currentLoss = uiState.value.simulatedLossUsd
        viewModelScope.launch {
            prefsRepo.setScenarioAndLoss(scenario, currentLoss)
        }
    }

    fun updateSimulatedLoss(lossUsd: Double) {
        val currentScenario = uiState.value.selectedScenario
        viewModelScope.launch {
            prefsRepo.setScenarioAndLoss(currentScenario, lossUsd.coerceIn(1_000.0, 100_000.0))
        }
    }

    fun selectPolicySlot(
        slotIndex: Int,
        policyId: String,
    ) {
        val current = uiState.value
        val idA = if (slotIndex == 0) policyId else (current.policyA?.id ?: "")
        val idB = if (slotIndex == 1) policyId else (current.policyB?.id ?: "")
        val idC = if (slotIndex == 2) policyId else (current.policyC?.id ?: "")
        viewModelScope.launch {
            prefsRepo.setSelectedPolicies(idA, idB, idC)
        }
    }

    fun savePolicy(policy: PolicyProfile) {
        viewModelScope.launch {
            repository.savePolicy(policy)
        }
    }

    fun deletePolicy(policyId: String) {
        viewModelScope.launch {
            repository.deletePolicy(policyId)
        }
    }

    fun toggleGapChecked(gapId: String) {
        viewModelScope.launch {
            prefsRepo.toggleCheckedGapId(gapId)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDynamicColorEnabled(enabled)
        }
    }

    fun setDebugProPreview(enabled: Boolean) {
        transientState.update { it.copy(proPreviewOverride = enabled) }
        viewModelScope.launch {
            prefsRepo.setDebugProPreviewEnabled(enabled)
        }
    }

    fun handleIncomingShareUri(uri: Uri) {
        transientState.update { it.copy(pendingSharedUri = uri) }
        extractDeclarationWithAi(uri = uri, rawText = "")
    }

    fun clearPendingSharedUri() {
        transientState.update { it.copy(pendingSharedUri = null) }
    }

    fun extractDeclarationWithAi(
        uri: Uri? = null,
        rawText: String = "",
    ) {
        viewModelScope.launch {
            transientState.update { it.copy(isAiExtracting = true, aiStatusMessage = null) }
            val outcome = aiExtractor.extractFromUriOrText(uri = uri, rawText = rawText)
            repository.savePolicy(outcome.policy)
            val currentA = uiState.value.policyA?.id ?: outcome.policy.id
            val currentC = uiState.value.policyC?.id ?: outcome.policy.id
            prefsRepo.setSelectedPolicies(currentA, outcome.policy.id, currentC)
            val modeTag = if (outcome.usedCloudGemini) "Gemini 2.5 Flash" else "Offline Parser"
            transientState.update {
                it.copy(
                    isAiExtracting = false,
                    pendingSharedUri = null,
                    aiStatusMessage = "$modeTag imported ${outcome.policy.carrierName}: ${outcome.exclusionSummary}",
                )
            }
        }
    }

    fun launchPurchase(
        activity: Activity,
        sku: PlanSku,
    ) {
        billingManager.launchPurchase(activity, sku)
    }

    fun restorePurchases() {
        billingManager.restorePurchases()
    }

    fun clearStatusMessages() {
        billingManager.clearStatusMessage()
        transientState.update {
            it.copy(aiStatusMessage = null, syncStatusMessage = null, errorMessage = null)
        }
    }

    fun signInAndSync(activityContext: android.content.Context) {
        viewModelScope.launch {
            transientState.update { it.copy(isSyncingCloud = true, syncStatusMessage = null) }
            val signInOutcome = cloudSync.signInWithGoogle(activityContext)
            when (signInOutcome) {
                is CloudSyncResult.Success -> {
                    val syncOutcome = cloudSync.syncPoliciesToFirestore(uiState.value.policies)
                    handleSyncResult(syncOutcome)
                }
                is CloudSyncResult.Unavailable -> {
                    transientState.update {
                        it.copy(isSyncingCloud = false, syncStatusMessage = signInOutcome.reason)
                    }
                }
                is CloudSyncResult.Error -> {
                    transientState.update {
                        it.copy(isSyncingCloud = false, syncStatusMessage = signInOutcome.message)
                    }
                }
            }
        }
    }

    fun syncBinderNow() {
        viewModelScope.launch {
            transientState.update { it.copy(isSyncingCloud = true, syncStatusMessage = null) }
            val result = cloudSync.syncPoliciesToFirestore(uiState.value.policies)
            handleSyncResult(result)
        }
    }

    fun signOutCloud() {
        cloudSync.signOut()
        viewModelScope.launch {
            prefsRepo.updateSyncMetadata("", 0L)
            transientState.update { it.copy(syncStatusMessage = "Signed out of cloud binder.") }
        }
    }

    fun buildCsvShareIntent(): Intent? {
        val state = uiState.value
        val polA = state.policyA ?: return null
        val polB = state.policyB ?: polA
        val polC = if (state.isProActive) state.policyC else null
        val csv = CsvSanitizer.exportMatrixCsv(polA, polB, polC, state.matrixRows)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "PolicyScope Coverage Matrix CSV")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
    }

    fun buildChecklistShareIntent(): Intent {
        val state = uiState.value
        val body = buildString {
            appendLine("PolicyScope — Agent Review Checklist")
            appendLine("======================================")
            for (flag in state.gapFlags) {
                val mark = if (flag.id in state.checkedGapIds) "[x]" else "[ ]"
                val risk = PolicyComparisonEngine.formatCurrency(flag.estimatedRiskUsd)
                appendLine("$mark ${flag.carrierName}: ${flag.code.name} (Est. Exposure $risk)")
            }
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "PolicyScope Agent Questions")
            putExtra(Intent.EXTRA_TEXT, body)
        }
    }

    fun exportBrokerPdfAndBuildIntent(onIntentReady: (Intent) -> Unit) {
        val state = uiState.value
        val polA = state.policyA ?: return
        val polB = state.policyB ?: polA
        val polC = if (state.isProActive) state.policyC else null

        viewModelScope.launch {
            val file: File = withContext(Dispatchers.IO) {
                BrokerPacketPdfGenerator.generatePacketPdf(
                    context = getApplication(),
                    request = BrokerPacketRequest(
                        policyA = polA,
                        policyB = polB,
                        policyC = polC,
                        rows = state.matrixRows,
                        gaps = state.gapFlags,
                        scenario = state.selectedScenario,
                        grossLossUsd = state.simulatedLossUsd,
                    ),
                )
            }
            val app = getApplication<Application>()
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "PolicyScope Broker Comparison Packet")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onIntentReady(shareIntent)
        }
    }

    private suspend fun handleSyncResult(result: CloudSyncResult) {
        when (result) {
            is CloudSyncResult.Success -> {
                prefsRepo.updateSyncMetadata(result.email, result.epochMs)
                transientState.update {
                    it.copy(
                        isSyncingCloud = false,
                        syncStatusMessage = "Synced ${result.syncedCount} policies for ${result.email}.",
                    )
                }
            }
            is CloudSyncResult.Unavailable -> {
                transientState.update {
                    it.copy(isSyncingCloud = false, syncStatusMessage = result.reason)
                }
            }
            is CloudSyncResult.Error -> {
                transientState.update {
                    it.copy(isSyncingCloud = false, syncStatusMessage = result.message)
                }
            }
        }
    }

    private fun buildUiState(
        policies: List<PolicyProfile>,
        prefs: UserPreferences,
        billing: BillingUiState,
        transient: TransientUiState,
    ): PolicyScopeUiState {
        val proPreview = transient.proPreviewOverride ?: prefs.debugProPreviewEnabled
        val isPro = billing.hasActivePlayEntitlement || proPreview
        val polA = policies.find { it.id == prefs.selectedPolicyAId } ?: policies.firstOrNull()
        val polB = policies.find { it.id == prefs.selectedPolicyBId }
            ?: policies.getOrNull(1)
            ?: polA
        val polC = if (isPro) {
            policies.find { it.id == prefs.selectedPolicyCId } ?: policies.getOrNull(2)
        } else {
            null
        }

        val waterfallA = polA?.let {
            PolicyComparisonEngine.simulateClaimWaterfall(it, prefs.selectedScenario, prefs.simulatedLossUsd)
        }
        val waterfallB = polB?.let {
            PolicyComparisonEngine.simulateClaimWaterfall(it, prefs.selectedScenario, prefs.simulatedLossUsd)
        }
        val matrix = if (polA != null && polB != null) {
            PolicyComparisonEngine.buildComparisonMatrix(
                policyA = polA,
                policyB = polB,
                policyC = polC,
                scenario = prefs.selectedScenario,
                grossLossUsd = prefs.simulatedLossUsd,
            )
        } else {
            emptyList()
        }
        val gaps = PolicyComparisonEngine.detectCoverageGaps(policies)
        val homePol = policies.firstOrNull { it.category == PolicyCategory.HOMEOWNERS }
        val autoPol = policies.firstOrNull { it.category == PolicyCategory.AUTO }
        val bundle = PolicyComparisonEngine.analyzeHomeAutoBundle(homePol, autoPol)
        val email = cloudSync.currentSignedInEmail() ?: prefs.lastSyncedEmail.takeIf { it.isNotBlank() }

        return PolicyScopeUiState(
            isLoading = transient.isLoading,
            policies = policies,
            policyA = polA,
            policyB = polB,
            policyC = polC,
            selectedScenario = prefs.selectedScenario,
            simulatedLossUsd = prefs.simulatedLossUsd,
            waterfallA = waterfallA,
            waterfallB = waterfallB,
            matrixRows = matrix,
            gapFlags = gaps,
            bundleAnalysis = bundle,
            checkedGapIds = prefs.checkedGapIds,
            isProActive = isPro,
            debugProPreviewEnabled = proPreview,
            dynamicColorEnabled = prefs.dynamicColorEnabled,
            billingState = billing,
            signedInEmail = email,
            lastSyncedEpochMs = prefs.lastSyncedEpochMs,
            isAiExtracting = transient.isAiExtracting,
            isSyncingCloud = transient.isSyncingCloud,
            aiStatusMessage = transient.aiStatusMessage,
            syncStatusMessage = transient.syncStatusMessage,
            pendingSharedUri = transient.pendingSharedUri,
            errorMessage = transient.errorMessage,
        )
    }
}
