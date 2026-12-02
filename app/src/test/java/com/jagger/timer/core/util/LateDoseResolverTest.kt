// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.util

import com.jagger.timer.core.data.local.entity.DoseLogEntity
import com.jagger.timer.core.data.local.entity.DoseStatus
import com.jagger.timer.core.data.local.entity.RecurrencePattern
import com.jagger.timer.core.data.local.entity.ScheduleEntity
import com.jagger.timer.core.data.local.entity.ScheduleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

class LateDoseResolverTest {
    private val zone = ZoneId.of("America/New_York")
    private fun at(h: Int, m: Int = 0, day: Int = 10) = LocalDateTime.of(2026, 11, day, h, m).atZone(zone).toInstant().toEpochMilli()

    private val daily = ScheduleEntity(id = 1, pillId = 1, type = ScheduleType.FIXED_TIME, pattern = RecurrencePattern.DAILY, timeMinutes = 480)
    private val morningSlot = ScheduleEntity(id = 1, pillId = 1, type = ScheduleType.TIME_SLOT, pattern = RecurrencePattern.DAILY, timeSlotName = "Morning")
    private val every4h = ScheduleEntity(id = 1, pillId = 1, type = ScheduleType.INTERVAL, pattern = RecurrencePattern.DAILY, intervalMinutes = 240)

    private fun log(ts: Long, status: DoseStatus, schedule: Long? = 1, id: Long = 0, note: String? = null) =
        DoseLogEntity(id = id, pillId = 1, scheduleId = schedule, timestamp = ts, status = status, note = note)

    private fun find(logs: List<DoseLogEntity>, schedule: ScheduleEntity, takenAt: Long) =
        LateDoseResolver.findMissedToConvert(logs, schedule, takenAt, zone)

    @Test fun morningDoseTakenInTheAfternoonBecomesLate() {
        val missed = log(at(8), DoseStatus.MISSED, id = 5)
        assertEquals(missed, find(listOf(missed), daily, at(15)))
    }

    @Test fun slotDoseTakenAfterItsSixHourGraceBecomesLate() {
        // the "Morning" slot is called missed after 6 hours; a dose that evening is its late version
        val missed = log(at(8), DoseStatus.MISSED, id = 5)
        assertNotNull(find(listOf(missed), morningSlot, at(17)))
    }

    @Test fun tooLateIsJustTheNextOrADifferentDose() {
        val missed = log(at(8), DoseStatus.MISSED)
        assertNull("13 hours after due", find(listOf(missed), daily, at(21)))
        assertNull("next morning", find(listOf(missed), daily, at(8, day = 11)))
    }

    @Test fun noMissedEntryMeansNothingToConvert() {
        assertNull(find(emptyList(), daily, at(15)))
        assertNull(find(listOf(log(at(8), DoseStatus.TAKEN)), daily, at(15)))
    }

    @Test fun aMissedEntryOfAnotherScheduleIsLeftAlone() {
        assertNull(find(listOf(log(at(8), DoseStatus.MISSED, schedule = 2)), daily, at(15)))
    }

    @Test fun aTakeBeforeTheMissedTimeIsNotAboutIt() {
        assertNull(find(listOf(log(at(8), DoseStatus.MISSED)), daily, at(7)))
    }

    @Test fun alreadyHandledSinceMeansNothingToConvert() {
        val missed = log(at(8), DoseStatus.MISSED)
        listOf(DoseStatus.TAKEN, DoseStatus.SKIPPED, DoseStatus.LATE).forEach { s ->
            assertNull("$s", find(listOf(missed, log(at(12), s)), daily, at(15)))
        }
    }

    @Test fun theLatestMissEntryIsTheOneConverted() {
        val old = log(at(8, day = 9), DoseStatus.MISSED, id = 1)
        val newer = log(at(8), DoseStatus.MISSED, id = 2)
        assertEquals(newer, find(listOf(old, newer), daily, at(14)))
    }

    @Test fun shortIntervalsHaveATighterWindow() {
        // every 4 hours: late means within 3 hours (three quarters of the gap), so it is not mistaken for the next dose
        val missed = log(at(8), DoseStatus.MISSED)
        assertNotNull(find(listOf(missed), every4h, at(10, 30)))
        assertNull(find(listOf(missed), every4h, at(12)))
    }

    @Test fun dueNoteShowsWhenItWasMeantToBeTaken() {
        val missed = log(at(8), DoseStatus.MISSED)
        assertEquals("Due 8:00 AM", LateDoseResolver.dueNote(missed, zone, Locale.US))
        assertEquals("Due 8:05 PM", LateDoseResolver.dueNote(log(at(20, 5), DoseStatus.MISSED), zone, Locale.US))
    }

    @Test fun dueNoteKeepsAnExistingNote() {
        assertEquals("with food · Due 8:00 AM", LateDoseResolver.dueNote(log(at(8), DoseStatus.MISSED, note = "with food"), zone, Locale.US))
        assertEquals("Due 8:00 AM", LateDoseResolver.dueNote(log(at(8), DoseStatus.MISSED, note = "  "), zone, Locale.US))
    }
}
