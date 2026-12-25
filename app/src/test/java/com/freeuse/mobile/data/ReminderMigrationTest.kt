package com.freeuse.mobile.data

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.times

class ReminderMigrationTest {
    @Test
    fun migrationAddsReminderTableAndIndexWithoutDroppingTasks() {
        val database = mock(SupportSQLiteDatabase::class.java)

        MIGRATION_1_2.migrate(database)

        val sqlCaptor = ArgumentCaptor.forClass(String::class.java)
        verify(database, times(2)).execSQL(sqlCaptor.capture())
        val statements = sqlCaptor.allValues

        assertTrue(statements.any { it.contains("CREATE TABLE IF NOT EXISTS `reminders`") })
        assertTrue(statements.any {
            it.contains("CREATE INDEX IF NOT EXISTS `index_reminders_status_triggerInstantEpochMillis`")
        })
        assertTrue(statements.none { it.contains("DROP TABLE") })
        assertTrue(statements.none { it.contains("tasks") })
    }
}
