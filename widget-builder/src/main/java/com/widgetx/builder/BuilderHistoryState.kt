package com.widgetx.builder

import com.widgetx.core.model.WidgetSpec

/**
 * Immutable undo/redo history controller for the Visual Widget Builder (Phase 4).
 */
class BuilderHistoryState(initial: WidgetSpec) {
    private val undoStack = ArrayDeque<WidgetSpec>()
    private val redoStack = ArrayDeque<WidgetSpec>()

    var current: WidgetSpec = initial
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun push(next: WidgetSpec) {
        if (next == current) return
        undoStack.addLast(current)
        if (undoStack.size > MAX_HISTORY) undoStack.removeFirst()
        redoStack.clear()
        current = next
    }

    fun undo(): WidgetSpec {
        if (undoStack.isEmpty()) return current
        redoStack.addLast(current)
        current = undoStack.removeLast()
        return current
    }

    fun redo(): WidgetSpec {
        if (redoStack.isEmpty()) return current
        undoStack.addLast(current)
        current = redoStack.removeLast()
        return current
    }

    companion object {
        const val MAX_HISTORY = 50
    }
}
