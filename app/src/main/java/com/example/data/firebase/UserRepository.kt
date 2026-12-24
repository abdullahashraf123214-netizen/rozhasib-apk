package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.core.AppConstants
import com.example.core.AppLanguage
import com.example.core.AuditAction
import com.example.core.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class ProfileSnapshotState(
    val profile: UserProfile?,
    val hasPendingWrites: Boolean
)

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUser(): FirebaseUser {
        return auth.currentUser
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<ProfileSnapshotState> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                val profile = if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
                ProfileSnapshotState(
                    profile = profile,
                    hasPendingWrites = snapshot.metadata.hasPendingWrites()
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observePublicConfig(): Flow<AppConfig?> {
        val path = "app_config/public"
        return db.collection("app_config").document("public")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                emit(null)
            }
    }

    suspend fun ensureUserProfile(
        language: AppLanguage,
        themeMode: ThemeMode,
        easyMode: Boolean
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val user = requireUser()
            val uid = user.uid
            val email = user.email?.take(150)
                ?: return Result.failure(IllegalStateException("Verified Google email is missing."))
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = (user.displayName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: email.substringBefore("@").ifBlank { "RozHisab User" })
                    .take(80)
                val photoUrl = user.photoUrl?.toString()?.take(500)
                val payload = buildMap<String, Any> {
                    put("uid", uid)
                    put("displayName", safeName)
                    put("email", email)
                    put("emailVerified", user.isEmailVerified)
                    if (!photoUrl.isNullOrBlank()) put("photoUrl", photoUrl)
                    put("preferredLanguage", language.code)
                    put("themeMode", themeMode.storageValue)
                    put("easyMode", easyMode)
                    put("termsAccepted", true)
                    put("termsVersion", AppConstants.CURRENT_TERMS_VERSION)
                    put("termsAcceptedAt", FieldValue.serverTimestamp())
                    put("planType", "FREE")
                    put("trialUsed", false)
                    put("blocked", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
                logAction(AuditAction.TERMS_ACCEPTED, "v${AppConstants.CURRENT_TERMS_VERSION}")
            } else {
                // Keep emailVerified synced if allowed and record sign-in
                val isBlocked = existing.getBoolean("blocked") ?: false
                if (!isBlocked) {
                    docRef.update(
                        mapOf(
                            "emailVerified" to user.isEmailVerified,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    logAction(AuditAction.SIGN_IN, null)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || trimmed.length > 80) {
            return Result.failure(IllegalArgumentException("Name must be 1 to 80 characters."))
        }
        var path = "users/unauthenticated"
        return try {
            val uid = requireUser().uid
            path = "users/$uid"
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "displayName" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            logAction(AuditAction.PROFILE_UPDATED, "display_name")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPreferencesToCloud(
        language: AppLanguage,
        themeMode: ThemeMode,
        easyMode: Boolean
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUser().uid
            path = "users/$uid"
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "preferredLanguage" to language.code,
                        "themeMode" to themeMode.storageValue,
                        "easyMode" to easyMode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logAction(action: AuditAction, details: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val logId = "log_${UUID.randomUUID().toString().replace("-", "")}"
        val path = "audit_logs/$logId"
        return try {
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("action", action.storageValue)
                if (!details.isNullOrBlank()) put("details", details.take(200))
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.collection("audit_logs").document(logId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Deletes the authenticated user's profile document from Firestore.
     * Caller MUST complete fresh Google Sign-In re-authentication first.
     */
    suspend fun deleteUserProfile(): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val user = requireUser()
            val uid = user.uid
            path = "users/$uid"
            // Best-effort audit log before deleting profile
            logAction(AuditAction.DELETE_REQUESTED, "self_service_delete")
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Clears local Firestore persistence cache on logout if possible.
     */
    suspend fun clearLocalFirestoreCache() {
        try {
            db.terminate().await()
            db.clearPersistence().await()
        } catch (_: Exception) {
            // Firestore instance may have active listeners; ignored safely
        }
    }
}
