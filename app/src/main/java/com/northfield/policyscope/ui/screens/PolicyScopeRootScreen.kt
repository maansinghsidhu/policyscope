package com.northfield.policyscope.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.policyscope.R
import com.northfield.policyscope.domain.model.ClaimScenarioType
import com.northfield.policyscope.domain.model.PolicyProfile
import com.northfield.policyscope.ui.components.ClaimWaterfallCanvasCard
import com.northfield.policyscope.ui.components.GapAlertChecklistSection
import com.northfield.policyscope.ui.components.MatrixGridComparatorCard
import com.northfield.policyscope.ui.components.ScenarioChipStrip
import com.northfield.policyscope.ui.viewmodel.PolicyScopeUiState
import com.northfield.policyscope.ui.viewmodel.PolicyScopeViewModel
import com.northfield.policyscope.ui.viewmodel.WorkspaceTab

@Composable
fun PolicyScopeRootScreen(
    viewModel: PolicyScopeViewModel,
    initialTab: WorkspaceTab = WorkspaceTab.MATRIX,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTabName by rememberSaveable { mutableStateOf(initialTab.name) }
    val activeTab = WorkspaceTab.valueOf(activeTabName)
    var showEditorSheet by rememberSaveable { mutableStateOf(false) }
    var editingPolicyId by rememberSaveable { mutableStateOf<String?>(null) }
    var showProSheet by rememberSaveable { mutableStateOf(false) }
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.aiStatusMessage, showEditorSheet) {
        val msg = state.aiStatusMessage
        if (!msg.isNullOrBlank() && !showEditorSheet) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessages()
        }
    }

    PolicyScopeScaffoldContent(
        state = state,
        activeTab = activeTab,
        snackbarHostState = snackbarHostState,
        onSelectTab = { activeTabName = it.name },
        onOpenEditor = { policyId ->
            editingPolicyId = policyId
            showEditorSheet = true
        },
        onOpenPro = { showProSheet = true },
        onOpenSettings = { showSettingsDialog = true },
        viewModel = viewModel,
    )

    ActiveDialogsOverlay(
        state = state,
        viewModel = viewModel,
        showEditorSheet = showEditorSheet,
        editingPolicyId = editingPolicyId,
        showProSheet = showProSheet,
        showSettingsDialog = showSettingsDialog,
        onCloseEditor = { showEditorSheet = false },
        onOpenPro = { showProSheet = true },
        onClosePro = { showProSheet = false },
        onCloseSettings = { showSettingsDialog = false },
    )
}

@Composable
private fun PolicyScopeScaffoldContent(
    state: PolicyScopeUiState,
    activeTab: WorkspaceTab,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (WorkspaceTab) -> Unit,
    onOpenEditor: (String?) -> Unit,
    onOpenPro: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: PolicyScopeViewModel,
) {
    val context = LocalContext.current
    Scaffold(
        modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            PolicyScopeTopRail(
                isProActive = state.isProActive,
                activeTab = activeTab,
                onSelectTab = onSelectTab,
                onAddOrScanPolicy = { onOpenEditor(null) },
                onOpenPro = onOpenPro,
                onOpenSettings = onOpenSettings,
            )
        },
        bottomBar = {
            BottomWorkspaceBar(
                onAddPolicy = { onOpenEditor(null) },
                onAiScan = { onOpenEditor(null) },
            )
        },
    ) { innerPadding ->
        WorkspaceBody(
            state = state,
            activeTab = activeTab,
            innerPadding = innerPadding,
            onSelectScenario = viewModel::selectScenario,
            onLossChange = viewModel::updateSimulatedLoss,
            onSelectSlot = viewModel::selectPolicySlot,
            onEditPolicy = { onOpenEditor(it.id) },
            onToggleGap = viewModel::toggleGapChecked,
            onExportCsv = {
                viewModel.buildCsvShareIntent()?.let {
                    runCatching { context.startActivity(Intent.createChooser(it, null)) }
                }
            },
            onShareChecklist = {
                val intent = viewModel.buildChecklistShareIntent()
                runCatching { context.startActivity(Intent.createChooser(intent, null)) }
            },
            onExportBrokerPdf = {
                viewModel.exportBrokerPdfAndBuildIntent {
                    runCatching { context.startActivity(Intent.createChooser(it, null)) }
                }
            },
            onOpenPro = onOpenPro,
            onAddFirstPolicy = { onOpenEditor(null) },
            onRetry = viewModel::clearStatusMessages,
        )
    }
}

