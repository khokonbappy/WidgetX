package com.widgetx.host

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.widgetx.data.external.ExternalDataCache
import com.widgetx.data.external.MarketFeedProvider
import com.widgetx.data.external.OpenMeteoWeatherProvider
import com.widgetx.data.system.DeviceLocationHelper
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager job that refreshes active WIDGET X Home Screen instances
 * within Android's battery-friendly scheduling policies (minimum 15-minute interval).
 * Checks device GPS location only when the user enabled Auto-GPS and updates when moved >= 1 km.
 */
class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val cache = ExternalDataCache(applicationContext)
            val weatherProvider = OpenMeteoWeatherProvider(cache)
            var weatherRefreshed = false

            if (cache.isAutoLocationEnabled() && DeviceLocationHelper.hasAnyLocationPermission(applicationContext)) {
                val coords = DeviceLocationHelper.fetchBestCoordinates(applicationContext)
                val prev = cache.getWeatherLocation()
                if (coords != null) {
                    val moved = prev == null || DeviceLocationHelper.hasMovedSignificantly(
                        prev.latitude,
                        prev.longitude,
                        coords.latitude,
                        coords.longitude,
                        thresholdMeters = 1_000f,
                    )
                    val stale = (cache.getWeather()?.fetchedAtMillis ?: 0L).let {
                        (System.currentTimeMillis() - it) > 25L * 60L * 1000L
                    }
                    if (moved || stale) {
                        weatherProvider.configureCoordinatesAndFetch(coords.latitude, coords.longitude)
                        weatherRefreshed = true
                    }
                }
            }

            if (!weatherRefreshed && cache.getWeatherLocation() != null) {
                weatherProvider.fetchForConfiguredLocation()
            }
            if (cache.getMarkets() != null) {
                MarketFeedProvider(cache).refreshMarkets()
            }
            WidgetXGlanceWidget.updateAll(applicationContext)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "widgetx_periodic_refresh"

        fun schedule(context: Context, intervalMinutes: Int) {
            val safeMinutes = intervalMinutes.coerceAtLeast(15).toLong()
            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(
                safeMinutes,
                TimeUnit.MINUTES,
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }
}
