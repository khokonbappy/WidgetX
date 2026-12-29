package com.widgetx.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.widgetx.core.database.entity.SavedWidgetEntity
import com.widgetx.core.database.entity.WidgetInstanceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WidgetDao {
    @Query("SELECT * FROM saved_widgets ORDER BY updatedAtMillis DESC")
    fun observeSavedWidgets(): Flow<List<SavedWidgetEntity>>

    @Query("SELECT * FROM saved_widgets WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedWidgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWidget(widget: SavedWidgetEntity)

    @Delete
    suspend fun deleteWidget(widget: SavedWidgetEntity)

    @Query("UPDATE saved_widgets SET collectionName = :collectionName, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateCollection(id: String, collectionName: String, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM widget_instances")
    fun observeInstances(): Flow<List<WidgetInstanceEntity>>

    @Query("SELECT * FROM widget_instances")
    suspend fun getAllInstances(): List<WidgetInstanceEntity>

    @Query("SELECT * FROM widget_instances WHERE appWidgetId = :appWidgetId LIMIT 1")
    suspend fun getInstanceById(appWidgetId: Int): WidgetInstanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInstance(instance: WidgetInstanceEntity)

    @Query("UPDATE widget_instances SET lastUpdatedMillis = :timestamp WHERE appWidgetId = :appWidgetId")
    suspend fun updateInstanceTimestamp(appWidgetId: Int, timestamp: Long)

    @Query("DELETE FROM widget_instances WHERE appWidgetId = :appWidgetId")
    suspend fun deleteInstance(appWidgetId: Int)
}
