package com.example.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AutomationAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_FIRE_REMINDER -> {
                val alarmCode = intent.getIntExtra(EXTRA_ALARM_CODE, 0)
                val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID).orEmpty()
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "RozHisab Reminder"
                val body = intent.getStringExtra(EXTRA_BODY) ?: "Scheduled reminder"
                val repeat = intent.getStringExtra(EXTRA_REPEAT) ?: "ONCE"
                val kind = intent.getStringExtra(EXTRA_KIND) ?: "TASK"

                NotificationHelper.showReminderNotification(
                    context = context,
                    alarmCode = alarmCode,
                    reminderId = reminderId,
                    title = title,
                    body = body,
                    repeat = repeat,
                    kind = kind
                )

                val next = AlarmScheduler.nextRepeatMillis(System.currentTimeMillis(), repeat)
                if (next != null && alarmCode > 0) {
                    AlarmScheduler.scheduleReminder(
                        context,
                        ScheduledAlarmRecord(
                            reminderId = reminderId,
                            alarmCode = alarmCode,
                            title = title,
                            body = body,
                            triggerAtMillis = next,
                            repeat = repeat,
                            kind = kind
                        )
                    )
                } else if (alarmCode > 0) {
                    BootAlarmStore.removeAlarm(context, alarmCode)
                }
            }

            ACTION_FIRE_ROUTINE -> {
                val alarmCode = intent.getIntExtra(EXTRA_ALARM_CODE, 0)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "RozHisab"
                val body = intent.getStringExtra(EXTRA_BODY) ?: "Daily check-in"
                val repeat = intent.getStringExtra(EXTRA_REPEAT) ?: "DAILY"

                NotificationHelper.showAutomationNotification(
                    context = context,
                    notificationId = alarmCode,
                    title = title,
                    body = body
                )
                // Re-arm daily/weekly routine alarm offline
                val config = BootAlarmStore.loadRoutines(context)
                if (repeat == "DAILY" || repeat == "WEEKLY") {
                    AlarmScheduler.syncRoutineAlarms(context, config, isHindi = false)
                }
            }

            ACTION_MARK_DONE -> {
                val alarmCode = intent.getIntExtra(EXTRA_ALARM_CODE, 0)
                if (alarmCode > 0) {
                    AlarmScheduler.cancelReminder(context, alarmCode)
                    NotificationHelper.cancelNotification(context, alarmCode)
                }
            }

            ACTION_SNOOZE -> {
                val alarmCode = intent.getIntExtra(EXTRA_ALARM_CODE, 0)
                val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID).orEmpty()
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "RozHisab Reminder"
                val body = intent.getStringExtra(EXTRA_BODY) ?: "Snoozed reminder"
                val repeat = intent.getStringExtra(EXTRA_REPEAT) ?: "ONCE"
                val kind = intent.getStringExtra(EXTRA_KIND) ?: "TASK"
                if (alarmCode > 0) {
                    NotificationHelper.cancelNotification(context, alarmCode)
                    val snoozeAt = System.currentTimeMillis() + 10 * 60_000L
                    AlarmScheduler.scheduleReminder(
                        context,
                        ScheduledAlarmRecord(
                            reminderId = reminderId,
                            alarmCode = alarmCode,
                            title = title,
                            body = body,
                            triggerAtMillis = snoozeAt,
                            repeat = repeat,
                            kind = kind
                        )
                    )
                }
            }
        }
    }

    companion object {
        const val ACTION_FIRE_REMINDER = "com.veyoralabs.rozhisab.ACTION_FIRE_REMINDER"
        const val ACTION_FIRE_ROUTINE = "com.veyoralabs.rozhisab.ACTION_FIRE_ROUTINE"
        const val ACTION_MARK_DONE = "com.veyoralabs.rozhisab.ACTION_MARK_DONE"
        const val ACTION_SNOOZE = "com.veyoralabs.rozhisab.ACTION_SNOOZE"

        const val EXTRA_ALARM_CODE = "extra_alarm_code"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_REPEAT = "extra_repeat"
        const val EXTRA_KIND = "extra_kind"
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        NotificationHelper.ensureChannels(context)

        // Restore all active exact/fallback reminder alarms offline
        val now = System.currentTimeMillis()
        BootAlarmStore.loadAlarms(context).forEach { record ->
            val target = if (record.triggerAtMillis > now) {
                record.triggerAtMillis
            } else {
                AlarmScheduler.nextRepeatMillis(record.triggerAtMillis, record.repeat)
            }
            if (target != null) {
                AlarmScheduler.scheduleReminder(context, record.copy(triggerAtMillis = target))
            }
        }

        // Restore daily/weekly routine alarms
        val config = BootAlarmStore.loadRoutines(context)
        AlarmScheduler.syncRoutineAlarms(context, config, isHindi = false)
    }
}
