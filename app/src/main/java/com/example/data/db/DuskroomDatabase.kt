package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LibraryItemEntity::class,
        ProjectEntity::class,
        CustomPresetEntity::class,
        FavoritePresetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DuskroomDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
    abstract fun projectDao(): ProjectDao
    abstract fun presetDao(): PresetDao

    companion object {
        @Volatile
        private var INSTANCE: DuskroomDatabase? = null

        fun getInstance(context: Context): DuskroomDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DuskroomDatabase::class.java,
                    "duskroom_studio.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
