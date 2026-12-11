package com.thetriptracker.app.ui.session

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thetriptracker.app.data.auth.AuthRepository
import com.thetriptracker.app.data.auth.DriveCheck
import com.thetriptracker.app.data.auth.SignInCancelled
import com.thetriptracker.app.data.auth.SignedInUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Where the app stands before any trip screen: signed in, and Drive allowed. */
sealed interface Session {
    data object Loading : Session
    data object SignedOut : Session

    /** Drive access was denied or later revoked: the app is blocked until it is granted (product rule). */
    data class NeedsDrive(val user: SignedInUser, val consent: PendingIntent) : Session
    data class Ready(val user: SignedInUser) : Session
}

data class SessionUi(
    val session: Session = Session.Loading,
    val busy: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class SessionViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {

    private val _ui = MutableStateFlow(SessionUi())
    val ui: StateFlow<SessionUi> = _ui.asStateFlow()

    val isConfigured: Boolean get() = auth.isConfigured

    init {
        viewModelScope.launch {
            auth.user.collect { user ->
                if (user == null) {
                    _ui.update { it.copy(session = Session.SignedOut) }
                } else {
                    // Checked on every app open; a revoked permission blocks until granted again.
                    _ui.update { if (it.session is Session.Ready) it else it.copy(session = Session.Loading) }
                    checkDrive(user)
                }
            }
        }
    }

    fun signIn(activity: Activity) {
        if (_ui.value.busy) return
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, error = null) }
            try {
                auth.signIn(activity)
            } catch (e: SignInCancelled) {
                // The person closed the picker: nothing to say.
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _ui.update { it.copy(error = e.message ?: "Couldn't sign in. Try again.") }
            } finally {
                _ui.update { it.copy(busy = false) }
            }
        }
    }

    /** Called with the result of Google's Drive consent screen. */
    fun onDriveConsent(data: Intent?) {
        val user = (ui.value.session as? Session.NeedsDrive)?.user ?: return
        if (auth.driveConsentGranted(data)) {
            _ui.update { it.copy(session = Session.Ready(user), error = null) }
        } else {
            _ui.update { it.copy(error = "The app needs Drive access to keep a copy of your trips.") }
            viewModelScope.launch { checkDrive(user) }
        }
    }

    fun signOut() {
        viewModelScope.launch { auth.signOut() }
    }

    private suspend fun checkDrive(user: SignedInUser) {
        val session = when (val check = auth.checkDrive()) {
            DriveCheck.Granted, DriveCheck.Unknown -> Session.Ready(user)
            is DriveCheck.NeedsConsent -> Session.NeedsDrive(user, check.access.intent)
        }
        _ui.update { it.copy(session = session) }
    }
}
