package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.IslamicAppApplication
import com.example.MainActivity
import com.example.R
import com.example.core.model.PrayerType
import com.example.core.util.AstronomicalPrayerCalculator
import com.example.core.util.DateTimeHelper
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PrayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateWidgetsNow(appContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        private val updateMutex = kotlinx.coroutines.sync.Mutex()

        fun refreshAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext) ?: return
            val component = ComponentName(appContext, PrayerWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                updateWidgetsNow(appContext, manager, ids)
            }
        }

        internal suspend fun buildRemoteViews(context: Context): RemoteViews {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                9101,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val app = context.applicationContext as? IslamicAppApplication
            val settings = app?.container?.prayerSettingsRepository?.settingsFlow?.first()
            val location = settings?.savedLocation
            val dateBanner = DateTimeHelper.currentDateBannerInfo(
                now = Date(),
                hijriAdjustmentDays = settings?.hijriAdjustmentDays ?: 0
            )

            val views = RemoteViews(context.packageName, R.layout.widget_prayer_times)
            views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)

            if (app == null || settings == null || location == null) {
                views.setTextViewText(R.id.widget_location, "Islamic App • Lokasi Belum Diatur")
                views.setTextViewText(R.id.widget_hijri_date, dateBanner.hijriDate)
                views.setTextViewText(R.id.widget_next_prayer_label, "Ketuk untuk atur lokasi")
                views.setTextViewText(R.id.widget_next_prayer_time, "--:--")
                views.setTextViewText(R.id.widget_time_fajr, "--:--")
                views.setTextViewText(R.id.widget_time_dhuhr, "--:--")
                views.setTextViewText(R.id.widget_time_asr, "--:--")
                views.setTextViewText(R.id.widget_time_maghrib, "--:--")
                views.setTextViewText(R.id.widget_time_isha, "--:--")
            } else {
                val schedule = app.container.prayerRepository.getMostRecentCachedSchedule()
                    ?.takeIf { !it.isFromPreviousDateCache }
                    ?: AstronomicalPrayerCalculator.calculate(
                        date = Date(),
                        latitude = location.latitude,
                        longitude = location.longitude,
                        locationLabel = location.displayLabel,
                        method = settings.calculationMethod,
                        school = settings.asrSchool,
                        hijriAdjustmentDays = settings.hijriAdjustmentDays
                    )
                val slots = app.container.prayerRepository.buildSlots(schedule, settings.offsets)
                val nextInfo = app.container.prayerRepository.computeNextPrayerInfo(slots)

                views.setTextViewText(R.id.widget_location, location.displayLabel)
                views.setTextViewText(R.id.widget_hijri_date, schedule.hijriDateLabel)
                if (nextInfo != null) {
                    views.setTextViewText(
                        R.id.widget_next_prayer_label,
                        "Berikutnya: ${nextInfo.nextPrayer.displayName}"
                    )
                    views.setTextViewText(
                        R.id.widget_next_prayer_time,
                        String.format(Locale.US, "%02d:%02d", nextInfo.nextTimeHour, nextInfo.nextTimeMinute)
                    )
                }

                val slotMap = slots.associateBy { it.type }
                fun fmt(type: PrayerType): String {
                    val slot = slotMap[type] ?: return "--:--"
                    return String.format(Locale.US, "%02d:%02d", slot.hour, slot.minute)
                }
                views.setTextViewText(R.id.widget_time_fajr, fmt(PrayerType.FAJR))
                views.setTextViewText(R.id.widget_time_dhuhr, fmt(PrayerType.DHUHR))
                views.setTextViewText(R.id.widget_time_asr, fmt(PrayerType.ASR))
                views.setTextViewText(R.id.widget_time_maghrib, fmt(PrayerType.MAGHRIB))
                views.setTextViewText(R.id.widget_time_isha, fmt(PrayerType.ISHA))
            }

            return views
        }

        internal suspend fun updateWidgetsNow(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val views = buildRemoteViews(context)
            updateMutex.lock()
            try {
                appWidgetIds.forEach { appWidgetId ->
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            } finally {
                updateMutex.unlock()
            }
        }
    }
}
