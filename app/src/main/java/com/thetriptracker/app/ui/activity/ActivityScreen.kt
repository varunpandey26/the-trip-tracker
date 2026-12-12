package com.thetriptracker.app.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.thetriptracker.app.domain.model.AuditEntry
import com.thetriptracker.app.domain.model.Categories
import com.thetriptracker.app.domain.model.Category
import com.thetriptracker.app.domain.model.TripMember
import com.thetriptracker.app.ui.components.CategoryBadge
import com.thetriptracker.app.ui.components.EmptyState
import com.thetriptracker.app.ui.components.SegmentedFilter
import com.thetriptracker.app.ui.components.TripCard
import com.thetriptracker.app.ui.expense.nameOf
import com.thetriptracker.app.ui.expense.rememberNow
import com.thetriptracker.app.ui.format.formatAgo
import com.thetriptracker.app.ui.format.formatDayLabel
import com.thetriptracker.app.ui.format.formatMoney
import com.thetriptracker.app.ui.format.formatWhen
import com.thetriptracker.app.ui.screens.ScreenScaffold
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType

private enum class Filter(val label: String) { ALL("All"), EXPENSES("Expenses"), SETTLEMENTS("Settlements"), MEMBERS("Members") }

private fun AuditEntry.filter(): Filter = when {
    type.startsWith("expense_") || type == "category_added" -> Filter.EXPENSES
    type.startsWith("settlement_") || type == "force_settled" -> Filter.SETTLEMENTS
    else -> Filter.MEMBERS
}

/** Entered offline and synced later: show both times when they are more than a minute apart. */
private const val SYNC_GAP_MS = 60_000L

/**
 * The activity log (ui-screens.md, "Activity log"): every add, edit, delete and join, with old and
 * new values on edits. The log is only listened to while this screen is open.
 */
@Composable
fun ActivityScreen(
    entries: List<AuditEntry>?,
    members: List<TripMember>,
    categories: List<Category>,
    currency: String,
    myUid: String?,
) {
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    val now = rememberNow()
    val c = Trip.colors
    ScreenScaffold(title = "Activity") {
        SegmentedFilter(Filter.entries.map { it.label }, filter.ordinal, onSelect = { filter = Filter.entries[it] })
        if (entries == null) return@ScreenScaffold
        val shown = entries.filter { filter == Filter.ALL || it.filter() == filter }
        if (shown.isEmpty()) {
            EmptyState("Nothing here yet", "Every expense, edit and settlement shows up here.")
            return@ScreenScaffold
        }
        // Grouped by day, newest first: Today, Yesterday, 12 Dec.
        shown.groupBy { formatDayLabel(it.at ?: now, now) }.forEach { (day, dayEntries) ->
            Text(day, style = TripType.label, color = c.secondary, modifier = Modifier.padding(top = Space.s))
            TripCard(Modifier.fillMaxWidth()) {
                dayEntries.forEachIndexed { i, entry ->
                    if (i > 0) HorizontalDivider(color = c.hairline, modifier = Modifier.padding(start = 52.dp))
                    EntryRow(entry, members, categories, currency, myUid, now)
                }
            }
        }
    }
}

@Composable
private fun EntryRow(
    entry: AuditEntry,
    members: List<TripMember>,
    categories: List<Category>,
    currency: String,
    myUid: String?,
    now: Long,
) {
    val c = Trip.colors
    val who = nameOf(entry.actorUid, members, myUid).let { if (it == "Someone") entry.string("displayName") ?: it else it }
    val category = entry.string("categoryId")?.let { Categories.find(it, categories) }
    Row(
        Modifier.fillMaxWidth().padding(vertical = Space.s),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        if (category != null) {
            CategoryBadge(category, size = 36.dp)
        } else {
            Box(Modifier.size(36.dp).background(c.primary.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(iconFor(entry), contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(headline(entry, who, category, currency), style = TripType.body, color = c.ink)
            details(entry, categories, members, myUid, currency)?.let { Text(it, style = TripType.small, color = c.secondary) }
            Text(timeLine(entry, now), style = TripType.small, color = c.muted)
        }
    }
}

private fun iconFor(entry: AuditEntry): ImageVector = when (entry.type) {
    "trip_created" -> TripIcons.Map
    "member_joined", "nickname_changed" -> TripIcons.Users
    "joining_opened", "joining_closed" -> TripIcons.Lock
    else -> TripIcons.Activity
}

private fun AuditEntry.string(key: String): String? = fields[key] as? String
private fun AuditEntry.long(key: String): Long? = (fields[key] as? Number)?.toLong()

private val bold = SpanStyle(fontWeight = FontWeight.Medium)
private val struck = SpanStyle(textDecoration = TextDecoration.LineThrough)

private fun headline(entry: AuditEntry, who: String, category: Category?, currency: String): AnnotatedString = buildAnnotatedString {
    withStyle(bold) { append(who) }
    val amount = entry.long("amountMinor")?.let { formatMoney(it, currency) }
    val what = category?.name ?: "an expense"
    when (entry.type) {
        "expense_added" -> append(" added $amount for $what")
        "expense_edited" -> append(" edited $what")
        "expense_deleted" -> {
            append(" deleted ")
            withStyle(struck) { append("$amount for $what") }
        }
        "category_added" -> append(" added the category ${entry.string("name").orEmpty()}")
        "trip_created" -> append(" created the trip")
        "member_joined" -> append(" joined the trip")
        "nickname_changed" -> {
            val new = entry.string("newValue").orEmpty()
            append(if (new.isBlank()) " removed their nickname" else " changed their nickname to \"$new\"")
        }
        "joining_opened" -> append(" turned joining on")
        "joining_closed" -> append(" turned joining off")
        else -> append(" made a change")
    }
}

/** The second line: the note, or for an edit each changed value as old (struck through) → new. */
@Suppress("UNCHECKED_CAST")
private fun details(
    entry: AuditEntry,
    categories: List<Category>,
    members: List<TripMember>,
    myUid: String?,
    currency: String,
): AnnotatedString? {
    if (entry.type != "expense_edited") {
        val note = entry.string("note")?.takeIf { it.isNotBlank() && entry.type.startsWith("expense_") } ?: return null
        return AnnotatedString(note)
    }
    val changes = entry.fields["changes"] as? Map<String, Map<String, Any?>> ?: return null
    fun show(field: String, value: Any?): String = when (field) {
        "amountMinor" -> formatMoney((value as? Number)?.toLong() ?: 0, currency)
        "categoryId" -> Categories.find(value as? String ?: "", categories).name
        "participants" -> (value as? List<String>).orEmpty().joinToString { nameOf(it, members, myUid) }
        else -> (value as? String)?.ifBlank { "(no note)" } ?: ""
    }
    val order = listOf("amountMinor", "categoryId", "note", "participants")
    return buildAnnotatedString {
        order.filter { it in changes }.forEachIndexed { i, field ->
            if (i > 0) append("\n")
            val label = when (field) {
                "amountMinor" -> ""
                "categoryId" -> "Category: "
                "note" -> "Note: "
                else -> "Split: "
            }
            append(label)
            withStyle(struck) { append(show(field, changes[field]?.get("oldValue"))) }
            append(" → ")
            append(show(field, changes[field]?.get("newValue")))
        }
    }
}

private fun timeLine(entry: AuditEntry, now: Long): String {
    val at = entry.at ?: return "Waiting to sync"
    val device = entry.deviceAt
    return if (device != null && at - device > SYNC_GAP_MS) {
        "Entered ${formatWhen(device, now)} · synced ${formatWhen(at, now)}"
    } else {
        formatAgo(at, now)
    }
}
