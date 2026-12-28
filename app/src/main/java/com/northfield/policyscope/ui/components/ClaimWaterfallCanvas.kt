@file:OptIn(ExperimentalLayoutApi::class)

package com.northfield.policyscope.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.policyscope.R
import com.northfield.policyscope.domain.engine.PolicyComparisonEngine
import com.northfield.policyscope.domain.model.ClaimWaterfallResult
import com.northfield.policyscope.ui.theme.TabularHeroMetricStyle
import com.northfield.policyscope.ui.theme.TabularMetricStyle
import com.northfield.policyscope.ui.theme.WarningAmber
import com.northfield.policyscope.ui.theme.WarningAmberLight
import kotlin.math.roundToInt

@Composable
fun ClaimWaterfallCanvasCard(
    waterfallA: ClaimWaterfallResult,
    waterfallB: ClaimWaterfallResult,
    grossLossUsd: Double,
    onLossChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var lastDetent by remember { mutableIntStateOf((grossLossUsd / 5_000.0).roundToInt()) }
    val colorDeductible = MaterialTheme.colorScheme.error
    val colorHaircut = if (isSystemInDarkTheme()) WarningAmberLight else WarningAmber
    val colorPayout = MaterialTheme.colorScheme.primary
    val sliderDescription = stringResource(R.string.label_gross_loss)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        WaterfallCardHeader(grossLossUsd = grossLossUsd)
        Spacer(modifier = Modifier.height(10.dp))
        Slider(
            value = grossLossUsd.toFloat().coerceIn(1_000f, 100_000f),
            onValueChange = { raw ->
                val snapped = ((raw / 500f).roundToInt() * 500).toDouble()
                val detent = (snapped / 5_000.0).roundToInt()
                if (detent != lastDetent) {
                    lastDetent = detent
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onLossChange(snapped)
            },
            valueRange = 1_000f..100_000f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("slider_claim_loss")
                .semantics { contentDescription = sliderDescription },
        )
        Spacer(modifier = Modifier.height(12.dp))
        WaterfallPolicyRow(waterfallA, "a", colorDeductible, colorHaircut, colorPayout)
        Spacer(modifier = Modifier.height(14.dp))
        WaterfallPolicyRow(waterfallB, "b", colorDeductible, colorHaircut, colorPayout)
        Spacer(modifier = Modifier.height(14.dp))
        WaterfallLegendRow(colorDeductible, colorHaircut, colorPayout)
    }
}

@Composable
private fun WaterfallCardHeader(grossLossUsd: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.label_waterfall_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.label_waterfall_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = PolicyComparisonEngine.formatCurrency(grossLossUsd),
            style = TabularHeroMetricStyle,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("txt_simulated_loss_value"),
        )
    }
}

@Composable
private fun WaterfallPolicyRow(
    result: ClaimWaterfallResult,
    tagPrefix: String,
    colorDeductible: Color,
    colorHaircut: Color,
    colorPayout: Color,
) {
    val loss = result.grossClaimLossUsd.coerceAtLeast(1.0)
    val dedFraction = (result.appliedDeductibleUsd / loss).toFloat().coerceIn(0f, 1f)
    val haircutTotal = result.depreciationHaircutUsd + result.subLimitUncoveredUsd
    val haircutFraction = (haircutTotal / loss).toFloat().coerceIn(0f, 1f - dedFraction)
    val payoutFraction = (result.netCarrierPayoutUsd / loss).toFloat().coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = result.carrierName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${stringResource(R.string.label_out_of_pocket)}: " +
                    PolicyComparisonEngine.formatCurrency(result.totalOutOfPocketUsd),
                style = TabularMetricStyle,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("txt_oop_$tagPrefix"),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        WaterfallBarCanvas(
            tagPrefix = tagPrefix,
            dedFraction = dedFraction,
            haircutFraction = haircutFraction,
            payoutFraction = payoutFraction,
            colorDeductible = colorDeductible,
            colorHaircut = colorHaircut,
            colorPayout = colorPayout,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "${stringResource(R.string.label_deductible)}: " +
                    PolicyComparisonEngine.formatCurrency(result.appliedDeductibleUsd),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${stringResource(R.string.label_carrier_payout)}: " +
                    PolicyComparisonEngine.formatCurrency(result.netCarrierPayoutUsd),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("txt_payout_$tagPrefix"),
            )
        }
    }
}

@Composable
private fun WaterfallBarCanvas(
    tagPrefix: String,
    dedFraction: Float,
    haircutFraction: Float,
    payoutFraction: Float,
    colorDeductible: Color,
    colorHaircut: Color,
    colorPayout: Color,
) {
    val colorTrack = MaterialTheme.colorScheme.surfaceContainer
    val colorGrid = MaterialTheme.colorScheme.outline

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .testTag("canvas_waterfall_$tagPrefix"),
    ) {
        val barWidth = size.width
        val barHeight = size.height
        val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        drawRoundRect(
            color = colorTrack,
            topLeft = Offset.Zero,
            size = Size(barWidth, barHeight),
            cornerRadius = radius,
        )

        val dedWidth = barWidth * dedFraction
        val haircutWidth = barWidth * haircutFraction
        val payoutWidth = barWidth * payoutFraction

        if (dedWidth > 0f) {
            drawRect(color = colorDeductible, topLeft = Offset.Zero, size = Size(dedWidth, barHeight))
        }
        if (haircutWidth > 0f) {
            drawRect(color = colorHaircut, topLeft = Offset(dedWidth, 0f), size = Size(haircutWidth, barHeight))
        }
        if (payoutWidth > 0f) {
            drawRect(
                color = colorPayout,
                topLeft = Offset(dedWidth + haircutWidth, 0f),
                size = Size(payoutWidth, barHeight),
            )
        }
        for (tick in 1..3) {
            val x = barWidth * (tick * 0.25f)
            drawLine(
                color = colorGrid.copy(alpha = 0.55f),
                start = Offset(x, 0f),
                end = Offset(x, barHeight),
                strokeWidth = 1.dp.toPx(),
            )
        }
    }
}

@Composable
private fun WaterfallLegendRow(
    colorDeductible: Color,
    colorHaircut: Color,
    colorPayout: Color,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LegendChip(color = colorDeductible, label = stringResource(R.string.label_deductible))
        LegendChip(color = colorHaircut, label = stringResource(R.string.label_acv_haircut))
        LegendChip(color = colorPayout, label = stringResource(R.string.label_carrier_payout))
    }
}

@Composable
private fun LegendChip(
    color: Color,
    label: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(10.dp).background(color = color, shape = RoundedCornerShape(2.dp)))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
