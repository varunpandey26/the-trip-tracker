package com.thetriptracker.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.thetriptracker.app.data.device.DeviceSettings
import com.thetriptracker.app.domain.model.ThemeChoice
import com.thetriptracker.app.ui.components.TripCard
import com.thetriptracker.app.ui.screens.ScreenScaffold
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(private val device: DeviceSettings) : ViewModel() {
    val state = device.state

    fun setTheme(theme: ThemeChoice) {
        viewModelScope.launch { device.setTheme(theme) }
    }
}

/** Settings (ui-screens.md). Only Appearance exists so far; account, Drive and notifications come later. */
@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ScreenScaffold(title = "Settings", onBack = onBack) {
        Text("Appearance", style = TripType.label, color = Trip.colors.secondary)
        TripCard(Modifier.fillMaxWidth().selectableGroup()) {
            ThemeRow("Use phone setting", ThemeChoice.SYSTEM, state.theme, viewModel::setTheme)
            ThemeRow("Light", ThemeChoice.LIGHT, state.theme, viewModel::setTheme)
            ThemeRow("Dark", ThemeChoice.DARK, state.theme, viewModel::setTheme)
        }
    }
}

@Composable
private fun ThemeRow(label: String, choice: ThemeChoice, current: ThemeChoice, onPick: (ThemeChoice) -> Unit) {
    val picked = choice == current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.RadioButton) { onPick(choice) }
            .semantics { selected = picked },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Text(label, style = TripType.body, color = Trip.colors.ink, modifier = Modifier.weight(1f))
        if (picked) Icon(TripIcons.Check, contentDescription = null, tint = Trip.colors.primary, modifier = Modifier.size(20.dp))
    }
}
