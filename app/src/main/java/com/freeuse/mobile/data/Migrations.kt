package com.freeuse.mobile.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds the reminder table without rebuilding or deleting the existing tasks table.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `reminders` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `localDateTime` TEXT NOT NULL,
                `reminderZoneId` TEXT NOT NULL,
                `zoneSelectionSource` TEXT NOT NULL,
                `leadTimeMillis` INTEGER NOT NULL,
                `triggerInstantEpochMillis` INTEGER NOT NULL,
                `status` TEXT NOT NULL,
                `createdAtEpochMillis` INTEGER NOT NULL,
                `updatedAtEpochMillis` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_reminders_status_triggerInstantEpochMillis` ON `reminders` (`status`, `triggerInstantEpochMillis`)"
        )
    }
}
