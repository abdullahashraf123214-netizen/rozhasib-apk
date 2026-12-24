package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppConstants
import com.example.core.AppLanguage
import com.example.core.AppRoute
import com.example.core.AuditAction
import com.example.core.PinFlowMode
import com.example.core.PolicyType
import com.example.core.ThemeMode
import com.example.core.security.PinHasher
import com.example.data.firebase.AppConfig
import com.example.data.firebase.AuthAttemptResult
import com.example.data.firebase.AuthRepository
import com.example.data.firebase.UserProfile
import com.example.data.firebase.UserRepository
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.preferences.LocalPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class MainUiState(
    val route: AppRoute = AppRoute.Splash,
    val backStack: List<AppRoute> = emptyList(),
    val authLoading: Boolean = false,
    val authMessage: String? = null,
    val actionBusy: Boolean = false,
    val snackbarMessage: String? = null,
    val currentUser: FirebaseUser? = Firebase.auth.currentUser,
    val profile: UserProfile? = null,
    val hasPendingWrites: Boolean = false,
    val appConfig: AppConfig? = null,
    val isPinUnlocked: Boolean = false,
    val pinError: String? = null,
    val pinRemainingLockoutSeconds: Int = 0,
    val showLogoutDialog: Boolean = false,
    val splashFinished: Boolean = false
)

