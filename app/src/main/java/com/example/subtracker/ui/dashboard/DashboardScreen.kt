package com.example.subtracker.ui.dashboard

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.subtracker.BuildConfig
import com.example.subtracker.data.Subscription
import com.example.subtracker.export.CsvExporter
import com.example.subtracker.model.BillingCycle
import com.example.subtracker.stats.CurrencyConverter
import com.example.subtracker.stats.ProjectionCalculator
import com.example.subtracker.stats.SpendCalculator
import com.example.subtracker.stats.currencySymbol
import com.example.subtracker.stats.formatMoney
import com.example.subtracker.ui.theme.AlertRed
import com.example.subtracker.ui.theme.BadgeHues
import com.example.subtracker.ui.theme.HeroGradientEnd
import com.example.subtracker.ui.theme.SuccessGreenContainer
import com.example.subtracker.ui.theme.SuccessGreenText
import com.example.subtracker.work.RenewalChecker
import com.example.subtracker.work.notifyGroupedRenewal
import com.example.subtracker.work.notifyRenewal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import kotlin.math.roundToInt

/**
 * Home screen (see docs/DECISIONS.md, "Start-screen / navigation redesign"). Shows an
 * empty state with a single call-to-action on first launch, or the full Dashboard once at
 * least one subscription exists. The "+" FAB is the only entry point into adding another.
 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun DashboardScreen(
    subscriptions: List<Subscription>,
    onDelete: (Subscription) -> Unit,
    onAddSubscription: () -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    modifier: Modifier = Modifier,
    initialPendingDeleteId: Long? = null,
    scrollToSubscriptions: Boolean = false
) {
    var fabMenuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // CreateDocument already triggers the real Android system "Save As" / Storage Access
    // Framework picker - no storage permission needed, no app-chosen file path, the user
    // always explicitly picks where it goes (see docs/DECISIONS.md, CSV export mockups).
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val wrote = writeSubscriptionsCsv(context, uri, subscriptions)
                val message = if (wrote) "Exported ${subscriptions.size} subscription(s) as CSV" else "Export failed"
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            if (subscriptions.isNotEmpty()) {
                ExportableFab(
                    expanded = fabMenuExpanded,
                    onExpandedChange = { fabMenuExpanded = it },
                    onAdd = onAddSubscription,
                    onExport = { exportCsvLauncher.launch("DeSub_Subscriptions.csv") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            // On tablets, cap the content width and center it rather than stretching a
            // card-based layout uncomfortably wide - a straightforward "screens run on all
            // sizes" adaptation that fits this design better than a 2-column grid would.
            val contentModifier = if (widthSizeClass == WindowWidthSizeClass.Compact) {
                Modifier.fillMaxSize()
            } else {
                Modifier.fillMaxHeight().widthIn(max = 480.dp)
            }

            if (subscriptions.isEmpty()) {
                EmptyDashboard(onAddSubscription, contentModifier)
            } else {
                PopulatedDashboard(subscriptions, onDelete, contentModifier, initialPendingDeleteId, scrollToSubscriptions)
            }
        }
    }
}

// Writes the CSV text to the Uri the system picker returned. Returns false on any I/O
// failure so the caller can show an honest "Export failed" toast instead of claiming
// success - a SAF Uri can still fail to open (e.g. the target storage was unmounted
// mid-pick), which is rare but not impossible.
private suspend fun writeSubscriptionsCsv(
    context: android.content.Context,
    uri: Uri,
    subscriptions: List<Subscription>
): Boolean = withContext(Dispatchers.IO) {
    try {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            OutputStreamWriter(stream).use { writer ->
                writer.write(CsvExporter.toCsv(subscriptions))
            }
        } != null
    } catch (e: Exception) {
        false
    }
}

/**
 * The "+" FAB's normal single tap still adds a subscription directly, exactly as fast as
 * before (see docs/DECISIONS.md, "CSV export placement decided") - long-pressing it reveals
 * two mini action buttons (Add subscription / Export as CSV) instead, so the common path
 * never gets slower just because a second action now exists.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExportableFab(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onAdd: () -> Unit,
    onExport: () -> Unit
) {
    Column(horizontalAlignment = Alignment.End) {
        if (expanded) {
            MiniFabAction(
                label = "Add subscription",
                containerColor = Color(0xFF1A1A1A),
                onClick = { onExpandedChange(false); onAdd() }
            ) { PlusGlyph(it) }
            Spacer(Modifier.height(16.dp))
            MiniFabAction(
                label = "Export as CSV",
                containerColor = MaterialTheme.colorScheme.primary,
                onClick = { onExpandedChange(false); onExport() }
            ) { DownloadGlyph(it) }
            Spacer(Modifier.height(16.dp))
        }

        Surface(
            modifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = if (expanded) "Close menu" else "Add subscription" }
                .combinedClickable(
                    onClick = { if (expanded) onExpandedChange(false) else onAdd() },
                    onLongClick = { onExpandedChange(true) }
                )
                .testTag("dashboard_fab"),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (expanded) CloseGlyph(Color.White) else PlusGlyph(Color.White)
            }
        }
    }
}

@Composable
private fun MiniFabAction(
    label: String,
    containerColor: Color,
    onClick: () -> Unit,
    glyph: @Composable (Color) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 4.dp) {
            Text(
                label,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                color = Color(0xFF1A1A1A),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
        Spacer(Modifier.width(12.dp))
        Surface(
            modifier = Modifier
                .size(44.dp)
                .semantics { contentDescription = label }
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = containerColor,
            contentColor = Color.White,
            shadowElevation = 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) { glyph(Color.White) }
        }
    }
}

// Drawn by hand rather than pulled from material-icons-extended (not a dependency this
// project takes on just for 2 small glyphs - see docs/DECISIONS.md on keeping scope small).
@Composable
private fun PlusGlyph(color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val stroke = Stroke(width = 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(color, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), stroke.width, stroke.cap)
        drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), stroke.width, stroke.cap)
    }
}

@Composable
private fun CloseGlyph(color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val stroke = Stroke(width = 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(color, Offset(0f, 0f), Offset(size.width, size.height), stroke.width, stroke.cap)
        drawLine(color, Offset(0f, size.height), Offset(size.width, 0f), stroke.width, stroke.cap)
    }
}

@Composable
private fun DownloadGlyph(color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val stroke = Stroke(width = 4f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val midX = size.width / 2
        drawLine(color, Offset(midX, 0f), Offset(midX, size.height * 0.6f), stroke.width, stroke.cap)
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(midX - size.width * 0.25f, size.height * 0.4f)
            lineTo(midX, size.height * 0.65f)
            lineTo(midX + size.width * 0.25f, size.height * 0.4f)
        }
        drawPath(path, color, style = stroke)
        drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), stroke.width, stroke.cap)
    }
}

@Composable
private fun EmptyDashboard(onAddSubscription: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("🧾", fontSize = 32.sp)
        }
        Spacer(Modifier.height(24.dp))
        Text("No subscriptions yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(
            "Scan a confirmation screenshot and we'll do the rest - name, price, and renewal date, automatically.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onAddSubscription,
            shape = RoundedCornerShape(28.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text(" Scan your first subscription")
        }
    }
}

@Composable
private fun PopulatedDashboard(
    subscriptions: List<Subscription>,
    onDelete: (Subscription) -> Unit,
    modifier: Modifier = Modifier,
    initialPendingDeleteId: Long? = null,
    scrollToSubscriptions: Boolean = false
) {
    val homeCurrency = remember { CurrencyConverter.homeCurrency() }
    val yearlyTotal = remember(subscriptions, homeCurrency) {
        SpendCalculator.yearlyTotalConverted(subscriptions, homeCurrency)
    }
    val monthlyTotal = remember(subscriptions, homeCurrency) {
        SpendCalculator.monthlyTotalConverted(subscriptions, homeCurrency)
    }
    var excludedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingDelete by remember { mutableStateOf<Subscription?>(null) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // "I cancelled this" from a renewal notification opens the app straight into this same
    // confirmation dialog instead of deleting outright (see docs/DECISIONS.md) - one tap from
    // a notification should never be a silent, irreversible delete.
    LaunchedEffect(initialPendingDeleteId, subscriptions) {
        if (initialPendingDeleteId != null) {
            subscriptions.firstOrNull { it.id == initialPendingDeleteId }?.let { pendingDelete = it }
        }
    }

    // Assigned by position in the (stably-ordered, see SubscriptionDao.getAll) list, not by
    // hashing the name - a hash can collide onto the same color for two different names no
    // matter how many hues are in the palette; indexing guarantees every subscription
    // currently on screen gets a distinct color as long as there are <= BadgeHues.size of them.
    val badgeColors = remember(subscriptions) {
        subscriptions.mapIndexed { index, sub -> sub.id to BadgeHues[index % BadgeHues.size] }.toMap()
    }

    val scrollState = rememberScrollState()
    var subscriptionsSectionOffset by remember { mutableStateOf(0) }

    // "Review both" from a (future) grouped renewal notification lands here instead of just
    // opening the app at the top - see docs/DECISIONS.md. The offset is captured once the
    // "Subscriptions" section is laid out, then scrolled to directly rather than guessing a
    // fixed pixel value, since the sections above it vary in height with the data.
    LaunchedEffect(scrollToSubscriptions, subscriptionsSectionOffset) {
        if (scrollToSubscriptions && subscriptionsSectionOffset > 0) {
            scrollState.animateScrollTo(subscriptionsSectionOffset)
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text("Dashboard", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        HeroCard(yearlyTotal, monthlyTotal, homeCurrency, subscriptions.size)

        SectionTitle("Money Leak - next 6 months")
        MoneyLeakCard(
            subscriptions = subscriptions,
            homeCurrency = homeCurrency,
            excludedIds = excludedIds,
            badgeColors = badgeColors,
            onToggle = { id -> excludedIds = if (id in excludedIds) excludedIds - id else excludedIds + id }
        )

        SectionTitle("Breakdown")
        BreakdownCard(subscriptions, homeCurrency, monthlyTotal, badgeColors)

        Column(
            modifier = Modifier.onGloballyPositioned { subscriptionsSectionOffset = it.positionInParent().y.roundToInt() },
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SectionTitle("Subscriptions")
            SubscriptionLedger(subscriptions, homeCurrency, badgeColors, onRowClick = { pendingDelete = it })
        }

        // Developer-only affordance, never shown in a release build - moved here from the
        // Upload screen (see docs/DECISIONS.md) since Dashboard is now the screen you're
        // actually on most of the time, making it far more convenient to reach while testing
        // than navigating through the whole add-subscription flow just to trigger a check.
        if (BuildConfig.DEBUG) {
            TextButton(
                onClick = {
                    coroutineScope.launch {
                        val count = RenewalChecker.checkAndNotify(context)

                        // Also fires all 3 notification types every time, using real
                        // subscription data, regardless of actual renewal dates - so every
                        // state ("I cancelled this", "Review both", "Review all") is easy to
                        // inspect on demand rather than waiting for real dates to line up
                        // (see docs/DECISIONS.md). Purely a debug convenience; RenewalChecker's
                        // real due-date logic above is unaffected.
                        if (subscriptions.isNotEmpty()) {
                            notifyRenewal(context, subscriptions[0], 1L, subscriptions)
                        }
                        if (subscriptions.size >= 2) {
                            notifyGroupedRenewal(context, subscriptions.take(2), subscriptions)
                        }
                        if (subscriptions.size >= 3) {
                            notifyGroupedRenewal(context, subscriptions.take(3), subscriptions)
                        }

                        val message = if (count == 0) {
                            "Checked - no renewals due right now (demo notifications sent)"
                        } else {
                            "Checked - sent $count renewal reminder(s) (demo notifications also sent)"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Check renewals now (debug)")
            }
        }

        Spacer(Modifier.height(72.dp)) // keeps the last row clear of the FAB
    }

    pendingDelete?.let { sub ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete subscription?") },
            text = { Text("Delete ${sub.name} (${sub.cost} ${sub.currency}, ${sub.billingCycle.name.lowercase()})? This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(sub)
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun HeroCard(yearlyTotal: Double, monthlyTotal: Double, currency: String, count: Int) {
    val yearlyAbbreviated = formatMoneyAbbreviated(yearlyTotal, currency)
    val yearlyExact = formatMoney(yearlyTotal, currency)
    val isAbbreviated = yearlyAbbreviated != yearlyExact
    var showExact by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, HeroGradientEnd)))
            .padding(22.dp)
    ) {
        Column {
            Text(
                "YEARLY COST",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                yearlyAbbreviated,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (isAbbreviated) {
                    Modifier.clickable { showExact = !showExact }
                } else {
                    Modifier
                }
            )
            // Hidden until tapped - the abbreviated number is always what's visible; the
            // exact figure is one tap away, not shown by default.
            if (isAbbreviated) {
                Text(
                    if (showExact) "$yearlyExact · tap to hide" else "tap for exact amount",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { showExact = !showExact }
                )
                Spacer(Modifier.height(2.dp))
            }
            Spacer(Modifier.height(4.dp))
            val subCountLabel = if (count == 1) "subscription" else "subscriptions"
            Text(
                "${formatMoney(monthlyTotal, currency)} / month · $count active $subCountLabel",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MoneyLeakCard(
    subscriptions: List<Subscription>,
    homeCurrency: String,
    excludedIds: Set<Long>,
    badgeColors: Map<Long, Color>,
    onToggle: (Long) -> Unit
) {
    val included = subscriptions.filterNot { it.id in excludedIds }

    val perSubCharges = remember(included, homeCurrency) {
        included.associateWith { sub ->
            val source = listOf(
                ProjectionCalculator.ChargeSource(
                    cost = CurrencyConverter.convert(sub.cost, sub.currency, homeCurrency),
                    billingCycle = sub.billingCycle,
                    renewalDate = sub.renewalDate
                )
            )
            ProjectionCalculator.projectMonthlyCharges(source, monthsAhead = 6)
        }
    }
    val monthCount = perSubCharges.values.firstOrNull()?.size ?: 6
    val monthTotals = (0 until monthCount).map { i -> perSubCharges.values.sumOf { it[i].amount } }
    // One shared scale for the whole row (see docs/DECISIONS.md) - picking a format per value
    // independently is what produced "$93,700.00" sitting next to "$3.4L" in the same chart.
    val monthLabels = remember(monthTotals, homeCurrency) { formatMoneySharedScale(monthTotals, homeCurrency) }
    val maxTotal = (monthTotals.maxOrNull() ?: 0.0).coerceAtLeast(0.01)

    val excludedSub = subscriptions.firstOrNull { it.id in excludedIds }
    val savings = excludedIds.sumOf { id ->
        val sub = subscriptions.first { it.id == id }
        val converted = CurrencyConverter.convert(sub.cost, sub.currency, homeCurrency)
        when (sub.billingCycle) {
            BillingCycle.MONTHLY -> converted * 12.0
            BillingCycle.YEARLY -> converted
        }
    }

    Card(shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(18.dp)) {
            // Header text removed - "Money Leak - next 6 months" (the section title above
            // this card) already says what this is; the checkboxes below are self-explanatory
            // without an instructional line. Only shown when there's something to report.
            if (excludedIds.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val label = if (excludedIds.size == 1) "${excludedSub?.name} cancelled" else "${excludedIds.size} cancelled"
                    Text(
                        label,
                        color = AlertRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Box(
                        modifier = Modifier
                            .background(SuccessGreenContainer, RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "${formatMoney(savings, homeCurrency)}/yr saved",
                            color = SuccessGreenText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(150.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                (0 until monthCount).forEach { i ->
                    val month = perSubCharges.values.first()[i].month
                    val segments = included.mapNotNull { sub ->
                        val amt = perSubCharges[sub]?.get(i)?.amount ?: 0.0
                        if (amt > 0.0) sub to amt else null
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            monthLabels[i],
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                // A thin gap between segments keeps adjacent subscriptions
                                // visually separable even when two happen to share a badge
                                // color (only 4 hues in the Minimal Trust palette).
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                // Reversed so the first-listed subscription lands at the
                                // bottom of the stack (matches the approved mockup).
                                segments.reversed().forEach { (sub, amt) ->
                                    val segHeight = (amt / maxTotal * 100.0).dp
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(segHeight)
                                            .background(badgeColors.getValue(sub.id), RoundedCornerShape(2.dp))
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            month.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // A real 2-column grid, not a wrapping FlowRow - a FlowRow leaves ragged column
            // widths once names vary in length or the count doesn't divide evenly (the
            // wrapping the user hit with 8 subscriptions). Each cell gets an equal half-width
            // and ellipsizes its own name if needed, so both columns always line up cleanly.
            subscriptions.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { sub ->
                        val checked = sub.id !in excludedIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).clickable { onToggle(sub.id) }
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggle(sub.id) },
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                            )
                            Text(
                                sub.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (checked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = if (checked) null else TextDecoration.LineThrough,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun BreakdownCard(
    subscriptions: List<Subscription>,
    homeCurrency: String,
    monthlyTotal: Double,
    badgeColors: Map<Long, Color>
) {
    val total = subscriptions.sumOf { monthlyEquivalent(it, homeCurrency) }.coerceAtLeast(0.01)

    Card(shape = MaterialTheme.shapes.large) {
        Column(
            modifier = Modifier.padding(18.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BreakdownDonut(subscriptions, homeCurrency, monthlyTotal, badgeColors)
            Spacer(Modifier.height(18.dp))
            // Percentage, not the absolute amount - the exact figure for every subscription
            // already lives in the Subscriptions list right below, so repeating it here was
            // pure duplication (and its varying length was a big part of why this felt
            // cluttered). A percentage is always short, so both grid columns stay tidy
            // regardless of currency or how large the underlying numbers get.
            subscriptions.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pair.forEach { sub ->
                        val pct = (monthlyEquivalent(sub, homeCurrency) / total * 100.0).roundToInt()
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(8.dp).background(badgeColors.getValue(sub.id), CircleShape))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                sub.name,
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            // Fixed, right-aligned width - like a numbers column in a real
                            // table - instead of letting the name eat right up to whatever
                            // width the percentage happened to need (which is what made "2%"
                            // look cramped against a long name).
                            Text(
                                "$pct%",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                modifier = Modifier.widthIn(min = 34.dp)
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun BreakdownDonut(
    subscriptions: List<Subscription>,
    homeCurrency: String,
    monthlyTotal: Double,
    badgeColors: Map<Long, Color>
) {
    val items = subscriptions.map { sub -> sub to monthlyEquivalent(sub, homeCurrency) }
    val total = items.sumOf { it.second }.coerceAtLeast(0.01)

    // Abbreviated, same as the Hero and Money Leak - this is now the tile's one focal
    // number, so it gets the same "short form, always readable" treatment.
    val amountText = formatMoneyAbbreviated(monthlyTotal, homeCurrency)
    val amountFontSize = when {
        amountText.length <= 7 -> 20.sp
        amountText.length <= 9 -> 16.sp
        else -> 13.sp
    }

    Box(modifier = Modifier.size(130.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 18.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            drawArc(
                color = Color(0xFFF0F0F5),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokeWidth)
            )
            var startAngle = -90f
            items.forEach { (sub, amt) ->
                val sweep = (amt / total * 360.0).toFloat()
                drawArc(
                    color = badgeColors.getValue(sub.id),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(strokeWidth)
                )
                startAngle += sweep
            }
        }
        // Width-capped to comfortably fit inside the ring's inner diameter - the hard
        // guarantee that stops the text from ever rendering outside the circle.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 96.dp)
        ) {
            Text(
                amountText,
                fontWeight = FontWeight.Bold,
                fontSize = amountFontSize,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "per month",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SubscriptionLedger(
    subscriptions: List<Subscription>,
    homeCurrency: String,
    badgeColors: Map<Long, Color>,
    onRowClick: (Subscription) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            subscriptions.forEachIndexed { index, sub ->
                val converted = CurrencyConverter.convert(sub.cost, sub.currency, homeCurrency)
                val cycleShort = if (sub.billingCycle == BillingCycle.MONTHLY) "Mo" else "Yr"
                // Two lines per row instead of cramming dot+name+cycle+date+amount onto one -
                // the name and amount (what actually matters at a glance) get the full row
                // width on their own line; cycle+date become a small muted line underneath,
                // indented to sit under the name rather than the badge dot.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRowClick(sub) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("subscription_row_${sub.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).background(badgeColors.getValue(sub.id), CircleShape))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            sub.name,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text(
                            formatMoney(converted, homeCurrency),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "$cycleShort · renews ${sub.renewalDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 18.dp)
                    )
                    if (sub.currency != homeCurrency) {
                        Text(
                            "converted from ${formatMoney(sub.cost, sub.currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 18.dp, top = 2.dp)
                        )
                    }
                }
                if (index != subscriptions.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

private fun monthlyEquivalent(sub: Subscription, homeCurrency: String): Double {
    val converted = CurrencyConverter.convert(sub.cost, sub.currency, homeCurrency)
    return when (sub.billingCycle) {
        BillingCycle.MONTHLY -> converted
        BillingCycle.YEARLY -> converted / 12.0
    }
}

/**
 * Short form for large totals (see docs/DECISIONS.md, "Hero abbreviated large numbers") -
 * INR uses lakh/crore (the actual Indian numbering convention, not a generic K/M applied to
 * every currency), everything else uses K/M/B. Falls back to [formatMoney] below the
 * threshold, so small everyday totals are unaffected.
 */
