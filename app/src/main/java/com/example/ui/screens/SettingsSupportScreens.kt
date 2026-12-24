package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.AppConstants
import com.example.core.AppLanguage
import com.example.core.PinFlowMode
import com.example.core.PolicyType
import com.example.core.ThemeMode
import com.example.core.localization.RozStrings
import com.example.ui.components.ActionListRow
import com.example.ui.components.CalmTopBar
import com.example.ui.components.PrimaryBrandButton
import com.example.ui.components.RupeeBrandBadge
import com.example.ui.components.SecondaryBrandButton
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.RozHisabThemeTokens

@Composable
fun SettingsScreen(
    strings: RozStrings,
    themeMode: ThemeMode,
    language: AppLanguage,
    easyMode: Boolean,
    pinEnabled: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetEasyMode: (Boolean) -> Unit,
    onOpenPinFlow: (PinFlowMode) -> Unit,
    onOpenPolicy: (PolicyType) -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    onRequestLogout: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val colors = RozHisabThemeTokens.colors

    var notificationsGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
        onShowMessage(if (granted) strings.permGranted else strings.permNotGranted)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        CalmTopBar(
            title = strings.settings,
            backContentDescription = strings.back,
            onBack = onBack,
            language = language
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance & Language
            SectionCard {
                Text(
                    text = strings.appearanceSection,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = strings.themeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ThemeMode.LIGHT to strings.themeLight,
                        ThemeMode.DARK to strings.themeDark,
                        ThemeMode.SYSTEM to strings.themeSystem
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_chip_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = strings.languageLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        AppLanguage.ENGLISH to "English",
                        AppLanguage.HINDI to "हिन्दी (Hindi)"
                    ).forEach { (lang, label) ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lang_chip_${lang.code}")
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.easyModeLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.easyModeDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = easyMode,
                        onCheckedChange = onSetEasyMode,
                        modifier = Modifier.testTag("easy_mode_switch")
                    )
                }
            }

            // Security & Screen Lock
            SectionCard {
                Text(
                    text = strings.securitySection,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.mint,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.screenLockLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    StatusPill(
                        label = if (pinEnabled) strings.lockEnabled else strings.lockOff,
                        containerColor = if (pinEnabled) colors.mintContainer else colors.softCardElevated,
                        contentColor = if (pinEnabled) colors.onMintContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.screenLockDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                if (pinEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryBrandButton(
                            text = strings.changeLock,
                            onClick = { onOpenPinFlow(PinFlowMode.CHANGE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_change_pin_button")
                        )
                        SecondaryBrandButton(
                            text = strings.disableLock,
                            onClick = { onOpenPinFlow(PinFlowMode.DISABLE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_disable_pin_button")
                        )
                    }
                } else {
                    PrimaryBrandButton(
                        text = strings.enableLock,
                        icon = Icons.Rounded.Lock,
                        onClick = { onOpenPinFlow(PinFlowMode.SETUP) },
                        modifier = Modifier.testTag("settings_enable_pin_button")
                    )
                }
            }

            // Permissions Status (Minimal Only)
            SectionCard {
                Text(
                    text = strings.permissionsSection,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.notificationsPermTitle,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = strings.notificationsPermReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (notificationsGranted) {
                        StatusPill(
                            label = strings.permGranted,
                            containerColor = colors.mintContainer,
                            contentColor = colors.onMintContainer
                        )
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        TextButton(
                            onClick = {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier.testTag("settings_allow_notifications_button")
                        ) {
                            Text(strings.allowButton)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = strings.otherPermissionsNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Policies & Support
            SectionCard {
                Text(
                    text = strings.legalAndSupportSection,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                ActionListRow(
                    icon = Icons.Rounded.Shield,
                    title = strings.privacyPolicy,
                    iconTint = colors.mint,
                    iconBackground = colors.mintContainer,
                    onClick = { onOpenPolicy(PolicyType.PRIVACY) },
                    testTag = "settings_privacy_row"
                )
                ActionListRow(
                    icon = Icons.Rounded.Description,
                    title = strings.termsOfService,
                    onClick = { onOpenPolicy(PolicyType.TERMS) },
                    testTag = "settings_terms_row"
                )
                ActionListRow(
                    icon = Icons.Rounded.ReceiptLong,
                    title = strings.refundPolicy,
                    iconTint = colors.onGoldContainer,
                    iconBackground = colors.goldContainer,
                    onClick = { onOpenPolicy(PolicyType.REFUND) },
                    testTag = "settings_refund_row"
                )
                ActionListRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = strings.accountDeletion,
                    iconTint = MaterialTheme.colorScheme.error,
                    iconBackground = MaterialTheme.colorScheme.errorContainer,
                    onClick = { onOpenPolicy(PolicyType.ACCOUNT_DELETION) },
                    testTag = "settings_deletion_row"
                )
                ActionListRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    title = strings.help,
                    onClick = onOpenHelp,
                    testTag = "settings_help_row"
                )
                ActionListRow(
                    icon = Icons.Rounded.Info,
                    title = strings.about,
                    onClick = onOpenAbout,
                    testTag = "settings_about_row"
                )
                ActionListRow(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    title = strings.logout,
                    iconTint = MaterialTheme.colorScheme.error,
                    iconBackground = MaterialTheme.colorScheme.errorContainer,
                    onClick = onRequestLogout,
                    testTag = "settings_logout_row"
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun HelpScreen(
    strings: RozStrings,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val faqs = listOf(
        strings.faq1Q to strings.faq1A,
        strings.faq2Q to strings.faq2A,
        strings.faq3Q to strings.faq3A,
        strings.faq4Q to strings.faq4A
    )
    var expandedIndex by remember { mutableStateOf<Int?>(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        CalmTopBar(
            title = strings.help,
            backContentDescription = strings.back,
            onBack = onBack,
            language = language,
            onToggleLanguage = onToggleLanguage
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionCard {
                Text(
                    text = strings.supportEmailLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = AppConstants.SUPPORT_EMAIL,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryBrandButton(
                        text = strings.contactSupport,
                        icon = Icons.Rounded.Email,
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:${AppConstants.SUPPORT_EMAIL}")
                                putExtra(Intent.EXTRA_SUBJECT, "RozHisab Support")
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                copyText(context, AppConstants.SUPPORT_EMAIL)
                                onShowMessage(strings.noEmailAppMsg)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("help_email_support_button")
                    )
                    SecondaryBrandButton(
                        text = strings.copy,
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            copyText(context, AppConstants.SUPPORT_EMAIL)
                            onShowMessage(strings.copied)
                        },
                        modifier = Modifier
                            .weight(0.65f)
                            .testTag("help_copy_email_button")
                    )
                }
            }

            Text(
                text = strings.faqTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            faqs.forEachIndexed { idx, (q, a) ->
                val expanded = expandedIndex == idx
                SectionCard(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { expandedIndex = if (expanded) null else idx }
                        .testTag("help_faq_item_$idx")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = q,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    AnimatedVisibility(visible = expanded) {
                        Column {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = a,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun AboutScreen(
    strings: RozStrings,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onOpenPolicy: (PolicyType) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val colors = RozHisabThemeTokens.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        CalmTopBar(
            title = strings.about,
            backContentDescription = strings.back,
            onBack = onBack,
            language = language,
            onToggleLanguage = onToggleLanguage
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            RupeeBrandBadge(size = 92.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.aboutBuiltBy,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                StatusPill(
                    label = "${strings.versionLabel} ${AppConstants.APP_VERSION}",
                    containerColor = colors.goldContainer,
                    contentColor = colors.onGoldContainer
                )
            }

            SectionCard {
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${strings.supportEmailLabel}: ${AppConstants.SUPPORT_EMAIL}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SectionCard(containerColor = colors.mintContainer.copy(alpha = 0.55f)) {
                Text(
                    text = strings.honestSecurityTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onMintContainer
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.honestSecurityBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onMintContainer
                )
            }

            SectionCard {
                ActionListRow(
                    icon = Icons.Rounded.Shield,
                    title = strings.privacyPolicy,
                    onClick = { onOpenPolicy(PolicyType.PRIVACY) }
                )
                ActionListRow(
                    icon = Icons.Rounded.Description,
                    title = strings.termsOfService,
                    onClick = { onOpenPolicy(PolicyType.TERMS) }
                )
                ActionListRow(
                    icon = Icons.Rounded.ReceiptLong,
                    title = strings.refundPolicy,
                    onClick = { onOpenPolicy(PolicyType.REFUND) }
                )
                ActionListRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = strings.accountDeletion,
                    onClick = { onOpenPolicy(PolicyType.ACCOUNT_DELETION) }
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun LogoutConfirmDialog(
    strings: RozStrings,
    hasPendingWrites: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (hasPendingWrites) Icons.Rounded.WarningAmber else Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = if (hasPendingWrites) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(strings.logoutTitle) },
        text = {
            Text(
                text = if (hasPendingWrites) strings.logoutWarningUnsynced else strings.logoutWarningSynced,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("logout_confirm_button")
            ) {
                Text(strings.logout, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("logout_cancel_button")
            ) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun LoggedOutScreen(
    strings: RozStrings,
    onLoginAgain: () -> Unit,
    onSignUp: () -> Unit,
    onOpenPolicies: () -> Unit
) {
    val colors = RozHisabThemeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        SectionCard(modifier = Modifier.widthIn(max = 460.dp)) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(colors.mintContainer)
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = colors.mint,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = strings.loggedOutTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.loggedOutBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(22.dp))
            PrimaryBrandButton(
                text = strings.loginAgain,
                onClick = onLoginAgain,
                modifier = Modifier.testTag("logged_out_login_button")
            )
            Spacer(Modifier.height(10.dp))
            SecondaryBrandButton(
                text = strings.signUpTitle,
                onClick = onSignUp,
                modifier = Modifier.testTag("logged_out_signup_button")
            )
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onOpenPolicies,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("logged_out_policies_button")
            ) {
                Text(strings.viewPolicies)
            }
        }
    }
}

private fun copyText(context: Context, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("RozHisab", value))
}
