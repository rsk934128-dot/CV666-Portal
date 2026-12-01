package com.example.data

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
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

sealed interface GoogleSignInResult {
    data object Success : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data class Error(val message: String) : GoogleSignInResult
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class AuthManager(
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()
) {
    @SuppressLint("DiscouragedApi")
    private fun resolveDefaultWebClientId(context: Context): String {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        return if (resId != 0) context.getString(resId) else ""
    }

    suspend fun attemptAutoSignIn(activity: Activity) {
        val firebaseAuth = auth ?: return
        if (firebaseAuth.currentUser != null) return
        val serverClientId = resolveDefaultWebClientId(activity)
        if (serverClientId.isBlank()) return

        val credentialManager = CredentialManager.create(activity)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(serverClientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        try {
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdToken.idToken, null)
                firebaseAuth.signInWithCredential(firebaseCredential).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            Log.d(TAG, "No previously authorized Google credentials for silent sign-in")
        } catch (e: GetCredentialException) {
            Log.d(TAG, "Silent sign-in skipped: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "Auto sign-in failed", e)
        }
    }

    suspend fun signInWithGoogle(activity: Activity): GoogleSignInResult {
        val firebaseAuth = auth
            ?: return GoogleSignInResult.Error(
                "Firebase is not configured in this build (missing google-services.json)."
            )
        val serverClientId = resolveDefaultWebClientId(activity)
        if (serverClientId.isBlank()) {
            return GoogleSignInResult.Error(
                "Google Sign-In client ID missing. Please configure google-services.json."
            )
        }

        val credentialManager = CredentialManager.create(activity)
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId).build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()

        return try {
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdToken.idToken, null)
                firebaseAuth.signInWithCredential(firebaseCredential).await()
                GoogleSignInResult.Success
            } else {
                GoogleSignInResult.Error("Unexpected credential type received.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Google credential retrieval failed", e)
            GoogleSignInResult.Error(e.errorMessage?.toString() ?: e.localizedMessage ?: "Google Sign-In failed")
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Google sign-in failed", e)
            GoogleSignInResult.Error(e.localizedMessage ?: "Authentication failed")
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            auth?.signOut()
            runCatching {
                CredentialManager.create(context.applicationContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { e ->
                Log.w(TAG, "Failed clearing credential state", e)
            }
        }
    }

    private companion object {
        const val TAG = "AuthManager"
    }
}
