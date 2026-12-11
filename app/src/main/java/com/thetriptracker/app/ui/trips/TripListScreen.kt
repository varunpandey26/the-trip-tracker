package com.thetriptracker.app.ui.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.thetriptracker.app.data.auth.AuthRepository
import com.thetriptracker.app.data.trips.TripRepository
import com.thetriptracker.app.data.trips.UserFacingException
import com.thetriptracker.app.domain.model.TripInfo
import com.thetriptracker.app.domain.model.TripCode
import com.thetriptracker.app.domain.model.TripState
import com.thetriptracker.app.ui.components.EmptyState
import com.thetriptracker.app.ui.components.Pill
import com.thetriptracker.app.ui.components.PrimaryButton
import com.thetriptracker.app.ui.components.SecondaryButton
import com.thetriptracker.app.ui.components.TripBottomSheet
import com.thetriptracker.app.ui.components.TripCard
import com.thetriptracker.app.ui.components.TripTextField
import com.thetriptracker.app.ui.format.formatDay
import com.thetriptracker.app.ui.format.formatMoney
import com.thetriptracker.app.ui.screens.ScreenScaffold
import com.thetriptracker.app.ui.theme.Shapes
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class JoinUi(val code: String = "", val busy: Boolean = false, val error: String? = null, val joinedTripId: String? = null)

@HiltViewModel
class TripListViewModel @Inject constructor(
    private val trips: TripRepository,
    auth: AuthRepository,
) : ViewModel() {

    /** Null while the first snapshot loads. */
    val myTrips: StateFlow<List<TripInfo>?> =
        (auth.currentUser?.let { trips.myTrips(it.uid) } ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _join = MutableStateFlow(JoinUi())
    val join: StateFlow<JoinUi> = _join.asStateFlow()

    fun onCodeChange(text: String) = _join.update { it.copy(code = TripCode.typing(text), error = null) }

    fun join() {
        val state = _join.value
        if (state.busy) return
        if (TripCode.normalize(state.code) == null) {
            _join.update { it.copy(error = "Enter the 6-character code.") }
            return
        }
        viewModelScope.launch {
            _join.update { it.copy(busy = true, error = null) }
            try {
                val tripId = trips.joinTrip(state.code)
                _join.value = JoinUi(joinedTripId = tripId)
            } catch (e: UserFacingException) {
                _join.update { it.copy(busy = false, error = e.message) }
            }
        }
    }

    fun resetJoin() {
        _join.value = JoinUi()
    }
}

/** Home after sign-in (ui-screens.md, "Trip list"). */
@Composable
fun TripListScreen(
    onCreate: () -> Unit,
    onOpenTrip: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: TripListViewModel = hiltViewModel(),
) {
    val trips by viewModel.myTrips.collectAsStateWithLifecycle()
    val join by viewModel.join.collectAsStateWithLifecycle()
    var joining by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(join.joinedTripId) {
        join.joinedTripId?.let {
            joining = false
            viewModel.resetJoin()
            onOpenTrip(it)
        }
    }

    ScreenScaffold(
        title = "Your trips",
        action = {
            IconButton(onClick = onOpenSettings) {
                Icon(TripIcons.Settings, contentDescription = "Settings", tint = Trip.colors.ink)
            }
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            PrimaryButton("Create trip", onClick = onCreate, modifier = Modifier.weight(1f))
            SecondaryButton("Join trip", onClick = { joining = true }, modifier = Modifier.weight(1f))
        }
        val list = trips
        when {
            list == null -> Box(Modifier.fillMaxWidth().padding(Space.xl), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Trip.colors.primary)
            }
            list.isEmpty() -> EmptyState("Start your first trip", "Create one, or join with the code from a friend.")
            else -> {
                Section("Active", list.filter { it.state == TripState.ACTIVE }, onOpenTrip)
                Section("Closing", list.filter { it.state == TripState.CLOSING }, onOpenTrip)
                Section("Closed", list.filter { it.state == TripState.CLOSED }, onOpenTrip)
            }
        }
    }

    if (joining) {
        TripBottomSheet(onDismiss = { joining = false; viewModel.resetJoin() }) {
            Text("Join a trip", style = TripType.screenTitle, color = Trip.colors.ink)
            Text("Ask the trip creator for the 6-character code.", style = TripType.body, color = Trip.colors.secondary)
            TripTextField(
                value = join.code,
                onValueChange = viewModel::onCodeChange,
                label = "Trip code",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { viewModel.join() }),
            )
            join.error?.let { Text(it, style = TripType.label, color = Trip.colors.owe) }
            PrimaryButton(if (join.busy) "Joining…" else "Join trip", onClick = viewModel::join, enabled = !join.busy, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Section(title: String, trips: List<TripInfo>, onOpen: (String) -> Unit) {
    if (trips.isEmpty()) return
    Text(title, style = TripType.label, color = Trip.colors.secondary)
    trips.forEach { TripRow(it, onClick = { onOpen(it.id) }) }
}

@Composable
private fun TripRow(trip: TripInfo, onClick: () -> Unit) {
    val c = Trip.colors
    TripCard(Modifier.fillMaxWidth().clip(Shapes.card).clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth()) {
            if (trip.state == TripState.ACTIVE) {
                // Teal left accent on active trips.
                Box(Modifier.width(3.dp).height(44.dp).background(c.primary, Shapes.pill))
                Spacer(Modifier.width(Space.m))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(trip.name, style = TripType.title, color = c.ink, modifier = Modifier.weight(1f))
                    StatePill(trip.state)
                }
                val started = trip.createdAt?.let { " · Started ${formatDay(it)}" }.orEmpty()
                val people = if (trip.memberCount == 1) "1 member" else "${trip.memberCount} members"
                Text("$people$started", style = TripType.small, color = c.secondary)
                Text("Budget ${formatMoney(trip.budgetMinor, trip.currency)}", style = TripType.money, color = c.ink)
            }
        }
    }
}

@Composable
fun StatePill(state: TripState) {
    val c = Trip.colors
    when (state) {
        TripState.ACTIVE -> Pill("Active", c.primary.copy(alpha = 0.16f), c.primary)
        TripState.CLOSING -> Pill("Closing", c.warning.copy(alpha = 0.18f), c.warning)
        TripState.CLOSED -> Pill("Closed", c.hairline, c.secondary)
    }
}
