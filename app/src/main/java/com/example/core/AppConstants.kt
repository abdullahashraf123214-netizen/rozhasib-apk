package com.example.core

object AppConstants {
    const val APP_NAME = "RozHisab"
    const val COMPANY_NAME = "Veyora Labs"
    const val TAGLINE = "Your Work. Your Records. Your Control."
    const val OWNER_EMAIL = "abdullahashraf1458@gmail.com"
    const val SUPPORT_EMAIL = "abdullahashraf1458@gmail.com"
    const val APP_VERSION = "1.0.0"
    const val CURRENT_TERMS_VERSION = "1.0"
    const val PIN_MIN_LENGTH = 6
    const val PIN_MAX_LENGTH = 12
    const val PIN_MAX_FAILED_ATTEMPTS = 5
    const val PIN_LOCKOUT_DURATION_MS = 30_000L

    fun isVerifiedOwner(email: String?, emailVerified: Boolean): Boolean {
        return emailVerified && email?.equals(OWNER_EMAIL, ignoreCase = false) == true
    }
}

enum class ThemeMode(val storageValue: String) {
    LIGHT("LIGHT"),
    DARK("DARK"),
    SYSTEM("SYSTEM");

    companion object {
        fun fromStorage(raw: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == raw } ?: SYSTEM
    }
}

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    HINDI("hi");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code == raw } ?: ENGLISH
    }
}

enum class PlanType(val storageValue: String) {
    FREE("FREE"),
    MINI_MONTHLY("MINI_MONTHLY"),
    PREMIUM_MONTHLY("PREMIUM_MONTHLY"),
    PREMIUM_3M("PREMIUM_3M"),
    PREMIUM_6M("PREMIUM_6M"),
    PREMIUM_YEARLY("PREMIUM_YEARLY"),
    PREMIUM_LIFETIME("PREMIUM_LIFETIME");

    companion object {
        fun fromStorage(raw: String?): PlanType =
            entries.firstOrNull { it.storageValue == raw } ?: FREE
    }
}

enum class AuditAction(val storageValue: String) {
    TERMS_ACCEPTED("TERMS_ACCEPTED"),
    SIGN_IN("SIGN_IN"),
    PROFILE_UPDATED("PROFILE_UPDATED"),
    LOCK_ENABLED("LOCK_ENABLED"),
    LOCK_DISABLED("LOCK_DISABLED"),
    LOGOUT("LOGOUT"),
    DELETE_REQUESTED("DELETE_REQUESTED")
}

enum class PolicyType {
    PRIVACY,
    TERMS,
    REFUND,
    ACCOUNT_DELETION
}

enum class PinFlowMode {
    SETUP,
    CHANGE,
    DISABLE
}

sealed interface AppRoute {
    data object Splash : AppRoute
    data object Onboarding : AppRoute
    data object TermsGate : AppRoute
    data object TermsDeclined : AppRoute
    data object Login : AppRoute
    data object SignUp : AppRoute
    data object LoggedOut : AppRoute
    data object Home : AppRoute
    data object Profile : AppRoute
    data object Settings : AppRoute
    data object Help : AppRoute
    data object About : AppRoute
    data object Automation : AppRoute
    data class Policy(val type: PolicyType) : AppRoute
    data class PinSetup(val mode: PinFlowMode) : AppRoute
}
