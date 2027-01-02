package com.bradleytenuta.stoutandabout.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PubVisitEntity::class],
    version = 1,
    exportSchema = false
)
abstract class StoutAndAboutDatabase : RoomDatabase() {
    abstract fun pubVisitDao(): PubVisitDao

    companion object {
        const val DATABASE_NAME = "stout_and_about.db"

        fun create(context: Context): StoutAndAboutDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                StoutAndAboutDatabase::class.java,
                DATABASE_NAME
            ).build()
        }

        fun createInMemory(context: Context): StoutAndAboutDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                StoutAndAboutDatabase::class.java
            ).build()
        }
    }
}
