package com.aistudio.wasel.core.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Shared Firebase Authentication manager using Jetpack Credential Manager (Google Sign-In only).
 */
class FirebaseAuthManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val credentialManager: CredentialManager = CredentialManager.create(appContext)

    fun isAvailable(): Boolean = FirebaseSyncConfig.isInitialized(appContext)

    fun currentUser(): FirebaseUser? = FirebaseSyncConfig.authOrNull(appContext)?.currentUser

    fun currentUserId(): String? = currentUser()?.uid

    fun authStateFlow(): Flow<FirebaseUser?> {
        val auth = FirebaseSyncConfig.authOrNull(appContext) ?: return flowOf(null)
        return callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                trySend(firebaseAuth.currentUser)
            }
            auth.addAuthStateListener(listener)
            trySend(auth.currentUser)
            awaitClose { auth.removeAuthStateListener(listener) }
        }
    }

    suspend fun signInWithGoogle(
        activityContext: Context,
        webClientId: String = FirebaseSyncConfig.resolveWebClientId(appContext),
    ): Result<FirebaseUser> {
        val auth = FirebaseSyncConfig.authOrNull(appContext)
            ?: return Result.failure(IllegalStateException("لم يتم إضافة ملف google-services.json لهذا التطبيق بعد."))
        val activity = activityContext.findActivity()
            ?: return Result.failure(IllegalStateException("تعذر فتح تسجيل الدخول بدون Activity."))
        val clientId = webClientId.trim()
        if (clientId.isEmpty()) {
            return Result.failure(IllegalStateException("معرّف Google Web Client (default_web_client_id) غير متاح."))
        }
        return try {
            val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val result = auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(idToken, null),
                ).await()
                val user = result.user
                    ?: return Result.failure(IllegalStateException("تعذر قراءة بيانات حساب Google."))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("نوع بيانات الاعتماد غير مدعوم."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("WaselFirebaseAuth", "Google Sign-In cancelled: ${e.message}")
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("WaselFirebaseAuth", "Google Sign-In failed", e)
            Result.failure(e)
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("WaselFirebaseAuth", "clearCredentialState failed: ${e.message}")
            } finally {
                FirebaseSyncConfig.authOrNull(appContext)?.signOut()
            }
        }
    }
}
