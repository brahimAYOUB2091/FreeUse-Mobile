package com.freeuse.mobile.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Converts a wall-clock reminder time in its saved IANA zone to an instant.
 *
 * DST policy:
 * - Gap (no valid offset): move the local time forward by the transition gap.
 * - Overlap (two valid offsets): choose the first occurrence (the earlier offset).
 *
 * The lead time is subtracted only after resolving the intended local date-time.
 */
object ReminderTimeCalculator {
    fun resolveTriggerInstant(
        localDateTime: LocalDateTime,
        reminderZoneId: String,
        leadTime: Duration = Duration.ZERO
    ): Instant {
        require(!leadTime.isNegative) { "Lead time cannot be negative" }
        require(reminderZoneId in ZoneId.getAvailableZoneIds()) {
            "Unknown IANA zone: $reminderZoneId"
        }

        val zone = ZoneId.of(reminderZoneId)
        val rules = zone.rules
        val offsets = rules.getValidOffsets(localDateTime)

        val eventInstant = when (offsets.size) {
            1 -> localDateTime.toInstant(offsets[0])
            0 -> {
                val transition = requireNotNull(rules.getTransition(localDateTime)) {
                    "Unable to resolve local date-time in zone $reminderZoneId"
                }
                localDateTime.plus(transition.duration).toInstant(transition.offsetAfter)
            }
            else -> localDateTime.toInstant(offsets[0])
        }

        return eventInstant.minus(leadTime)
    }
}
