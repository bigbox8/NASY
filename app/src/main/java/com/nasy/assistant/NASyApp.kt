package com.nasy.assistant

import android.app.Application
import android.util.Log
import androidx.room.Room
import com.nasy.assistant.data.local.AppDatabase

class NASyApp : Application() {
    var database: AppDatabase? = null
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        try {
            database = Room.databaseBuilder(this, AppDatabase::class.java, "nasy.db")
                .fallbackToDestructiveMigration()
                .build()
        } catch (e: Exception) {
            Log.w("NASyApp", "Room database unavailable: ${e.message}")
        }
    }

    companion object {
        lateinit var instance: NASyApp
            private set
    }
}
