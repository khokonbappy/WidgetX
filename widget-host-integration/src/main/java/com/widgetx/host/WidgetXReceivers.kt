package com.widgetx.host

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.widgetx.core.database.WidgetXDatabase
import com.widgetx.core.database.entity.WidgetInstanceEntity
import com.widgetx.core.model.WidgetSizePreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class BaseWidgetXReceiver(
    private val preset: WidgetSizePreset,
) : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WidgetXGlanceWidget(preset)

    override fun onReceive(context: Context, intent: Intent) {
        val pendingTemplateId = intent.getStringExtra(WidgetPinHelper.EXTRA_PENDING_TEMPLATE_ID)
        val pinnedWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (!pendingTemplateId.isNullOrBlank() && pinnedWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val pending = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    WidgetXDatabase.getInstance(appContext).widgetDao().upsertInstance(
                        WidgetInstanceEntity(
                            appWidgetId = pinnedWidgetId,
                            savedWidgetId = pendingTemplateId,
                            lastUpdatedMillis = System.currentTimeMillis(),
                        )
                    )
                    WidgetXGlanceWidget.updateWidget(appContext, pinnedWidgetId)
                } finally {
                    pending.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dao = WidgetXDatabase.getInstance(appContext).widgetDao()
                appWidgetIds.forEach { dao.deleteInstance(it) }
            } finally {
                pending.finish()
            }
        }
    }
}

class SmallWidgetReceiver : BaseWidgetXReceiver(WidgetSizePreset.SMALL)
class MediumWidgetReceiver : BaseWidgetXReceiver(WidgetSizePreset.MEDIUM)
class LargeWidgetReceiver : BaseWidgetXReceiver(WidgetSizePreset.LARGE)
