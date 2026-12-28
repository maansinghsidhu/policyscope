package com.northfield.policyscope.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.policyscope.R
import com.northfield.policyscope.domain.model.ClaimScenarioType
import com.northfield.policyscope.domain.model.CoverageMatrixRow
import com.northfield.policyscope.domain.model.GapSeverity
import com.northfield.policyscope.domain.model.MatrixRowType
import com.northfield.policyscope.domain.model.PolicyProfile
import com.northfield.policyscope.ui.theme.TabularMetricStyle

@Composable
fun ScenarioChipStrip(
    selectedScenario: ClaimScenarioType,
    onSelectScenario: (ClaimScenarioType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (scenario in ClaimScenarioType.entries) {
            val selected = scenario == selectedScenario
            val label = stringResource(scenarioLabelRes(scenario))
            val tag = "chip_scenario_${scenario.name.lowercase()}"
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(tag)
                    .clickable { onSelectScenario(scenario) },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun MatrixGridComparatorCard(
    policies: List<PolicyProfile>,
    policyA: PolicyProfile,
    policyB: PolicyProfile,
    policyC: PolicyProfile?,
    isProActive: Boolean,
    rows: List<CoverageMatrixRow>,
    onSelectSlot: (Int, String) -> Unit,
    onEditPolicy: (PolicyProfile) -> Unit,
    onUpgradePro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(12.dp),
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp),
            ),
    ) {
        PolicyColumnSelectorsHeader(
            policies = policies,
            policyA = policyA,
            policyB = policyB,
            policyC = policyC,
            isProActive = isProActive,
            onSelectSlot = onSelectSlot,
            onEditPolicy = onEditPolicy,
            onUpgradePro = onUpgradePro,
        )

        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)

        for (row in rows) {
            MatrixGridDataRow(
                row = row,
                showThirdColumn = isProActive && policyC != null,
            )
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun PolicyColumnSelectorsHeader(
    policies: List<PolicyProfile>,
    policyA: PolicyProfile,
    policyB: PolicyProfile,
    policyC: PolicyProfile?,
    isProActive: Boolean,
    onSelectSlot: (Int, String) -> Unit,
    onEditPolicy: (PolicyProfile) -> Unit,
    onUpgradePro: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.label_metric),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1.1f),
        )
        PolicySlotPicker(
            label = stringResource(R.string.label_policy_a),
            selected = policyA,
            policies = policies,
            onSelect = { onSelectSlot(0, it) },
            onEdit = { onEditPolicy(policyA) },
            tag = "picker_policy_a",
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(4.dp))
        PolicySlotPicker(
            label = stringResource(R.string.label_policy_b),
            selected = policyB,
            policies = policies,
            onSelect = { onSelectSlot(1, it) },
            onEdit = { onEditPolicy(policyB) },
            tag = "picker_policy_b",
            modifier = Modifier.weight(1f),
        )
        if (isProActive && policyC != null) {
            Spacer(modifier = Modifier.width(4.dp))
            PolicySlotPicker(
                label = stringResource(R.string.label_policy_c),
                selected = policyC,
                policies = policies,
                onSelect = { onSelectSlot(2, it) },
                onEdit = { onEditPolicy(policyC) },
                tag = "picker_policy_c",
                modifier = Modifier.weight(1f),
            )
        } else if (!isProActive) {
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onUpgradePro)
                    .testTag("btn_unlock_3rd_col")
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+C",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun PolicySlotPicker(
    label: String,
    selected: PolicyProfile,
    policies: List<PolicyProfile>,
    onSelect: (String) -> Unit,
    onEdit: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(tag)
                .clickable { expanded = true }
                .padding(horizontal = 4.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
                Text(
                    text = selected.carrierName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("${tag}_edit"),
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.action_edit_policy),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            for (policy in policies) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "${policy.carrierName} (${policy.policyNumber})",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    onClick = {
                        onSelect(policy.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun MatrixGridDataRow(
    row: CoverageMatrixRow,
    showThirdColumn: Boolean,
) {
    val label = stringResource(matrixRowLabelRes(row.rowType))
    val severityTint = when (row.severity) {
        GapSeverity.CRITICAL -> MaterialTheme.colorScheme.error
        GapSeverity.WARNING -> MaterialTheme.colorScheme.secondary
        GapSeverity.OPTIMAL -> MaterialTheme.colorScheme.tertiary
    }
    val severityIcon = when (row.severity) {
        GapSeverity.CRITICAL -> Icons.Default.ErrorOutline
        GapSeverity.WARNING -> Icons.Default.WarningAmber
        GapSeverity.OPTIMAL -> Icons.Default.CheckCircle
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("matrix_row_${row.rowType.name.lowercase()}")
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1.1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = severityIcon,
                    contentDescription = null,
                    tint = severityTint,
                    modifier = Modifier.height(14.dp),
                )
                Text(
                    text = row.deltaBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = severityTint,
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = row.policyAValue,
            style = TabularMetricStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = row.policyBValue,
            style = TabularMetricStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (showThirdColumn) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = row.policyCValue.orEmpty(),
                style = TabularMetricStyle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

fun scenarioLabelRes(scenario: ClaimScenarioType): Int =
    when (scenario) {
        ClaimScenarioType.ROOF_HAIL -> R.string.scenario_roof_hail
        ClaimScenarioType.WATER_BACKUP -> R.string.scenario_water_backup
        ClaimScenarioType.KITCHEN_FIRE -> R.string.scenario_kitchen_fire
        ClaimScenarioType.AUTO_COLLISION -> R.string.scenario_auto_collision
        ClaimScenarioType.UNINSURED_MOTORIST -> R.string.scenario_uninsured_motorist
    }

private val MATRIX_LABEL_MAP: Map<MatrixRowType, Int> = mapOf(
    MatrixRowType.ANNUAL_PREMIUM to R.string.row_annual_premium,
    MatrixRowType.SIMULATED_OUT_OF_POCKET to R.string.row_simulated_oop,
    MatrixRowType.DWELLING_OR_VEHICLE to R.string.row_dwelling_vehicle,
    MatrixRowType.OTHER_STRUCTURES to R.string.row_dwelling_vehicle,
    MatrixRowType.PERSONAL_PROPERTY to R.string.row_personal_property,
    MatrixRowType.LOSS_OF_USE to R.string.row_loss_of_use,
    MatrixRowType.PERSONAL_LIABILITY to R.string.row_liability,
    MatrixRowType.MEDICAL_PAYMENTS to R.string.row_medical_payments,
    MatrixRowType.WIND_HAIL_DEDUCTIBLE to R.string.row_wind_hail_deductible,
    MatrixRowType.ROOF_SETTLEMENT to R.string.row_roof_settlement,
    MatrixRowType.WATER_BACKUP to R.string.row_water_backup,
    MatrixRowType.ORDINANCE_LAW to R.string.row_ordinance_law,
    MatrixRowType.JEWELRY_SUBLIMIT to R.string.row_jewelry_sublimit,
    MatrixRowType.ELECTRONICS_SUBLIMIT to R.string.row_electronics_sublimit,
    MatrixRowType.AUTO_COMP_COLLISION to R.string.row_auto_comp_collision,
    MatrixRowType.UNINSURED_MOTORIST to R.string.row_uninsured_motorist,
    MatrixRowType.GAP_LOAN_COVERAGE to R.string.row_gap_loan,
)

fun matrixRowLabelRes(rowType: MatrixRowType): Int =
    MATRIX_LABEL_MAP[rowType] ?: R.string.row_dwelling_vehicle
