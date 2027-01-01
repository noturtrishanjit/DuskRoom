package com.example

import android.app.Application
import com.example.data.db.DuskroomDatabase
import com.example.data.prefs.UserPreferences
import com.example.data.repository.DuskroomRepository
import com.example.engine.LutStorageManager
import com.example.engine.MediaStorageManager

class DuskroomApp : Application() {
    lateinit var database: DuskroomDatabase
        private set
    lateinit var repository: DuskroomRepository
        private set
    lateinit var storageManager: MediaStorageManager
        private set
    lateinit var lutStorageManager: LutStorageManager
        private set
    lateinit var userPreferences: UserPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        database = DuskroomDatabase.getInstance(this)
        repository = DuskroomRepository(database)
        storageManager = MediaStorageManager(this)
        lutStorageManager = LutStorageManager(this)
        userPreferences = UserPreferences(this)
    }
}
