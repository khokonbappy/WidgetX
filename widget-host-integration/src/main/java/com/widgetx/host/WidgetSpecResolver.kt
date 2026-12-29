package com.widgetx.host

import android.content.Context
import com.widgetx.core.database.WidgetXDatabase
import com.widgetx.core.database.entity.WidgetInstanceEntity
import com.widgetx.core.model.WidgetSizePreset
import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.validation.WidgetSpecValidator
import com.widgetx.library.BuiltInWidgetTemplates

data class ResolvedWidgetConfig(
    val spec: WidgetSpec,
    val instance: WidgetInstanceEntity?,
)

/**
 * Resolves an Android appWidgetId to its independently persisted WidgetSpec.
 * Lookup order: Room saved_widgets -> BuiltInWidgetTemplates -> size-matched default template.
 */
object WidgetSpecResolver {
    suspend fun resolve(
        context: Context,
        appWidgetId: Int,
        fallbackSize: WidgetSizePreset,
    ): ResolvedWidgetConfig {
        val dao = WidgetXDatabase.getInstance(context).widgetDao()
        val instance = runCatching { dao.getInstanceById(appWidgetId) }.getOrNull()

        val resolvedSpec = if (instance != null) {
            val savedEntity = runCatching { dao.getById(instance.savedWidgetId) }.getOrNull()
            val fromRoom = savedEntity?.let { WidgetSpecValidator.parseAndValidate(it.specJson).spec }
            fromRoom ?: BuiltInWidgetTemplates.all.find { it.id == instance.savedWidgetId }
        } else {
            null
        }

        val fallback = defaultTemplateFor(fallbackSize)
        return ResolvedWidgetConfig(
            spec = resolvedSpec ?: fallback,
            instance = instance,
        )
    }

    fun defaultTemplateFor(size: WidgetSizePreset): WidgetSpec = when (size) {
        WidgetSizePreset.SMALL -> BuiltInWidgetTemplates.all.find { it.id == "tpl_net_beacon" }
        WidgetSizePreset.LARGE -> BuiltInWidgetTemplates.all.find { it.id == "tpl_gaming_deck" }
        WidgetSizePreset.MEDIUM,
        WidgetSizePreset.WIDE_COMPACT -> BuiltInWidgetTemplates.all.find { it.id == "tpl_neon_clock" }
    } ?: BuiltInWidgetTemplates.all.first()
}
