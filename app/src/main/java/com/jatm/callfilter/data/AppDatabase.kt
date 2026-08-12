package com.jatm.callfilter.data

import android.content.Context
import androidx.room.*

@Database(entities = [RuleEntity::class, BlockedCallEntity::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ruleDao(): RuleDao
    abstract fun blockedCallDao(): BlockedCallDao
    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "call_filter.db").build().also { INSTANCE = it }
        }
    }
}
