package com.neckplace.core.network

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MilestonesCalculatorTest {
    @Test
    fun computesYearlyAndMonthlyAnniversariesAndLeapDaySafely() {
        val leapNext = MilestonesCalculator.nextAnnualOccurrence(
            month = 2,
            dayOfMonth = 29,
            today = LocalDate.of(2026, 12, 30),
        )
        assertEquals(LocalDate.of(2027, 2, 28), leapNext)

        val monthlyClamped = MilestonesCalculator.nextMonthlyOccurrence(
            startDate = LocalDate.of(2026, 1, 31),
            today = LocalDate.of(2027, 2, 1),
        )
        assertEquals(LocalDate.of(2027, 2, 28), monthlyClamped.first)
        assertEquals(13L, monthlyClamped.second)
    }

    @Test
    fun computesNextDayMilestoneForCommonRanges() {
        val start = LocalDate.of(2026, 11, 15)
        assertEquals(50, MilestonesCalculator.nextDayMilestone(start, start.plusDays(45)).second)
        assertEquals(200, MilestonesCalculator.nextDayMilestone(start, start.plusDays(120)).second)
        assertEquals(500, MilestonesCalculator.nextDayMilestone(start, start.plusDays(500)).second)
        assertEquals(5500, MilestonesCalculator.nextDayMilestone(start, start.plusDays(5100)).second)
    }

    @Test
    fun sortsUpcomingMilestonesAndIncludesCustomDays() {
        val startMillis = LocalDate.of(2026, 1, 14).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val today = LocalDate.of(2026, 12, 30)
        val upcoming = MilestonesCalculator.computeUpcomingMilestones(
            dates = RelationshipDates(anniversaryDateEpochMillis = startMillis),
            customDays = listOf(CustomSpecialDay("b1", "Ece'nin Doğum Günü", month = 1, dayOfMonth = 5)),
            today = today,
            maxItems = 6,
        )
        assertEquals("Ece'nin Doğum Günü", upcoming.first().title)
        assertEquals(6, upcoming.first().daysRemaining)
        assertTrue(upcoming.any { it.title == "1. Yıl Dönümü" && it.daysRemaining == 15 })
    }

    @Test
    fun formatsRemainingLabelsInTurkish() {
        assertEquals("Bugün!", MilestonesCalculator.formatRemainingLabelTr(0))
        assertEquals("Yarın", MilestonesCalculator.formatRemainingLabelTr(1))
        assertEquals("46 gün kaldı", MilestonesCalculator.formatRemainingLabelTr(46))
    }

    @Test
    fun parseDayMonthAndReminderTriggerWorkCleanly() {
        assertEquals(14 to 2, MilestonesCalculator.parseDayMonthInput("14.02").getOrThrow())
        assertEquals(29 to 2, MilestonesCalculator.parseDayMonthInput("29.02.2000").getOrThrow())
        assertTrue(MilestonesCalculator.parseDayMonthInput("32.13").isFailure)
        assertTrue(MilestonesCalculator.parseDayMonthInput("31.02").isFailure)

        val targetMillis = LocalDate.of(2027, 2, 14).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val milestone = MilestoneCountdown(
            id = "m1",
            title = "Yıl Dönümü",
            kind = MilestoneKind.YEARLY_ANNIVERSARY,
            targetDateEpochMillis = targetMillis,
            daysRemaining = 46,
            dateLabelTr = "14 Şub 2027",
        )
        val istanbul = ZoneId.of("Europe/Istanbul")
        val nowMillis = Instant.parse("2026-12-30T12:00:00Z").toEpochMilli()
        val trigger = MilestonesCalculator.computeReminderTriggerEpochMillis(
            milestone = milestone,
            daysBefore = 1,
            hourOfDay = 9,
            nowEpochMillis = nowMillis,
            zoneId = istanbul,
        )
        assertNotNull(trigger)
        val triggerDateTime = Instant.ofEpochMilli(trigger!!).atZone(istanbul)
        assertEquals(LocalDate.of(2027, 2, 13), triggerDateTime.toLocalDate())
        assertEquals(9, triggerDateTime.hour)

        assertNull(
            MilestonesCalculator.computeReminderTriggerEpochMillis(
                milestone = milestone,
                daysBefore = 60,
                hourOfDay = 9,
                nowEpochMillis = nowMillis,
                zoneId = istanbul,
            ),
        )
    }
}
