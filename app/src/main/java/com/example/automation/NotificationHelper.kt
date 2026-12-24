package com.example.automation

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_REMINDERS = "rozhisab_reminders"
    const val CHANNEL_AUTOMATION = "rozhisab_automation"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Reminders & Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Exact-time reminders for bills, udhaar, pocket money, backup, and tasks."
        }
        val automation = NotificationChannel(
            CHANNEL_AUTOMATION,
            "Automation Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Daily summaries, expiry checks, receipts, and recurring entry updates."
        }
        manager.createNotificationChannel(reminders)
        manager.createNotificationChannel(automation)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showReminderNotification(
        context: Context,
        alarmCode: Int,
        reminderId: String,
        title: String,
        body: String,
        repeat: String,
        kind: String
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            alarmCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, AutomationAlarmReceiver::class.java).apply {
            action = AutomationAlarmReceiver.ACTION_MARK_DONE
            putExtra(AutomationAlarmReceiver.EXTRA_ALARM_CODE, alarmCode)
            putExtra(AutomationAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        val donePending = PendingIntent.getBroadcast(
            context,
            alarmCode + 10_000,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AutomationAlarmReceiver::class.java).apply {
            action = AutomationAlarmReceiver.ACTION_SNOOZE
            putExtra(AutomationAlarmReceiver.EXTRA_ALARM_CODE, alarmCode)
            putExtra(AutomationAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(AutomationAlarmReceiver.EXTRA_TITLE, title)
            putExtra(AutomationAlarmReceiver.EXTRA_BODY, body)
            putExtra(AutomationAlarmReceiver.EXTRA_REPEAT, repeat)
            putExtra(AutomationAlarmReceiver.EXTRA_KIND, kind)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            alarmCode + 20_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Done", donePending)
            .addAction(0, "Snooze 10m", snoozePending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(alarmCode, notification)
        } catch (_: SecurityException) {
            // Permission revoked mid-flight; fail safely
        }
    }

    fun showAutomationNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_AUTOMATION)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Ignore safely if denied
        }
    }

    fun cancelNotification(context: Context, alarmCode: Int) {
        NotificationManagerCompat.from(context).cancel(alarmCode)
    }
}
