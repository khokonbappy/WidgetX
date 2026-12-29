package com.widgetx.renderer

import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.validation.WidgetSpecValidator

/**
 * Bridge contract for Phase 3 Jetpack Glance / RemoteViews native widget rendering.
 * Ensures only validated WidgetSpec trees are handed to Home Screen widget hosts.
 */
object WidgetRendererGate {
    fun validateForHost(spec: WidgetSpec): WidgetSpec? =
        WidgetSpecValidator.validate(spec).spec
}
