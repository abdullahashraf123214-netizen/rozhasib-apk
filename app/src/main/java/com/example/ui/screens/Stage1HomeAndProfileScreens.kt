package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppConstants
import com.example.core.AppLanguage
import com.example.core.PinFlowMode
import com.example.core.PolicyType
import com.example.core.localization.RozStrings
import com.example.data.firebase.UserProfile
import com.example.ui.components.ActionListRow
import com.example.ui.components.BilingualToggleChip
import com.example.ui.components.CalmTopBar
import com.example.ui.components.PrimaryBrandButton
import com.example.ui.components.RupeeBrandBadge
import com.example.ui.components.SecondaryBrandButton
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.RozHisabThemeTokens

@Composable
fun Stage1HomeScreen(
    strings: RozStrings,
    language: AppLanguage,
    displayName: String,
    email: String,
    isOwner: Boolean,
    hasPendingWrites: Boolean,
    pinEnabled: Boolean,
    onToggleLanguage: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAutomation: () -> Unit,
    onOpenPinSetup: (PinFlowMode) -> Unit,
    onOpenPolicy: (PolicyType) -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    onRequestLogout: () -> Unit
) {
    val colors = RozHisabThemeTokens.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RupeeBrandBadge(size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.byCompany,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                BilingualToggleChip(
                    currentLanguage = language,
                    onToggle = onToggleLanguage
                )
            }

            // Warm Hero Greeting Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 3.dp
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                                )
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.greeting},",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                            StatusPill(
                                label = if (isOwner) strings.ownerBadge else strings.freePlanBadge,
                                containerColor = if (isOwner) colors.gold else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                                contentColor = if (isOwner) colors.onGoldContainer else MaterialTheme.colorScheme.onPrimary,
                                icon = if (isOwner) Icons.Rounded.Star else null
                            )
                        }
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = if (isOwner) strings.ownerFreeForever else strings.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = if (hasPendingWrites) strings.pendingSync else strings.accountSynced,
                                containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                icon = if (hasPendingWrites) Icons.Rounded.CloudSync else Icons.Rounded.CloudDone
                            )
                            StatusPill(
                                label = if (pinEnabled) strings.lockEnabled else strings.lockOff,
                                containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                icon = if (pinEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen
                            )
                        }
                    }
                }
            }

            // Featured Automation Center Shortcut
            SectionCard(containerColor = colors.mintContainer.copy(alpha = 0.52f)) {
                ActionListRow(
                    icon = Icons.Rounded.AutoMode,
                    title = if (language == AppLanguage.HINDI) "ऐप ऑटोमेशन" else "App Automation",
                    subtitle = if (language == AppLanguage.HINDI) {
                        "सिंक, ऑटो एंट्री, ऑफ़लाइन अलार्म और 30-दिन ट्रैश सफ़ाई"
                    } else {
                        "Sync, recurring entries, offline alarms & 30-day trash cleanup"
                    },
                    iconTint = colors.onMintContainer,
                    iconBackground = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    onClick = onOpenAutomation,
                    testTag = "home_automation_row"
                )
            }

            // Quick Working Shortcuts (Stage 1 — Zero Dead Buttons)
            Text(
                text = strings.quickActions,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickTile(
                    icon = Icons.Rounded.Settings,
                    label = strings.settings,
                    containerColor = colors.softCard,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenSettings,
                    testTag = "home_settings_tile",
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    icon = Icons.Rounded.Person,
                    label = strings.profile,
                    containerColor = colors.softCard,
                    iconTint = colors.mint,
                    onClick = onOpenProfile,
                    testTag = "home_profile_tile",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickTile(
                    icon = Icons.Rounded.Lock,
                    label = if (pinEnabled) strings.changeLock else strings.enableLock,
                    containerColor = colors.mintContainer.copy(alpha = 0.7f),
                    iconTint = colors.onMintContainer,
                    onClick = {
                        onOpenPinSetup(if (pinEnabled) PinFlowMode.CHANGE else PinFlowMode.SETUP)
                    },
                    testTag = "home_lock_tile",
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    icon = Icons.Rounded.Policy,
                    label = strings.viewPolicies,
                    containerColor = colors.goldContainer.copy(alpha = 0.7f),
                    iconTint = colors.onGoldContainer,
                    onClick = { onOpenPolicy(PolicyType.PRIVACY) },
                    testTag = "home_policies_tile",
                    modifier = Modifier.weight(1f)
                )
            }

            // Honest Stage Roadmap Card (Non-clickable informational rows — no dead buttons)
            SectionCard {
                Text(
                    text = strings.roadmapTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(12.dp))
                RoadmapRow(
                    title = strings.stage1Label,
                    description = strings.stage1Desc,
                    badgeLabel = strings.statusDone,
                    done = true
                )
                Spacer(Modifier.height(10.dp))
                RoadmapRow(
                    title = strings.stage2Label,
                    description = strings.stage2Desc,
                    badgeLabel = strings.statusUpcoming,
                    done = false
                )
                Spacer(Modifier.height(10.dp))
                RoadmapRow(
                    title = strings.stage3Label,
                    description = strings.stage3Desc,
                    badgeLabel = strings.statusUpcoming,
                    done = false
                )
                Spacer(Modifier.height(10.dp))
                RoadmapRow(
                    title = strings.stage4Label,
                    description = strings.stage4Desc,
                    badgeLabel = strings.statusUpcoming,
                    done = false
                )
            }

            // More Links
            SectionCard {
                ActionListRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    title = strings.help,
                    subtitle = email,
                    onClick = onOpenHelp,
                    testTag = "home_help_row"
                )
                ActionListRow(
                    icon = Icons.Rounded.Info,
                    title = strings.about,
                    subtitle = "${strings.versionLabel} ${AppConstants.APP_VERSION}",
                    onClick = onOpenAbout,
                    testTag = "home_about_row"
                )
                ActionListRow(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    title = strings.logout,
                    iconTint = MaterialTheme.colorScheme.error,
                    iconBackground = MaterialTheme.colorScheme.errorContainer,
                    onClick = onRequestLogout,
                    testTag = "home_logout_row"
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, RozHisabThemeTokens.colors.subtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun RoadmapRow(
    title: String,
    description: String,
    badgeLabel: String,
    done: Boolean
) {
    val colors = RozHisabThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Shield,
            contentDescription = null,
            tint = if (done) colors.mint else MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                StatusPill(
                    label = badgeLabel,
                    containerColor = if (done) colors.mintContainer else colors.softCardElevated,
                    contentColor = if (done) colors.onMintContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ProfileScreen(
    strings: RozStrings,
    language: AppLanguage,
    displayName: String,
    email: String,
    emailVerified: Boolean,
    isOwner: Boolean,
    profile: UserProfile?,
    actionBusy: Boolean,
    onToggleLanguage: () -> Unit,
    onUpdateName: (String) -> Unit,
    onFreshVerify: () -> Unit,
    onDeleteConfirmed: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val colors = RozHisabThemeTokens.colors

    var showEditNameDialog by remember { mutableStateOf(false) }
    var draftName by remember(displayName) { mutableStateOf(displayName) }
    var deleteStep by remember { mutableStateOf(0) } // 0=hidden, 1=first confirm, 2=final confirm
    var deleteConfirmText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        CalmTopBar(
            title = strings.profile,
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayName.firstOrNull()?.uppercase() ?: "R",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (emailVerified) {
                                StatusPill(
                                    label = strings.verifiedBadge,
                                    containerColor = colors.mintContainer,
                                    contentColor = colors.onMintContainer,
                                    icon = Icons.Rounded.VerifiedUser
                                )
                            }
                            if (isOwner) {
                                StatusPill(
                                    label = strings.ownerBadge,
                                    containerColor = colors.goldContainer,
                                    contentColor = colors.onGoldContainer,
                                    icon = Icons.Rounded.Star
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                SecondaryBrandButton(
                    text = strings.editName,
                    icon = Icons.Rounded.Edit,
                    enabled = !actionBusy,
                    onClick = {
                        draftName = displayName
                        showEditNameDialog = true
                    },
                    modifier = Modifier.testTag("profile_edit_name_button")
                )
            }

            SectionCard {
                ProfileInfoRow(strings.emailLabel, email)
                Spacer(Modifier.height(12.dp))
                ProfileInfoRow(strings.roleLabel, if (isOwner) strings.roleOwner else strings.roleMember)
                Spacer(Modifier.height(12.dp))
                ProfileInfoRow(
                    strings.planLabel,
                    if (isOwner) strings.ownerFreeForever else (profile?.planType ?: "FREE")
                )
            }

            SectionCard {
                Text(
                    text = strings.freshSignInTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.freshSignInDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                SecondaryBrandButton(
                    text = strings.verifyNow,
                    enabled = !actionBusy,
                    onClick = onFreshVerify,
                    modifier = Modifier.testTag("profile_fresh_verify_button")
                )
            }

            // Danger Zone: Account & Data Deletion (Double Confirmation + Fresh Google Sign-In)
            SectionCard(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.deleteAccountTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.deleteAccountDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(14.dp))
                SecondaryBrandButton(
                    text = strings.deleteAccountTitle,
                    enabled = !actionBusy,
                    onClick = {
                        deleteConfirmText = ""
                        deleteStep = 1
                    },
                    modifier = Modifier.testTag("profile_delete_account_button")
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text(strings.editName) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { if (it.length <= 80) draftName = it },
                    label = { Text(strings.displayNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (draftName.trim().isNotEmpty()) {
                            onUpdateName(draftName.trim())
                            showEditNameDialog = false
                        }
                    },
                    modifier = Modifier.testTag("profile_name_save_button")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (deleteStep == 1) {
        AlertDialog(
            onDismissRequest = { deleteStep = 0 },
            title = { Text(strings.deleteStep1Title) },
            text = { Text(strings.deleteStep1Body) },
            confirmButton = {
                TextButton(
                    onClick = { deleteStep = 2 },
                    modifier = Modifier.testTag("delete_step1_continue")
                ) {
                    Text(strings.deleteProceed, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteStep = 0 }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (deleteStep == 2) {
        AlertDialog(
            onDismissRequest = { deleteStep = 0 },
            title = { Text(strings.deleteStep2Title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.deleteStep2Body, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = deleteConfirmText,
                        onValueChange = { deleteConfirmText = it.uppercase() },
                        label = { Text(strings.deleteTypeConfirmHint) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_confirm_input")
                    )
                }
            },
            confirmButton = {
                PrimaryBrandButton(
                    text = strings.deleteConfirmFinal,
                    enabled = deleteConfirmText == "DELETE",
                    onClick = {
                        deleteStep = 0
                        onDeleteConfirmed()
                    },
                    modifier = Modifier.testTag("delete_step2_final_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { deleteStep = 0 }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
