package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val photoUrl: String? = null,
    val preferredLanguage: String = "en",
    val themeMode: String = "SYSTEM",
    val easyMode: Boolean = false,
    val termsAccepted: Boolean = false,
    val termsVersion: String = "1.0",
    @ServerTimestamp val termsAcceptedAt: Timestamp? = null,
    val planType: String = "FREE",
    val planExpiresAt: Timestamp? = null,
    val trialUsed: Boolean = false,
    val trialExpiresAt: Timestamp? = null,
    val blocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val maintenanceEnabled: Boolean = false,
    val maintenanceMessageEn: String = "",
    val maintenanceMessageHi: String = "",
    val latestVersion: String = "1.0.0",
    val minSupportedVersion: String = "1.0.0",
    val currentTermsVersion: String = "1.0",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val action: String = "",
    val details: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)
