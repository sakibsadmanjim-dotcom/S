package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        StrategyEntity::class,
        TradeEntity::class,
        ScreenshotEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class TradifyDatabase : RoomDatabase() {
    abstract fun strategyDao(): StrategyDao
    abstract fun tradeDao(): TradeDao
    abstract fun screenshotDao(): ScreenshotDao

    companion object {
        const val DB_NAME = "tradify_journal.db"

        @Volatile
        private var INSTANCE: TradifyDatabase? = null

        /**
         * Reference migration helper demonstrating safe non-destructive schema migration
         * if upgrading from a floating-point monetary schema (v0/legacy) to integer cents.
         * Current fresh schema starts directly at v1 with integer cents (Long).
         */
        val SAFE_MIGRATIONS: Array<Migration> = arrayOf(
            // Future migrations (e.g., MIGRATION_1_2) go here without ever wiping user trades.
        )

        fun getInstance(context: Context): TradifyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TradifyDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(*SAFE_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun createInMemory(context: Context): TradifyDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                TradifyDatabase::class.java
            ).allowMainThreadQueries().build()
        }
    }
}
