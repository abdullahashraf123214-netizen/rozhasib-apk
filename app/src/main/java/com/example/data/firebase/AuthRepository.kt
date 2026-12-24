package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface AuthAttemptResult {
    data class Success(val user: FirebaseUser) : AuthAttemptResult
    data object Cancelled : AuthAttemptResult
    data class Error(val message: String) : AuthAttemptResult
}

object AuthRepository {
    private const val TAG = "Auth"

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /**
     * Silent auto sign-in exclusively for startup when already authorized.
     * Uses one credential option (GetGoogleIdOption) per GetCredentialRequest.
     */
    suspend fun attemptAutoSignIn(context: Context): AuthAttemptResult {
        val current = Firebase.auth.currentUser
        if (current != null) return AuthAttemptResult.Success(current)

        val activity = context.findActivity() ?: return AuthAttemptResult.Cancelled
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return AuthAttemptResult.Cancelled
        }

        val credentialManager = CredentialManager.create(activity)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                    .await()
                val user = authResult.user
                    ?: return AuthAttemptResult.Error("Unable to retrieve Google account.")
                AuthAttemptResult.Success(user)
            } else {
                AuthAttemptResult.Cancelled
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            AuthAttemptResult.Cancelled
        }
    }

    /**
     * Interactive Google Sign-In via Jetpack Credential Manager.
     * Uses strictly GetSignInWithGoogleOption (one option per request for API 36 stability).
     */
    suspend fun signInWithGoogle(context: Context): AuthAttemptResult {
        val activity = context.findActivity()
            ?: return AuthAttemptResult.Error("Unable to launch Google Sign-In without an Activity context.")
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return AuthAttemptResult.Error("Google Sign-In configuration missing.")
        }

        val credentialManager = CredentialManager.create(activity)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                    .await()
                val user = authResult.user
                    ?: return AuthAttemptResult.Error("Google Sign-In succeeded but user was missing.")
                AuthAttemptResult.Success(user)
            } else {
                AuthAttemptResult.Error("Unexpected credential type received.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            AuthAttemptResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            AuthAttemptResult.Error(e.localizedMessage ?: "Sign in failed. Please try again.")
        }
    }

    /**
     * Fresh Google Sign-In re-authentication before sensitive operations (account deletion, etc.).
     */
    suspend fun reauthenticateWithGoogle(context: Context): AuthAttemptResult {
        val currentUser = Firebase.auth.currentUser
            ?: return AuthAttemptResult.Error("You are not currently signed in.")
        val activity = context.findActivity()
            ?: return AuthAttemptResult.Error("Unable to verify Google account without an Activity context.")
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return AuthAttemptResult.Error("Google Sign-In configuration missing.")
        }

        val credentialManager = CredentialManager.create(activity)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                if (!currentUser.email.isNullOrBlank() &&
                    !googleCred.id.equals(currentUser.email, ignoreCase = true)
                ) {
                    return AuthAttemptResult.Error("Please select the same Google account (${currentUser.email}).")
                }
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                currentUser.reauthenticate(firebaseCred).await()
                AuthAttemptResult.Success(currentUser)
            } else {
                AuthAttemptResult.Error("Unexpected credential type received.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google re-authentication cancelled: ${e.message}", e)
            AuthAttemptResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google re-authentication failed", e)
            AuthAttemptResult.Error(e.localizedMessage ?: "Verification failed. Please try again.")
        }
    }

    /**
     * Clears Credential Manager state and signs out from Firebase Auth inside NonCancellable.
     */
    suspend fun signOutWithCleanup(context: Context) {
        val credentialManager = CredentialManager.create(context.applicationContext)
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
            }
        }
    }
}
