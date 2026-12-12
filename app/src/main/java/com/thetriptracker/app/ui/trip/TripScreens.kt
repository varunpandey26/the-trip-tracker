package com.thetriptracker.app.ui.trip

import com.thetriptracker.app.data.receipts.Receipts
import androidx.compose.ui.text.style.TextAlign
import com.thetriptracker.app.ui.components.Banner
import com.thetriptracker.app.ui.components.BannerKind
import com.thetriptracker.app.ui.components.PrimaryButton
import com.thetriptracker.app.ui.components.QuietButton
import com.thetriptracker.app.ui.components.SecondaryButton
import com.thetriptracker.app.ui.components.TripBottomSheet
import com.thetriptracker.app.ui.format.formatAgo
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.thetriptracker.app.data.auth.AuthRepository
import com.thetriptracker.app.data.expenses.ExpenseRepository
import com.thetriptracker.app.data.trips.TripRepository
import com.thetriptracker.app.data.trips.UserFacingException
import com.thetriptracker.app.domain.model.AuditEntry
import com.thetriptracker.app.domain.model.Categories
import com.thetriptracker.app.domain.model.Category
import com.thetriptracker.app.domain.model.MemberRole
import com.thetriptracker.app.domain.model.TripInfo
import com.thetriptracker.app.domain.model.TripCode
import com.thetriptracker.app.domain.model.TripExpense
import com.thetriptracker.app.domain.model.TripMember
import com.thetriptracker.app.domain.model.TripState
import com.thetriptracker.app.domain.model.TripSummary
import com.thetriptracker.app.domain.model.toMoney
import com.thetriptracker.app.ui.MembersRoute
import com.thetriptracker.app.ui.TripRoute
import com.thetriptracker.app.ui.components.Avatar
import com.thetriptracker.app.ui.components.Pill
import com.thetriptracker.app.ui.components.TripCard
import com.thetriptracker.app.ui.format.formatDay
import com.thetriptracker.app.ui.format.formatMoney
import com.thetriptracker.app.ui.screens.ScreenScaffold
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.data.network.ConnectivityMonitor
import com.thetriptracker.app.domain.model.OutboxEntry
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType
import com.thetriptracker.app.ui.trips.StatePill
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
/** The open trip, shared by the tab screens. Totals are computed here on the phone (instant, offline too). */
@HiltViewModel
class TripViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val trips: TripRepository,
    private val expenseRepository: ExpenseRepository,
    auth: AuthRepository,
    connectivity: ConnectivityMonitor,
    receipts: Receipts,
) : ViewModel() {
    val tripId: String = savedState.toRoute<TripRoute>().tripId
    /** Expenses whose receipt photo is still uploading from this phone. */
    val uploadingReceipts: StateFlow<Set<String>> =
        receipts.uploading().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
    val online: StateFlow<Boolean> = connectivity.online
    val myUid: String? = auth.currentUser?.uid
    private fun <T> Flow<T>.state(initial: T) = stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val trip: StateFlow<TripInfo?> = trips.trip(tripId).state(null)
    val members: StateFlow<List<TripMember>> = trips.members(tripId).state(emptyList())
    val expenses: StateFlow<List<TripExpense>?> = expenseRepository.expenses(tripId).state(null)
    val categories: StateFlow<List<Category>> =
        expenseRepository.customCategories(tripId).map { Categories.all(it) }.state(Categories.DEFAULTS)

    /** Read only while the Activity screen is open (docs/data-model.md, read-cost rules). */
    val activity: StateFlow<List<AuditEntry>?> = expenseRepository.auditLog(tripId).state(null)

    /** My changes the server refused; they stay until dismissed (docs/offline-and-sync.md). */
    val rejected: StateFlow<List<OutboxEntry>> =
        expenseRepository.outbox(tripId).map { list -> list.filter { it.rejected } }.state(emptyList())

    fun dismissRejected(entry: OutboxEntry) = expenseRepository.dismissRejected(tripId, entry)

    /** My changes the server hasn't confirmed yet ("2 waiting to sync"). */
    val pendingCount: StateFlow<Int> = expenses.map { list -> list.orEmpty().count { it.pending } }.state(0)

    val summary: StateFlow<TripSummary?> = combine(trip, members, expenses) { t, m, e ->
        if (t == null) null else TripSummary.of(t.budgetMinor, m.map { it.toMoney() }, e.orEmpty())
    }.state(null)

    init {
        // Report my waiting count for the admin's end-trip gate whenever it changes while online.
        val uid = myUid
        if (uid != null) {
            viewModelScope.launch {
                combine(online, pendingCount, trip) { o, p, t -> Triple(o, p, t?.state) }
                    .debounce(2_000)
                    .distinctUntilChanged()
                    .collect { (o, p, state) ->
                        if (o && (state == TripState.ACTIVE || state == TripState.CLOSING)) trips.reportSync(tripId, uid, p)
                    }
            }
        }
    }
}

