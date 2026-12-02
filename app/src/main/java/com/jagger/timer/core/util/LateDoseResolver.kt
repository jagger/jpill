// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.util

import com.jagger.timer.core.data.local.entity.DoseLogEntity
import com.jagger.timer.core.data.local.entity.DoseStatus
import com.jagger.timer.core.data.local.entity.ScheduleEntity
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * A dose that is taken after it was already logged as MISSED should read as one "Late" entry, not a miss plus a take.
 * This decides which MISSED entry a new TAKEN dose belongs to. Pure, so the rules are unit-tested.
 */
object LateDoseResolver {
    private const val HOUR = 3_600_000L

    /** Never call a dose "late" more than this long after it was due; after that it is a different dose or just a taken one. */
    const val MAX_LATE_MILLIS = 12 * HOUR

    /**
     * The MISSED log of [schedule] that a dose taken at [takenAtMillis] should turn into LATE, or null when this take is
     * not a late version of a missed dose. It must be the latest miss, nothing else may have dealt with that dose since,
     * and the take must come soon enough after the due time that it is clearly that dose and not the next one
     * (at most 12 hours, and at most three quarters of the gap to the next scheduled dose).
     */
    fun findMissedToConvert(
        logs: List<DoseLogEntity>,
        schedule: ScheduleEntity,
        takenAtMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): DoseLogEntity? {
        val forSchedule = logs.filter { it.scheduleId == schedule.id }
        val missed = forSchedule.filter { it.status == DoseStatus.MISSED && it.timestamp <= takenAtMillis }
            .maxByOrNull { it.timestamp } ?: return null
        val handledSince = forSchedule.any { it.status != DoseStatus.MISSED && it.timestamp > missed.timestamp && it.timestamp <= takenAtMillis }
        if (handledSince) return null
        val window = minOf(MAX_LATE_MILLIS, gapToNextDose(schedule, missed.timestamp, zone) * 3 / 4)
        return if (takenAtMillis - missed.timestamp <= window) missed else null
    }

    /** "Due 8:00 AM", kept on the entry so History and the CSV still show when the dose was meant to be taken. */
    fun dueNote(missed: DoseLogEntity, zone: ZoneId = ZoneId.systemDefault(), locale: Locale = Locale.getDefault()): String {
        val due = DateTimeFormatter.ofPattern("h:mm a", locale).format(Instant.ofEpochMilli(missed.timestamp).atZone(zone))
        val existing = missed.note?.takeIf { it.isNotBlank() }
        return if (existing == null) "Due $due" else "$existing · Due $due"
    }

    private fun gapToNextDose(schedule: ScheduleEntity, missedAtMillis: Long, zone: ZoneId): Long {
        val from = LocalDateTime.ofInstant(Instant.ofEpochMilli(missedAtMillis), zone)
        val next = ScheduleCalculator.calculateNextOccurrence(schedule, missedAtMillis, from)
            ?: return 24 * HOUR
        val gap = next.atZone(zone).toInstant().toEpochMilli() - missedAtMillis
        return if (gap > 0) gap else 24 * HOUR
    }
}