class AppViewModel @JvmOverloads constructor(
    application: Application,
    private val prefsRepo: AppPreferencesRepository = AppPreferencesRepository(application),
    private val userRepo: UserRepository = UserRepository(application)
) : AndroidViewModel(application) {

    val prefs: StateFlow<LocalPreferences> = prefsRepo.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LocalPreferences()
        )

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var profileJob: Job? = null
    private var configJob: Job? = null
    private var lockoutTimerJob: Job? = null
    private var activeObservedUid: String? = null

    init {
        viewModelScope.launch {
            AuthRepository.authStateFlow().collect { user ->
                _uiState.update { it.copy(currentUser = user) }
                if (user != null) {
                    startAuthenticatedObservers(user.uid)
                } else {
                    stopAuthenticatedObservers()
                }
            }
        }
        bootstrapStartup()
    }

    private fun bootstrapStartup() {
        viewModelScope.launch {
            val loadedPrefs = prefsRepo.preferencesFlow.first()
            delay(1150L) // Brief calm splash reveal
            val user = Firebase.auth.currentUser
            val targetRoute = resolveStartRoute(loadedPrefs, user)
            _uiState.update {
                it.copy(
                    splashFinished = true,
                    route = targetRoute,
                    backStack = emptyList(),
                    isPinUnlocked = !loadedPrefs.pinEnabled
                )
            }
            if (loadedPrefs.pinEnabled && loadedPrefs.pinLockoutUntilMillis > System.currentTimeMillis()) {
                startLockoutCountdown(loadedPrefs.pinLockoutUntilMillis)
            }
        }
    }

    private fun resolveStartRoute(p: LocalPreferences, user: FirebaseUser?): AppRoute {
        if (!p.onboardingCompleted) return AppRoute.Onboarding
        if (!p.termsAccepted || p.termsVersion != AppConstants.CURRENT_TERMS_VERSION) return AppRoute.TermsGate
        return if (user != null) AppRoute.Home else AppRoute.Login
    }

    private fun startAuthenticatedObservers(uid: String) {
        if (activeObservedUid == uid && profileJob != null) return
        stopAuthenticatedObservers()
        activeObservedUid = uid

        profileJob = viewModelScope.launch {
            userRepo.observeProfile(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _uiState.update {
                        it.copy(snackbarMessage = error.localizedMessage ?: "Unable to sync profile.")
                    }
                }
                .collect { state ->
                    _uiState.update {
                        it.copy(
                            profile = state.profile,
                            hasPendingWrites = state.hasPendingWrites
                        )
                    }
                }
        }

        configJob = viewModelScope.launch {
            userRepo.observePublicConfig().collect { config ->
                _uiState.update { it.copy(appConfig = config) }
            }
        }
    }

    private fun stopAuthenticatedObservers() {
        profileJob?.cancel()
        profileJob = null
        configJob?.cancel()
        configJob = null
        activeObservedUid = null
        _uiState.update {
            it.copy(
                profile = null,
                hasPendingWrites = false,
                appConfig = null
            )
        }
    }

    // Navigation helpers
    fun navigateTo(destination: AppRoute, clearStack: Boolean = false) {
        _uiState.update { current ->
            if (clearStack) {
                current.copy(route = destination, backStack = emptyList(), authMessage = null)
            } else {
                current.copy(
                    route = destination,
                    backStack = current.backStack + current.route,
                    authMessage = null
                )
            }
        }
    }

    fun navigateBack(): Boolean {
        var handled = false
        _uiState.update { current ->
            if (current.backStack.isNotEmpty()) {
                handled = true
                current.copy(
                    route = current.backStack.last(),
                    backStack = current.backStack.dropLast(1),
                    authMessage = null
                )
            } else {
                current
            }
        }
        return handled
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun clearAuthMessage() {
        _uiState.update { it.copy(authMessage = null) }
    }

    // Onboarding & Terms
    fun completeOnboarding() {
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(true)
            val currentPrefs = prefsRepo.preferencesFlow.first()
            val next = if (!currentPrefs.termsAccepted || currentPrefs.termsVersion != AppConstants.CURRENT_TERMS_VERSION) {
                AppRoute.TermsGate
            } else if (Firebase.auth.currentUser != null) {
                AppRoute.Home
            } else {
                AppRoute.Login
            }
            navigateTo(next, clearStack = true)
        }
    }

    fun acceptTerms() {
        viewModelScope.launch {
            prefsRepo.setTermsAccepted(true, AppConstants.CURRENT_TERMS_VERSION)
            val next = if (Firebase.auth.currentUser != null) AppRoute.Home else AppRoute.Login
            navigateTo(next, clearStack = true)
        }
    }

    fun declineTerms() {
        viewModelScope.launch {
            prefsRepo.setTermsAccepted(false, "")
            navigateTo(AppRoute.TermsDeclined, clearStack = true)
        }
    }

    // Preferences
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
            val current = prefsRepo.preferencesFlow.first()
            if (Firebase.auth.currentUser != null && _uiState.value.profile != null) {
                userRepo.syncPreferencesToCloud(current.language, mode, current.easyMode)
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
            val current = prefsRepo.preferencesFlow.first()
            if (Firebase.auth.currentUser != null && _uiState.value.profile != null) {
                userRepo.syncPreferencesToCloud(language, current.themeMode, current.easyMode)
            }
        }
    }

    fun setEasyMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setEasyMode(enabled)
            val current = prefsRepo.preferencesFlow.first()
            if (Firebase.auth.currentUser != null && _uiState.value.profile != null) {
                userRepo.syncPreferencesToCloud(current.language, current.themeMode, enabled)
            }
        }
    }

    // Auth
    fun signInWithGoogle(context: Context, isSignUp: Boolean, cancelledMessage: String) {
        if (_uiState.value.authLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authMessage = null) }
            when (val result = AuthRepository.signInWithGoogle(context)) {
                is AuthAttemptResult.Success -> {
                    val p = prefsRepo.preferencesFlow.first()
                    val ensure = userRepo.ensureUserProfile(p.language, p.themeMode, p.easyMode)
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            currentUser = result.user,
                            isPinUnlocked = !p.pinEnabled,
                            snackbarMessage = if (ensure.isFailure) {
                                "Signed in. Profile sync will retry when online."
                            } else if (isSignUp) {
                                "Welcome to RozHisab!"
                            } else {
                                null
                            }
                        )
                    }
                    navigateTo(AppRoute.Home, clearStack = true)
                }

                AuthAttemptResult.Cancelled -> {
                    _uiState.update { it.copy(authLoading = false, authMessage = cancelledMessage) }
                }

                is AuthAttemptResult.Error -> {
                    _uiState.update { it.copy(authLoading = false, authMessage = result.message) }
                }
            }
        }
    }

    fun attemptSilentSignInIfReady(context: Context) {
        viewModelScope.launch {
            val p = prefsRepo.preferencesFlow.first()
            if (!p.onboardingCompleted || !p.termsAccepted || Firebase.auth.currentUser != null) return@launch
            when (val result = AuthRepository.attemptAutoSignIn(context)) {
                is AuthAttemptResult.Success -> {
                    userRepo.ensureUserProfile(p.language, p.themeMode, p.easyMode)
                    _uiState.update {
                        it.copy(
                            currentUser = result.user,
                            isPinUnlocked = !p.pinEnabled
                        )
                    }
                    navigateTo(AppRoute.Home, clearStack = true)
                }
                else -> Unit
            }
        }
    }

    fun verifyFreshSignIn(context: Context, successMsg: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            when (val res = AuthRepository.reauthenticateWithGoogle(context)) {
                is AuthAttemptResult.Success -> {
                    _uiState.update { it.copy(actionBusy = false, snackbarMessage = successMsg) }
                }
                AuthAttemptResult.Cancelled -> {
                    _uiState.update { it.copy(actionBusy = false, snackbarMessage = "Verification cancelled.") }
                }
                is AuthAttemptResult.Error -> {
                    _uiState.update { it.copy(actionBusy = false, snackbarMessage = res.message) }
                }
            }
        }
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            val res = userRepo.updateDisplayName(newName)
            _uiState.update {
                it.copy(
                    actionBusy = false,
                    snackbarMessage = if (res.isSuccess) "Name updated." else res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    // PIN Lock
    fun verifyUnlockPin(pin: String, wrongMsg: String, lockedFormat: String) {
        viewModelScope.launch {
            val p = prefsRepo.preferencesFlow.first()
            val now = System.currentTimeMillis()
            if (p.pinLockoutUntilMillis > now) {
                val secs = ((p.pinLockoutUntilMillis - now) / 1000L).toInt().coerceAtLeast(1)
                _uiState.update { it.copy(pinError = String.format(lockedFormat, secs), pinRemainingLockoutSeconds = secs) }
                return@launch
            }
            if (PinHasher.verifyPin(pin, p.pinHash, p.pinSalt)) {
                prefsRepo.resetPinFailures()
                _uiState.update {
                    it.copy(isPinUnlocked = true, pinError = null, pinRemainingLockoutSeconds = 0)
                }
            } else {
                val attempts = p.pinFailedAttempts + 1
                if (attempts >= AppConstants.PIN_MAX_FAILED_ATTEMPTS) {
                    val until = now + AppConstants.PIN_LOCKOUT_DURATION_MS
                    prefsRepo.recordPinFailure(0, until)
                    startLockoutCountdown(until)
                    _uiState.update { it.copy(pinError = String.format(lockedFormat, 30)) }
                } else {
                    prefsRepo.recordPinFailure(attempts, 0L)
                    _uiState.update { it.copy(pinError = wrongMsg) }
                }
            }
        }
    }

    private fun startLockoutCountdown(lockoutUntilMillis: Long) {
        lockoutTimerJob?.cancel()
        lockoutTimerJob = viewModelScope.launch {
            while (true) {
                val remaining = ((lockoutUntilMillis - System.currentTimeMillis()) / 1000L).toInt()
                if (remaining <= 0) {
                    _uiState.update { it.copy(pinRemainingLockoutSeconds = 0, pinError = null) }
                    break
                }
                _uiState.update { it.copy(pinRemainingLockoutSeconds = remaining) }
                delay(1000L)
            }
        }
    }

    fun saveNewPin(pin: String, savedMsg: String) {
        if (!PinHasher.isValidPinFormat(pin)) return
        viewModelScope.launch {
            val hashed = PinHasher.hashPin(pin)
            prefsRepo.savePinHash(hashed.hashBase64, hashed.saltBase64)
            if (Firebase.auth.currentUser != null) {
                userRepo.logAction(AuditAction.LOCK_ENABLED, null)
            }
            _uiState.update { it.copy(isPinUnlocked = true, snackbarMessage = savedMsg) }
            navigateBack()
        }
    }

    fun disablePin(disabledMsg: String) {
        viewModelScope.launch {
            prefsRepo.clearPin()
            if (Firebase.auth.currentUser != null) {
                userRepo.logAction(AuditAction.LOCK_DISABLED, null)
            }
            _uiState.update { it.copy(isPinUnlocked = true, snackbarMessage = disabledMsg) }
            navigateBack()
        }
    }

    fun verifyCurrentPinSync(pin: String): Boolean {
        val p = prefs.value
        return PinHasher.verifyPin(pin, p.pinHash, p.pinSalt)
    }

    // Logout & Account Deletion
    fun openLogoutDialog() {
        _uiState.update { it.copy(showLogoutDialog = true) }
    }

    fun dismissLogoutDialog() {
        _uiState.update { it.copy(showLogoutDialog = false) }
    }

    fun confirmLogout(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(showLogoutDialog = false, actionBusy = true) }
            if (Firebase.auth.currentUser != null) {
                userRepo.logAction(AuditAction.LOGOUT, null)
            }
            stopAuthenticatedObservers()
            com.example.automation.AlarmScheduler.cancelAllUserAlarms(context)
            prefsRepo.clearSessionDataOnLogout()
            AuthRepository.signOutWithCleanup(context)
            _uiState.update {
                it.copy(
                    actionBusy = false,
                    currentUser = null,
                    isPinUnlocked = true,
                    pinError = null,
                    route = AppRoute.LoggedOut,
                    backStack = emptyList()
                )
            }
        }
    }

    fun deleteAccountWithReauth(context: Context, onComplete: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            when (val reauth = AuthRepository.reauthenticateWithGoogle(context)) {
                is AuthAttemptResult.Success -> {
                    val deleteDoc = userRepo.deleteUserProfile()
                    if (deleteDoc.isFailure) {
                        _uiState.update {
                            it.copy(
                                actionBusy = false,
                                snackbarMessage = deleteDoc.exceptionOrNull()?.localizedMessage
                                    ?: "Could not delete cloud profile."
                            )
                        }
                        return@launch
                    }
                    try {
                        reauth.user.delete().await()
                    } catch (_: Exception) {
                        // Even if auth deletion requires retry, profile is removed and we sign out
                    }
                    stopAuthenticatedObservers()
                    com.example.automation.AlarmScheduler.cancelAllUserAlarms(context)
                    prefsRepo.clearAllLocalData()
                    AuthRepository.signOutWithCleanup(context)
                    _uiState.update {
                        it.copy(
                            actionBusy = false,
                            currentUser = null,
                            isPinUnlocked = true,
                            route = AppRoute.Onboarding,
                            backStack = emptyList(),
                            snackbarMessage = "Account and local data deleted."
                        )
                    }
                    onComplete()
                }
                AuthAttemptResult.Cancelled -> {
                    _uiState.update { it.copy(actionBusy = false, snackbarMessage = "Deletion cancelled.") }
                }
                is AuthAttemptResult.Error -> {
                    _uiState.update { it.copy(actionBusy = false, snackbarMessage = reauth.message) }
                }
            }
        }
    }

    fun openPolicy(type: PolicyType) = navigateTo(AppRoute.Policy(type))
    fun openPinFlow(mode: PinFlowMode) = navigateTo(AppRoute.PinSetup(mode))

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }
}
