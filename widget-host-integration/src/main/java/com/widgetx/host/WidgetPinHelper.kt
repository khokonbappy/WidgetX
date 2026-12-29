package com.widgetx.host

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.widgetx.core.model.WidgetSizePreset

enum class PinResult {
    REQUESTED,
    UNSUPPORTED_LAUNCHER,
}

/**
 * Requests the Android launcher to pin a real WIDGET X widget onto the Home Screen (API 26+).
 * Also passes the chosen template ID as a suggestion callback extra when supported.
 */
object WidgetPinHelper {
    const val EXTRA_PENDING_TEMPLATE_ID = "com.widgetx.extra.PENDING_TEMPLATE_ID"

    fun requestPin(
        context: Context,
        size: WidgetSizePreset,
        templateId: String,
    ): PinResult {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) {
            return PinResult.UNSUPPORTED_LAUNCHER
        }

        val receiverClass = when (size) {
            WidgetSizePreset.SMALL -> SmallWidgetReceiver::class.java
            WidgetSizePreset.LARGE -> LargeWidgetReceiver::class.java
            WidgetSizePreset.MEDIUM,
            WidgetSizePreset.WIDE_COMPACT -> MediumWidgetReceiver::class.java
        }

        val provider = ComponentName(context, receiverClass)
        val callbackIntent = Intent(context, receiverClass).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(EXTRA_PENDING_TEMPLATE_ID, templateId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            templateId.hashCode(),
            callbackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val accepted = manager.requestPinAppWidget(provider, null, pendingIntent)
        return if (accepted) PinResult.REQUESTED else PinResult.UNSUPPORTED_LAUNCHER
    }
}
