package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ScanRecordEntity::class], version = 1, exportSchema = false)
abstract class PhishGuardDatabase : RoomDatabase() {
  abstract fun scanDao(): ScanDao

  companion object {
    @Volatile private var instance: PhishGuardDatabase? = null

    fun getInstance(context: Context): PhishGuardDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                PhishGuardDatabase::class.java,
                "phishguard_scans.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { instance = it }
        }
    }
  }
}
