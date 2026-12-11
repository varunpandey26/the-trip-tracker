package com.thetriptracker.app.data.auth

import android.accounts.Account
import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.tasks.await

/** The result of asking for Drive access. */
sealed interface DriveAccess {
    data object Granted : DriveAccess

    /** The user must approve in Google's screen first; launched from the Activity. */
    data class NeedsConsent(val intent: PendingIntent) : DriveAccess
}

class SignInCancelled : Exception("Sign-in was cancelled.")

/**
 * Google sign-in with Credential Manager and Drive access with the `drive.file` scope only
 * (Google's authorization API). Same design as thenummus. [webClientId] comes from
 * local.properties; blank means sign-in isn't set up in this build.
 */
class GoogleAuth(private val context: Context, private val webClientId: String) {

    val isConfigured: Boolean get() = webClientId.isNotBlank()

    /** Shows the Google account picker. Returns the Google ID token for Firebase Auth. */
    suspend fun idToken(activity: Activity): String {
        check(isConfigured) { "Google sign-in isn't set up in this build." }
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()
        val result = try {
            CredentialManager.create(activity).getCredential(activity, request)
        } catch (e: GetCredentialCancellationException) {
            throw SignInCancelled()
        } catch (e: GetCredentialException) {
            throw IllegalStateException("Couldn't sign in with Google. ${e.message.orEmpty()}".trim(), e)
        }
        val credential = result.credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return GoogleIdTokenCredential.createFrom(credential.data).idToken
        }
        throw IllegalStateException("Google sign-in returned an unexpected credential.")
    }

    /** Checks Drive access for [email]. Silent once approved; needs consent if denied or revoked. */
    suspend fun driveAccess(email: String): DriveAccess {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE)))
            .setAccount(Account(email, "com.google"))
            .build()
        val result = Identity.getAuthorizationClient(context).authorize(request).await()
        val pending = result.pendingIntent
        return if (result.hasResolution() && pending != null) DriveAccess.NeedsConsent(pending) else DriveAccess.Granted
    }

    /** True if the consent screen granted Drive access. */
    fun consentGranted(data: Intent?): Boolean = runCatching {
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
            .grantedScopes.contains(DRIVE_FILE)
    }.getOrDefault(false)

    suspend fun signOut() {
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }

    companion object {
        const val DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"
    }
}