@Composable
private fun ActiveDialogsOverlay(
    state: PolicyScopeUiState,
    viewModel: PolicyScopeViewModel,
    showEditorSheet: Boolean,
    editingPolicyId: String?,
    showProSheet: Boolean,
    showSettingsDialog: Boolean,
    onCloseEditor: () -> Unit,
    onOpenPro: () -> Unit,
    onClosePro: () -> Unit,
    onCloseSettings: () -> Unit,
) {
    val context = LocalContext.current
    if (showEditorSheet) {
        val targetPolicy = editingPolicyId?.let { id -> state.policies.find { it.id == id } }
        PolicyEditorSheet(
            initialPolicy = targetPolicy,
            isAiExtracting = state.isAiExtracting,
            aiStatusMessage = state.aiStatusMessage,
            onDismiss = onCloseEditor,
            onSave = viewModel::savePolicy,
            onDelete = viewModel::deletePolicy,
            onRunAiExtract = { uri, text -> viewModel.extractDeclarationWithAi(uri = uri, rawText = text) },
        )
    }
    if (showProSheet) {
        ProPaywallAndSyncSheet(
            isProActive = state.isProActive,
            debugProPreviewEnabled = state.debugProPreviewEnabled,
            billingState = state.billingState,
            signedInEmail = state.signedInEmail,
            syncStatusMessage = state.syncStatusMessage,
            isSyncingCloud = state.isSyncingCloud,
            onToggleProPreview = viewModel::setDebugProPreview,
            onPurchaseSku = viewModel::launchPurchase,
            onRestorePurchases = viewModel::restorePurchases,
            onSignInGoogle = { viewModel.signInAndSync(context) },
            onSyncBinder = viewModel::syncBinderNow,
            onSignOut = viewModel::signOutCloud,
            onDismiss = onClosePro,
        )
    }
    if (showSettingsDialog) {
        SettingsDialog(
            dynamicColorEnabled = state.dynamicColorEnabled,
            debugProPreviewEnabled = state.debugProPreviewEnabled,
            onToggleDynamicColor = viewModel::setDynamicColor,
            onToggleProPreview = viewModel::setDebugProPreview,
            onOpenPaywall = onOpenPro,
            onDismiss = onCloseSettings,
        )
    }
}

@Composable
private fun PolicyScopeTopRail(
    isProActive: Boolean,
    activeTab: WorkspaceTab,
    onSelectTab: (WorkspaceTab) -> Unit,
    onAddOrScanPolicy: () -> Unit,
    onOpenPro: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .statusBarsPadding(),
    ) {
        TopBrandActionRow(
            isProActive = isProActive,
            onAddOrScanPolicy = onAddOrScanPolicy,
            onOpenPro = onOpenPro,
            onOpenSettings = onOpenSettings,
        )
        TopTabStrip(activeTab = activeTab, onSelectTab = onSelectTab)
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun TopBrandActionRow(
    isProActive: Boolean,
    onAddOrScanPolicy: () -> Unit,
    onOpenPro: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onOpenPro, modifier = Modifier.testTag("btn_pro_upgrade")) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = stringResource(R.string.action_pro_upgrade),
                    tint = if (isProActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onAddOrScanPolicy, modifier = Modifier.testTag("btn_top_scan_dec")) {
                Icon(
                    imageVector = Icons.Default.DocumentScanner,
                    contentDescription = stringResource(R.string.action_ai_extract),
                )
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("btn_settings")) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.action_settings),
                )
            }
        }
    }
}

