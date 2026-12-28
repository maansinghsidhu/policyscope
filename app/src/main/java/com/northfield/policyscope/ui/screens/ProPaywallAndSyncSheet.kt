@file:OptIn(ExperimentalMaterial3Api::class)

package com.northfield.policyscope.ui.screens

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.policyscope.R
import com.northfield.policyscope.data.billing.BillingUiState
import com.northfield.policyscope.data.billing.PlanSku
import com.northfield.policyscope.ui.theme.TabularMetricStyle

@Composable
fun ProPaywallAndSyncSheet(
    isProActive: Boolean,
    debugProPreviewEnabled: Boolean,
    billingState: BillingUiState,
    signedInEmail: String?,
    syncStatusMessage: String?,
    isSyncingCloud: Boolean,
    onToggleProPreview: (Boolean) -> Unit,
    onPurchaseSku: (Activity, PlanSku) -> Unit,
    onRestorePurchases: () -> Unit,
    onSignInGoogle: () -> Unit,
    onSyncBinder: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val activity = LocalActivity.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PaywallHeader(isProActive = isProActive, onDismiss = onDismiss)
            ProFeatureBullets()
            SkuPlanList(billingState = billingState, activity = activity, onPurchaseSku = onPurchaseSku)
            OutlinedButton(
                onClick = onRestorePurchases,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_restore_purchases"),
            ) {
                Text(stringResource(R.string.action_restore_purchases))
            }
            if (!billingState.statusMessage.isNullOrBlank()) {
                Text(
                    text = billingState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            CloudBinderSyncCard(
                signedInEmail = signedInEmail,
                syncStatusMessage = syncStatusMessage,
                isSyncingCloud = isSyncingCloud,
                onSignInGoogle = onSignInGoogle,
                onSyncBinder = onSyncBinder,
                onSignOut = onSignOut,
            )
            DebugProPreviewToggleRow(
                checked = debugProPreviewEnabled,
                onCheckedChange = onToggleProPreview,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PaywallHeader(
    isProActive: Boolean,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.paywall_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f),
        )
        if (isProActive) {
            Text(
                text = stringResource(R.string.pro_active_badge),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(end = 8.dp).testTag("badge_pro_active"),
            )
        }
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_close_pro_sheet"),
        ) {
            Text(stringResource(R.string.action_close))
        }
    }
    Text(
        text = stringResource(R.string.paywall_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SkuPlanList(
    billingState: BillingUiState,
    activity: Activity?,
    onPurchaseSku: (Activity, PlanSku) -> Unit,
) {
    SkuPlanCard(
        title = stringResource(R.string.paywall_plan_yearly),
        price = billingState.productPrices[PlanSku.YEARLY.productId] ?: PlanSku.YEARLY.fallbackPrice,
        badge = stringResource(R.string.paywall_badge_best_value),
        highlighted = true,
        tag = "btn_sku_yearly",
        onClick = { activity?.let { onPurchaseSku(it, PlanSku.YEARLY) } },
    )
    SkuPlanCard(
        title = stringResource(R.string.paywall_plan_monthly),
        price = billingState.productPrices[PlanSku.MONTHLY.productId] ?: PlanSku.MONTHLY.fallbackPrice,
        badge = null,
        highlighted = false,
        tag = "btn_sku_monthly",
        onClick = { activity?.let { onPurchaseSku(it, PlanSku.MONTHLY) } },
    )
    SkuPlanCard(
        title = stringResource(R.string.paywall_plan_lifetime),
        price = billingState.productPrices[PlanSku.LIFETIME.productId] ?: PlanSku.LIFETIME.fallbackPrice,
        badge = null,
        highlighted = false,
        tag = "btn_sku_lifetime",
        onClick = { activity?.let { onPurchaseSku(it, PlanSku.LIFETIME) } },
    )
}

@Composable
private fun DebugProPreviewToggleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(R.string.settings_pro_preview), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(R.string.settings_pro_preview_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag("switch_pro_preview"),
        )
    }
}

@Composable
private fun ProFeatureBullets() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("• ${stringResource(R.string.paywall_feature_ai)}", style = MaterialTheme.typography.bodySmall)
        Text("• ${stringResource(R.string.paywall_feature_matrix)}", style = MaterialTheme.typography.bodySmall)
        Text("• ${stringResource(R.string.paywall_feature_pdf)}", style = MaterialTheme.typography.bodySmall)
        Text("• ${stringResource(R.string.paywall_feature_sync)}", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SkuPlanCard(
    title: String,
    price: String,
    badge: String?,
    highlighted: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val borderColor = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (highlighted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                shape = RoundedCornerShape(10.dp),
            )
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            if (badge != null) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Button(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp).testTag(tag)) {
            Text(text = price, style = TabularMetricStyle)
        }
    }
}

@Composable
private fun CloudBinderSyncCard(
    signedInEmail: String?,
    syncStatusMessage: String?,
    isSyncingCloud: Boolean,
    onSignInGoogle: () -> Unit,
    onSyncBinder: () -> Unit,
    onSignOut: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = stringResource(R.string.settings_cloud_sync), style = MaterialTheme.typography.titleSmall)
        if (signedInEmail.isNullOrBlank()) {
            OutlinedButton(
                onClick = onSignInGoogle,
                enabled = !isSyncingCloud,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_sign_in_google"),
            ) {
                Text(stringResource(R.string.action_sign_in_google))
            }
        } else {
            Text(
                text = signedInEmail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSyncBinder,
                    enabled = !isSyncingCloud,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_sync_now"),
                ) {
                    Text(stringResource(R.string.action_sync_now))
                }
                OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_sign_out))
                }
            }
        }
        if (!syncStatusMessage.isNullOrBlank()) {
            Text(
                text = syncStatusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
