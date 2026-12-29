package com.widgetx.builder

import com.widgetx.core.model.WidgetComponent
import com.widgetx.core.model.WidgetDataBinding
import com.widgetx.core.model.WidgetSizePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetBuilderControllerTest {

    @Test
    fun `add reorder remove components support undo and redo`() {
        val controller = WidgetBuilderController()
        val initialCount = controller.currentSpec.components.size

        controller.addComponent("text")
        assertEquals(initialCount + 1, controller.currentSpec.components.size)
        val addedId = controller.currentSpec.components.last().id

        controller.moveComponentUp(addedId)
        assertEquals(addedId, controller.currentSpec.components[initialCount - 1].id)

        controller.undo()
        assertEquals(addedId, controller.currentSpec.components.last().id)

        controller.redo()
        assertEquals(addedId, controller.currentSpec.components[initialCount - 1].id)

        controller.removeComponent(addedId)
        assertEquals(initialCount, controller.currentSpec.components.size)
        assertTrue(controller.canUndo)
    }

    @Test
    fun `duplicate creates distinct id and valid spec`() {
        val controller = WidgetBuilderController()
        val originalId = controller.currentSpec.id
        controller.updateName("Rig HUD")
        controller.updateDimensionPreset(WidgetSizePreset.LARGE)
        controller.duplicateAsNew()

        assertNotEquals(originalId, controller.currentSpec.id)
        assertTrue(controller.currentSpec.name.contains("Copy"))
        assertTrue(controller.validateCurrent().isValid)
        assertFalse(controller.currentSpec.isBuiltIn)
    }

    @Test
    fun `component transform updates binding cleanly`() {
        val controller = WidgetBuilderController()
        val barId = controller.currentSpec.components.first { it is WidgetComponent.ProgressBar }.id
        controller.updateComponent(barId) { comp ->
            if (comp is WidgetComponent.ProgressBar) {
                comp.copy(label = "STORAGE", binding = WidgetDataBinding.STORAGE_USED_PERCENT)
            } else comp
        }

        val updated = controller.currentSpec.components.first { it.id == barId } as WidgetComponent.ProgressBar
        assertEquals("STORAGE", updated.label)
        assertEquals(WidgetDataBinding.STORAGE_USED_PERCENT, updated.binding)
        assertTrue(controller.validateCurrent().isValid)
    }
}
