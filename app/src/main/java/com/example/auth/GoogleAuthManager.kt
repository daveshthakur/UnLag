package com.example.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Manages Google Sign-In and Sign-Out via Jetpack Credential Manager + Firebase Authentication.
 * Resolves the Web Client ID strictly from `R.string.default_web_client_id`.
 */
object GoogleAuthManager {

    private const val TAG = "Auth"

    fun currentUserOrNull(): FirebaseUser? {
        return try {
            Firebase.auth.currentUser
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Silent returning-user sign-in attempt using `GetGoogleIdOption` (filterByAuthorizedAccounts = true).
     * Never shows an error banner on cancellation or absence of cached credentials.
     */
    suspend fun attemptAutoSignIn(activityContext: Context): FirebaseUser? {
        currentUserOrNull()?.let { return it }
        val webClientId = resolveWebClientId(activityContext) ?: return null
        val credentialManager = CredentialManager.create(activityContext)

        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(true)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val response = credentialManager.getCredential(activityContext, request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
                authResult.user
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            null
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Auto sign-in dismissed by user", e)
            null
        } catch (e: Exception) {
            Log.w(TAG, "Auto sign-in skipped: ${e.message}")
            null
        }
    }

    /**
     * Interactive Google Sign-In / Sign-Up triggered by the "Continue with Google" button.
     * Uses `GetSignInWithGoogleOption` in its own single-option request.
     * Returns:
     * - `SignInOutcome.Success(user)` on authentication
     * - `SignInOutcome.Cancelled` if the user dismissed the sheet (no error shown)
     * - `SignInOutcome.Failure(message)` on recoverable sign-in errors
     */
    suspend fun signInWithGoogle(activityContext: Context): SignInOutcome {
        val webClientId = resolveWebClientId(activityContext)
            ?: return SignInOutcome.Failure("Google Sign-In is not configured for this build.")

        val credentialManager = CredentialManager.create(activityContext)
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val response = credentialManager.getCredential(activityContext, request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val tokenCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(tokenCred.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                if (user != null) {
                    SignInOutcome.Success(user)
                } else {
                    SignInOutcome.Failure("Sign-in succeeded without a user session. Please retry.")
                }
            } else {
                SignInOutcome.Failure("Unsupported credential returned. Please try again.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google sign-in cancelled by user", e)
            SignInOutcome.Cancelled
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Google Credential Manager error: ${e.type} - ${e.message}", e)
            SignInOutcome.Failure(
                e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: "Google Sign-In couldn't complete. Check your Play Services connection and retry."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Google sign-in failed", e)
            SignInOutcome.Failure(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Sign-in failed. Check your internet connection and tap retry."
            )
        }
    }

    /**
     * Safe sign-out wrapped in NonCancellable: detaches active Firestore listeners first,
     * clears Credential Manager state, and signs out of Firebase Authentication.
     */
    suspend fun signOut(
        context: Context,
        onBeforeSignOut: () -> Unit = {}
    ) {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
            } catch (e: Exception) {
                Log.w(TAG, "Listener cleanup warning before sign-out", e)
            }
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "ClearCredentialState warning", e)
            }
            try {
                Firebase.auth.signOut()
            } catch (e: Exception) {
                Log.e(TAG, "Firebase signOut error", e)
            }
        }
    }

    private fun resolveWebClientId(context: Context): String? {
        return try {
            context.getString(R.string.default_web_client_id).takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.e(TAG, "Missing R.string.default_web_client_id", e)
            null
        }
    }
}

sealed interface SignInOutcome {
    data class Success(val user: FirebaseUser) : SignInOutcome
    data object Cancelled : SignInOutcome
    data class Failure(val message: String) : SignInOutcome
}
