package com.thetriptracker.app.ui.trip

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thetriptracker.app.domain.model.Categories
import com.thetriptracker.app.domain.model.Category
import com.thetriptracker.app.domain.model.TripCode
import com.thetriptracker.app.domain.model.TripExpense
import com.thetriptracker.app.domain.model.TripInfo
import com.thetriptracker.app.domain.model.TripMember
import com.thetriptracker.app.domain.model.TripState
import com.thetriptracker.app.domain.model.TripSummary
import com.thetriptracker.app.ui.components.Avatar
import com.thetriptracker.app.ui.components.CategoryBadge
import com.thetriptracker.app.ui.components.CircleIconButton
import com.thetriptracker.app.ui.components.EmptyState
import com.thetriptracker.app.ui.components.Meter
import com.thetriptracker.app.ui.components.SectionHeader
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
    uploadingReceipts: Set<String> = emptySet(),
) {
    val context = LocalContext.current
    val c = Trip.colors
    ScreenScaffold(
        title = trip?.name ?: "",
        onBack = onBack,
        subtitle = {
            if (trip != null) {
                val state = when (trip.state) {
                    TripState.ACTIVE -> "Active"
                    TripState.CLOSING -> "Closing"
                    TripState.CLOSED -> "Closed"
                }
                val joining = if (!trip.joiningOpen && trip.state == TripState.ACTIVE) " · joining off" else ""
                Text("$state · code ${TripCode.format(trip.code)}$joining", style = TripType.label, color = c.primary)
            }
        },
        action = {
            if (trip != null) CircleIconButton(TripIcons.Share, "Share the trip code") { shareCode(context, trip) }
            CircleIconButton(TripIcons.Users, "Members", onMembers)
        },
    ) {
        if (trip == null || summary == null) return@ScreenScaffold
        TotalCard(trip, summary, members.count { !it.removed }, myUid)

        val live = expenses.orEmpty().filterNot { it.deleted }
        if (expenses != null && live.isEmpty()) {
            TripCard(Modifier.fillMaxWidth()) {
                EmptyState("No expenses yet", "Tap the plus to add the first one.")
            }
            return@ScreenScaffold
        }
        if (live.isNotEmpty()) {
            LatestSection(live, members, categories, myUid, trip.currency, onOpenExpense, uploadingReceipts)
            WhoPaidSection(summary, members, myUid, trip.currency)
            CategorySection(summary, categories, trip.currency)
        }
    }
}

