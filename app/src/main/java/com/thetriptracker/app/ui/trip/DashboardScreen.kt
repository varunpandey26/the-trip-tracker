package com.thetriptracker.app.ui.trip

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thetriptracker.app.domain.model.Categories
import com.thetriptracker.app.domain.model.Category
import com.thetriptracker.app.domain.model.TripExpense
import com.thetriptracker.app.domain.model.TripInfo
import com.thetriptracker.app.domain.model.TripMember
import com.thetriptracker.app.domain.model.TripSummary
import com.thetriptracker.app.ui.components.CategoryBadge
import com.thetriptracker.app.ui.components.EmptyState
import com.thetriptracker.app.ui.components.QuietButton
import com.thetriptracker.app.ui.components.TripCard
import com.thetriptracker.app.ui.expense.ExpenseRow
import com.thetriptracker.app.ui.expense.nameOf
import com.thetriptracker.app.ui.expense.rememberNow
import com.thetriptracker.app.ui.format.formatMoney
import com.thetriptracker.app.ui.screens.ScreenScaffold
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType

private const val LATEST = 5

/**
 * The live dashboard (ui-screens.md, "Live dashboard"), the same for every member. Every number is
 * computed on the phone from the synced expenses, so it changes the moment anyone adds one.
 */
@Composable
fun TripDashboard(
    trip: TripInfo?,
    summary: TripSummary?,
    members: List<TripMember>,
    expenses: List<TripExpense>?,
    categories: List<Category>,
    myUid: String?,
    onBack: () -> Unit,
    onMembers: () -> Unit,
    onOpenExpense: (TripExpense) -> Unit,
) {
    val context = LocalContext.current
    ScreenScaffold(
        title = trip?.name ?: "",
        onBack = onBack,
        action = {
            IconButton(onClick = onMembers) {
                Icon(TripIcons.Users, contentDescription = "Members", tint = Trip.colors.ink)
            }
        },
    ) {
        if (trip == null || summary == null) return@ScreenScaffold
        TotalCard(trip, summary, members.count { !it.removed })
        CodeCard(trip, onShare = { shareCode(context, trip) })

        val live = expenses.orEmpty().filterNot { it.deleted }
        if (expenses != null && live.isEmpty()) {
            EmptyState("No expenses yet", "Tap the plus to add the first one.")
            return@ScreenScaffold
        }
        if (live.isNotEmpty()) {
            LatestCard(live, members, categories, myUid, trip.currency, onOpenExpense)
            WhoPaidCard(summary, members, myUid, trip.currency)
            CategoryCard(summary, categories, trip.currency)
        }
    }
}

@Composable
private fun TotalCard(trip: TripInfo, summary: TripSummary, memberCount: Int) {
    val c = Trip.colors
    TripCard(Modifier.fillMaxWidth(), color = c.totalCard) {
        Text("Total spent", style = TripType.label, color = c.onTotalCard.copy(alpha = 0.75f))
        Text(formatMoney(summary.total, trip.currency), style = TripType.amountLarge, color = c.onTotalCard)
        Spacer(Modifier.height(Space.s))
        val percent = summary.percentOfBudget ?: 0
        LinearProgressIndicator(
            progress = { (percent.coerceAtMost(100) / 100f) },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            // Over budget stays neutral: the budget is only an estimate (docs/budget-and-alerts.md).
            color = if (percent >= 80) c.warning else c.primary,
            trackColor = c.onTotalCard.copy(alpha = 0.14f),
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
        )
        Spacer(Modifier.height(Space.s))
        val people = if (memberCount == 1) "1 member" else "$memberCount members"
        Text(
            "$percent% of ${formatMoney(trip.budgetMinor, trip.currency)} · $people",
            style = TripType.small,
            color = c.onTotalCard.copy(alpha = 0.75f),
        )
    }
}

