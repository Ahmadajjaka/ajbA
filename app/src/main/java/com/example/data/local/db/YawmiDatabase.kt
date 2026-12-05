package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        AlarmInstanceEntity::class,
        JournalEntity::class,
        AttachmentEntity::class,
        IndexedMediaEntity::class,
        LocalModelEntity::class,
        CustomSoundEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class YawmiDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun alarmDao(): AlarmDao
    abstract fun journalDao(): JournalDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun indexedMediaDao(): IndexedMediaDao
    abstract fun localModelDao(): LocalModelDao
    abstract fun customSoundDao(): CustomSoundDao

    companion object {
        @Volatile
        private var INSTANCE: YawmiDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_sounds` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `uriOrPath` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `scope` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `tasks` ADD COLUMN `alertDurationSeconds` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getInstance(context: Context): YawmiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    YawmiDatabase::class.java,
                    "yawmi_local_vault.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
