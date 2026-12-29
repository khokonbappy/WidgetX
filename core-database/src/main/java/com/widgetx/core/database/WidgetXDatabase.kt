package com.widgetx.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.widgetx.core.database.dao.WidgetDao
import com.widgetx.core.database.entity.SavedWidgetEntity
import com.widgetx.core.database.entity.WidgetInstanceEntity

@Database(
    entities = [SavedWidgetEntity::class, WidgetInstanceEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class WidgetXDatabase : RoomDatabase() {
    abstract fun widgetDao(): WidgetDao

    companion object {
        @Volatile
        private var instance: WidgetXDatabase? = null

        fun getInstance(context: Context): WidgetXDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WidgetXDatabase::class.java,
                    "widgetx.db",
                ).build().also { instance = it }
            }
    }
}