@Composable
private fun TopTabStrip(
    activeTab: WorkspaceTab,
    onSelectTab: (WorkspaceTab) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WorkspaceTabPill(
            label = stringResource(R.string.tab_matrix),
            selected = activeTab == WorkspaceTab.MATRIX,
            tag = "tab_matrix",
            onClick = { onSelectTab(WorkspaceTab.MATRIX) },
            modifier = Modifier.weight(1f),
        )
        WorkspaceTabPill(
            label = stringResource(R.string.tab_simulator),
            selected = activeTab == WorkspaceTab.SIMULATOR,
            tag = "tab_simulator",
            onClick = { onSelectTab(WorkspaceTab.SIMULATOR) },
            modifier = Modifier.weight(1f),
        )
        WorkspaceTabPill(
            label = stringResource(R.string.tab_checklist),
            selected = activeTab == WorkspaceTab.CHECKLIST,
            tag = "tab_checklist",
            onClick = { onSelectTab(WorkspaceTab.CHECKLIST) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun WorkspaceTabPill(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .background(
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                shape = RoundedCornerShape(8.dp),
            )
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun BottomWorkspaceBar(
    onAddPolicy: () -> Unit,
    onAiScan: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = onAddPolicy,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_add_policy"),
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text(text = stringResource(R.string.action_add_policy), modifier = Modifier.padding(start = 6.dp))
        }
        Button(
            onClick = onAiScan,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_ai_extract"),
        ) {
            Icon(Icons.Default.DocumentScanner, contentDescription = null)
            Text(text = stringResource(R.string.action_ai_extract), modifier = Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
private fun WorkspaceBody(
    state: PolicyScopeUiState,
    activeTab: WorkspaceTab,
    innerPadding: PaddingValues,
    onSelectScenario: (ClaimScenarioType) -> Unit,
    onLossChange: (Double) -> Unit,
    onSelectSlot: (Int, String) -> Unit,
    onEditPolicy: (PolicyProfile) -> Unit,
    onToggleGap: (String) -> Unit,
    onExportCsv: () -> Unit,
    onShareChecklist: () -> Unit,
    onExportBrokerPdf: () -> Unit,
    onOpenPro: () -> Unit,
    onAddFirstPolicy: () -> Unit,
    onRetry: () -> Unit,
) {
    val policyA = state.policyA
    val policyB = state.policyB
    when {
        state.isLoading -> Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        state.errorMessage != null -> ErrorRetryView(
            message = state.errorMessage,
            innerPadding = innerPadding,
            onRetry = onRetry,
        )
        policyA == null || policyB == null -> EmptyPoliciesView(
            innerPadding = innerPadding,
            onAddFirstPolicy = onAddFirstPolicy,
        )
        else -> WorkspacePopulatedBody(
            state = state,
            activeTab = activeTab,
            innerPadding = innerPadding,
            policyA = policyA,
            policyB = policyB,
            onSelectScenario = onSelectScenario,
            onLossChange = onLossChange,
            onSelectSlot = onSelectSlot,
            onEditPolicy = onEditPolicy,
            onToggleGap = onToggleGap,
            onExportCsv = onExportCsv,
            onShareChecklist = onShareChecklist,
            onExportBrokerPdf = onExportBrokerPdf,
            onOpenPro = onOpenPro,
        )
    }
}

@Composable
private fun WorkspacePopulatedBody(
    state: PolicyScopeUiState,
    activeTab: WorkspaceTab,
    innerPadding: PaddingValues,
    policyA: PolicyProfile,
    policyB: PolicyProfile,
    onSelectScenario: (ClaimScenarioType) -> Unit,
    onLossChange: (Double) -> Unit,
    onSelectSlot: (Int, String) -> Unit,
    onEditPolicy: (PolicyProfile) -> Unit,
    onToggleGap: (String) -> Unit,
    onExportCsv: () -> Unit,
    onShareChecklist: () -> Unit,
    onExportBrokerPdf: () -> Unit,
    onOpenPro: () -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(activeTab) {
        listState.scrollToItem(0)
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("workspace_scroll_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScenarioChipStrip(
                selectedScenario = state.selectedScenario,
                onSelectScenario = onSelectScenario,
            )
        }
        when (activeTab) {
            WorkspaceTab.MATRIX -> item {
                MatrixGridComparatorCard(
                    policies = state.policies,
                    policyA = policyA,
                    policyB = policyB,
                    policyC = state.policyC,
                    isProActive = state.isProActive,
                    rows = state.matrixRows,
                    onSelectSlot = onSelectSlot,
                    onEditPolicy = onEditPolicy,
                    onUpgradePro = onOpenPro,
                )
            }
            WorkspaceTab.SIMULATOR -> {
                val wfA = state.waterfallA
                val wfB = state.waterfallB
                if (wfA != null && wfB != null) {
                    item {
                        ClaimWaterfallCanvasCard(
                            waterfallA = wfA,
                            waterfallB = wfB,
                            grossLossUsd = state.simulatedLossUsd,
                            onLossChange = onLossChange,
                        )
                    }
                }
            }
            WorkspaceTab.CHECKLIST -> item {
                GapAlertChecklistSection(
                    gaps = state.gapFlags,
                    checkedGapIds = state.checkedGapIds,
                    bundleAnalysis = state.bundleAnalysis,
                    policies = state.policies,
                    isProActive = state.isProActive,
                    onToggleGap = onToggleGap,
                    onExportCsv = onExportCsv,
                    onShareChecklist = onShareChecklist,
                    onExportBrokerPdf = onExportBrokerPdf,
                    onOpenProPaywall = onOpenPro,
                )
            }
        }
    }
}

@Composable
private fun ErrorRetryView(
    message: String,
    innerPadding: PaddingValues,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message, color = MaterialTheme.colorScheme.error)
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
    }
}

@Composable
private fun EmptyPoliciesView(
    innerPadding: PaddingValues,
    onAddFirstPolicy: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = stringResource(R.string.empty_policies_title), style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_policies_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onAddFirstPolicy, modifier = Modifier.testTag("btn_empty_add_policy")) {
            Text(stringResource(R.string.action_add_policy))
        }
    }
}
