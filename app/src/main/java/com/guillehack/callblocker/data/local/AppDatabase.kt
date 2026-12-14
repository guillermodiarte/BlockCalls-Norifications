package com.guillehack.callblocker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.guillehack.callblocker.data.model.BlockSource
import com.guillehack.callblocker.data.model.BlockedLogEntity
import com.guillehack.callblocker.data.model.BlockedNumberEntity

class BlockSourceConverters {
    @TypeConverter
    fun fromBlockSource(source: BlockSource): String = source.name

    @TypeConverter
    fun toBlockSource(value: String): BlockSource =
        runCatching { BlockSource.valueOf(value) }.getOrDefault(BlockSource.NETWORK_CALL)
}

@Database(
    entities = [BlockedNumberEntity::class, BlockedLogEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(BlockSourceConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun blockedNumberDao(): BlockedNumberDao
    abstract fun blockedLogDao(): BlockedLogDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE blocked_numbers ADD COLUMN blockInstagram INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE blocked_numbers ADD COLUMN blockFacebook INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE blocked_numbers ADD COLUMN blockMessenger INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE blocked_numbers ADD COLUMN blockTelegram INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE blocked_numbers ADD COLUMN blockLine INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE blocked_numbers ADD COLUMN blockWeChat INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE blocked_numbers ADD COLUMN blockViber INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE blocked_numbers ADD COLUMN appUsernames TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
