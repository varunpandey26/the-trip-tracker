package com.thetriptracker.app.ui.trip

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
import com.thetriptracker.app.data.trips.TripRepository
import com.thetriptracker.app.data.trips.UserFacingException
import com.thetriptracker.app.domain.model.MemberRole
import com.thetriptracker.app.domain.model.TripInfo
import com.thetriptracker.app.domain.model.TripCode
import com.thetriptracker.app.domain.model.TripMember
import com.thetriptracker.app.domain.model.TripState
import com.thetriptracker.app.ui.MembersRoute
import com.thetriptracker.app.ui.TripRoute
import com.thetriptracker.app.ui.components.EmptyState
import com.thetriptracker.app.ui.components.Pill
import com.thetriptracker.app.ui.components.TripCard
import com.thetriptracker.app.ui.format.formatDay
import com.thetriptracker.app.ui.format.formatMoney
import com.thetriptracker.app.ui.screens.ScreenScaffold
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType
import com.thetriptracker.app.ui.trips.StatePill
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The open trip, shared by the tab screens. */
@HiltViewModel
class TripViewModel @Inject constructor(savedState: SavedStateHandle, trips: TripRepository) : ViewModel() {
    val tripId: String = savedState.toRoute<TripRoute>().tripId
    val trip: StateFlow<TripInfo?> = trips.trip(tripId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** Dashboard for Phase 2: the trip header with its code. Totals and expenses arrive in Phase 3. */
@Composable
fun TripDashboard(trip: TripInfo?, onBack: () -> Unit, onMembers: () -> Unit) {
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
        if (trip == null) return@ScreenScaffold
        val c = Trip.colors
        TripCard(Modifier.fillMaxWidth(), color = c.totalCard) {
            Text("Total spent", style = TripType.label, color = c.onTotalCard.copy(alpha = 0.75f))
            Text(formatMoney(0, trip.currency), style = TripType.amountLarge, color = c.onTotalCard)
            Spacer(Modifier.height(Space.s))
            LinearProgressIndicator(
                progress = { 0f },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = c.primary,
                trackColor = c.onTotalCard.copy(alpha = 0.14f),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(Space.s))
            val people = if (trip.memberCount == 1) "1 member" else "${trip.memberCount} members"
            Text("0% of ${formatMoney(trip.budgetMinor, trip.currency)} · $people", style = TripType.small, color = c.onTotalCard.copy(alpha = 0.75f))
        }
        CodeCard(trip, onShare = { shareCode(context, trip) })
        EmptyState("No expenses yet", "Adding expenses arrives in the next update.")
    }
}

@Composable
private fun CodeCard(trip: TripInfo, onShare: () -> Unit) {
    val c = Trip.colors
    TripCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text("Trip code", style = TripType.label, color = c.secondary)
                    StatePill(trip.state)
                }
                Text(TripCode.format(trip.code), style = TripType.amount, color = c.ink)
                if (!trip.joiningOpen && trip.state == TripState.ACTIVE) {
                    Text("Joining is off", style = TripType.small, color = c.warning)
                }
            }
            IconButton(onClick = onShare) {
                Icon(TripIcons.Share, contentDescription = "Share the code", tint = c.primary)
            }
        }
    }
}

private fun shareCode(context: Context, trip: TripInfo) {
    val text = "Join \"${trip.name}\" on The Trip Tracker with the code ${TripCode.format(trip.code)}."
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Share the trip code"))
}

data class MembersUi(val busy: Boolean = false, val error: String? = null)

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

    fun setJoining(open: Boolean) {
        if (_ui.value.busy) return
        viewModelScope.launch {
            _ui.value = MembersUi(busy = true)
            _ui.value = try {
                trips.setJoining(tripId, open)
                MembersUi()
            } catch (e: UserFacingException) {
                MembersUi(error = e.message)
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
    }
}

@Composable
private fun MemberRow(m: TripMember, isMe: Boolean) {
    val c = Trip.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        Box(Modifier.size(40.dp).background(c.primary.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) {
            Text(initials(m.displayName), style = TripType.label, color = c.primary)
        }
        Column(Modifier.weight(1f)) {
            val nickname = if (m.nickname.isNotBlank()) " \"${m.nickname}\"" else ""
            val you = if (isMe) " (you)" else ""
            Text("${m.displayName}$nickname$you", style = TripType.bodyStrong, color = c.ink)
            m.joinedAt?.let { Text("Joined ${formatDay(it)}", style = TripType.small, color = c.secondary) }
        }
        if (m.role == MemberRole.ADMIN) Pill("Admin", c.primary.copy(alpha = 0.16f), c.primary)
    }
}

private fun initials(name: String): String =
    name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

