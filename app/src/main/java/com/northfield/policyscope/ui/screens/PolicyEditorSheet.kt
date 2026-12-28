@file:OptIn(ExperimentalMaterial3Api::class)

package com.northfield.policyscope.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.policyscope.R
import com.northfield.policyscope.domain.model.DeductibleType
import com.northfield.policyscope.domain.model.PolicyCategory
import com.northfield.policyscope.domain.model.PolicyProfile
import com.northfield.policyscope.domain.model.RoofSettlement
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID

@Serializable
private data class PolicyFormDraft(
    val carrierName: String,
    val policyNumber: String,
    val category: PolicyCategory,
    val annualPremium: String,
    val dwellingCoverage: String,
    val flatDeductible: String,
    val windHailPercent: String,
    val roofAge: String,
    val waterBackup: String,
    val usePctDeductible: Boolean,
    val useAcvRoof: Boolean,
)

private val PolicyDraftSaver: Saver<PolicyFormDraft, String> = Saver(
    save = { Json.encodeToString(it) },
    restore = { Json.decodeFromString(it) },
)

@Composable
fun PolicyEditorSheet(
    initialPolicy: PolicyProfile?,
    isAiExtracting: Boolean,
    aiStatusMessage: String?,
    onDismiss: () -> Unit,
    onSave: (PolicyProfile) -> Unit,
    onDelete: (String) -> Unit,
    onRunAiExtract: (Uri?, String) -> Unit,
) {
    var draft by rememberSaveable(initialPolicy?.id, stateSaver = PolicyDraftSaver) {
        mutableStateOf(initialDraftFromPolicy(initialPolicy))
    }
    var rawPasteText by rememberSaveable { mutableStateOf("") }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { pickedUri ->
        if (pickedUri != null) {
            onRunAiExtract(pickedUri, rawPasteText)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EditorSheetHeader(isEditing = initialPolicy != null, onDismiss = onDismiss)
            AiExtractorSection(
                rawPasteText = rawPasteText,
                onPasteChange = { rawPasteText = it },
                isExtracting = isAiExtracting,
                statusMessage = aiStatusMessage,
                onPickPhoto = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onExtract = { onRunAiExtract(null, rawPasteText) },
            )
            PolicyFormFields(draft = draft, onDraftChange = { draft = it })
            EditorActionFooter(
                hasExistingPolicy = initialPolicy != null,
                onRequestDelete = { showDeleteConfirm = true },
                onSave = {
                    onSave(buildSavedProfile(initialPolicy, draft))
                    onDismiss()
                },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDeleteConfirm && initialPolicy != null) {
        ConfirmDeletePolicyDialog(
            policy = initialPolicy,
            onConfirm = {
                showDeleteConfirm = false
                onDelete(initialPolicy.id)
                onDismiss()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun EditorSheetHeader(
    isEditing: Boolean,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (isEditing) {
                stringResource(R.string.action_edit_policy)
            } else {
                stringResource(R.string.action_add_policy)
            },
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_close_editor"),
        ) {
            Text(stringResource(R.string.action_close))
        }
    }
}

@Composable
private fun PolicyFormFields(
    draft: PolicyFormDraft,
    onDraftChange: (PolicyFormDraft) -> Unit,
) {
    PolicyCategoryChips(
        selected = draft.category,
        onSelect = { onDraftChange(draft.copy(category = it)) },
    )
    OutlinedTextField(
        value = draft.carrierName,
        onValueChange = { onDraftChange(draft.copy(carrierName = it)) },
        label = { Text(stringResource(R.string.editor_carrier_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("input_carrier_name"),
    )
    OutlinedTextField(
        value = draft.policyNumber,
        onValueChange = { onDraftChange(draft.copy(policyNumber = it)) },
        label = { Text(stringResource(R.string.editor_policy_number_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("input_policy_number"),
    )
    NumericPairRow(
        leftValue = draft.annualPremium,
        onLeftChange = { onDraftChange(draft.copy(annualPremium = it)) },
        leftLabel = stringResource(R.string.editor_annual_premium_label),
        leftTag = "input_annual_premium",
        rightValue = draft.dwellingCoverage,
        onRightChange = { onDraftChange(draft.copy(dwellingCoverage = it)) },
        rightLabel = stringResource(R.string.editor_dwelling_label),
        rightTag = "input_dwelling_coverage",
    )
    NumericPairRow(
        leftValue = draft.flatDeductible,
        onLeftChange = { onDraftChange(draft.copy(flatDeductible = it)) },
        leftLabel = stringResource(R.string.editor_flat_deductible_label),
        leftTag = "input_flat_deductible",
        rightValue = draft.windHailPercent,
        onRightChange = { onDraftChange(draft.copy(windHailPercent = it)) },
        rightLabel = stringResource(R.string.editor_wind_pct_label),
        rightTag = "input_wind_pct",
    )
    NumericPairRow(
        leftValue = draft.roofAge,
        onLeftChange = { onDraftChange(draft.copy(roofAge = it)) },
        leftLabel = stringResource(R.string.editor_roof_age_label),
        leftTag = "input_roof_age",
        rightValue = draft.waterBackup,
        onRightChange = { onDraftChange(draft.copy(waterBackup = it)) },
        rightLabel = stringResource(R.string.editor_water_backup_label),
        rightTag = "input_water_backup",
    )
    EditorSwitchRow(
        label = stringResource(R.string.editor_toggle_pct_deductible),
        checked = draft.usePctDeductible,
        onCheckedChange = { onDraftChange(draft.copy(usePctDeductible = it)) },
        tag = "switch_pct_deductible",
    )
    EditorSwitchRow(
        label = stringResource(R.string.editor_toggle_acv_roof),
        checked = draft.useAcvRoof,
        onCheckedChange = { onDraftChange(draft.copy(useAcvRoof = it)) },
        tag = "switch_acv_roof",
    )
}

@Composable
private fun EditorActionFooter(
    hasExistingPolicy: Boolean,
    onRequestDelete: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (hasExistingPolicy) {
            OutlinedButton(
                onClick = onRequestDelete,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_delete_policy"),
            ) {
                Text(stringResource(R.string.action_delete_policy))
            }
        }
        Button(
            onClick = onSave,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_save_policy"),
        ) {
            Text(stringResource(R.string.action_save_policy))
        }
    }
}

@Composable
private fun ConfirmDeletePolicyDialog(
    policy: PolicyProfile,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.confirm_delete_title)) },
        text = {
            Column(modifier = Modifier.semantics { testTagsAsResourceId = true }) {
                Text(
                    stringResource(
                        R.string.confirm_delete_body,
                        policy.carrierName,
                        policy.policyNumber,
                    ),
                )
            }
        },
        confirmButton = {
            Box(modifier = Modifier.semantics { testTagsAsResourceId = true }) {
                TextButton(
                    onClick = onConfirm,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_confirm_delete_policy"),
                ) {
                    Text(stringResource(R.string.action_delete_policy))
                }
            }
        },
        dismissButton = {
            Box(modifier = Modifier.semantics { testTagsAsResourceId = true }) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        },
    )
}

@Composable
private fun AiExtractorSection(
    rawPasteText: String,
    onPasteChange: (String) -> Unit,
    isExtracting: Boolean,
    statusMessage: String?,
    onPickPhoto: () -> Unit,
    onExtract: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = rawPasteText,
            onValueChange = onPasteChange,
            label = { Text(stringResource(R.string.editor_paste_dec_hint)) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("input_ai_dec_text"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onPickPhoto,
                enabled = !isExtracting,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_pick_dec_photo"),
            ) {
                Text(stringResource(R.string.action_pick_photo))
            }
            Button(
                onClick = onExtract,
                enabled = !isExtracting,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_run_ai_extract"),
            ) {
                Text(stringResource(R.string.action_extract_text))
            }
        }
        if (isExtracting) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        if (!statusMessage.isNullOrBlank()) {
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("txt_ai_status"),
            )
        }
    }
}

@Composable
private fun PolicyCategoryChips(
    selected: PolicyCategory,
    onSelect: (PolicyCategory) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (cat in PolicyCategory.entries) {
            FilterChip(
                selected = cat == selected,
                onClick = { onSelect(cat) },
                label = { Text(cat.name) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun NumericPairRow(
    leftValue: String,
    onLeftChange: (String) -> Unit,
    leftLabel: String,
    leftTag: String,
    rightValue: String,
    onRightChange: (String) -> Unit,
    rightLabel: String,
    rightTag: String,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = leftValue,
            onValueChange = onLeftChange,
            label = { Text(leftLabel) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag(leftTag),
        )
        OutlinedTextField(
            value = rightValue,
            onValueChange = onRightChange,
            label = { Text(rightLabel) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag(rightTag),
        )
    }
}

@Composable
private fun EditorSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}

private fun initialDraftFromPolicy(policy: PolicyProfile?): PolicyFormDraft =
    PolicyFormDraft(
        carrierName = policy?.carrierName ?: "",
        policyNumber = policy?.policyNumber ?: "",
        category = policy?.category ?: PolicyCategory.HOMEOWNERS,
        annualPremium = (policy?.annualPremiumUsd ?: 2100.0).toInt().toString(),
        dwellingCoverage = (policy?.dwellingCoverageAUsd ?: 425000.0).toInt().toString(),
        flatDeductible = (policy?.flatDeductibleUsd ?: 1000.0).toInt().toString(),
        windHailPercent = (policy?.windHailPercent ?: 2.0).toString(),
        roofAge = (policy?.roofAgeYears ?: 10).toString(),
        waterBackup = (policy?.waterBackupSubLimitUsd ?: 10000.0).toInt().toString(),
        usePctDeductible = policy?.deductibleType == DeductibleType.PERCENTAGE_DWELLING,
        useAcvRoof = policy?.roofSettlement == RoofSettlement.ACV_SCHEDULE,
    )

private fun buildSavedProfile(
    existing: PolicyProfile?,
    draft: PolicyFormDraft,
): PolicyProfile {
    val safeDwelling = (draft.dwellingCoverage.toDoubleOrNull() ?: 400_000.0).coerceAtLeast(1_000.0)
    val base = existing ?: defaultPolicyTemplate(safeDwelling)
    return base.copy(
        carrierName = draft.carrierName.trim().ifBlank { "Custom Carrier" },
        policyNumber = draft.policyNumber.trim().ifBlank { "POL-2026" },
        category = draft.category,
        annualPremiumUsd = (draft.annualPremium.toDoubleOrNull() ?: 2_000.0).coerceAtLeast(0.0),
        dwellingCoverageAUsd = safeDwelling,
        deductibleType = if (draft.usePctDeductible) {
            DeductibleType.PERCENTAGE_DWELLING
        } else {
            DeductibleType.FLAT_DOLLAR
        },
        flatDeductibleUsd = (draft.flatDeductible.toDoubleOrNull() ?: 1_000.0).coerceAtLeast(0.0),
        windHailPercent = (draft.windHailPercent.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 15.0),
        roofSettlement = if (draft.useAcvRoof) RoofSettlement.ACV_SCHEDULE else RoofSettlement.RCV,
        roofAgeYears = (draft.roofAge.toIntOrNull() ?: 10).coerceIn(0, 60),
        waterBackupSubLimitUsd = (draft.waterBackup.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
        updatedAtEpochMs = System.currentTimeMillis(),
    )
}

private fun defaultPolicyTemplate(dwellingUsd: Double): PolicyProfile =
    PolicyProfile(
        id = "pol_${UUID.randomUUID().toString().take(8)}",
        carrierName = "Custom Carrier",
        policyNumber = "POL-2026",
        category = PolicyCategory.HOMEOWNERS,
        annualPremiumUsd = 2_000.0,
        renewalEpochDay = LocalDate.now().plusDays(60).toEpochDay(),
        dwellingCoverageAUsd = dwellingUsd,
        otherStructuresBUsd = dwellingUsd * 0.10,
        personalPropertyCUsd = dwellingUsd * 0.50,
        lossOfUseDUsd = dwellingUsd * 0.20,
        liabilityCoverageEUsd = 300_000.0,
        medicalPaymentsFUsd = 5_000.0,
        deductibleType = DeductibleType.FLAT_DOLLAR,
        flatDeductibleUsd = 1_000.0,
        windHailPercent = 0.0,
        roofSettlement = RoofSettlement.RCV,
        roofAgeYears = 10,
        jewelrySubLimitUsd = 1_500.0,
        electronicsSubLimitUsd = 2_500.0,
        waterBackupSubLimitUsd = 0.0,
        ordinanceOrLawPercent = 10.0,
        autoCompDeductibleUsd = 500.0,
        autoCollisionDeductibleUsd = 1_000.0,
        uninsuredMotoristLimitUsd = 100_000.0,
        hasGapLoanCoverage = false,
        hasEquipmentBreakdown = false,
    )
