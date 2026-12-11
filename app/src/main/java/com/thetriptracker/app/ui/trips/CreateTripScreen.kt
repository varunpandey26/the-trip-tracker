package com.thetriptracker.app.ui.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.thetriptracker.app.data.trips.TripRepository
import com.thetriptracker.app.data.trips.UserFacingException
import com.thetriptracker.app.domain.money.MinorUnits
import com.thetriptracker.app.ui.components.PrimaryButton
import com.thetriptracker.app.ui.components.TripCard
import com.thetriptracker.app.ui.components.TripTextField
import com.thetriptracker.app.ui.format.currencyName
import com.thetriptracker.app.ui.format.regionCurrency
import com.thetriptracker.app.ui.screens.ScreenScaffold
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreateTripUi(
    val name: String = "",
    val budget: String = "",
    val currency: String = regionCurrency(),
    val busy: Boolean = false,
    val error: String? = null,
    val createdTripId: String? = null,
)

@HiltViewModel
class CreateTripViewModel @Inject constructor(private val trips: TripRepository) : ViewModel() {
    private val _ui = MutableStateFlow(CreateTripUi())
    val ui: StateFlow<CreateTripUi> = _ui.asStateFlow()

    fun onName(text: String) = _ui.update { it.copy(name = text.take(60), error = null) }
    fun onBudget(text: String) = _ui.update { it.copy(budget = text.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }, error = null) }

    fun create() {
        val state = _ui.value
        if (state.busy) return
        val budget = MinorUnits.parse(state.budget, MinorUnits.decimalsFor(state.currency))
        val error = when {
            state.name.isBlank() -> "Give the trip a name."
            budget == null || budget <= 0 -> "Enter an estimated budget."
            else -> null
        }
        if (error != null || budget == null) {
            _ui.update { it.copy(error = error) }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, error = null) }
            try {
                val created = trips.createTrip(state.name.trim(), budget, state.currency)
                _ui.update { it.copy(busy = false, createdTripId = created.tripId) }
            } catch (e: UserFacingException) {
                _ui.update { it.copy(busy = false, error = e.message) }
            }
        }
    }
}

/** Create trip (ui-screens.md): name and estimated budget only; currency from the region, read-only. */
@Composable
fun CreateTripScreen(onBack: () -> Unit, onCreated: (String) -> Unit, viewModel: CreateTripViewModel = hiltViewModel()) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    LaunchedEffect(ui.createdTripId) { ui.createdTripId?.let(onCreated) }
    val c = Trip.colors

    ScreenScaffold(title = "Create trip", onBack = onBack) {
        TripTextField(
            value = ui.name,
            onValueChange = viewModel::onName,
            label = "Trip name",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        )
        TripTextField(
            value = ui.budget,
            onValueChange = viewModel::onBudget,
            label = "Estimated budget",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            supportingText = "Only an estimate. Spending is never blocked.",
        )
        TripCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Text("Currency", style = TripType.label, color = c.secondary, modifier = Modifier.weight(1f))
                Text("${ui.currency} · ${currencyName(ui.currency)}", style = TripType.body, color = c.ink)
                Icon(TripIcons.Lock, contentDescription = "Can't be changed", tint = c.muted, modifier = Modifier.size(16.dp))
            }
            Text("From your region. Everyone in the trip uses it.", style = TripType.small, color = c.muted)
        }
        Text(
            "You will get a 6-character code to share. You'll be the admin.",
            style = TripType.body,
            color = c.secondary,
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        color = c.hairline,
                        cornerRadius = CornerRadius(12.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                    )
                }
                .padding(Space.m),
        )
        ui.error?.let { Text(it, style = TripType.label, color = c.owe) }
        PrimaryButton(if (ui.busy) "Creating…" else "Create trip", onClick = viewModel::create, enabled = !ui.busy, modifier = Modifier.fillMaxWidth())
    }
}
