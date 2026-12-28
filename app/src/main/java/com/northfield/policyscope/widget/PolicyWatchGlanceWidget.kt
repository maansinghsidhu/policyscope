package com.northfield.policyscope.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.northfield.policyscope.MainActivity
import com.northfield.policyscope.R
import com.northfield.policyscope.data.local.PolicyDatabase
import com.northfield.policyscope.data.local.PolicyEntityMapper
import com.northfield.policyscope.domain.engine.PolicyComparisonEngine
import com.northfield.policyscope.domain.model.ClaimScenarioType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.max

class PolicyWatchGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val snapshot =
            withContext(Dispatchers.IO) {
                runCatching {
                    PolicyDatabase.getInstance(context)
                        .policyDao()
                        .getAllPolicies()
                        .map(PolicyEntityMapper::toDomain)
                }.getOrDefault(emptyList())
            }

        val todayEpoch = LocalDate.now().toEpochDay()
        val nearestPolicy = snapshot.minByOrNull { max(0L, it.renewalEpochDay - todayEpoch) }
        val daysLeft = nearestPolicy?.let { max(0L, it.renewalEpochDay - todayEpoch).toInt() } ?: 42
        val carrierLabel = nearestPolicy?.carrierName ?: context.getString(R.string.app_name)
        val deductibleLabel =
            nearestPolicy?.let {
                val ded = PolicyComparisonEngine.computeEffectiveDeductible(it, ClaimScenarioType.ROOF_HAIL)
                PolicyComparisonEngine.formatCurrency(ded)
            } ?: "$1,000"

        val renewalText = context.getString(R.string.widget_days_left, daysLeft)
        val titleText = context.getString(R.string.widget_title)
        val dedPrefix = context.getString(R.string.label_deductible)

        provideContent {
            GlanceTheme {
                WidgetCardContent(
                    title = titleText,
                    carrier = carrierLabel,
                    renewalText = renewalText,
                    deductibleSummary = "$dedPrefix: $deductibleLabel",
                )
            }
        }
    }
}

@Composable
private fun WidgetCardContent(
    title: String,
    carrier: String,
    renewalText: String,
    deductibleSummary: String,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF0F172A)))
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(),
            style = TextStyle(
                color = ColorProvider(Color(0xFF38BDF8)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = carrier,
            style = TextStyle(
                color = ColorProvider(Color(0xFFF8FAFC)),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = renewalText,
                style = TextStyle(
                    color = ColorProvider(Color(0xFF34D399)),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = deductibleSummary,
            style = TextStyle(
                color = ColorProvider(Color(0xFFCBD5E1)),
                fontSize = 12.sp,
            ),
            maxLines = 1,
        )
    }
}

class PolicyWatchGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PolicyWatchGlanceWidget()
}
