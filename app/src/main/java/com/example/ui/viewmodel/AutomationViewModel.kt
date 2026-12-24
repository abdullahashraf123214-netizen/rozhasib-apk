package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.AlarmScheduler
import com.example.automation.BootAlarmStore
import com.example.automation.NotificationHelper
import com.example.automation.RoutineScheduleConfig
import com.example.automation.ScheduledAlarmRecord
import com.example.data.firebase.AutomationLog
import com.example.data.firebase.AutomationRepository
import com.example.data.firebase.LedgerEntry
import com.example.data.firebase.ReceiptRecord
import com.example.data.firebase.RecurringRule
import com.example.data.firebase.ReminderItem
import com.example.data.firebase.TrashItem
import com.example.data.firebase.UserProfile
import com.example.data.firebase.daysRemainingUntil
import com.example.data.firebase.formatShortDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AutomationUiState(
    val busy: Boolean = false,
    val statusMessage: String? = null,
    val routines: RoutineScheduleConfig = RoutineScheduleConfig(),
    val expirySummary: String = "Free Plan · Active",
    val lastMonthlySummary: String? = null
)

class AutomationViewModel(
    private val repository: AutomationRepository,
    private val currentUserId: String,
    private val appContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AutomationUiState(routines = BootAlarmStore.loadRoutines(appContext))
    )
    val uiState: StateFlow<AutomationUiState> = _uiState.asStateFlow()

    val recurringRules: StateFlow<List<RecurringRule>> = repository.observeRecurringRules(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ledgerEntries: StateFlow<List<LedgerEntry>> = repository.observeLedgerEntries(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reminders: StateFlow<List<ReminderItem>> = repository.observeReminders(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val trashItems: StateFlow<List<TrashItem>> = repository.observeTrashItems(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val automationLogs: StateFlow<List<AutomationLog>> = repository.observeAutomationLogs(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val receipts: StateFlow<List<ReceiptRecord>> = repository.observeReceipts(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var seenReceiptIds = emptySet<String>()
    private var initializedReceipts = false

    init {
        NotificationHelper.ensureChannels(appContext)
        viewModelScope.launch {
            receipts.collect { list ->
                if (!initializedReceipts) {
                    seenReceiptIds = list.map { it.id }.toSet()
                    initializedReceipts = true
                } else {
                    val fresh = list.filter { it.id !in seenReceiptIds }
                    fresh.forEach { rec ->
                        NotificationHelper.showAutomationNotification(
                            context = appContext,
                            notificationId = rec.receiptNumber.hashCode().coerceAtLeast(100),
                            title = "Payment Receipt Ready",
                            body = "${rec.itemLabel} · Receipt #${rec.receiptNumber}"
                        )
                        repository.logAutomation(
                            kind = "RECEIPT_ALERT",
                            title = "Receipt received · #${rec.receiptNumber}",
                            details = rec.itemLabel
                        )
                    }
                    seenReceiptIds = list.map { it.id }.toSet()
                }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun updateRoutineConfig(
        isHindi: Boolean,
        transform: (RoutineScheduleConfig) -> RoutineScheduleConfig
    ) {
        val next = transform(_uiState.value.routines)
        BootAlarmStore.saveRoutines(appContext, next)
        AlarmScheduler.syncRoutineAlarms(appContext, next, isHindi)
        _uiState.update { it.copy(routines = next) }
    }

    fun runAllChecks(profile: UserProfile?, isOwner: Boolean, isHindi: Boolean) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true) }
            val now = System.currentTimeMillis()
            val cfg = _uiState.value.routines

            // 1. Sync pending writes
            repository.flushPendingSync()
            repository.logAutomation(
                kind = "SYNC",
                title = "Cloud sync verified",
                details = "Checked pending writes and refreshed automation state."
            )

            // 2. Run due recurring entries
            val posted = repository.runDueRecurringEntries(recurringRules.value, forceRunAllEnabled = false)
                .getOrDefault(0)

            // 3. Plan & trial expiry check
            val expiryText = evaluateExpiry(profile, isOwner)
            if (cfg.autoExpiryRemindersEnabled) {
                repository.logAutomation(
                    kind = "EXPIRY_CHECK",
                    title = "Expiry check completed",
                    details = expiryText
                )
            }

            // 4. 30-day trash cleanup
            val cleaned = if (cfg.autoTrashCleanupEnabled) {
                repository.runTrashCleanup(trashItems.value).getOrDefault(0)
            } else 0

            // 5. Monthly summary (once per month automatically)
            val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(now))
            var summaryResult = _uiState.value.lastMonthlySummary
            if (cfg.autoMonthlySummaryEnabled && cfg.lastMonthlySummaryKey != monthKey) {
                summaryResult = repository.runMonthlySummary(ledgerEntries.value).getOrNull()
            }

            // 6. Sync offline alarm routines
            AlarmScheduler.syncRoutineAlarms(appContext, cfg, isHindi)

            val updatedCfg = cfg.copy(
                lastSyncMillis = now,
                lastExpiryCheckMillis = now,
                lastTrashCleanupMillis = if (cfg.autoTrashCleanupEnabled) now else cfg.lastTrashCleanupMillis,
                lastMonthlySummaryKey = if (cfg.autoMonthlySummaryEnabled) monthKey else cfg.lastMonthlySummaryKey
            )
            BootAlarmStore.saveRoutines(appContext, updatedCfg)

            val msg = if (isHindi) {
                "जांच पूरी: $posted ऑटो एंट्री, $cleaned ट्रैश साफ"
            } else {
                "Checks done: $posted recurring posted, $cleaned trash cleaned"
            }
            _uiState.update {
                it.copy(
                    busy = false,
                    routines = updatedCfg,
                    expirySummary = expiryText,
                    lastMonthlySummary = summaryResult,
                    statusMessage = msg
                )
            }
        }
    }

    private fun evaluateExpiry(profile: UserProfile?, isOwner: Boolean): String {
        if (isOwner) return "Owner · Free Forever"
        if (profile == null) return "Free Plan · Active"
        val planEnd = profile.planExpiresAt?.toDate()?.time
        val trialEnd = profile.trialExpiresAt?.toDate()?.time
        return when {
            planEnd != null && planEnd > System.currentTimeMillis() -> {
                val days = daysRemainingUntil(planEnd)
                if (days <= 3) {
                    NotificationHelper.showAutomationNotification(
                        appContext,
                        920_001,
                        "Plan Expiry Reminder",
                        "Your ${profile.planType} plan ends on ${formatShortDate(planEnd)} ($days day(s) left)."
                    )
                }
                "${profile.planType} · $days day(s) left"
            }
            planEnd != null && planEnd <= System.currentTimeMillis() -> {
                "Plan expired on ${formatShortDate(planEnd)}"
            }
            trialEnd != null && trialEnd > System.currentTimeMillis() -> {
                val days = daysRemainingUntil(trialEnd)
                "3-day trial · $days day(s) left"
            }
            else -> "${profile.planType} · Active"
        }
    }

    fun generateMonthlySummaryNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true) }
            val res = repository.runMonthlySummary(ledgerEntries.value)
            _uiState.update {
                it.copy(
                    busy = false,
                    lastMonthlySummary = res.getOrNull(),
                    statusMessage = res.getOrNull() ?: res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun addRecurringRule(
        title: String,
        entryType: String,
        category: String,
        paymentMode: String,
        amountRupeesText: String,
        frequency: String,
        dueNow: Boolean
    ) {
        val parsedPaise = parseRupeesToPaise(amountRupeesText)
        if (parsedPaise == null || parsedPaise <= 0L) {
            _uiState.update { it.copy(statusMessage = "Enter a valid amount greater than 0.") }
            return
        }
        viewModelScope.launch {
            val trigger = if (dueNow) System.currentTimeMillis() else {
                AlarmScheduler.nextRepeatMillis(System.currentTimeMillis(), frequency)
                    ?: (System.currentTimeMillis() + 86_400_000L)
            }
            val res = repository.saveRecurringRule(
                title = title,
                entryType = entryType,
                category = category,
                paymentMode = paymentMode,
                amountPaise = parsedPaise,
                frequency = frequency,
                nextDueMillis = trigger
            )
            _uiState.update {
                it.copy(statusMessage = if (res.isSuccess) "Recurring entry saved." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun toggleRecurringRule(rule: RecurringRule, enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleRecurringRule(rule.id, enabled)
            if (res.isFailure) {
                _uiState.update { it.copy(statusMessage = res.exceptionOrNull()?.localizedMessage) }
            }
        }
    }

    fun postRecurringNow(rule: RecurringRule) {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true) }
            val res = repository.runDueRecurringEntries(listOf(rule), forceRunAllEnabled = true)
            _uiState.update {
                it.copy(
                    busy = false,
                    statusMessage = if (res.isSuccess) "Posted '${rule.title}' to ledger." else res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun postAllDueRecurring() {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true) }
            val res = repository.runDueRecurringEntries(recurringRules.value, forceRunAllEnabled = false)
            val count = res.getOrDefault(0)
            _uiState.update {
                it.copy(
                    busy = false,
                    statusMessage = if (res.isSuccess) {
                        if (count == 0) "No recurring entries are due right now." else "Posted $count due entry(ies)."
                    } else res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun trashRecurringRule(rule: RecurringRule) {
        viewModelScope.launch {
            val res = repository.moveRecurringRuleToTrash(rule)
            _uiState.update {
                it.copy(statusMessage = if (res.isSuccess) "Moved to 30-day Trash." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun addReminder(
        title: String,
        kind: String,
        note: String,
        triggerAtMillis: Long,
        repeat: String
    ) {
        viewModelScope.launch {
            val res = repository.saveReminder(title, kind, note, triggerAtMillis, repeat)
            res.onSuccess { item ->
                AlarmScheduler.scheduleReminder(
                    appContext,
                    ScheduledAlarmRecord(
                        reminderId = item.id,
                        alarmCode = item.alarmCode,
                        title = item.title,
                        body = item.note ?: "RozHisab ${item.kind.lowercase().replace('_', ' ')} reminder",
                        triggerAtMillis = item.triggerAtMillis,
                        repeat = item.repeat,
                        kind = item.kind
                    )
                )
                repository.logAutomation(
                    kind = "REMINDER",
                    title = "Alarm scheduled",
                    details = "${item.title} (${item.repeat})"
                )
                _uiState.update { it.copy(statusMessage = "Offline reminder scheduled.") }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = err.localizedMessage) }
            }
        }
    }

    fun markReminderDone(item: ReminderItem) {
        viewModelScope.launch {
            AlarmScheduler.cancelReminder(appContext, item.alarmCode)
            val nextMillis = AlarmScheduler.nextRepeatMillis(item.triggerAtMillis, item.repeat)
            val res = if (nextMillis != null) {
                AlarmScheduler.scheduleReminder(
                    appContext,
                    ScheduledAlarmRecord(
                        reminderId = item.id,
                        alarmCode = item.alarmCode,
                        title = item.title,
                        body = item.note ?: "RozHisab reminder",
                        triggerAtMillis = nextMillis,
                        repeat = item.repeat,
                        kind = item.kind
                    )
                )
                repository.updateReminderStatus(item.id, enabled = true, done = false, triggerAtMillis = nextMillis)
            } else {
                repository.updateReminderStatus(item.id, enabled = false, done = true)
            }
            _uiState.update {
                it.copy(
                    statusMessage = if (res.isSuccess) {
                        if (nextMillis != null) "Done! Next repeat scheduled." else "Reminder marked done."
                    } else res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun snoozeReminder(item: ReminderItem, minutes: Int = 10) {
        viewModelScope.launch {
            val snoozeAt = System.currentTimeMillis() + minutes * 60_000L
            AlarmScheduler.scheduleReminder(
                appContext,
                ScheduledAlarmRecord(
                    reminderId = item.id,
                    alarmCode = item.alarmCode,
                    title = item.title,
                    body = item.note ?: "Snoozed reminder",
                    triggerAtMillis = snoozeAt,
                    repeat = item.repeat,
                    kind = item.kind
                )
            )
            repository.updateReminderStatus(item.id, enabled = true, done = false, triggerAtMillis = snoozeAt)
            _uiState.update { it.copy(statusMessage = "Snoozed for $minutes minutes.") }
        }
    }

    fun trashReminder(item: ReminderItem) {
        viewModelScope.launch {
            AlarmScheduler.cancelReminder(appContext, item.alarmCode)
            val res = repository.moveReminderToTrash(item)
            _uiState.update {
                it.copy(statusMessage = if (res.isSuccess) "Moved to 30-day Trash." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun restoreFromTrash(item: TrashItem) {
        viewModelScope.launch {
            val res = repository.restoreTrashItem(item)
            res.onSuccess { restoredRem ->
                if (restoredRem != null) {
                    AlarmScheduler.scheduleReminder(
                        appContext,
                        ScheduledAlarmRecord(
                            reminderId = restoredRem.id,
                            alarmCode = restoredRem.alarmCode,
                            title = restoredRem.title,
                            body = restoredRem.note ?: "Restored reminder",
                            triggerAtMillis = restoredRem.triggerAtMillis,
                            repeat = restoredRem.repeat,
                            kind = restoredRem.kind
                        )
                    )
                }
                _uiState.update { it.copy(statusMessage = "Restored '${item.title}'.") }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = err.localizedMessage) }
            }
        }
    }

    fun deleteTrashForever(item: TrashItem) {
        viewModelScope.launch {
            val res = repository.deleteTrashItemForever(item.id)
            _uiState.update {
                it.copy(statusMessage = if (res.isSuccess) "Deleted permanently." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun cleanExpiredTrashNow() {
        viewModelScope.launch {
            val res = repository.runTrashCleanup(trashItems.value)
            val cleaned = res.getOrDefault(0)
            _uiState.update {
                it.copy(statusMessage = if (cleaned == 0) "No expired items to clean." else "Cleaned $cleaned expired item(s).")
            }
        }
    }

    private fun parseRupeesToPaise(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        return try {
            val parts = cleaned.split(".")
            if (parts.size > 2) return null
            val rupees = parts[0].ifEmpty { "0" }.toLong()
            val paisePart = if (parts.size == 2) {
                parts[1].take(2).padEnd(2, '0').toLong()
            } else 0L
            if (rupees < 0 || paisePart < 0) null else (rupees * 100L) + paisePart
        } catch (_: NumberFormatException) {
            null
        }
    }
}
