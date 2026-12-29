package com.widgetx.host

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import com.widgetx.core.database.WidgetXDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Glance ActionCallback triggered when a user taps the refresh glyph on a Home Screen widget.
 */
class WidgetRefreshAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val appWidgetId = runCatching { GlanceAppWidgetManager(context).getAppWidgetId(glanceId) }.getOrNull()
        if (appWidgetId != null && appWidgetId >= 0) {
            withContext(Dispatchers.IO) {
                WidgetXDatabase.getInstance(context).widgetDao()
                    .updateInstanceTimestamp(appWidgetId, System.currentTimeMillis())
            }
        }
        WidgetXGlanceWidget().update(context, glanceId)
    }
}
