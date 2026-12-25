package com.freeuse.mobile.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderSaveMessageTest {
    @Test
    fun successfulSchedulingWithPermissionReportsSaved() {
        assertEquals(
            ReminderMessage.SAVED,
            reminderMessageAfterSave(schedulingSucceeded = true, notificationsAllowed = true)
        )
    }

    @Test
    fun successfulSchedulingWithoutPermissionReportsNotificationsDisabled() {
        assertEquals(
            ReminderMessage.NOTIFICATIONS_DISABLED,
            reminderMessageAfterSave(schedulingSucceeded = true, notificationsAllowed = false)
        )
    }

    @Test
    fun schedulingFailureTakesPrecedenceOverPermissionWarning() {
        assertEquals(
            ReminderMessage.SCHEDULE_FAILED,
            reminderMessageAfterSave(schedulingSucceeded = false, notificationsAllowed = false)
        )
    }
}