@Composable
private fun TotalCard(trip: TripInfo, summary: TripSummary, memberCount: Int, myUid: String?) {
    val c = Trip.colors
    val onCard = c.onTotalCard
    TripCard(Modifier.fillMaxWidth(), color = c.totalCard) {
        Text("Total spent", style = TripType.label, color = onCard.copy(alpha = 0.7f))
        Text(formatMoney(summary.total, trip.currency), style = TripType.amountHero, color = onCard)
        Spacer(Modifier.height(Space.m))
        val percent = summary.percentOfBudget ?: 0
        // Amber from 80% (brand.md); the budget is only an estimate, so going over is never red.
        Meter(percent / 100f, if (percent >= 80) c.warning else c.primary, onCard.copy(alpha = 0.14f), height = 8.dp)
        Spacer(Modifier.height(Space.s))
        val people = if (memberCount == 1) "1 member" else "$memberCount members"
        Text("$percent% of ${formatMoney(trip.budgetMinor, trip.currency)} budget · $people", style = TripType.small, color = onCard.copy(alpha = 0.7f))
        Spacer(Modifier.height(Space.m))
        HorizontalDivider(color = onCard.copy(alpha = 0.12f))
        Spacer(Modifier.height(Space.m))
        Row {
            val mine = summary.people.firstOrNull { it.uid == myUid }?.paid ?: 0
            Stat("You paid", formatMoney(mine, trip.currency), Modifier.weight(1f))
            val left = trip.budgetMinor - summary.total
            if (left >= 0) {
                Stat("Left in budget", formatMoney(left, trip.currency), Modifier.weight(1f))
            } else {
                Stat("Over budget by", formatMoney(-left, trip.currency), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    val onCard = Trip.colors.onTotalCard
    Column(modifier) {
        Text(label, style = TripType.small, color = onCard.copy(alpha = 0.7f))
        Text(value, style = TripType.amount, color = onCard)
    }
}

@Composable
private fun LatestSection(
    live: List<TripExpense>,
    members: List<TripMember>,
    categories: List<Category>,
    myUid: String?,
    currency: String,
    onOpen: (TripExpense) -> Unit,
    uploading: Set<String>,
) {
    val c = Trip.colors
    val now = rememberNow()
    var showAll by rememberSaveable { mutableStateOf(false) }
    val shown = if (showAll) live else live.take(LATEST)
    SectionHeader(
        if (showAll) "All expenses" else "Latest",
        action = when {
            live.size <= LATEST -> null
            showAll -> "Show fewer"
            else -> "See all ${live.size}"
        },
        onAction = { showAll = !showAll },
    )
    TripCard(Modifier.fillMaxWidth()) {
        shown.forEachIndexed { i, e ->
            if (i > 0) HorizontalDivider(color = c.hairline, modifier = Modifier.padding(start = 56.dp))
            ExpenseRow(
                expense = e,
                category = Categories.find(e.categoryId, categories),
                payer = nameOf(e.paidBy, members, myUid),
                currency = currency,
                now = now,
                onClick = { onOpen(e) },
                receiptUploading = e.id in uploading,
            )
        }
    }
}

/** "Who paid (vs fair budget)": what each person paid against their share of the budget. */
@Composable
private fun WhoPaidSection(summary: TripSummary, members: List<TripMember>, myUid: String?, currency: String) {
    val c = Trip.colors
    SectionHeader("Who paid")
    TripCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
            summary.people.forEach { p ->
                val percent = p.percentOfShare ?: 0
                val member = members.firstOrNull { it.uid == p.uid }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(member?.displayName ?: "?", size = 36.dp, highlighted = p.uid == myUid)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(nameOf(p.uid, members, myUid), style = TripType.bodyStrong, color = c.ink, modifier = Modifier.weight(1f))
                            Text(formatMoney(p.paid, currency), style = TripType.money, color = c.ink)
                        }
                        // Above 100% stays neutral, never red (brand rule 2).
                        Meter(percent / 100f, if (percent > 100) c.secondary else c.primary, c.progressTrack, height = 5.dp)
                        Text("$percent% of a ${formatMoney(summary.budgetShare, currency)} share", style = TripType.small, color = c.secondary)
                    }
                }
            }
        }
    }
}

/** Spending by category: a ring drawn on a Canvas with the total inside, and the list. */
@Composable
private fun CategorySection(summary: TripSummary, categories: List<Category>, currency: String) {
    val c = Trip.colors
    val total = summary.total.takeIf { it > 0 } ?: return
    val rows = summary.byCategory.map { (id, amount) -> Categories.find(id, categories) to amount }
    SectionHeader("By category")
    TripCard(Modifier.fillMaxWidth()) {
        val pins = rows.map { (cat, amount) -> c.categories[cat.colorKey].pin to amount }
        val description = rows.joinToString { (cat, amount) -> "${cat.name} ${percentOf(amount, total)}%" }
        Box(Modifier.fillMaxWidth().padding(vertical = Space.s), contentAlignment = Alignment.Center) {
            Box(Modifier.size(168.dp).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(168.dp)) {
                    val stroke = 20.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    var start = -90f
                    val gap = if (pins.size > 1) 3f else 0f
                    pins.forEach { (color, amount) ->
                        // The share is whole-number maths; the angle is only for drawing.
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
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(formatMoney(total, currency), style = TripType.amount, color = c.ink, textAlign = TextAlign.Center)
                    Text("${rows.size} ${if (rows.size == 1) "category" else "categories"}", style = TripType.small, color = c.secondary)
                }
            }
        }
        Spacer(Modifier.height(Space.s))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { (cat, amount) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CategoryBadge(cat, size = 32.dp)
                    Text(cat.name, style = TripType.bodyStrong, color = c.ink, modifier = Modifier.weight(1f))
                    // Fixed-width columns so the percentages and amounts line up row to row.
                    Text("${percentOf(amount, total)}%", style = TripType.label, color = c.secondary, textAlign = TextAlign.End, modifier = Modifier.width(48.dp))
                    Text(formatMoney(amount, currency), style = TripType.money, color = c.ink, textAlign = TextAlign.End, modifier = Modifier.widthIn(min = 96.dp))
                }
            }
        }
    }
}

/** Whole percent, rounded down, using whole numbers only. */
private fun percentOf(part: Long, total: Long): Long = if (total == 0L) 0 else Math.multiplyExact(part, 100L) / total
