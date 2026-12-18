package com.example.subtracker.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.compose.runtime.Composable
import com.example.subtracker.MainActivity
import com.example.subtracker.data.AppDatabase
import com.example.subtracker.data.Subscription
import com.example.subtracker.data.SubscriptionRepository
import com.example.subtracker.stats.CurrencyConverter
import com.example.subtracker.stats.ProjectionCalculator
import com.example.subtracker.stats.formatMoney
import com.example.subtracker.ui.theme.AccentBlue
import com.example.subtracker.ui.theme.BadgeHues
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

private val WidgetLightBackground = Color(0xFFFAFAF8)
private val WidgetDarkBackground = Color(0xFF1A1A22)
private val MutedTextLight = Color(0xFF6B7280)
private val MutedTextDark = Color(0xFF9CA3AF)
private val BodyTextLight = Color(0xFF1A1A1A)
private val BodyTextDark = Color(0xFFF2F2F2)
private val BodyTextColor = ColorProvider(day = BodyTextLight, night = BodyTextDark)

/**
 * Home-screen widget: "this month" spend (home currency, same conversion as the Dashboard
 * hero) + a 6-month line graph (same series as the in-app Money Leak chart) + the soonest
 * renewals. Data is fetched fresh every time this is updated (see updateDeSubWidget) rather
 * than observed live - Glance widgets don't stay composed in the background, so there's
 * nothing to keep a Flow subscription alive for.
 */
class DeSubWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = SubscriptionRepository(AppDatabase.getInstance(context).subscriptionDao())
        val subscriptions = repository.getAll().first()
        val data = buildWidgetData(subscriptions)

        provideContent {
            WidgetContent(data)
        }
    }
}

private data class RenewalRow(val name: String, val daysUntil: Long, val color: Color)

private data class WidgetData(
    val homeCurrency: String,
    val thisMonthTotal: Double,
    val monthlySeries: List<Double>,
    val upcoming: List<RenewalRow>,
    val moreThisMonthCount: Int,
    val isEmpty: Boolean
)

private fun buildWidgetData(subscriptions: List<Subscription>): WidgetData {
    if (subscriptions.isEmpty()) {
        return WidgetData(CurrencyConverter.homeCurrency(), 0.0, emptyList(), emptyList(), 0, isEmpty = true)
    }

    val homeCurrency = CurrencyConverter.homeCurrency()
    val sources = subscriptions.map { sub ->
        ProjectionCalculator.ChargeSource(
            cost = CurrencyConverter.convert(sub.cost, sub.currency, homeCurrency),
            billingCycle = sub.billingCycle,
            renewalDate = sub.renewalDate
        )
    }
    val monthlySeries = ProjectionCalculator.projectMonthlyCharges(sources, monthsAhead = 6).map { it.amount }

    // Same index-based (not hashed) color assignment as the Dashboard's badgeColors, over the
    // same stably-ordered list, so a given subscription's dot color matches in-app and here.
    val badgeColors = subscriptions.mapIndexed { i, sub -> sub.id to BadgeHues[i % BadgeHues.size] }.toMap()

    val today = LocalDate.now()
    val sortedByRenewal = subscriptions.sortedBy { it.renewalDate }
    val upcoming = sortedByRenewal.take(2).map { sub ->
        val daysUntil = ChronoUnit.DAYS.between(today, sub.renewalDate).coerceAtLeast(0)
        RenewalRow(sub.name, daysUntil, badgeColors.getValue(sub.id))
    }
    val moreThisMonthCount = sortedByRenewal.drop(2)
        .count { YearMonth.from(it.renewalDate) == YearMonth.now() }

    return WidgetData(
        homeCurrency = homeCurrency,
        thisMonthTotal = monthlySeries.firstOrNull() ?: 0.0,
        monthlySeries = monthlySeries,
        upcoming = upcoming,
        moreThisMonthCount = moreThisMonthCount,
        isEmpty = false
    )
}

@Composable
private fun WidgetContent(data: WidgetData) {
    val context = LocalContext.current
    val openAppAction = actionStartActivity(Intent(context, MainActivity::class.java))

    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .appWidgetBackground()
            .background(ColorProvider(day = WidgetLightBackground, night = WidgetDarkBackground))
            .padding(14.dp)
            .clickable(openAppAction)
    ) {
        if (data.isEmpty) {
            EmptyWidgetContent()
        } else {
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    "DeSub",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorProvider(day = AccentBlue, night = AccentBlue)
                    )
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    "This month ${formatMoney(data.thisMonthTotal, data.homeCurrency)}",
                    style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BodyTextColor)
                )
                Spacer(modifier = GlanceModifier.height(8.dp))

                val density = context.resources.displayMetrics.density
                val size = LocalSize.current
                val graphWidthPx = (size.width.value * density).roundToInt().coerceAtLeast(1)
                val graphHeightDp = 46.dp
                val graphHeightPx = (graphHeightDp.value * density).roundToInt().coerceAtLeast(1)
                val bitmap = LineGraphRenderer.render(
                    values = data.monthlySeries,
                    widthPx = graphWidthPx,
                    heightPx = graphHeightPx,
                    lineColor = AccentBlue.toArgb(),
                    fillColor = AccentBlue.toArgb()
                )
                Image(
                    provider = ImageProvider(bitmap),
                    contentDescription = "Next 6 months projected spend",
                    modifier = GlanceModifier.fillMaxWidth().height(graphHeightDp)
                )

                Spacer(modifier = GlanceModifier.height(8.dp))
                data.upcoming.forEach { row -> RenewalLine(row) }
                if (data.moreThisMonthCount > 0) {
                    Text(
                        "+${data.moreThisMonthCount} more renewing this month",
                        style = TextStyle(fontSize = 11.sp, color = ColorProvider(day = MutedTextLight, night = MutedTextDark))
                    )
                }
            }
        }
    }
}

@Composable
private fun RenewalLine(row: RenewalRow) {
    val label = when (row.daysUntil) {
        0L -> "${row.name} renews today"
        1L -> "${row.name} renews in 1 day"
        else -> "${row.name} renews in ${row.daysUntil} days"
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.padding(vertical = 2.dp)) {
        Box(
            modifier = GlanceModifier
                .width(8.dp)
                .height(8.dp)
                .background(ColorProvider(day = row.color, night = row.color))
        ) {}
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(label, style = TextStyle(fontSize = 12.sp, color = BodyTextColor))
    }
}

@Composable
private fun EmptyWidgetContent() {
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Text(
            "DeSub",
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ColorProvider(day = AccentBlue, night = AccentBlue))
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text("No subscriptions yet", style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BodyTextColor))
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text("Tap to add one", style = TextStyle(fontSize = 12.sp, color = BodyTextColor))
    }
}
