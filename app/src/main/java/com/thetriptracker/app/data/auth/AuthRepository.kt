package com.thetriptracker.app.data.auth

import android.app.Activity
import android.content.Intent
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await

/** The signed-in person, from their Google account. */
data class SignedInUser(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String?,
)

/** Result of the Drive check on app open. */
sealed interface DriveCheck {
    data object Granted : DriveCheck
    data class NeedsConsent(val access: DriveAccess.NeedsConsent) : DriveCheck

    /** Couldn't ask Google (usually offline). Not a reason to block someone mid-trip. */
    data object Unknown : DriveCheck
}

/** Google sign-in → Firebase Auth, plus the mandatory Drive permission (docs/drive-backup-and-restore.md). */
class AuthRepository(
    private val auth: FirebaseAuth,
    private val google: GoogleAuth,
) {
    val isConfigured: Boolean get() = google.isConfigured

    val user: Flow<SignedInUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toUser()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    val currentUser: SignedInUser? get() = auth.currentUser?.toUser()

    suspend fun signIn(activity: Activity) {
        val token = google.idToken(activity)
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
    }

    suspend fun checkDrive(): DriveCheck {
        val email = auth.currentUser?.email ?: return DriveCheck.Unknown
        return try {
            when (val access = google.driveAccess(email)) {
                DriveAccess.Granted -> DriveCheck.Granted
                is DriveAccess.NeedsConsent -> DriveCheck.NeedsConsent(access)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            DriveCheck.Unknown
        }
    }

    fun driveConsentGranted(data: Intent?): Boolean = google.consentGranted(data)

    suspend fun signOut() {
        auth.signOut()
        google.signOut()
    }

    private fun com.google.firebase.auth.FirebaseUser.toUser() = SignedInUser(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() } ?: email.orEmpty(),
        email = email.orEmpty(),
        photoUrl = photoUrl?.toString(),
    )
}