@Composable
private fun LatestCard(
    live: List<TripExpense>,
    members: List<TripMember>,
    categories: List<Category>,
    myUid: String?,
    currency: String,
    onOpen: (TripExpense) -> Unit,
) {
    val c = Trip.colors
    val now = rememberNow()
    var showAll by rememberSaveable { mutableStateOf(false) }
    val shown = if (showAll) live else live.take(LATEST)
    TripCard(Modifier.fillMaxWidth()) {
        Text(if (showAll) "All expenses · ${live.size}" else "Latest", style = TripType.title, color = c.ink)
        Spacer(Modifier.height(Space.xs))
        shown.forEachIndexed { i, e ->
            if (i > 0) HorizontalDivider(color = c.hairline)
            ExpenseRow(
                expense = e,
                category = Categories.find(e.categoryId, categories),
                payer = nameOf(e.paidBy, members, myUid),
                currency = currency,
                now = now,
                onClick = { onOpen(e) },
            )
        }
        if (live.size > LATEST) {
            QuietButton(if (showAll) "Show fewer" else "Show all ${live.size}", onClick = { showAll = !showAll })
        }
    }
}

/** "Who paid (vs fair budget)": what each person paid against their share of the budget. */
@Composable
private fun WhoPaidCard(summary: TripSummary, members: List<TripMember>, myUid: String?, currency: String) {
    val c = Trip.colors
    TripCard(Modifier.fillMaxWidth()) {
        Text("Who paid", style = TripType.title, color = c.ink)
        Text("Against a fair share of ${formatMoney(summary.budgetShare, currency)} each", style = TripType.small, color = c.secondary)
        Spacer(Modifier.height(Space.s))
        Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
            summary.people.forEach { p ->
                val percent = p.percentOfShare ?: 0
                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(nameOf(p.uid, members, myUid), style = TripType.bodyStrong, color = c.ink, modifier = Modifier.weight(1f))
                        Text(formatMoney(p.paid, currency), style = TripType.money, color = c.ink)
                        Text(
                            "  $percent%",
                            style = TripType.label,
                            // Above 100% is shown in a neutral colour, never red (ui-screens.md).
                            color = c.secondary,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { percent.coerceAtMost(100) / 100f },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = if (percent > 100) c.secondary else c.primary,
                        trackColor = c.progressTrack,
                        strokeCap = StrokeCap.Round,
                        drawStopIndicator = {},
                    )
                }
            }
        }
    }
}

/** Spending by category: a ring drawn on a Canvas, and the list with amounts. */
@Composable
private fun CategoryCard(summary: TripSummary, categories: List<Category>, currency: String) {
    val c = Trip.colors
    val total = summary.total.takeIf { it > 0 } ?: return
    val rows = summary.byCategory.map { (id, amount) -> Categories.find(id, categories) to amount }
    TripCard(Modifier.fillMaxWidth()) {
        Text("By category", style = TripType.title, color = c.ink)
        Spacer(Modifier.height(Space.s))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            val pins = rows.map { (cat, amount) -> c.categories[cat.colorKey].pin to amount }
            val description = rows.joinToString { (cat, amount) -> "${cat.name} ${percentOf(amount, total)}%" }
            Box(Modifier.size(112.dp).semantics { contentDescription = description }) {
                Canvas(Modifier.size(112.dp)) {
                    val stroke = 18.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    var start = -90f
                    val gap = if (pins.size > 1) 2f else 0f
                    pins.forEach { (color, amount) ->
                        // Whole-number maths for the share; the angle itself is only drawing.
                        val sweep = 360f * amount.toFloat() / total.toFloat()
                        drawArc(
                            color = color,
                            startAngle = start + gap / 2,
                            sweepAngle = (sweep - gap).coerceAtLeast(0.5f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Butt),
                        )
                        start += sweep
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                rows.forEach { (cat, amount) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                        CategoryBadge(cat, size = 28.dp)
                        Column(Modifier.weight(1f)) {
                            Text(cat.name, style = TripType.label, color = c.ink)
                            Text("${percentOf(amount, total)}%", style = TripType.small, color = c.secondary)
                        }
                        Text(formatMoney(amount, currency), style = TripType.money, color = c.ink)
                    }
                }
            }
        }
    }
}

/** Whole percent, rounded down, using whole numbers only. */
private fun percentOf(part: Long, total: Long): Long = if (total == 0L) 0 else Math.multiplyExact(part, 100L) / total
