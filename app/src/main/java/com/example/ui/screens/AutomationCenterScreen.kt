package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automation.AlarmScheduler
import com.example.automation.NotificationHelper
import com.example.core.AppLanguage
import com.example.core.localization.RozStrings
import com.example.core.localization.automationStringsFor
import com.example.data.firebase.AutomationLog
import com.example.data.firebase.ReceiptRecord
import com.example.data.firebase.TrashItem
import com.example.data.firebase.UserProfile
import com.example.data.firebase.daysRemainingUntil
import com.example.data.firebase.formatPaiseToRupees
import com.example.data.firebase.formatShortDateTime
import com.example.ui.components.CalmTopBar
import com.example.ui.components.PrimaryBrandButton
import com.example.ui.components.SecondaryBrandButton
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.RozHisabThemeTokens
import com.example.ui.viewmodel.AutomationViewModel

@Composable
fun AutomationCenterScreen(
    vm: AutomationViewModel,
    strings: RozStrings,
    language: AppLanguage,
    profile: UserProfile?,
    isOwner: Boolean,
    onToggleLanguage: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val autoStrings = remember(language) { automationStringsFor(language) }
    val ui by vm.uiState.collectAsStateWithLifecycle()
    val recurring by vm.recurringRules.collectAsStateWithLifecycle()
    val entries by vm.ledgerEntries.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val trash by vm.trashItems.collectAsStateWithLifecycle()
    val logs by vm.automationLogs.collectAsStateWithLifecycle()
    val receipts by vm.receipts.collectAsStateWithLifecycle()
    val colors = RozHisabThemeTokens.colors

    var selectedTab by remember { mutableIntStateOf(0) }
    var notifGranted by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    var exactAlarmGranted by remember { mutableStateOf(AlarmScheduler.canScheduleExactAlarms(context)) }
    var pendingDeleteTrash by remember { mutableStateOf<TrashItem?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
    }

    LaunchedEffect(ui.statusMessage) {
        val msg = ui.statusMessage ?: return@LaunchedEffect
        onShowMessage(msg)
        vm.consumeMessage()
    }

    val tabs = listOf(
        autoStrings.tabOverview,
        autoStrings.tabRecurring,
        autoStrings.tabReminders,
        autoStrings.tabTrash,
        autoStrings.tabActivity
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        CalmTopBar(
            title = autoStrings.title,
            backContentDescription = strings.back,
            onBack = onBack,
            language = language,
            onToggleLanguage = onToggleLanguage
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            // Top summary header & Run All button
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = autoStrings.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PrimaryBrandButton(
                    text = if (ui.busy) autoStrings.runningChecks else autoStrings.runAllNow,
                    loading = ui.busy,
                    icon = Icons.Rounded.PlayArrow,
                    onClick = {
                        exactAlarmGranted = AlarmScheduler.canScheduleExactAlarms(context)
                        notifGranted = NotificationHelper.hasNotificationPermission(context)
                        vm.runAllChecks(profile, isOwner, language == AppLanguage.HINDI)
                    },
                    modifier = Modifier.testTag("automation_run_all_button")
                )
            }

            Spacer(Modifier.height(10.dp))

            // Scrollable Tab Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("automation_tab_$idx")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        // Permission readiness banners
                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            SectionCard(containerColor = colors.goldContainer.copy(alpha = 0.6f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = colors.onGoldContainer
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(autoStrings.notifTitle, style = MaterialTheme.typography.titleSmall)
                                        Text(autoStrings.notifDesc, style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(
                                        onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                        modifier = Modifier.testTag("auto_allow_notif_button")
                                    ) {
                                        Text(autoStrings.notifAllow)
                                    }
                                }
                            }
                        }

                        if (!exactAlarmGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            SectionCard(containerColor = colors.goldContainer.copy(alpha = 0.6f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Alarm,
                                        contentDescription = null,
                                        tint = colors.onGoldContainer
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(autoStrings.exactAlarmTitle, style = MaterialTheme.typography.titleSmall)
                                        Text(autoStrings.exactAlarmDesc, style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(
                                        onClick = {
                                            try {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                        data = Uri.parse("package:${context.packageName}")
                                                    }
                                                )
                                            } catch (_: Exception) {
                                                onShowMessage("Open system settings to allow exact alarms.")
                                            }
                                        },
                                        modifier = Modifier.testTag("auto_allow_exact_alarm_button")
                                    ) {
                                        Text(autoStrings.exactAlarmAllow)
                                    }
                                }
                            }
                        }

                        // Compact stats row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MiniStatCard(autoStrings.activeRulesCount, recurring.count { it.enabled }.toString(), Modifier.weight(1f))
                            MiniStatCard(autoStrings.activeRemindersCount, reminders.count { it.enabled && !it.done }.toString(), Modifier.weight(1f))
                            MiniStatCard(autoStrings.trashCount, trash.size.toString(), Modifier.weight(1f))
                        }

                        // Status card
                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(autoStrings.lastSyncLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatShortDateTime(ui.routines.lastSyncMillis), style = MaterialTheme.typography.titleSmall)
                                }
                                StatusPill(
                                    label = if (exactAlarmGranted) autoStrings.exactAlarmReady else autoStrings.offlineBadge,
                                    containerColor = colors.mintContainer,
                                    contentColor = colors.onMintContainer,
                                    icon = Icons.Rounded.Sync
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(autoStrings.planExpiryLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(ui.expirySummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            if (!ui.lastMonthlySummary.isNullOrBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(ui.lastMonthlySummary.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(12.dp))
                            SecondaryBrandButton(
                                text = autoStrings.generateSummaryNow,
                                icon = Icons.Rounded.AutoMode,
                                onClick = { vm.generateMonthlySummaryNow() },
                                modifier = Modifier.testTag("auto_generate_summary_button")
                            )
                        }

                        // Routine Toggles
                        SectionCard {
                            Text(autoStrings.routinesTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(8.dp))
                            RoutineToggleRow(
                                title = autoStrings.eveningSummaryTitle,
                                desc = autoStrings.eveningSummaryDesc,
                                checked = ui.routines.eveningSummaryEnabled,
                                tag = "routine_evening_switch"
                            ) { on ->
                                vm.updateRoutineConfig(language == AppLanguage.HINDI) { it.copy(eveningSummaryEnabled = on) }
                            }
                            RoutineToggleRow(
                                title = autoStrings.nightCashTitle,
                                desc = autoStrings.nightCashDesc,
                                checked = ui.routines.nightCashCheckEnabled,
                                tag = "routine_night_switch"
                            ) { on ->
                                vm.updateRoutineConfig(language == AppLanguage.HINDI) { it.copy(nightCashCheckEnabled = on) }
                            }
                            RoutineToggleRow(
                                title = autoStrings.weeklyBackupTitle,
                                desc = autoStrings.weeklyBackupDesc,
                                checked = ui.routines.weeklyBackupReminderEnabled,
                                tag = "routine_backup_switch"
                            ) { on ->
                                vm.updateRoutineConfig(language == AppLanguage.HINDI) { it.copy(weeklyBackupReminderEnabled = on) }
                            }
                            RoutineToggleRow(
                                title = autoStrings.monthlySummaryTitle,
                                desc = autoStrings.monthlySummaryDesc,
                                checked = ui.routines.autoMonthlySummaryEnabled,
                                tag = "routine_monthly_switch"
                            ) { on ->
                                vm.updateRoutineConfig(language == AppLanguage.HINDI) { it.copy(autoMonthlySummaryEnabled = on) }
                            }
                            RoutineToggleRow(
                                title = autoStrings.trashCleanupTitle,
                                desc = autoStrings.trashCleanupDesc,
                                checked = ui.routines.autoTrashCleanupEnabled,
                                tag = "routine_trash_switch"
                            ) { on ->
                                vm.updateRoutineConfig(language == AppLanguage.HINDI) { it.copy(autoTrashCleanupEnabled = on) }
                            }
                            RoutineToggleRow(
                                title = autoStrings.expiryCheckTitle,
                                desc = autoStrings.expiryCheckDesc,
                                checked = ui.routines.autoExpiryRemindersEnabled,
                                tag = "routine_expiry_switch"
                            ) { on ->
                                vm.updateRoutineConfig(language == AppLanguage.HINDI) { it.copy(autoExpiryRemindersEnabled = on) }
                            }
                        }

                        // Approved Receipts Watcher
                        SectionCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(autoStrings.receiptsTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(8.dp))
                            if (receipts.isEmpty()) {
                                Text(autoStrings.receiptsEmpty, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                receipts.forEach { r ->
                                    ReceiptRow(r)
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                        }
                    }

                    1 -> RecurringAutomationTab(
                        autoStrings = autoStrings,
                        rules = recurring,
                        entries = entries,
                        onAddRule = { title, type, cat, mode, amt, freq, dueNow ->
                            vm.addRecurringRule(title, type, cat, mode, amt, freq, dueNow)
                        },
                        onToggleRule = { rule, on -> vm.toggleRecurringRule(rule, on) },
                        onPostRuleNow = { vm.postRecurringNow(it) },
                        onPostAllDue = { vm.postAllDueRecurring() },
                        onTrashRule = { vm.trashRecurringRule(it) }
                    )

                    2 -> RemindersAutomationTab(
                        autoStrings = autoStrings,
                        reminders = reminders,
                        onAddReminder = { title, kind, note, triggerAt, repeat ->
                            vm.addReminder(title, kind, note, triggerAt, repeat)
                        },
                        onMarkDone = { vm.markReminderDone(it) },
                        onSnooze = { vm.snoozeReminder(it, 10) },
                        onTrash = { vm.trashReminder(it) }
                    )

                    3 -> {
                        SectionCard {
                            Text(autoStrings.trashTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(autoStrings.trashSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            SecondaryBrandButton(
                                text = autoStrings.cleanExpiredNow,
                                icon = Icons.Rounded.CleaningServices,
                                onClick = { vm.cleanExpiredTrashNow() },
                                modifier = Modifier.testTag("trash_clean_expired_button")
                            )
                        }
                        if (trash.isEmpty()) {
                            SectionCard {
                                Text(autoStrings.trashEmpty, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            trash.forEach { item ->
                                val daysLeft = daysRemainingUntil(item.expiresAtMillis)
                                SectionCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                                            Text(item.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(
                                            label = String.format(autoStrings.daysLeftFormat, daysLeft),
                                            containerColor = colors.goldContainer,
                                            contentColor = colors.onGoldContainer
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        SecondaryBrandButton(
                                            text = autoStrings.restore,
                                            icon = Icons.Rounded.RestoreFromTrash,
                                            onClick = { vm.restoreFromTrash(item) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = { pendingDeleteTrash = item },
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(autoStrings.deleteForever, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        if (logs.isEmpty()) {
                            SectionCard {
                                Text(autoStrings.logsEmpty, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            logs.forEach { log ->
                                AutomationLogRow(log)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    pendingDeleteTrash?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTrash = null },
            title = { Text(autoStrings.deleteConfirmTitle) },
            text = { Text(autoStrings.deleteConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteTrashForever(target)
                        pendingDeleteTrash = null
                    }
                ) {
                    Text(autoStrings.deleteForever, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTrash = null }) {
                    Text(autoStrings.cancel)
                }
            }
        )
    }
}

@Composable
private fun MiniStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = RozHisabThemeTokens.colors.softCard,
        border = BorderStroke(1.dp, RozHisabThemeTokens.colors.subtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RoutineToggleRow(
    title: String,
    desc: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun ReceiptRow(receipt: ReceiptRecord) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(receipt.itemLabel, style = MaterialTheme.typography.titleSmall)
            Text("#${receipt.receiptNumber} · UTR ${receipt.utrReference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text = formatPaiseToRupees(receipt.amountPaise),
            style = MaterialTheme.typography.titleSmall,
            color = RozHisabThemeTokens.colors.mint
        )
    }
}

@Composable
private fun AutomationLogRow(log: AutomationLog) {
    SectionCard {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(log.title, style = MaterialTheme.typography.titleSmall)
                Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(formatShortDateTime(log.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
