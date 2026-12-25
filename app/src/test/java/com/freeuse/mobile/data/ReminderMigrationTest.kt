package com.freeuse.mobile.data

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class ReminderMigrationTest {
    @Test
    fun migrationAddsReminderTableAndIndexWithoutDroppingTasks() {
        val statements = mutableListOf<String>()
        val database = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL") {
                statements += args!![0] as String
            }
            null
        } as SupportSQLiteDatabase

        MIGRATION_1_2.migrate(database)

        assertEquals(2, statements.size)
        assertTrue(statements.any { it.contains("CREATE TABLE IF NOT EXISTS `reminders`") })
        assertTrue(statements.any {
            it.contains("CREATE INDEX IF NOT EXISTS `index_reminders_status_triggerInstantEpochMillis`")
        })
        assertTrue(statements.none { it.contains("DROP TABLE") })
        assertTrue(statements.none { it.contains("tasks") })
    }
}
