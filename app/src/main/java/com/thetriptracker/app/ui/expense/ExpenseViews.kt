package com.thetriptracker.app.ui.expense

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thetriptracker.app.domain.model.Category
import com.thetriptracker.app.domain.model.TripExpense
import com.thetriptracker.app.domain.model.TripMember
import com.thetriptracker.app.domain.model.shortName
import com.thetriptracker.app.ui.components.CategoryBadge
import com.thetriptracker.app.ui.components.QuietButton
import com.thetriptracker.app.ui.components.SecondaryButton
import com.thetriptracker.app.ui.components.TripBottomSheet
import com.thetriptracker.app.ui.format.formatAgo
import com.thetriptracker.app.ui.format.formatMoney
import com.thetriptracker.app.ui.format.formatWhen
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType
import kotlinx.coroutines.delay

/** The current time, refreshed every minute, for "5 min ago" labels. */
@Composable
fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis()
        }
    }
    return now
}

/** Name for a uid: "You" for the person, the short name for others. */
fun nameOf(uid: String, members: List<TripMember>, myUid: String?): String =
    if (uid == myUid) "You" else members.firstOrNull { it.uid == uid }?.shortName ?: "Someone"

/**
 * One expense in a list (expenses-and-splits.md, "Display"): category icon, note, who paid,
 * place and how long ago, and the amount.
 */
@Composable
fun ExpenseRow(
    expense: TripExpense,
    category: Category,
    payer: String,
    currency: String,
    now: Long,
    onClick: () -> Unit,
    receiptUploading: Boolean = false,
) {
    val c = Trip.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        CategoryBadge(category)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(expense.note.ifBlank { category.name }, style = TripType.bodyStrong, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val where = expense.place ?: if (expense.location == null) "location not captured" else null
            Text(
                listOfNotNull(payer, where).joinToString(" · "),
                style = TripType.small,
                color = c.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (receiptUploading) Text("Receipt uploading", style = TripType.small, color = c.pending)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(formatMoney(expense.amountMinor, currency), style = TripType.amount.copy(fontSize = TripType.money.fontSize), color = c.ink)
            if (expense.pending) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(TripIcons.Clock, contentDescription = null, tint = c.pending, modifier = Modifier.size(12.dp))
                    Text("Waiting to sync", style = TripType.small, color = c.pending)
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Synced, ${formatAgo(expense.createdAt, now)}" },
                ) {
                    Icon(TripIcons.Check, contentDescription = null, tint = c.muted, modifier = Modifier.size(12.dp))
                    Text(formatAgo(expense.createdAt, now), style = TripType.small, color = c.muted)
                }
            }
        }
    }
}

/** Everything about one expense, with Edit and Delete for the payer while the trip is active. */
@Composable
fun ExpenseDetailSheet(
    expense: TripExpense,
    category: Category,
    members: List<TripMember>,
    myUid: String?,
    currency: String,
    canChange: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    receiptUploading: Boolean = false,
) {
    val c = Trip.colors
    val now = rememberNow()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    TripBottomSheet(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            CategoryBadge(category, size = 48.dp)
            Column(Modifier.weight(1f)) {
                Text(category.name, style = TripType.label, color = c.secondary)
                Text(formatMoney(expense.amountMinor, currency), style = TripType.amountLarge, color = c.ink)
            }
        }
        if (expense.note.isNotBlank()) Text(expense.note, style = TripType.body, color = c.ink)

        DetailLine("Paid by", nameOf(expense.paidBy, members, myUid))
        DetailLine("Added", formatWhen(expense.createdAt, now) + if (expense.pending) " · waiting to sync" else " · synced")
        DetailLine("Where", expense.place ?: if (expense.location != null) "Location captured" else "Location not captured")
        if (expense.receipt != null) DetailLine("Receipt", if (receiptUploading) "Uploading" else "Attached")

        Text("Split among ${expense.participants.size}", style = TripType.label, color = c.secondary)
        Column {
            expense.participants.forEachIndexed { i, uid ->
                if (i > 0) HorizontalDivider(color = c.hairline)
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(nameOf(uid, members, myUid), style = TripType.body, color = c.ink, modifier = Modifier.weight(1f))
                    Text(formatMoney(expense.sharesMinor[uid] ?: 0, currency), style = TripType.money, color = c.secondary)
                }
            }
        }

        if (canChange) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                SecondaryButton("Edit", onClick = onEdit, modifier = Modifier.weight(1f))
                SecondaryButton("Delete", onClick = { confirmDelete = true }, modifier = Modifier.weight(1f), color = c.owe)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = c.raised,
            title = { Text("Delete this expense?", style = TripType.title, color = c.ink) },
            text = {
                Text(
                    "It leaves the totals and balances, but stays in the activity log.",
                    style = TripType.body,
                    color = c.secondary,
                )
            },
            confirmButton = {
                SecondaryButton("Delete", color = c.owe, onClick = {
                    confirmDelete = false
                    onDelete()
                })
            },
            dismissButton = { QuietButton("Cancel", onClick = { confirmDelete = false }) },
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = TripType.label, color = Trip.colors.secondary, modifier = Modifier.weight(0.35f))
        Text(value, style = TripType.body, color = Trip.colors.ink, modifier = Modifier.weight(0.65f))
    }
}
