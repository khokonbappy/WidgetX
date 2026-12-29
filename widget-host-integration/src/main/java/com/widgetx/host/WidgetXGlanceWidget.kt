package com.widgetx.host

import android.content.Context
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import com.widgetx.core.database.WidgetXDatabase
import com.widgetx.core.model.WidgetSizePreset
import com.widgetx.data.system.SystemTelemetryProvider
import com.widgetx.renderer.WidgetXGlanceContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared GlanceAppWidget implementation supporting Small, Medium, and Large size presets
 * with independent per-instance Room configuration and live system telemetry.
 */
class WidgetXGlanceWidget(
    private val defaultSize: WidgetSizePreset = WidgetSizePreset.MEDIUM,
) : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            SMALL_SIZE,
            MEDIUM_SIZE,
            LARGE_SIZE,
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val manager = GlanceAppWidgetManager(context)
        val appWidgetId = runCatching { manager.getAppWidgetId(id) }.getOrDefault(-1)

        val (resolved, telemetry) = withContext(Dispatchers.IO) {
            val cfg = WidgetSpecResolver.resolve(context, appWidgetId, defaultSize)
            val snap = SystemTelemetryProvider(context).snapshot()
            cfg to snap
        }

        val refreshAction = actionRunCallback<WidgetRefreshAction>()

        provideContent {
            WidgetXGlanceContent(
                context = context,
                spec = resolved.spec,
                runtimeData = telemetry,
                appWidgetId = appWidgetId,
                customTitle = resolved.instance?.customTitle.orEmpty(),
                onRefreshAction = refreshAction,
            )
        }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        super.onDelete(context, glanceId)
        val appWidgetId = runCatching { GlanceAppWidgetManager(context).getAppWidgetId(glanceId) }.getOrNull()
        if (appWidgetId != null && appWidgetId >= 0) {
            withContext(Dispatchers.IO) {
                WidgetXDatabase.getInstance(context).widgetDao().deleteInstance(appWidgetId)
            }
        }
    }

    companion object {
        private val SMALL_SIZE = DpSize(110.dp, 110.dp)
        private val MEDIUM_SIZE = DpSize(250.dp, 110.dp)
        private val LARGE_SIZE = DpSize(250.dp, 250.dp)

        suspend fun updateWidget(context: Context, appWidgetId: Int) {
            val manager = GlanceAppWidgetManager(context)
            val glanceId = runCatching { manager.getGlanceIdBy(appWidgetId) }.getOrNull() ?: return
            val now = System.currentTimeMillis()
            withContext(Dispatchers.IO) {
                WidgetXDatabase.getInstance(context).widgetDao().updateInstanceTimestamp(appWidgetId, now)
            }
            WidgetXGlanceWidget().update(context, glanceId)
        }

        suspend fun updateAll(context: Context): Int {
            val manager = GlanceAppWidgetManager(context)
            val now = System.currentTimeMillis()
            val dao = WidgetXDatabase.getInstance(context).widgetDao()
            val widget = WidgetXGlanceWidget()
            val ids = runCatching { manager.getGlanceIds(WidgetXGlanceWidget::class.java) }.getOrDefault(emptyList())
            ids.forEach { glanceId ->
                val appWidgetId = runCatching { manager.getAppWidgetId(glanceId) }.getOrNull()
                if (appWidgetId != null && appWidgetId >= 0) {
                    withContext(Dispatchers.IO) { dao.updateInstanceTimestamp(appWidgetId, now) }
                }
                widget.update(context, glanceId)
            }
            return ids.size
        }
    }
}
