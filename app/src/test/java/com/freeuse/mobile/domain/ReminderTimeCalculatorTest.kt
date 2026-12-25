package com.freeuse.mobile.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime

class ReminderTimeCalculatorTest {
    @Test
    fun tokyoEightAmResolvesToPreviousUtcDay() {
        val result = ReminderTimeCalculator.resolveTriggerInstant(
            LocalDateTime.parse("2026-12-25T08:00:00"),
            "Asia/Tokyo"
        )
        assertEquals(Instant.parse("2026-12-24T23:00:00Z"), result)
    }

    @Test
    fun algeriaTimeRemainsStableWithoutDst() {
        val result = ReminderTimeCalculator.resolveTriggerInstant(
            LocalDateTime.parse("2026-12-25T08:00:00"),
            "Africa/Algiers"
        )
        assertEquals(Instant.parse("2026-12-25T07:00:00Z"), result)
    }

    @Test
    fun leadTimeIsSubtractedFromResolvedEventInstant() {
        val result = ReminderTimeCalculator.resolveTriggerInstant(
            LocalDateTime.parse("2026-12-25T08:00:00"),
            "Asia/Tokyo",
            Duration.ofMinutes(30)
        )
        assertEquals(Instant.parse("2026-12-24T22:30:00Z"), result)
    }

    @Test
    fun parisDstGapMovesLocalTimeForwardByGapLength() {
        val result = ReminderTimeCalculator.resolveTriggerInstant(
            LocalDateTime.parse("2026-03-29T02:30:00"),
            "Europe/Paris"
        )
        // 02:30 does not exist; policy moves it to 03:30 CEST.
        assertEquals(Instant.parse("2026-03-29T01:30:00Z"), result)
    }

    @Test
    fun parisDstOverlapChoosesFirstOccurrence() {
        val result = ReminderTimeCalculator.resolveTriggerInstant(
            LocalDateTime.parse("2026-10-25T02:30:00"),
            "Europe/Paris"
        )
        // First 02:30 uses UTC+02, before the clock moves back.
        assertEquals(Instant.parse("2026-10-25T00:30:00Z"), result)
    }

    @Test
    fun rejectsNegativeLeadTime() {
        assertThrows(IllegalArgumentException::class.java) {
            ReminderTimeCalculator.resolveTriggerInstant(
                LocalDateTime.parse("2026-12-25T08:00:00"),
                "Africa/Algiers",
                Duration.ofSeconds(-1)
            )
        }
    }

    @Test
    fun rejectsUnknownZoneId() {
        assertThrows(IllegalArgumentException::class.java) {
            ReminderTimeCalculator.resolveTriggerInstant(
                LocalDateTime.parse("2026-12-25T08:00:00"),
                "America/NotARealCity"
            )
        }
    }

    @Test
    fun rejectsFixedOffsetZoneId() {
        assertThrows(IllegalArgumentException::class.java) {
            ReminderTimeCalculator.resolveTriggerInstant(
                LocalDateTime.parse("2026-12-25T08:00:00"),
                "+01:00"
            )
        }
    }

    @Test
    fun rejectsUtcPrefixedFixedOffsetZoneId() {
        assertThrows(IllegalArgumentException::class.java) {
            ReminderTimeCalculator.resolveTriggerInstant(
                LocalDateTime.parse("2026-12-25T08:00:00"),
                "UTC+1"
            )
        }
    }
}
