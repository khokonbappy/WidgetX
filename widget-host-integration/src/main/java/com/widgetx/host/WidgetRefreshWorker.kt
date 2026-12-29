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
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager job that refreshes active WIDGET X Home Screen instances
 * within Android's battery-friendly scheduling policies (minimum 15-minute interval).
 */
class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val cache = ExternalDataCache(applicationContext)
            if (cache.getWeatherLocation() != null) {
                OpenMeteoWeatherProvider(cache).fetchForConfiguredLocation()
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
