package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProjectEntity::class,
        SceneEntity::class,
        ExportedVideoEntity::class,
        ModelAssetEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class InfokuDatabase : RoomDatabase() {
    abstract fun studioDao(): StudioDao

    companion object {
        fun build(context: Context): InfokuDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                InfokuDatabase::class.java,
                "infoku_studio.db",
            ).fallbackToDestructiveMigration(dropAllTables = true).build()
        }
    }
}
