package com.example.notifications

import android.Manifest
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
import com.example.core.model.ReminderSoundChoice

class PrayerReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Salat"
        val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 0)
        val soundChoice = runCatching {
            ReminderSoundChoice.valueOf(
                intent.getStringExtra(EXTRA_SOUND_CHOICE) ?: ReminderSoundChoice.DEFAULT.name
            )
        }.getOrDefault(ReminderSoundChoice.DEFAULT)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 5001)

        showPrayerNotification(
            context = context,
            prayerName = prayerName,
            prayerTime = prayerTime,
            minutesBefore = minutesBefore,
            soundChoice = soundChoice,
            notificationId = notificationId
        )
    }

    companion object {
        const val CHANNEL_DEFAULT = "prayer_reminders_default"
        const val CHANNEL_GENTLE = "prayer_reminders_gentle"
        const val CHANNEL_SILENT = "prayer_reminders_silent"

        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PRAYER_TIME = "extra_prayer_time"
        const val EXTRA_MINUTES_BEFORE = "extra_minutes_before"
        const val EXTRA_SOUND_CHOICE = "extra_sound_choice"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

        fun ensureNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return

            val defaultChannel = NotificationChannel(
                CHANNEL_DEFAULT,
                "Pengingat Waktu Salat",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi waktu salat dengan nada pengingat standar perangkat."
                enableVibration(true)
            }

            val gentleChannel = NotificationChannel(
                CHANNEL_GENTLE,
                "Pengingat Salat (Getar Lembut)",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifikasi waktu salat dengan getaran ringan tanpa suara keras."
                setSound(null, null)
                enableVibration(true)
            }

            val silentChannel = NotificationChannel(
                CHANNEL_SILENT,
                "Pengingat Salat (Hening)",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifikasi waktu salat tanpa suara dan getaran."
                setSound(null, null)
                enableVibration(false)
            }

            manager.createNotificationChannel(defaultChannel)
            manager.createNotificationChannel(gentleChannel)
            manager.createNotificationChannel(silentChannel)
        }

        fun showPrayerNotification(
            context: Context,
            prayerName: String,
            prayerTime: String,
            minutesBefore: Int,
            soundChoice: ReminderSoundChoice,
            notificationId: Int
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            ensureNotificationChannels(context)

            val channelId = when (soundChoice) {
                ReminderSoundChoice.DEFAULT -> CHANNEL_DEFAULT
                ReminderSoundChoice.GENTLE_VIBRATE -> CHANNEL_GENTLE
                ReminderSoundChoice.SILENT -> CHANNEL_SILENT
            }

            val title = if (minutesBefore > 0) {
                "$minutesBefore menit menuju waktu $prayerName"
            } else {
                "Waktu $prayerName telah tiba"
            }
            val body = if (prayerTime.isNotBlank()) {
                "Jadwal $prayerName hari ini pukul $prayerTime. Mari persiapkan diri untuk salat."
            } else {
                "Pengingat salat dari Islamic App."
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification_prayer)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .setPriority(
                    when (soundChoice) {
                        ReminderSoundChoice.DEFAULT -> NotificationCompat.PRIORITY_HIGH
                        ReminderSoundChoice.GENTLE_VIBRATE -> NotificationCompat.PRIORITY_DEFAULT
                        ReminderSoundChoice.SILENT -> NotificationCompat.PRIORITY_LOW
                    }
                )
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            }
        }
    }
}
