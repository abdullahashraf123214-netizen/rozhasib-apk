package com.example.automation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    const val ROUTINE_CODE_EVENING = 910_001
    const val ROUTINE_CODE_NIGHT = 910_002
    const val ROUTINE_CODE_BACKUP = 910_003

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    fun scheduleReminder(context: Context, record: ScheduledAlarmRecord) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, AutomationAlarmReceiver::class.java).apply {
            action = AutomationAlarmReceiver.ACTION_FIRE_REMINDER
            putExtra(AutomationAlarmReceiver.EXTRA_ALARM_CODE, record.alarmCode)
            putExtra(AutomationAlarmReceiver.EXTRA_REMINDER_ID, record.reminderId)
            putExtra(AutomationAlarmReceiver.EXTRA_TITLE, record.title)
            putExtra(AutomationAlarmReceiver.EXTRA_BODY, record.body)
            putExtra(AutomationAlarmReceiver.EXTRA_REPEAT, record.repeat)
            putExtra(AutomationAlarmReceiver.EXTRA_KIND, record.kind)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            record.alarmCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAt = record.triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L)
        scheduleExactOrFallback(am, triggerAt, pi, context)
        BootAlarmStore.upsertAlarm(context, record.copy(triggerAtMillis = triggerAt))
    }

    fun cancelReminder(context: Context, alarmCode: Int) {
        val am = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, AutomationAlarmReceiver::class.java).apply {
            action = AutomationAlarmReceiver.ACTION_FIRE_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarmCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am?.cancel(pi)
            pi.cancel()
        }
        BootAlarmStore.removeAlarm(context, alarmCode)
    }

    fun syncRoutineAlarms(context: Context, config: RoutineScheduleConfig, isHindi: Boolean) {
        if (config.eveningSummaryEnabled) {
            scheduleRoutineAlarm(
                context = context,
                code = ROUTINE_CODE_EVENING,
                title = if (isHindi) "शाम का सारांश" else "Evening Summary",
                body = if (isHindi) "आज की आय, खर्च और बचे कार्यों को एक बार शांत मन से देख लें।" else "Take a calm moment to review today's income, expenses, and pending items.",
                triggerAtMillis = nextTimeOfDay(20, 0),
                repeat = "DAILY"
            )
        } else {
            cancelRoutineAlarm(context, ROUTINE_CODE_EVENING)
        }

        if (config.nightCashCheckEnabled) {
            scheduleRoutineAlarm(
                context = context,
                code = ROUTINE_CODE_NIGHT,
                title = if (isHindi) "रात का कैश मिलान" else "Night Cash Matching",
                body = if (isHindi) "दुकान या घर के कैश का मिलान करें ताकि कल की शुरुआत साफ़ हो।" else "Match your cash box with today's records before wrapping up the day.",
                triggerAtMillis = nextTimeOfDay(21, 30),
                repeat = "DAILY"
            )
        } else {
            cancelRoutineAlarm(context, ROUTINE_CODE_NIGHT)
        }

        if (config.weeklyBackupReminderEnabled) {
            scheduleRoutineAlarm(
                context = context,
                code = ROUTINE_CODE_BACKUP,
                title = if (isHindi) "साप्ताहिक बैकअप रिमाइंडर" else "Weekly Backup Reminder",
                body = if (isHindi) "सुरक्षा के लिए अपने रिकॉर्ड की कॉपी/बैकअप जांचना न भूलें।" else "Friendly reminder to verify sync and keep a fresh backup of your records.",
                triggerAtMillis = nextWeeklyTime(Calendar.SUNDAY, 19, 0),
                repeat = "WEEKLY"
            )
        } else {
            cancelRoutineAlarm(context, ROUTINE_CODE_BACKUP)
        }
    }

    private fun scheduleRoutineAlarm(
        context: Context,
        code: Int,
        title: String,
        body: String,
        triggerAtMillis: Long,
        repeat: String
    ) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, AutomationAlarmReceiver::class.java).apply {
            action = AutomationAlarmReceiver.ACTION_FIRE_ROUTINE
            putExtra(AutomationAlarmReceiver.EXTRA_ALARM_CODE, code)
            putExtra(AutomationAlarmReceiver.EXTRA_TITLE, title)
            putExtra(AutomationAlarmReceiver.EXTRA_BODY, body)
            putExtra(AutomationAlarmReceiver.EXTRA_REPEAT, repeat)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(am, triggerAtMillis, pi, context)
    }

    private fun cancelRoutineAlarm(context: Context, code: Int) {
        val am = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, AutomationAlarmReceiver::class.java).apply {
            action = AutomationAlarmReceiver.ACTION_FIRE_ROUTINE
        }
        val pi = PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am?.cancel(pi)
            pi.cancel()
        }
    }

    private fun scheduleExactOrFallback(
        am: AlarmManager,
        triggerAtMillis: Long,
        pi: PendingIntent,
        context: Context
    ) {
        try {
            if (canScheduleExactAlarms(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    fun nextRepeatMillis(baseMillis: Long, repeat: String): Long? {
        val cal = Calendar.getInstance().apply { timeInMillis = baseMillis }
        val now = System.currentTimeMillis()
        return when (repeat) {
            "DAILY" -> {
                do { cal.add(Calendar.DAY_OF_YEAR, 1) } while (cal.timeInMillis <= now)
                cal.timeInMillis
            }
            "WEEKLY" -> {
                do { cal.add(Calendar.WEEK_OF_YEAR, 1) } while (cal.timeInMillis <= now)
                cal.timeInMillis
            }
            "MONTHLY" -> {
                do { cal.add(Calendar.MONTH, 1) } while (cal.timeInMillis <= now)
                cal.timeInMillis
            }
            else -> null
        }
    }

    fun nextTimeOfDay(hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun nextWeeklyTime(dayOfWeek: Int, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, dayOfWeek)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.WEEK_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun cancelAllUserAlarms(context: Context) {
        BootAlarmStore.loadAlarms(context).forEach { cancelReminder(context, it.alarmCode) }
        cancelRoutineAlarm(context, ROUTINE_CODE_EVENING)
        cancelRoutineAlarm(context, ROUTINE_CODE_NIGHT)
        cancelRoutineAlarm(context, ROUTINE_CODE_BACKUP)
        BootAlarmStore.clearAllAlarms(context)
    }
}
