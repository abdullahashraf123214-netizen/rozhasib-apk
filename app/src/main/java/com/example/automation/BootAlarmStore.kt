package com.example.automation

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight offline mirror of active alarms & daily automation routines so
 * BootCompletedReceiver can restore exact alarms immediately after device reboot.
 */
data class ScheduledAlarmRecord(
    val reminderId: String,
    val alarmCode: Int,
    val title: String,
    val body: String,
    val triggerAtMillis: Long,
    val repeat: String,
    val kind: String
)

data class RoutineScheduleConfig(
    val eveningSummaryEnabled: Boolean = true,
    val nightCashCheckEnabled: Boolean = true,
    val weeklyBackupReminderEnabled: Boolean = true,
    val autoMonthlySummaryEnabled: Boolean = true,
    val autoTrashCleanupEnabled: Boolean = true,
    val autoExpiryRemindersEnabled: Boolean = true,
    val lastSyncMillis: Long = 0L,
    val lastTrashCleanupMillis: Long = 0L,
    val lastExpiryCheckMillis: Long = 0L,
    val lastMonthlySummaryKey: String = ""
)

object BootAlarmStore {
    private const val PREFS_NAME = "rozhisab_boot_alarms"
    private const val KEY_ALARMS = "alarms_json"
    private const val KEY_ROUTINES = "routines_json"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveAlarms(context: Context, alarms: List<ScheduledAlarmRecord>) {
        val arr = JSONArray()
        alarms.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("reminderId", r.reminderId)
                    put("alarmCode", r.alarmCode)
                    put("title", r.title)
                    put("body", r.body)
                    put("triggerAtMillis", r.triggerAtMillis)
                    put("repeat", r.repeat)
                    put("kind", r.kind)
                }
            )
        }
        prefs(context).edit().putString(KEY_ALARMS, arr.toString()).apply()
    }

    fun loadAlarms(context: Context): List<ScheduledAlarmRecord> {
        val raw = prefs(context).getString(KEY_ALARMS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ScheduledAlarmRecord(
                            reminderId = o.optString("reminderId"),
                            alarmCode = o.optInt("alarmCode"),
                            title = o.optString("title"),
                            body = o.optString("body"),
                            triggerAtMillis = o.optLong("triggerAtMillis"),
                            repeat = o.optString("repeat", "ONCE"),
                            kind = o.optString("kind", "TASK")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun upsertAlarm(context: Context, record: ScheduledAlarmRecord) {
        val list = loadAlarms(context).filterNot { it.alarmCode == record.alarmCode }.toMutableList()
        list.add(record)
        saveAlarms(context, list)
    }

    fun removeAlarm(context: Context, alarmCode: Int) {
        val filtered = loadAlarms(context).filterNot { it.alarmCode == alarmCode }
        saveAlarms(context, filtered)
    }

    fun clearAllAlarms(context: Context) {
        prefs(context).edit().remove(KEY_ALARMS).apply()
    }

    fun saveRoutines(context: Context, config: RoutineScheduleConfig) {
        val obj = JSONObject().apply {
            put("eveningSummaryEnabled", config.eveningSummaryEnabled)
            put("nightCashCheckEnabled", config.nightCashCheckEnabled)
            put("weeklyBackupReminderEnabled", config.weeklyBackupReminderEnabled)
            put("autoMonthlySummaryEnabled", config.autoMonthlySummaryEnabled)
            put("autoTrashCleanupEnabled", config.autoTrashCleanupEnabled)
            put("autoExpiryRemindersEnabled", config.autoExpiryRemindersEnabled)
            put("lastSyncMillis", config.lastSyncMillis)
            put("lastTrashCleanupMillis", config.lastTrashCleanupMillis)
            put("lastExpiryCheckMillis", config.lastExpiryCheckMillis)
            put("lastMonthlySummaryKey", config.lastMonthlySummaryKey)
        }
        prefs(context).edit().putString(KEY_ROUTINES, obj.toString()).apply()
    }

    fun loadRoutines(context: Context): RoutineScheduleConfig {
        val raw = prefs(context).getString(KEY_ROUTINES, null) ?: return RoutineScheduleConfig()
        return try {
            val o = JSONObject(raw)
            RoutineScheduleConfig(
                eveningSummaryEnabled = o.optBoolean("eveningSummaryEnabled", true),
                nightCashCheckEnabled = o.optBoolean("nightCashCheckEnabled", true),
                weeklyBackupReminderEnabled = o.optBoolean("weeklyBackupReminderEnabled", true),
                autoMonthlySummaryEnabled = o.optBoolean("autoMonthlySummaryEnabled", true),
                autoTrashCleanupEnabled = o.optBoolean("autoTrashCleanupEnabled", true),
                autoExpiryRemindersEnabled = o.optBoolean("autoExpiryRemindersEnabled", true),
                lastSyncMillis = o.optLong("lastSyncMillis", 0L),
                lastTrashCleanupMillis = o.optLong("lastTrashCleanupMillis", 0L),
                lastExpiryCheckMillis = o.optLong("lastExpiryCheckMillis", 0L),
                lastMonthlySummaryKey = o.optString("lastMonthlySummaryKey", "")
            )
        } catch (_: Exception) {
            RoutineScheduleConfig()
        }
    }
}
