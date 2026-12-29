package com.widgetx.app.ui.screens

import androidx.compose.runtime.Composable
import com.widgetx.builder.WidgetBuilderScreen
import com.widgetx.core.model.WidgetSizePreset
import com.widgetx.core.model.WidgetSpec
import com.widgetx.data.model.WidgetRuntimeData

@Composable
fun CreateScreen(
    defaultSize: WidgetSizePreset,
    specToEdit: WidgetSpec?,
    onSpecLoadConsumed: () -> Unit,
    runtimeData: WidgetRuntimeData,
    onSaveSpec: (WidgetSpec) -> Unit,
) {
    WidgetBuilderScreen(
        initialPreset = defaultSize,
        specToLoad = specToEdit,
        onSpecLoadConsumed = onSpecLoadConsumed,
        runtimeData = runtimeData,
        onSaveSpec = onSaveSpec,
    )
}