internal fun shareCode(context: Context, trip: TripInfo) {
    val text = "Join \"${trip.name}\" on The Trip Tracker with the code ${TripCode.format(trip.code)}."
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Share the trip code"))
}

data class MembersUi(val busy: Boolean = false, val error: String? = null, val endSheetOpen: Boolean = false)

@HiltViewModel
class MembersViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val trips: TripRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val tripId = savedState.toRoute<MembersRoute>().tripId
    val myUid: String? = auth.currentUser?.uid
    val trip: StateFlow<TripInfo?> = trips.trip(tripId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val members: StateFlow<List<TripMember>> =
        trips.members(tripId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _ui = MutableStateFlow(MembersUi())
    val ui: StateFlow<MembersUi> = _ui.asStateFlow()

    fun setJoining(open: Boolean) = run { trips.setJoining(tripId, open) }

    fun openEndSheet() = _ui.update { it.copy(endSheetOpen = true, error = null) }

    fun closeEndSheet() = _ui.update { it.copy(endSheetOpen = false) }

    fun endTrip() = run {
        trips.endTrip(tripId)
        _ui.update { it.copy(endSheetOpen = false) }
    }

    private fun run(action: suspend () -> Unit) {
        if (_ui.value.busy) return
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, error = null) }
            try {
                action()
                _ui.update { it.copy(busy = false) }
            } catch (e: UserFacingException) {
                _ui.update { it.copy(busy = false, error = e.message) }
            }
        }
    }
}

/** Members (ui-screens.md). Backup status, location flags and admin actions arrive in later phases. */
@Composable
fun MembersScreen(onBack: () -> Unit, viewModel: MembersViewModel = hiltViewModel()) {
    val trip by viewModel.trip.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val current = members.filterNot { it.removed }
    val removed = members.filter { it.removed }
    val c = Trip.colors

    ScreenScaffold(title = "Members · ${current.size}", onBack = onBack) {
        val t = trip ?: return@ScreenScaffold
        TripCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Trip code", style = TripType.label, color = c.secondary)
                    Text(TripCode.format(t.code), style = TripType.amount, color = c.ink)
                }
                if (t.adminUid == viewModel.myUid && t.state == TripState.ACTIVE) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Joining", style = TripType.small, color = c.secondary)
                        Switch(
                            checked = t.joiningOpen,
                            onCheckedChange = viewModel::setJoining,
                            enabled = !ui.busy,
                            colors = SwitchDefaults.colors(checkedTrackColor = c.primary, checkedThumbColor = c.onPrimary),
                        )
                    }
                }
            }
            ui.error?.let { Text(it, style = TripType.label, color = c.owe) }
        }
        TripCard(Modifier.fillMaxWidth()) {
            current.forEachIndexed { i, m ->
                if (i > 0) HorizontalDivider(color = c.hairline, modifier = Modifier.padding(vertical = Space.s))
                MemberRow(m, isMe = m.uid == viewModel.myUid)
            }
        }
        if (removed.isNotEmpty()) {
            Text("Removed", style = TripType.label, color = c.secondary)
            TripCard(Modifier.fillMaxWidth()) {
                removed.forEach { MemberRow(it, isMe = it.uid == viewModel.myUid) }
            }
        }
        if (t.adminUid == viewModel.myUid && t.state == TripState.ACTIVE) {
            SecondaryButton("End trip", onClick = viewModel::openEndSheet, modifier = Modifier.fillMaxWidth(), color = c.owe)
            Text(
                "Ending stops all expense changes. Settling up still works.",
                style = TripType.small,
                color = c.secondary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }

    val t = trip
    if (t != null && ui.endSheetOpen && t.state == TripState.ACTIVE) {
        EndTripSheet(
            members = current,
            myUid = viewModel.myUid,
            busy = ui.busy,
            error = ui.error,
            onEnd = viewModel::endTrip,
            onDismiss = viewModel::closeEndSheet,
        )
    }
}

