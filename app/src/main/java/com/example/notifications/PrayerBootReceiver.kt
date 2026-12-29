package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.IslamicAppApplication
import com.example.core.util.AstronomicalPrayerCalculator
import com.example.widget.PrayerWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restores prayer reminder alarms & refreshes Home Screen widgets after device reboot,
 * timezone change, system time change, or app update.
 */
class PrayerBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult: PendingResult? = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = appContext as? IslamicAppApplication ?: return@launch
                val container = app.container
                val settings = container.prayerSettingsRepository.settingsFlow.first()
                val location = settings.savedLocation

                if (location != null && settings.notifications.masterEnabled) {
                    val schedule = container.prayerRepository.getMostRecentCachedSchedule()
                        ?.takeIf { !it.isFromPreviousDateCache }
                        ?: AstronomicalPrayerCalculator.calculate(
                            date = java.util.Date(),
                            latitude = location.latitude,
                            longitude = location.longitude,
                            locationLabel = location.displayLabel,
                            method = settings.calculationMethod,
                            school = settings.asrSchool,
                            hijriAdjustmentDays = settings.hijriAdjustmentDays
                        )
                    val slots = container.prayerRepository.buildSlots(schedule, settings.offsets)
                    val imsak = container.prayerRepository.computeImsakHourMinute(schedule, settings.offsets)
                    container.prayerReminderScheduler.scheduleForTodayOrNext(
                        slots = slots,
                        settings = settings.notifications,
                        imsakTime = imsak
                    )
                }

                PrayerWidgetProvider.refreshAllWidgets(appContext)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }
}
