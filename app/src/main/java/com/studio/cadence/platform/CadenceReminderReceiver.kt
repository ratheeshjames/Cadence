package com.studio.cadence.platform

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class CadenceReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Cadence Reminder"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "Review your focus plan and habits for today."
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, DAILY_REMINDER_REQUEST_CODE)
        val minutesOfDay = intent.getIntExtra(EXTRA_RESCHEDULE_MINUTES, -1)

        ensureNotificationChannel(context)

        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (hasPermission) {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            }
        }

        // Automatically schedule next day's reminder if repeating
        if (minutesOfDay >= 0) {
            CadenceReminderScheduler.scheduleDailyReminder(
                context = context,
                minutesOfDay = minutesOfDay,
                title = title,
                body = body,
                requestCode = notificationId,
                forceTomorrow = true,
            )
        }
    }

    companion object {
        const val CHANNEL_ID = "cadence_reminders"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_RESCHEDULE_MINUTES = "extra_reschedule_minutes"
        const val DAILY_REMINDER_REQUEST_CODE = 4201

        fun ensureNotificationChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Cadence Reminders",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Daily planning, habit, and Pomodoro focus reminders"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}

object CadenceReminderScheduler {

    fun scheduleDailyReminder(
        context: Context,
        minutesOfDay: Int,
        title: String = "Cadence Daily Briefing",
        body: String = "Time to check your scheduled tasks, focus blocks, and habits.",
        requestCode: Int = CadenceReminderReceiver.DAILY_REMINDER_REQUEST_CODE,
        forceTomorrow: Boolean = false,
    ): Boolean {
        CadenceReminderReceiver.ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false

        val hour = (minutesOfDay / 60).coerceIn(0, 23)
        val minute = (minutesOfDay % 60).coerceIn(0, 59)
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        var target = ZonedDateTime.of(LocalDate.now(zone), LocalTime.of(hour, minute), zone)
        if (forceTomorrow || !target.isAfter(now)) {
            target = target.plusDays(1)
        }

        val pendingIntent = buildPendingIntent(
            context = context,
            requestCode = requestCode,
            title = title,
            body = body,
            minutesOfDay = minutesOfDay,
        )

        val triggerAtMillis = target.toInstant().toEpochMilli()
        return runCatching {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
            true
        }.getOrDefault(false)
    }

    fun cancelReminder(
        context: Context,
        requestCode: Int = CadenceReminderReceiver.DAILY_REMINDER_REQUEST_CODE,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(
            context = context,
            requestCode = requestCode,
            title = "",
            body = "",
            minutesOfDay = -1,
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun buildPendingIntent(
        context: Context,
        requestCode: Int,
        title: String,
        body: String,
        minutesOfDay: Int,
    ): PendingIntent {
        val intent = Intent(context, CadenceReminderReceiver::class.java).apply {
            putExtra(CadenceReminderReceiver.EXTRA_TITLE, title)
            putExtra(CadenceReminderReceiver.EXTRA_BODY, body)
            putExtra(CadenceReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(CadenceReminderReceiver.EXTRA_RESCHEDULE_MINUTES, minutesOfDay)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
