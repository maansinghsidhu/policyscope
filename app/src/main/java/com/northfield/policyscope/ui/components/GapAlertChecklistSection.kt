package com.northfield.policyscope.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.policyscope.R
import com.northfield.policyscope.domain.engine.PolicyComparisonEngine
import com.northfield.policyscope.domain.model.BundleAnalysis
import com.northfield.policyscope.domain.model.CoverageGapFlag
import com.northfield.policyscope.domain.model.GapCode
import com.northfield.policyscope.domain.model.GapSeverity
import com.northfield.policyscope.domain.model.PolicyProfile
import com.northfield.policyscope.ui.theme.TabularMetricStyle

@Composable
fun GapAlertChecklistSection(
    gaps: List<CoverageGapFlag>,
    checkedGapIds: Set<String>,
    bundleAnalysis: BundleAnalysis?,
    policies: List<PolicyProfile>,
    isProActive: Boolean,
    onToggleGap: (String) -> Unit,
    onExportCsv: () -> Unit,
    onShareChecklist: () -> Unit,
    onExportBrokerPdf: () -> Unit,
    onOpenProPaywall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ExportActionsRow(
            isProActive = isProActive,
            onExportCsv = onExportCsv,
            onShareChecklist = onShareChecklist,
            onExportBrokerPdf = onExportBrokerPdf,
            onOpenProPaywall = onOpenProPaywall,
        )

        Text(
            text = stringResource(R.string.section_gap_flags),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        for (flag in gaps) {
            val isChecked = flag.id in checkedGapIds
            val severityText = when (flag.severity) {
                GapSeverity.CRITICAL -> stringResource(R.string.severity_critical)
                GapSeverity.WARNING -> stringResource(R.string.severity_warning)
                GapSeverity.OPTIMAL -> stringResource(R.string.severity_optimal)
            }
            val severityColor = when (flag.severity) {
                GapSeverity.CRITICAL -> MaterialTheme.colorScheme.error
                GapSeverity.WARNING -> MaterialTheme.colorScheme.secondary
                GapSeverity.OPTIMAL -> MaterialTheme.colorScheme.tertiary
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable { onToggleGap(flag.id) }
                    .testTag("gap_item_${flag.id}")
                    .padding(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { onToggleGap(flag.id) },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${flag.carrierName} · $severityText",
                            style = MaterialTheme.typography.labelMedium,
                            color = severityColor,
                        )
                        Text(
                            text = PolicyComparisonEngine.formatCurrency(flag.estimatedRiskUsd),
                            style = TabularMetricStyle,
                            color = severityColor,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(gapTitleRes(flag.code)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(agentQuestionRes(flag.code)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (isProActive) {
            ProInsightsSection(bundleAnalysis = bundleAnalysis, policies = policies)
        } else {
            SurfaceBannerProLocked(onUpgradeClick = onOpenProPaywall)
        }
    }
}

@Composable
private fun ExportActionsRow(
    isProActive: Boolean,
    onExportCsv: () -> Unit,
    onShareChecklist: () -> Unit,
    onExportBrokerPdf: () -> Unit,
    onOpenProPaywall: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onExportCsv,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_export_csv"),
            ) {
                Text(text = stringResource(R.string.action_export_csv))
            }
            OutlinedButton(
                onClick = onShareChecklist,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_share_checklist"),
            ) {
                Text(text = stringResource(R.string.action_share_checklist))
            }
        }

        Button(
            onClick = if (isProActive) onExportBrokerPdf else onOpenProPaywall,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_export_broker_pdf"),
        ) {
            Text(text = stringResource(R.string.action_export_broker_pdf))
        }
    }
}

@Composable
private fun ProInsightsSection(
    bundleAnalysis: BundleAnalysis?,
    policies: List<PolicyProfile>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(10.dp),
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(10.dp),
            )
            .padding(14.dp)
            .testTag("section_pro_insights"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (bundleAnalysis != null) {
            Text(
                text = stringResource(R.string.section_bundle_analyzer),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "${bundleAnalysis.homeCarrier} + ${bundleAnalysis.autoCarrier} · " +
                    PolicyComparisonEngine.formatCurrency(bundleAnalysis.combinedAnnualPremiumUsd),
                style = TabularMetricStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Text(
            text = stringResource(R.string.section_renewal_creep),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        for (policy in policies.filter { it.renewalHistory.size >= 2 }) {
            val oldest = policy.renewalHistory.first().annualPremiumUsd
            val newest = policy.renewalHistory.last().annualPremiumUsd
            val delta = PolicyComparisonEngine.formatSignedDelta(newest - oldest)
            Text(
                text = "${policy.carrierName}: ${PolicyComparisonEngine.formatCurrency(oldest)} -> " +
                    "${PolicyComparisonEngine.formatCurrency(newest)} ($delta)",
                style = TabularMetricStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SurfaceBannerProLocked(onUpgradeClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onUpgradeClick)
            .testTag("banner_pro_locked")
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.pro_locked_banner),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun gapTitleRes(code: GapCode): Int =
    when (code) {
        GapCode.PERCENTAGE_WIND_HAIL_EXPOSURE -> R.string.gap_pct_wind_hail
        GapCode.ACV_ROOF_DEPRECIATION -> R.string.gap_acv_roof
        GapCode.MISSING_WATER_BACKUP -> R.string.gap_water_backup
        GapCode.LOW_JEWELRY_SUBLIMIT -> R.string.gap_low_jewelry
        GapCode.LOW_LIABILITY_LIMIT -> R.string.gap_low_liability
        GapCode.MISSING_ORDINANCE_OR_LAW -> R.string.gap_ordinance_law
        GapCode.MISSING_AUTO_GAP_COVERAGE -> R.string.gap_auto_gap
        GapCode.LOW_UNINSURED_MOTORIST -> R.string.gap_low_um
    }

private fun agentQuestionRes(code: GapCode): Int =
    when (code) {
        GapCode.PERCENTAGE_WIND_HAIL_EXPOSURE -> R.string.agent_q_pct_wind_hail
        GapCode.ACV_ROOF_DEPRECIATION -> R.string.agent_q_acv_roof
        GapCode.MISSING_WATER_BACKUP -> R.string.agent_q_water_backup
        GapCode.LOW_JEWELRY_SUBLIMIT -> R.string.agent_q_low_jewelry
        GapCode.LOW_LIABILITY_LIMIT -> R.string.agent_q_low_liability
        GapCode.MISSING_ORDINANCE_OR_LAW -> R.string.agent_q_ordinance_law
        GapCode.MISSING_AUTO_GAP_COVERAGE -> R.string.agent_q_auto_gap
        GapCode.LOW_UNINSURED_MOTORIST -> R.string.agent_q_low_um
    }
