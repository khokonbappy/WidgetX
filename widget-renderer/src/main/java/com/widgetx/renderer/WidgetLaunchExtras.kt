package com.widgetx.renderer

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.widgetx.core.model.WidgetAction
import com.widgetx.core.model.WidgetActionType

/**
 * Shared intent extras and safe Intent resolver for Home Screen widget deep links.
 */
object WidgetLaunchExtras {
    const val EXTRA_ROUTE = "com.widgetx.extra.ROUTE"
    const val EXTRA_APP_WIDGET_ID = "com.widgetx.extra.APP_WIDGET_ID"

    fun buildIntent(
        context: Context,
        action: WidgetAction,
        appWidgetId: Int? = null,
    ): Intent? {
        return when (action.type) {
            WidgetActionType.OPEN_APP -> launchAppIntent(context, route = null, appWidgetId = appWidgetId)
            WidgetActionType.OPEN_ROUTE -> launchAppIntent(context, route = action.target, appWidgetId = appWidgetId)
            WidgetActionType.OPEN_SYSTEM_SETTINGS -> systemSettingsIntent(action.target)
            WidgetActionType.REFRESH_WIDGET,
            WidgetActionType.MEDIA_PLAY_PAUSE,
            WidgetActionType.MEDIA_NEXT,
            WidgetActionType.MEDIA_PREV -> null
        }
    }

    fun launchAppIntent(
        context: Context,
        route: String?,
        appWidgetId: Int? = null,
    ): Intent? {
        val base = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        return base.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!route.isNullOrBlank()) putExtra(EXTRA_ROUTE, route)
            if (appWidgetId != null) putExtra(EXTRA_APP_WIDGET_ID, appWidgetId)
        }
    }

    private fun systemSettingsIntent(target: String): Intent {
        val settingsAction = when (target) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS
            "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            "date" -> Settings.ACTION_DATE_SETTINGS
            "device_info" -> Settings.ACTION_DEVICE_INFO_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        return Intent(settingsAction).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }
}
