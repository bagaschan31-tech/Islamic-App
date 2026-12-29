package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.core.model.PrayerNotificationSettings
import com.example.core.model.PrayerTimeSlot
import com.example.core.model.PrayerType
import java.util.Calendar
import java.util.Locale

data class PrayerNotificationScheduleSummary(
    val hasPermission: Boolean,
    val exactAlarmPermitted: Boolean,
    val scheduledCount: Int,
    val statusNote: String
)

class PrayerReminderScheduler(private val context: Context) {

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(): Boolean {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleForTodayOrNext(
        slots: List<PrayerTimeSlot>,
        settings: PrayerNotificationSettings,
        nowMillis: Long = System.currentTimeMillis(),
        imsakTime: Pair<Int, Int>? = null
    ): PrayerNotificationScheduleSummary {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        cancelAll(alarmManager)

        val hasPermission = hasNotificationPermission()
        val exactAllowed = canScheduleExactAlarms()

        if (!settings.masterEnabled) {
            return PrayerNotificationScheduleSummary(
                hasPermission = hasPermission,
                exactAlarmPermitted = exactAllowed,
                scheduledCount = 0,
                statusNote = "Pengingat waktu salat sedang nonaktif."
            )
        }

        if (!hasPermission) {
            return PrayerNotificationScheduleSummary(
                hasPermission = false,
                exactAlarmPermitted = exactAllowed,
                scheduledCount = 0,
                statusNote = "Izin notifikasi belum diberikan."
            )
        }

        if (alarmManager == null) {
            return PrayerNotificationScheduleSummary(
                hasPermission = hasPermission,
                exactAlarmPermitted = false,
                scheduledCount = 0,
                statusNote = "Layanan AlarmManager perangkat tidak tersedia."
            )
        }

        PrayerReminderReceiver.ensureNotificationChannels(context)

        var scheduled = 0
        slots.forEach { slot ->
            if (!settings.isEnabledFor(slot.type)) return@forEach
            val ok = scheduleSingleAlarm(
                alarmManager = alarmManager,
                exactAllowed = exactAllowed,
                hour = slot.hour,
                minute = slot.minute,
                minutesBefore = settings.minutesBefore,
                labelName = slot.type.displayName,
                requestCode = BASE_REQUEST_CODE + slot.type.ordinal,
                soundChoiceName = settings.soundChoice.name,
                nowMillis = nowMillis
            )
            if (ok) scheduled++
        }

        if (settings.imsakEnabled && imsakTime != null) {
            val ok = scheduleSingleAlarm(
                alarmManager = alarmManager,
                exactAllowed = exactAllowed,
                hour = imsakTime.first,
                minute = imsakTime.second,
                minutesBefore = 0,
                labelName = "Imsak",
                requestCode = IMSAK_REQUEST_CODE,
                soundChoiceName = settings.soundChoice.name,
                nowMillis = nowMillis
            )
            if (ok) scheduled++
        }

        val note = when {
            scheduled == 0 -> "Tidak ada waktu salat yang dicentang untuk diingatkan."
            exactAllowed -> "$scheduled pengingat dijadwalkan dengan alarm presisi perangkat."
            else -> "$scheduled pengingat dijadwalkan (mode hemat daya Android dapat menggeser waktu beberapa menit)."
        }

        return PrayerNotificationScheduleSummary(
            hasPermission = hasPermission,
            exactAlarmPermitted = exactAllowed,
            scheduledCount = scheduled,
            statusNote = note
        )
    }

    private fun scheduleSingleAlarm(
        alarmManager: AlarmManager,
        exactAllowed: Boolean,
        hour: Int,
        minute: Int,
        minutesBefore: Int,
        labelName: String,
        requestCode: Int,
        soundChoiceName: String,
        nowMillis: Long
    ): Boolean {
        val triggerCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -minutesBefore)
        }
        if (triggerCal.timeInMillis <= nowMillis) {
            triggerCal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val timeLabel = String.format(Locale.US, "%02d:%02d", hour, minute)
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra(PrayerReminderReceiver.EXTRA_PRAYER_NAME, labelName)
            putExtra(PrayerReminderReceiver.EXTRA_PRAYER_TIME, timeLabel)
            putExtra(PrayerReminderReceiver.EXTRA_MINUTES_BEFORE, minutesBefore)
            putExtra(PrayerReminderReceiver.EXTRA_SOUND_CHOICE, soundChoiceName)
            putExtra(PrayerReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return runCatching {
            if (exactAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerCal.timeInMillis,
                    pendingIntent
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerCal.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerCal.timeInMillis,
                    pendingIntent
                )
            }
            true
        }.getOrDefault(false)
    }

    fun sendTestNotification(
        soundChoice: com.example.core.model.ReminderSoundChoice
    ): Boolean {
        if (!hasNotificationPermission()) return false
        PrayerReminderReceiver.showPrayerNotification(
            context = context,
            prayerName = "Salat (Uji Coba)",
            prayerTime = "Sekarang",
            minutesBefore = 0,
            soundChoice = soundChoice,
            notificationId = 5999
        )
        return true
    }

    private fun cancelAll(alarmManager: AlarmManager?) {
        if (alarmManager == null) return
        val codes = PrayerType.entries.map { BASE_REQUEST_CODE + it.ordinal } + IMSAK_REQUEST_CODE
        codes.forEach { requestCode ->
            val intent = Intent(context, PrayerReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    companion object {
        const val BASE_REQUEST_CODE = 5100
        const val IMSAK_REQUEST_CODE = 5109
    }
}
