package com.northfield.policyscope.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.policyscope.R

private const val PRIVACY_URL =
    "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#policyscope"

@Composable
fun SettingsDialog(
    dynamicColorEnabled: Boolean,
    debugProPreviewEnabled: Boolean,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
    onOpenPaywall: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .semantics { testTagsAsResourceId = true },
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_dynamic_color),
                    description = stringResource(R.string.settings_dynamic_color_desc),
                    checked = dynamicColorEnabled,
                    onCheckedChange = onToggleDynamicColor,
                    tag = "switch_dynamic_color",
                )
                SettingsToggleRow(
                    title = stringResource(R.string.settings_pro_preview),
                    description = stringResource(R.string.settings_pro_preview_desc),
                    checked = debugProPreviewEnabled,
                    onCheckedChange = onToggleProPreview,
                    tag = "switch_settings_pro_preview",
                )
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenPaywall()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_sync_paywall"),
                ) {
                    Text(stringResource(R.string.settings_cloud_sync))
                }
                OutlinedButton(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))) }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_privacy_policy"),
                ) {
                    Text(stringResource(R.string.settings_privacy_policy))
                }
                Text(
                    text = stringResource(R.string.settings_privacy_url_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Box(modifier = Modifier.semantics { testTagsAsResourceId = true }) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_close_settings"),
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
        },
    )
}

@Composable
private fun SettingsToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}
