package com.northfield.policyscope.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PolicyEntity::class, ClaimScenarioEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class PolicyDatabase : RoomDatabase() {
    abstract fun policyDao(): PolicyDao

    companion object {
        @Volatile
        private var instance: PolicyDatabase? = null

        fun getInstance(context: Context): PolicyDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PolicyDatabase::class.java,
                    "policyscope.db",
                ).build().also { instance = it }
            }
    }
}
