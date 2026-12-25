package com.freeuse.mobile.domain

/** Lifecycle of a reminder, separate from planning and notification-delivery state. */
enum class ReminderStatus {
    SCHEDULED,
    FIRED,
    OVERDUE,
    COMPLETED,
    CANCELLED
}
