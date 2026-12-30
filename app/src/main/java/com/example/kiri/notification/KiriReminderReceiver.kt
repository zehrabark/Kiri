package com.example.kiri.notification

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
import com.example.kiri.MainActivity
import com.example.kiri.R
import com.example.kiri.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class KiriReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val isDailyCheckIn = intent.getBooleanExtra(EXTRA_IS_DAILY_CHECKIN, false)

        if (isDailyCheckIn) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = UserPreferencesRepository(context)
                    val prefs = repo.preferencesFlow.first()
                    val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

                    if (prefs.dailyCheckInEnabled && prefs.lastActiveDateKey != todayKey) {
                        val greeting = if (prefs.userName.isNotBlank()) {
                            "Selam ${prefs.userName}, bugün görüşemedik. Hazır hissedersen Kiri burada."
                        } else {
                            "Bugün görüşemedik, sadece selam vermek istedim. Kendine iyi bak."
                        }
                        showNotification(
                            context = context,
                            notificationId = DAILY_CHECKIN_REQUEST_CODE,
                            title = "Kiri'den küçük bir selam",
                            body = greeting
                        )
                    }

                    if (prefs.dailyCheckInEnabled) {
                        scheduleDailyCheckIn(context, prefs.dailyCheckInHour, prefs.dailyCheckInMinute)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val noteText = intent.getStringExtra(EXTRA_NOTE_TEXT) ?: "Hatırlatıcı"
        val reminderId = intent.getIntExtra(EXTRA_REMINDER_ID, (System.currentTimeMillis() % Int.MAX_VALUE).toInt())

        removeScheduledId(context, reminderId)
        showNotification(
            context = context,
            notificationId = reminderId,
            title = "Kiri hatırlatıyor",
            body = "Aklında \"$noteText\" vardı. Hazır hissediyorsan bakabilirsin."
        )
    }

    companion object {
        const val CHANNEL_ID = "kiri_reminders_v3"
        const val EXTRA_NOTE_TEXT = "extra_note_text"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_IS_DAILY_CHECKIN = "extra_is_daily_checkin"
        private const val DAILY_CHECKIN_REQUEST_CODE = 990099
        private const val PREFS_NAME = "kiri_scheduled_alarms"
        private const val KEY_ALARM_IDS = "alarm_ids"

        fun showNotification(context: Context, notificationId: Int, title: String, body: String) {
            createNotificationChannel(context)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_kiri)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(contentPendingIntent)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }

        fun scheduleReminder(context: Context, triggerAtMillis: Long, noteText: String) {
            createNotificationChannel(context)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val reminderId = ((triggerAtMillis / 1000L) % Int.MAX_VALUE).toInt()

            val receiverIntent = Intent(context, KiriReminderReceiver::class.java).apply {
                putExtra(EXTRA_NOTE_TEXT, noteText)
                putExtra(EXTRA_REMINDER_ID, reminderId)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                reminderId,
                receiverIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            saveScheduledId(context, reminderId)
            setBestAlarm(context, alarmManager, triggerAtMillis, reminderId, pendingIntent)
        }

        fun scheduleDailyCheckIn(context: Context, hour: Int, minute: Int) {
            createNotificationChannel(context)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

            val targetCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            val receiverIntent = Intent(context, KiriReminderReceiver::class.java).apply {
                putExtra(EXTRA_IS_DAILY_CHECKIN, true)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                DAILY_CHECKIN_REQUEST_CODE,
                receiverIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            setBestAlarm(context, alarmManager, targetCal.timeInMillis, DAILY_CHECKIN_REQUEST_CODE, pendingIntent)
        }

        fun cancelDailyCheckIn(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, KiriReminderReceiver::class.java).apply {
                putExtra(EXTRA_IS_DAILY_CHECKIN, true)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                DAILY_CHECKIN_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }

        fun cancelAllReminders(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedIds = prefs.getStringSet(KEY_ALARM_IDS, emptySet()) ?: emptySet()

            savedIds.forEach { idStr ->
                val id = idStr.toIntOrNull() ?: return@forEach
                val intent = Intent(context, KiriReminderReceiver::class.java)
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    id,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pendingIntent != null) {
                    alarmManager.cancel(pendingIntent)
                    pendingIntent.cancel()
                }
            }

            cancelDailyCheckIn(context)
            prefs.edit().remove(KEY_ALARM_IDS).apply()
            NotificationManagerCompat.from(context).cancelAll()
        }

        private fun setBestAlarm(
            context: Context,
            alarmManager: AlarmManager,
            triggerAtMillis: Long,
            requestCode: Int,
            pendingIntent: PendingIntent
        ) {
            val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }

            if (canUseExact) {
                val showAppIntent = PendingIntent.getActivity(
                    context,
                    requestCode + 1,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showAppIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }

        private fun saveScheduledId(context: Context, reminderId: Int) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val current = prefs.getStringSet(KEY_ALARM_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
            current.add(reminderId.toString())
            prefs.edit().putStringSet(KEY_ALARM_IDS, current).apply()
        }

        private fun removeScheduledId(context: Context, reminderId: Int) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val current = prefs.getStringSet(KEY_ALARM_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
            current.remove(reminderId.toString())
            prefs.edit().putStringSet(KEY_ALARM_IDS, current).apply()
        }

        private fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Kiri Hatırlatmalar",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Senin belirlediğin saatte Kiri hatırlatmaları"
                    enableVibration(true)
                }
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.createNotificationChannel(channel)
            }
        }
    }
}