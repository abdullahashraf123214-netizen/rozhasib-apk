package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppConstants
import com.example.core.AppLanguage
import com.example.core.AppRoute
import com.example.core.PolicyType
import com.example.core.localization.stringsFor
import com.example.data.firebase.AutomationRepository
import com.example.data.firebase.findActivity
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AutomationCenterScreen
import com.example.ui.screens.BlockedAccountScreen
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.LoggedOutScreen
import com.example.ui.screens.LogoutConfirmDialog
import com.example.ui.screens.MaintenanceScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.PinSetupScreen
import com.example.ui.screens.PolicyDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.Stage1HomeScreen
import com.example.ui.screens.TermsDeclinedScreen
import com.example.ui.screens.TermsGateScreen
import com.example.ui.theme.RozHisabTheme
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.AutomationViewModel
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RozHisabAppRoot()
        }
    }
}

@Composable
private fun RozHisabAppRoot(vm: AppViewModel = viewModel()) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val ui by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val strings = remember(prefs.language) { stringsFor(prefs.language) }

    val toggleLanguage = {
        val next = if (prefs.language == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
        vm.setLanguage(next)
    }

    LaunchedEffect(ui.snackbarMessage) {
        val message = ui.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        vm.clearSnackbar()
    }

    LaunchedEffect(ui.splashFinished, ui.route) {
        if (ui.splashFinished && ui.route == AppRoute.Login) {
            vm.attemptSilentSignInIfReady(context)
        }
    }

    RozHisabTheme(
        themeMode = prefs.themeMode,
        language = prefs.language,
        easyMode = prefs.easyMode
    ) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp)
                ) { data ->
                    Snackbar(snackbarData = data)
                }
            }
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                val user = ui.currentUser
                val isOwner = AppConstants.isVerifiedOwner(
                    email = user?.email,
                    emailVerified = user?.isEmailVerified == true
                )
                val needsPinUnlock = user != null && prefs.pinEnabled && !ui.isPinUnlocked
                val isBlocked = user != null && ui.profile?.blocked == true && !isOwner
                val isMaintenance = user != null && ui.appConfig?.maintenanceEnabled == true && !isOwner

                when (val currentRoute = ui.route) {
                    AppRoute.Splash -> SplashScreen(strings = strings)

                    AppRoute.Onboarding -> OnboardingScreen(
                        strings = strings,
                        language = prefs.language,
                        onToggleLanguage = toggleLanguage,
                        onComplete = { vm.completeOnboarding() }
                    )

                    AppRoute.TermsGate -> TermsGateScreen(
                        strings = strings,
                        language = prefs.language,
                        onToggleLanguage = toggleLanguage,
                        onOpenPolicy = { vm.openPolicy(it) },
                        onAccept = { vm.acceptTerms() },
                        onDecline = { vm.declineTerms() }
                    )

                    AppRoute.TermsDeclined -> TermsDeclinedScreen(
                        strings = strings,
                        onReviewAgain = { vm.navigateTo(AppRoute.TermsGate, clearStack = true) },
                        onExitApp = { context.findActivity()?.finish() }
                    )

                    is AppRoute.Policy -> PolicyDetailScreen(
                        type = currentRoute.type,
                        strings = strings,
                        language = prefs.language,
                        onToggleLanguage = toggleLanguage,
                        onBack = { vm.navigateBack() }
                    )

                    AppRoute.Login -> AuthScreen(
                        isSignUp = false,
                        strings = strings,
                        language = prefs.language,
                        isLoading = ui.authLoading,
                        errorMessage = ui.authMessage,
                        onToggleLanguage = toggleLanguage,
                        onGoogleAction = {
                            vm.signInWithGoogle(context, isSignUp = false, cancelledMessage = strings.authCancelled)
                        },
                        onSwitchMode = { vm.navigateTo(AppRoute.SignUp, clearStack = true) },
                        onOpenPolicy = { vm.openPolicy(it) }
                    )

                    AppRoute.SignUp -> AuthScreen(
                        isSignUp = true,
                        strings = strings,
                        language = prefs.language,
                        isLoading = ui.authLoading,
                        errorMessage = ui.authMessage,
                        onToggleLanguage = toggleLanguage,
                        onGoogleAction = {
                            vm.signInWithGoogle(context, isSignUp = true, cancelledMessage = strings.authCancelled)
                        },
                        onSwitchMode = { vm.navigateTo(AppRoute.Login, clearStack = true) },
                        onOpenPolicy = { vm.openPolicy(it) }
                    )

                    AppRoute.LoggedOut -> LoggedOutScreen(
                        strings = strings,
                        onLoginAgain = { vm.navigateTo(AppRoute.Login, clearStack = true) },
                        onSignUp = { vm.navigateTo(AppRoute.SignUp, clearStack = true) },
                        onOpenPolicies = { vm.openPolicy(PolicyType.PRIVACY) }
                    )

                    // Authenticated Routes — Strictly Auth-Gated & Keyed by UID
                    AppRoute.Home,
                    AppRoute.Profile,
                    AppRoute.Settings,
                    AppRoute.Help,
                    AppRoute.About,
                    AppRoute.Automation,
                    is AppRoute.PinSetup -> {
                        if (user == null) {
                            AuthScreen(
                                isSignUp = false,
                                strings = strings,
                                language = prefs.language,
                                isLoading = ui.authLoading,
                                errorMessage = ui.authMessage,
                                onToggleLanguage = toggleLanguage,
                                onGoogleAction = {
                                    vm.signInWithGoogle(context, isSignUp = false, cancelledMessage = strings.authCancelled)
                                },
                                onSwitchMode = { vm.navigateTo(AppRoute.SignUp, clearStack = true) },
                                onOpenPolicy = { vm.openPolicy(it) }
                            )
                        } else {
                            key(user.uid) {
                                when {
                                    needsPinUnlock -> PinLockScreen(
                                        strings = strings,
                                        errorMessage = ui.pinError,
                                        lockoutSeconds = ui.pinRemainingLockoutSeconds,
                                        onSubmitPin = { entered ->
                                            vm.verifyUnlockPin(
                                                pin = entered,
                                                wrongMsg = strings.pinWrong,
                                                lockedFormat = strings.pinTooManyAttempts
                                            )
                                        },
                                        onForgotLogout = { vm.openLogoutDialog() }
                                    )

                                    isBlocked -> BlockedAccountScreen(
                                        strings = strings,
                                        onLogout = { vm.openLogoutDialog() }
                                    )

                                    isMaintenance -> {
                                        val msg = if (prefs.language == AppLanguage.HINDI) {
                                            ui.appConfig?.maintenanceMessageHi
                                        } else {
                                            ui.appConfig?.maintenanceMessageEn
                                        }
                                        MaintenanceScreen(
                                            strings = strings,
                                            message = msg,
                                            onLogout = { vm.openLogoutDialog() }
                                        )
                                    }

                                    else -> {
                                        val resolvedName = ui.profile?.displayName?.takeIf { it.isNotBlank() }
                                            ?: user.displayName?.takeIf { it.isNotBlank() }
                                            ?: user.email?.substringBefore("@")
                                            ?: "RozHisab User"
                                        val resolvedEmail = user.email ?: ui.profile?.email.orEmpty()

                                        when (currentRoute) {
                                            AppRoute.Home -> Stage1HomeScreen(
                                                strings = strings,
                                                language = prefs.language,
                                                displayName = resolvedName,
                                                email = resolvedEmail,
                                                isOwner = isOwner,
                                                hasPendingWrites = ui.hasPendingWrites,
                                                pinEnabled = prefs.pinEnabled,
                                                onToggleLanguage = toggleLanguage,
                                                onOpenProfile = { vm.navigateTo(AppRoute.Profile) },
                                                onOpenSettings = { vm.navigateTo(AppRoute.Settings) },
                                                onOpenAutomation = { vm.navigateTo(AppRoute.Automation) },
                                                onOpenPinSetup = { vm.openPinFlow(it) },
                                                onOpenPolicy = { vm.openPolicy(it) },
                                                onOpenHelp = { vm.navigateTo(AppRoute.Help) },
                                                onOpenAbout = { vm.navigateTo(AppRoute.About) },
                                                onRequestLogout = { vm.openLogoutDialog() }
                                            )

                                            AppRoute.Profile -> ProfileScreen(
                                                strings = strings,
                                                language = prefs.language,
                                                displayName = resolvedName,
                                                email = resolvedEmail,
                                                emailVerified = user.isEmailVerified,
                                                isOwner = isOwner,
                                                profile = ui.profile,
                                                actionBusy = ui.actionBusy,
                                                onToggleLanguage = toggleLanguage,
                                                onUpdateName = { vm.updateDisplayName(it) },
                                                onFreshVerify = {
                                                    vm.verifyFreshSignIn(context, strings.freshSignInSuccess)
                                                },
                                                onDeleteConfirmed = {
                                                    vm.deleteAccountWithReauth(context) {}
                                                },
                                                onBack = { vm.navigateBack() }
                                            )

                                            AppRoute.Settings -> SettingsScreen(
                                                strings = strings,
                                                themeMode = prefs.themeMode,
                                                language = prefs.language,
                                                easyMode = prefs.easyMode,
                                                pinEnabled = prefs.pinEnabled,
                                                onSetThemeMode = { vm.setThemeMode(it) },
                                                onSetLanguage = { vm.setLanguage(it) },
                                                onSetEasyMode = { vm.setEasyMode(it) },
                                                onOpenPinFlow = { vm.openPinFlow(it) },
                                                onOpenPolicy = { vm.openPolicy(it) },
                                                onOpenHelp = { vm.navigateTo(AppRoute.Help) },
                                                onOpenAbout = { vm.navigateTo(AppRoute.About) },
                                                onRequestLogout = { vm.openLogoutDialog() },
                                                onShowMessage = { vm.showMessage(it) },
                                                onBack = { vm.navigateBack() }
                                            )

                                            AppRoute.Help -> HelpScreen(
                                                strings = strings,
                                                language = prefs.language,
                                                onToggleLanguage = toggleLanguage,
                                                onShowMessage = { vm.showMessage(it) },
                                                onBack = { vm.navigateBack() }
                                            )

                                            AppRoute.About -> AboutScreen(
                                                strings = strings,
                                                language = prefs.language,
                                                onToggleLanguage = toggleLanguage,
                                                onOpenPolicy = { vm.openPolicy(it) },
                                                onBack = { vm.navigateBack() }
                                            )

                                            AppRoute.Automation -> {
                                                val autoVm: AutomationViewModel = viewModel(
                                                    key = "automation_${user.uid}",
                                                    factory = viewModelFactory {
                                                        initializer {
                                                            val app = checkNotNull(this[APPLICATION_KEY])
                                                            val db = FirebaseFirestore.getInstance(
                                                                app.getString(R.string.firestore_database_id)
                                                            )
                                                            AutomationViewModel(
                                                                repository = AutomationRepository(db),
                                                                currentUserId = user.uid,
                                                                appContext = app.applicationContext
                                                            )
                                                        }
                                                    }
                                                )
                                                AutomationCenterScreen(
                                                    vm = autoVm,
                                                    strings = strings,
                                                    language = prefs.language,
                                                    profile = ui.profile,
                                                    isOwner = isOwner,
                                                    onToggleLanguage = toggleLanguage,
                                                    onShowMessage = { vm.showMessage(it) },
                                                    onBack = { vm.navigateBack() }
                                                )
                                            }

                                            is AppRoute.PinSetup -> PinSetupScreen(
                                                mode = currentRoute.mode,
                                                strings = strings,
                                                language = prefs.language,
                                                verifyOldPin = { vm.verifyCurrentPinSync(it) },
                                                onSaveNewPin = { vm.saveNewPin(it, strings.pinSavedMsg) },
                                                onDisablePin = { vm.disablePin(strings.pinDisabledMsg) },
                                                onBack = { vm.navigateBack() }
                                            )

                                            else -> Unit
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (ui.showLogoutDialog) {
                    LogoutConfirmDialog(
                        strings = strings,
                        hasPendingWrites = ui.hasPendingWrites,
                        onConfirm = { vm.confirmLogout(context) },
                        onDismiss = { vm.dismissLogoutDialog() }
                    )
                }
            }
        }
    }
}