/**
 * The end-trip sync gate (docs/trip-lifecycle.md, "Ending a trip"; ui-screens.md). Each phone
 * reports how many changes it still has waiting; a phone that is offline now can only be judged
 * by when it last reported, so that time is shown too.
 */
@Composable
private fun EndTripSheet(
    members: List<TripMember>,
    myUid: String?,
    busy: Boolean,
    error: String?,
    onEnd: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Trip.colors
    val now = System.currentTimeMillis()
    val waiting = members.filter { (it.syncPending ?: 0) > 0 }
    TripBottomSheet(onDismiss = onDismiss) {
        Text("End the trip?", style = TripType.sheetTitle, color = c.ink)
        Text(
            "Nobody can add, edit or delete expenses after this. Settling up still works.",
            style = TripType.body,
            color = c.secondary,
        )
        TripCard(Modifier.fillMaxWidth()) {
            members.forEachIndexed { i, m ->
                if (i > 0) HorizontalDivider(color = c.hairline, modifier = Modifier.padding(vertical = Space.s))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    Avatar(m.displayName, size = 32.dp, highlighted = m.uid == myUid)
                    Column(Modifier.weight(1f)) {
                        Text(m.nickname.ifBlank { m.displayName }, style = TripType.bodyStrong, color = c.ink)
                        Text(syncLine(m, now), style = TripType.small, color = c.secondary)
                    }
                    val pending = m.syncPending ?: 0
                    if (pending > 0) {
                        Icon(TripIcons.CloudOff, contentDescription = null, tint = c.warning, modifier = Modifier.size(18.dp))
                    } else if (m.syncPending != null) {
                        Icon(TripIcons.Check, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        if (waiting.isNotEmpty()) {
            Banner(
                "Entries still waiting on a phone are refused if you end the trip now.",
                BannerKind.WARNING,
            )
        } else {
            Text(
                "A phone that is offline right now may still hold entries. Check the times above.",
                style = TripType.small,
                color = c.secondary,
            )
        }
        error?.let { Text(it, style = TripType.label, color = c.owe) }
        if (waiting.isNotEmpty()) {
            val names = waiting.joinToString(" and ") { it.nickname.ifBlank { it.displayName.substringBefore(' ') } }
            PrimaryButton("Wait for $names", onClick = onDismiss, modifier = Modifier.fillMaxWidth(), enabled = !busy)
            SecondaryButton("End anyway", onClick = onEnd, modifier = Modifier.fillMaxWidth(), color = c.owe)
        } else {
            PrimaryButton(if (busy) "Ending…" else "End trip", onClick = onEnd, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        }
        QuietButton("Cancel", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

/** "Synced · 5 min ago", "2 entries waiting · 1 h ago", or "Hasn't reported yet". */
internal fun syncLine(m: TripMember, now: Long): String {
    val pending = m.syncPending ?: return "Hasn't reported yet"
    val state = when (pending) {
        0 -> "Synced"
        1 -> "1 entry waiting"
        else -> "$pending entries waiting"
    }
    return m.syncReportedAt?.let { "$state · ${formatAgo(it, now)}" } ?: state
}

@Composable
private fun MemberRow(m: TripMember, isMe: Boolean) {
    val c = Trip.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        Avatar(m.displayName, highlighted = isMe)
        Column(Modifier.weight(1f)) {
            val nickname = if (m.nickname.isNotBlank()) " \"${m.nickname}\"" else ""
            val you = if (isMe) " (you)" else ""
            Text("${m.displayName}$nickname$you", style = TripType.bodyStrong, color = c.ink)
            m.joinedAt?.let { Text("Joined ${formatDay(it)}", style = TripType.small, color = c.secondary) }
        }
        if (m.role == MemberRole.ADMIN) Pill("Admin", c.primary.copy(alpha = 0.16f), c.primary)
    }
}

