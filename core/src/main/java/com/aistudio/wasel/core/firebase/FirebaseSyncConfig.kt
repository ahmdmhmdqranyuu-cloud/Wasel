package com.aistudio.wasel.core.firebase

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Shared Firebase configuration for all Wasel modules (:customer, :merchant, :driver, :admin).
 *
 * Standalone APKs compile cleanly before their per-package `google-services.json` is added;
 * callers check [isInitialized] before invoking Firebase Auth or Firestore.
 */
object FirebaseSyncConfig {
    const val DEFAULT_FIRESTORE_DATABASE_ID = "ai-studio-android-92355af6-a6ee-4019-a9af-2f15b64303b6"

    fun isInitialized(context: Context): Boolean = try {
        FirebaseApp.getApps(context.applicationContext).isNotEmpty()
    } catch (_: Exception) {
        false
    }

    fun authOrNull(context: Context): FirebaseAuth? {
        if (!isInitialized(context)) return null
        return try {
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Always binds to the named Firestore database ID — never parameterless getInstance().
     */
    fun firestoreOrNull(
        context: Context,
        databaseId: String = DEFAULT_FIRESTORE_DATABASE_ID,
    ): FirebaseFirestore? {
        if (!isInitialized(context)) return null
        val safeDbId = databaseId.trim().ifEmpty { DEFAULT_FIRESTORE_DATABASE_ID }
        return try {
            FirebaseFirestore.getInstance(safeDbId)
        } catch (_: Exception) {
            null
        }
    }

    fun resolveStringResource(context: Context, name: String): String {
        return try {
            val resId = context.resources.getIdentifier(name, "string", context.packageName)
            if (resId != 0) context.getString(resId).trim() else ""
        } catch (_: Exception) {
            ""
        }
    }

    fun resolveWebClientId(context: Context): String =
        resolveStringResource(context, "default_web_client_id")

    fun resolveDatabaseId(context: Context): String =
        resolveStringResource(context, "firestore_database_id")
            .ifEmpty { DEFAULT_FIRESTORE_DATABASE_ID }
}

data class FirebaseSyncState(
    val isFirebaseConfigured: Boolean = false,
    val hasWebClientId: Boolean = false,
    val userId: String? = null,
    val email: String? = null,
    val displayName: String? = null,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
) {
    val isSignedIn: Boolean get() = !userId.isNullOrBlank()
}
