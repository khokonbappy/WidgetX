package com.widgetx.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_widgets")
data class SavedWidgetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val specJson: String,
    val collectionName: String = "Default",
    val isFavorite: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "widget_instances")
data class WidgetInstanceEntity(
    @PrimaryKey val appWidgetId: Int,
    val savedWidgetId: String,
    val customTitle: String = "",
    val refreshIntervalMinutes: Int = 30,
    val lastUpdatedMillis: Long = 0L,
)
