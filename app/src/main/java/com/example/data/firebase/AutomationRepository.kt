package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.automation.AlarmScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class AutomationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeRecurringRules(uid: String): Flow<List<RecurringRule>> =
        userDoc(uid).collection("recurring_entries")
            .orderBy("nextDueMillis", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(RecurringRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .unwrapError(uid, "users/$uid/recurring_entries")

    fun observeLedgerEntries(uid: String): Flow<List<LedgerEntry>> =
        userDoc(uid).collection("ledger_entries")
            .orderBy("recordedAtMillis", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { snap -> snap.toObjects(LedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .unwrapError(uid, "users/$uid/ledger_entries")

    fun observeReminders(uid: String): Flow<List<ReminderItem>> =
        userDoc(uid).collection("reminders")
            .orderBy("triggerAtMillis", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(ReminderItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .unwrapError(uid, "users/$uid/reminders")

    fun observeTrashItems(uid: String): Flow<List<TrashItem>> =
        userDoc(uid).collection("trash_items")
            .orderBy("deletedAtMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(TrashItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .unwrapError(uid, "users/$uid/trash_items")

    fun observeAutomationLogs(uid: String): Flow<List<AutomationLog>> =
        userDoc(uid).collection("automation_logs")
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { snap -> snap.toObjects(AutomationLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .unwrapError(uid, "users/$uid/automation_logs")

    fun observeReceipts(uid: String): Flow<List<ReceiptRecord>> =
        userDoc(uid).collection("receipts")
            .orderBy("issuedAtMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(ReceiptRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .unwrapError(uid, "users/$uid/receipts")

    private fun <T> Flow<T>.unwrapError(uid: String, path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
        }
        throw error
    }

    suspend fun saveRecurringRule(
        title: String,
        entryType: String,
        category: String,
        paymentMode: String,
        amountPaise: Long,
        frequency: String,
        nextDueMillis: Long
    ): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        val cleanCategory = category.trim().ifBlank { "General" }.take(40)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Title is required."))
        if (amountPaise < 1L || amountPaise > 99_999_999_900L) {
            return Result.failure(IllegalArgumentException("Amount must be greater than zero."))
        }
        var path = "users/unknown/recurring_entries"
        return try {
            val uid = requireUid()
            val ruleId = "rec_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            path = "users/$uid/recurring_entries/$ruleId"
            val payload = mapOf(
                "title" to cleanTitle,
                "entryType" to entryType,
                "category" to cleanCategory,
                "paymentMode" to paymentMode,
                "amountPaise" to amountPaise,
                "frequency" to frequency,
                "nextDueMillis" to nextDueMillis.coerceAtLeast(System.currentTimeMillis() - 60_000L),
                "enabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("recurring_entries").document(ruleId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRecurringRule(ruleId: String, enabled: Boolean): Result<Unit> {
        var path = "users/unknown/recurring_entries/$ruleId"
        return try {
            val uid = requireUid()
            path = "users/$uid/recurring_entries/$ruleId"
            userDoc(uid).collection("recurring_entries").document(ruleId)
                .update(mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun moveRecurringRuleToTrash(rule: RecurringRule): Result<String> {
        var path = "users/unknown/trash_items"
        return try {
            val uid = requireUid()
            val trashId = "tr_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            val now = System.currentTimeMillis()
            val expires = now + THIRTY_DAYS_MS
            path = "users/$uid/trash_items/$trashId"
            val payload = mapOf(
                "title" to rule.title,
                "entryType" to rule.entryType,
                "category" to rule.category,
                "paymentMode" to rule.paymentMode,
                "amountPaise" to rule.amountPaise,
                "frequency" to rule.frequency,
                "nextDueMillis" to rule.nextDueMillis,
                "enabled" to rule.enabled
            )
            val trashData = mapOf(
                "itemType" to "RECURRING_RULE",
                "originalId" to rule.id,
                "title" to rule.title,
                "summary" to "${formatPaiseToRupees(rule.amountPaise)} · ${rule.frequency}",
                "payload" to payload,
                "deletedAtMillis" to now,
                "expiresAtMillis" to expires,
                "createdAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("trash_items").document(trashId).set(trashData).await()
            userDoc(uid).collection("recurring_entries").document(rule.id).delete().await()
            Result.success(trashId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveReminder(
        title: String,
        kind: String,
        note: String,
        triggerAtMillis: Long,
        repeat: String
    ): Result<ReminderItem> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Title is required."))
        val cleanNote = note.trim().take(240)
        val alarmCode = (System.currentTimeMillis() % 800_000L).toInt().coerceAtLeast(1)
        var path = "users/unknown/reminders"
        return try {
            val uid = requireUid()
            val reminderId = "rem_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            path = "users/$uid/reminders/$reminderId"
            val payload = buildMap<String, Any> {
                put("title", cleanTitle)
                put("kind", kind)
                if (cleanNote.isNotEmpty()) put("note", cleanNote)
                put("triggerAtMillis", triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L))
                put("repeat", repeat)
                put("enabled", true)
                put("done", false)
                put("alarmCode", alarmCode)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).collection("reminders").document(reminderId).set(payload).await()
            Result.success(
                ReminderItem(
                    id = reminderId,
                    title = cleanTitle,
                    kind = kind,
                    note = cleanNote.ifEmpty { null },
                    triggerAtMillis = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L),
                    repeat = repeat,
                    enabled = true,
                    done = false,
                    alarmCode = alarmCode
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReminderStatus(
        reminderId: String,
        enabled: Boolean,
        done: Boolean,
        triggerAtMillis: Long? = null
    ): Result<Unit> {
        var path = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUid()
            path = "users/$uid/reminders/$reminderId"
            val updates = buildMap<String, Any> {
                put("enabled", enabled)
                put("done", done)
                if (triggerAtMillis != null) put("triggerAtMillis", triggerAtMillis)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).collection("reminders").document(reminderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun moveReminderToTrash(item: ReminderItem): Result<String> {
        var path = "users/unknown/trash_items"
        return try {
            val uid = requireUid()
            val trashId = "tr_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            val now = System.currentTimeMillis()
            val expires = now + THIRTY_DAYS_MS
            path = "users/$uid/trash_items/$trashId"
            val payload = buildMap<String, Any> {
                put("title", item.title)
                put("kind", item.kind)
                if (!item.note.isNullOrBlank()) put("note", item.note)
                put("triggerAtMillis", item.triggerAtMillis)
                put("repeat", item.repeat)
                put("enabled", true)
                put("done", false)
                put("alarmCode", item.alarmCode.coerceAtLeast(1))
            }
            val trashData = mapOf(
                "itemType" to "REMINDER",
                "originalId" to item.id,
                "title" to item.title,
                "summary" to "${item.kind} · ${item.repeat}",
                "payload" to payload,
                "deletedAtMillis" to now,
                "expiresAtMillis" to expires,
                "createdAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("trash_items").document(trashId).set(trashData).await()
            userDoc(uid).collection("reminders").document(item.id).delete().await()
            Result.success(trashId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreTrashItem(item: TrashItem): Result<ReminderItem?> {
        var path = "users/unknown/trash_items/${item.id}"
        return try {
            val uid = requireUid()
            val data = item.payload
            val restoredReminder: ReminderItem? = when (item.itemType) {
                "RECURRING_RULE" -> {
                    val ruleId = item.originalId.ifBlank { "rec_${UUID.randomUUID().toString().replace("-", "").take(20)}" }
                    val restoredMap = mapOf(
                        "title" to ((data["title"] as? String)?.take(80) ?: item.title),
                        "entryType" to ((data["entryType"] as? String) ?: "BILL"),
                        "category" to ((data["category"] as? String)?.take(40) ?: "Bills"),
                        "paymentMode" to ((data["paymentMode"] as? String) ?: "UPI"),
                        "amountPaise" to ((data["amountPaise"] as? Number)?.toLong()?.coerceAtLeast(1L) ?: 100L),
                        "frequency" to ((data["frequency"] as? String) ?: "MONTHLY"),
                        "nextDueMillis" to ((data["nextDueMillis"] as? Number)?.toLong()?.coerceAtLeast(1L) ?: System.currentTimeMillis() + 86_400_000L),
                        "enabled" to ((data["enabled"] as? Boolean) ?: true),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    userDoc(uid).collection("recurring_entries").document(ruleId).set(restoredMap).await()
                    null
                }
                else -> {
                    val remId = item.originalId.ifBlank { "rem_${UUID.randomUUID().toString().replace("-", "").take(20)}" }
                    val trigger = ((data["triggerAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis() + 3_600_000L)
                        .coerceAtLeast(System.currentTimeMillis() + 10_000L)
                    val alarmCode = ((data["alarmCode"] as? Number)?.toInt() ?: 1).coerceAtLeast(1)
                    val note = (data["note"] as? String)?.take(240)
                    val restoredMap = buildMap<String, Any> {
                        put("title", ((data["title"] as? String)?.take(80) ?: item.title))
                        put("kind", ((data["kind"] as? String) ?: "TASK"))
                        if (!note.isNullOrBlank()) put("note", note)
                        put("triggerAtMillis", trigger)
                        put("repeat", ((data["repeat"] as? String) ?: "ONCE"))
                        put("enabled", true)
                        put("done", false)
                        put("alarmCode", alarmCode)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    userDoc(uid).collection("reminders").document(remId).set(restoredMap).await()
                    ReminderItem(
                        id = remId,
                        title = restoredMap["title"] as String,
                        kind = restoredMap["kind"] as String,
                        note = note,
                        triggerAtMillis = trigger,
                        repeat = restoredMap["repeat"] as String,
                        enabled = true,
                        done = false,
                        alarmCode = alarmCode
                    )
                }
            }
            userDoc(uid).collection("trash_items").document(item.id).delete().await()
            Result.success(restoredReminder)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTrashItemForever(trashId: String): Result<Unit> {
        var path = "users/unknown/trash_items/$trashId"
        return try {
            val uid = requireUid()
            path = "users/$uid/trash_items/$trashId"
            userDoc(uid).collection("trash_items").document(trashId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Posts all active due recurring rules as real LedgerEntry docs (integer paise),
     * advances each rule's nextDueMillis, and records an AutomationLog.
     */
    suspend fun runDueRecurringEntries(rules: List<RecurringRule>, forceRunAllEnabled: Boolean = false): Result<Int> {
        var path = "users/unknown/ledger_entries"
        return try {
            val uid = requireUid()
            val now = System.currentTimeMillis()
            val targets = rules.filter {
                it.enabled && (forceRunAllEnabled || it.nextDueMillis <= now)
            }
            if (targets.isEmpty()) return Result.success(0)

            var postedCount = 0
            for (rule in targets) {
                val entryId = "led_${UUID.randomUUID().toString().replace("-", "").take(20)}"
                path = "users/$uid/ledger_entries/$entryId"
                val entryPayload = mapOf(
                    "title" to rule.title,
                    "entryType" to rule.entryType,
                    "category" to rule.category,
                    "paymentMode" to rule.paymentMode,
                    "amountPaise" to rule.amountPaise,
                    "sourceRuleId" to rule.id,
                    "autoGenerated" to true,
                    "recordedAtMillis" to now,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).collection("ledger_entries").document(entryId).set(entryPayload).await()

                val nextDue = AlarmScheduler.nextRepeatMillis(
                    baseMillis = maxOf(rule.nextDueMillis, now),
                    repeat = rule.frequency
                ) ?: (now + 86_400_000L)

                userDoc(uid).collection("recurring_entries").document(rule.id)
                    .update(
                        mapOf(
                            "nextDueMillis" to nextDue,
                            "lastRunMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
                postedCount++
            }
            logAutomation(
                kind = "RECURRING_RUN",
                title = "Recurring entries posted ($postedCount)",
                details = "Automatically added $postedCount scheduled ledger record(s)."
            )
            Result.success(postedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes trash items past their 30-day retention window.
     */
    suspend fun runTrashCleanup(items: List<TrashItem>): Result<Int> {
        var path = "users/unknown/trash_items"
        return try {
            val uid = requireUid()
            val now = System.currentTimeMillis()
            val expired = items.filter { it.expiresAtMillis <= now }
            for (item in expired) {
                path = "users/$uid/trash_items/${item.id}"
                userDoc(uid).collection("trash_items").document(item.id).delete().await()
            }
            logAutomation(
                kind = "TRASH_CLEANUP",
                title = "30-day trash cleanup",
                details = if (expired.isEmpty()) "No expired trash items found." else "Cleaned ${expired.size} expired item(s)."
            )
            Result.success(expired.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun runMonthlySummary(entries: List<LedgerEntry>): Result<String> {
        return try {
            val cal = Calendar.getInstance()
            val month = cal.get(Calendar.MONTH)
            val year = cal.get(Calendar.YEAR)
            val monthEntries = entries.filter { e ->
                val c = Calendar.getInstance().apply { timeInMillis = e.recordedAtMillis }
                c.get(Calendar.MONTH) == month && c.get(Calendar.YEAR) == year
            }
            val income = monthEntries.filter { it.entryType == "INCOME" }.sumOf { it.amountPaise }
            val expense = monthEntries.filter { it.entryType != "INCOME" }.sumOf { it.amountPaise }
            val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())
            val summary = "$monthLabel · In: ${formatPaiseToRupees(income)} · Out: ${formatPaiseToRupees(expense)} (${monthEntries.size} entries)"
            logAutomation(
                kind = "MONTHLY_SUMMARY",
                title = "Monthly summary · $monthLabel",
                details = summary
            )
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logAutomation(kind: String, title: String, details: String): Result<Unit> {
        var path = "users/unknown/automation_logs"
        return try {
            val uid = requireUid()
            val logId = "alog_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            path = "users/$uid/automation_logs/$logId"
            val payload = mapOf(
                "kind" to kind,
                "title" to title.take(80),
                "details" to details.take(280),
                "createdAtMillis" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("automation_logs").document(logId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun flushPendingSync(): Result<Unit> {
        return try {
            db.waitForPendingWrites().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L
    }
}
