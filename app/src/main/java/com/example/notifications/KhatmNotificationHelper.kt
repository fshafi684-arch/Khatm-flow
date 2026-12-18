package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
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
import com.example.domain.ReadingCoachHelper
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.PrayerSlot
import java.util.Calendar

object KhatmNotificationHelper {

    const val CHANNEL_ID_REMINDERS = "khatmflow_reminders"
    const val ACTION_CHECK_REMINDERS = "com.example.action.CHECK_KHATM_REMINDERS"
    const val EXTRA_REMINDER_KIND = "extra_reminder_kind"
    const val KIND_JUMUAH_KAHF = "jumuah_kahf"
    const val KIND_EVENING_CHECK = "evening_check"
    const val EXTRA_OPEN_SURAH_KAHF = "extra_open_surah_kahf"

    private const val REQ_CODE_JUMUAH = 2001
    private const val REQ_CODE_EVENING = 2002
    private const val NOTIF_ID_JUMUAH = 3001
    private const val NOTIF_ID_MISSED = 3002

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID_REMINDERS)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID_REMINDERS,
                    "KhatmFlow Reading Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Personalized prayer-slot reminders and Friday Surah Al-Kahf advice"
                }
                manager.createNotificationChannel(channel)
            }
        }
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

    fun scheduleDailyReminders(context: Context, settings: AppSettings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val jumuahIntent = Intent(context, KhatmReminderReceiver::class.java).apply {
            action = ACTION_CHECK_REMINDERS
            putExtra(EXTRA_REMINDER_KIND, KIND_JUMUAH_KAHF)
        }
        val jumuahPi = PendingIntent.getBroadcast(
            context,
            REQ_CODE_JUMUAH,
            jumuahIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val eveningIntent = Intent(context, KhatmReminderReceiver::class.java).apply {
            action = ACTION_CHECK_REMINDERS
            putExtra(EXTRA_REMINDER_KIND, KIND_EVENING_CHECK)
        }
        val eveningPi = PendingIntent.getBroadcast(
            context,
            REQ_CODE_EVENING,
            eveningIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!settings.notificationsEnabled) {
            alarmManager.cancel(jumuahPi)
            alarmManager.cancel(eveningPi)
            return
        }

        if (settings.jumuahKahfReminderEnabled) {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                nextTriggerAtHour(hour = 9, minute = 30),
                AlarmManager.INTERVAL_DAY,
                jumuahPi
            )
        } else {
            alarmManager.cancel(jumuahPi)
        }

        if (settings.missedPrayerReminderEnabled) {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                nextTriggerAtHour(hour = 20, minute = 15),
                AlarmManager.INTERVAL_DAY,
                eveningPi
            )
        } else {
            alarmManager.cancel(eveningPi)
        }
    }

    @SuppressLint("MissingPermission")
    fun postJumuahKahfNotification(
        context: Context,
        language: AppLanguage,
        firstName: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val (title, body) = ReadingCoachHelper.buildJumuahNotificationCopy(language, firstName)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_SURAH_KAHF, true)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            NOTIF_ID_JUMUAH,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_JUMUAH, notification)
    }

    @SuppressLint("MissingPermission")
    fun postMissedPrayerNotification(
        context: Context,
        language: AppLanguage,
        firstName: String,
        missedPrayers: List<PrayerSlot>,
        remainingTodayPages: Int
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val (title, body) = ReadingCoachHelper.buildMissedReadingNotificationCopy(
            language = language,
            firstName = firstName,
            missedPrayers = missedPrayers,
            remainingTodayPages = remainingTodayPages
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            NOTIF_ID_MISSED,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_MISSED, notification)
    }

    private fun nextTriggerAtHour(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }
}