private fun formatMoneyAbbreviated(amount: Double, currency: String): String {
    val symbol = currencySymbol(currency)
    return if (currency == "INR") {
        when {
            amount >= 1.0e7 -> "$symbol${"%.1f".format(amount / 1.0e7)}Cr"
            amount >= 1.0e5 -> "$symbol${"%.1f".format(amount / 1.0e5)}L"
            else -> formatMoney(amount, currency)
        }
    } else {
        when {
            amount >= 1.0e9 -> "$symbol${"%.1f".format(amount / 1.0e9)}B"
            amount >= 1.0e6 -> "$symbol${"%.1f".format(amount / 1.0e6)}M"
            amount >= 1.0e5 -> "$symbol${"%.1f".format(amount / 1.0e5)}K"
            else -> formatMoney(amount, currency)
        }
    }
}

/**
 * Formats every value in [values] with the SAME scale, chosen by the largest one - this is
 * how professional dashboards handle a row/chart of comparable numbers (a shared axis, not a
 * per-datapoint format). Mixing "$93,700.00" next to "$3.4L" in the same 6-month row reads as
 * inconsistent even though both are individually "correct" - one consistent unit across the
 * whole set reads as deliberate and calm instead.
 */
private fun formatMoneySharedScale(values: List<Double>, currency: String): List<String> {
    val maxValue = values.maxOrNull() ?: 0.0
    val symbol = currencySymbol(currency)
    return if (currency == "INR") {
        when {
            maxValue >= 1.0e7 -> values.map { "$symbol${"%.1f".format(it / 1.0e7)}Cr" }
            maxValue >= 1.0e5 -> values.map { "$symbol${"%.1f".format(it / 1.0e5)}L" }
            else -> values.map { formatMoney(it, currency) }
        }
    } else {
        when {
            maxValue >= 1.0e9 -> values.map { "$symbol${"%.1f".format(it / 1.0e9)}B" }
            maxValue >= 1.0e6 -> values.map { "$symbol${"%.1f".format(it / 1.0e6)}M" }
            maxValue >= 1.0e5 -> values.map { "$symbol${"%.1f".format(it / 1.0e5)}K" }
            else -> values.map { formatMoney(it, currency) }
        }
    }
}
