package com.thetriptracker.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.thetriptracker.app.data.auth.AuthRepository
import com.thetriptracker.app.data.device.DeviceSettings
import com.thetriptracker.app.data.trips.TripRepository
import com.thetriptracker.app.data.trips.UserFacingException
import com.thetriptracker.app.ui.components.SecondaryButton
import com.thetriptracker.app.ui.components.TripTextField
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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

data class NicknameUi(val draft: String? = null, val busy: Boolean = false, val message: String? = null, val failed: Boolean = false)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val device: DeviceSettings,
    private val auth: AuthRepository,
    private val trips: TripRepository,
) : ViewModel() {
    val state = device.state
    val user = auth.currentUser

    /** The saved nickname, live from users/{uid}. Null while loading. */
    val nickname: StateFlow<String?> = (user?.let { trips.nickname(it.uid) } ?: flowOf(""))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _nicknameUi = MutableStateFlow(NicknameUi())
    val nicknameUi: StateFlow<NicknameUi> = _nicknameUi.asStateFlow()

    fun onNickname(text: String) = _nicknameUi.update { it.copy(draft = text.take(30), message = null) }

    fun saveNickname() {
        val draft = _nicknameUi.value.draft ?: return
        viewModelScope.launch {
            _nicknameUi.update { it.copy(busy = true, message = null) }
            _nicknameUi.value = try {
                trips.setNickname(draft.trim())
                NicknameUi(message = "Saved. Everyone in your trips sees it.")
            } catch (e: UserFacingException) {
                _nicknameUi.value.copy(busy = false, message = e.message, failed = true)
            }
        }
    }

    fun signOut() {
        viewModelScope.launch { auth.signOut() }
    }

    fun setTheme(theme: ThemeChoice) {
        viewModelScope.launch { device.setTheme(theme) }
    }
}

/** Settings (ui-screens.md). Drive, notifications and updates arrive in later phases. */
@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val nickname by viewModel.nickname.collectAsStateWithLifecycle()
    val nicknameUi by viewModel.nicknameUi.collectAsStateWithLifecycle()
    ScreenScaffold(title = "Settings", onBack = onBack) {
        viewModel.user?.let { user ->
            Text("Profile", style = TripType.label, color = Trip.colors.secondary)
            TripCard(Modifier.fillMaxWidth()) {
                Text(user.displayName, style = TripType.title, color = Trip.colors.ink)
                Text(user.email, style = TripType.small, color = Trip.colors.secondary)
                Text("Your name comes from your Google account.", style = TripType.small, color = Trip.colors.muted)
                val draft = nicknameUi.draft ?: nickname.orEmpty()
                TripTextField(
                    value = draft,
                    onValueChange = viewModel::onNickname,
                    label = "Nickname",
                    enabled = nickname != null && !nicknameUi.busy,
                    supportingText = "Optional. One nickname for all your trips.",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    modifier = Modifier.padding(top = Space.s),
                )
                nicknameUi.message?.let {
                    Text(it, style = TripType.small, color = if (nicknameUi.failed) Trip.colors.owe else Trip.colors.owed)
                }
                if (nicknameUi.draft != null && nicknameUi.draft?.trim() != nickname) {
                    SecondaryButton(if (nicknameUi.busy) "Saving…" else "Save nickname", onClick = viewModel::saveNickname, modifier = Modifier.padding(top = Space.s))
                }
            }
        }
        Text("Appearance", style = TripType.label, color = Trip.colors.secondary)
        TripCard(Modifier.fillMaxWidth().selectableGroup()) {
            ThemeRow("Use phone setting", ThemeChoice.SYSTEM, state.theme, viewModel::setTheme)
            ThemeRow("Light", ThemeChoice.LIGHT, state.theme, viewModel::setTheme)
            ThemeRow("Dark", ThemeChoice.DARK, state.theme, viewModel::setTheme)
        }
        TextButton(onClick = viewModel::signOut, modifier = Modifier.fillMaxWidth()) {
            Text("Sign out", style = TripType.button, color = Trip.colors.owe)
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
