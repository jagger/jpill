// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jagger.timer.core.data.local.entity.DoseLogEntity
import com.jagger.timer.core.data.local.entity.DoseStatus
import com.jagger.timer.core.data.local.entity.PillEntity
import com.jagger.timer.core.data.local.entity.RecurrencePattern
import com.jagger.timer.core.data.local.entity.ScheduleEntity
import com.jagger.timer.core.data.local.entity.ScheduleType
import com.jagger.timer.core.data.repository.PillRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** A dose taken after it was logged as MISSED becomes one LATE entry, with supply and duplicates handled. */
@RunWith(AndroidJUnit4::class)
class LateDoseDbTest {
    private fun db() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries().build()

    private fun at(hour: Int, daysAgo: Long = 1): Long =
        LocalDate.now().minusDays(daysAgo).atTime(LocalTime.of(hour, 0)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private suspend fun setup(dao: com.jagger.timer.core.data.local.dao.PillDao): Pair<Long, Long> {
        val pillId = dao.insertPill(PillEntity(name = "Morning", dosage = "10", unit = "mg", color = 0, supplyCount = 10.0))
        val schedId = dao.insertSchedule(
            ScheduleEntity(pillId = pillId, type = ScheduleType.FIXED_TIME, pattern = RecurrencePattern.DAILY, timeMinutes = 480)
        )
        dao.logDoseAndAdjustSupply(DoseLogEntity(pillId = pillId, scheduleId = schedId, timestamp = at(8), status = DoseStatus.MISSED))
        return pillId to schedId
    }

    private fun taken(pillId: Long, sched: Long?, ts: Long) =
        DoseLogEntity(pillId = pillId, scheduleId = sched, timestamp = ts, status = DoseStatus.TAKEN, amount = 10.0)

    @Test
    fun takingAMissedDoseLateTurnsTheMissIntoOneLateEntry() = runBlocking {
        val db = db(); val dao = db.pillDao(); val repo = PillRepository(dao)
        val (pillId, sched) = setup(dao)
        val missedId = dao.getLogsForPill(pillId).first().single().id

        val id = repo.logDose(taken(pillId, sched, at(15)))

        val logs = dao.getLogsForPill(pillId).first()
        assertEquals("one entry, not a miss plus a take", 1, logs.size)
        assertEquals(missedId, id)
        assertEquals(DoseStatus.LATE, logs[0].status)
        assertEquals("moves to when it was really taken", at(15), logs[0].timestamp)
        assertTrue("keeps when it was due: ${logs[0].note}", logs[0].note!!.startsWith("Due 8:00"))
        assertEquals(10.0, logs[0].amount!!, 0.0)
        assertEquals("the tablet is used", 9.0, dao.getPillById(pillId)!!.supplyCount!!, 0.0)
        db.close()
    }

    @Test
    fun aSecondTapOnTheSameDoseDoesNotAddAnEntry() = runBlocking {
        val db = db(); val dao = db.pillDao(); val repo = PillRepository(dao)
        val (pillId, sched) = setup(dao)
        repo.logDose(taken(pillId, sched, at(15)))
        repo.logDose(taken(pillId, sched, at(15) + 2_000))

        assertEquals(1, dao.getLogsForPill(pillId).first().size)
        assertEquals(9.0, dao.getPillById(pillId)!!.supplyCount!!, 0.0)
        db.close()
    }

    @Test
    fun aTakeLongAfterTheMissIsAnOrdinaryTakenEntry() = runBlocking {
        val db = db(); val dao = db.pillDao(); val repo = PillRepository(dao)
        val (pillId, sched) = setup(dao)
        repo.logDose(taken(pillId, sched, at(8, daysAgo = 0) + 5 * 60_000)) // next morning, 24h later

        val logs = dao.getLogsForPill(pillId).first()
        assertEquals(setOf(DoseStatus.MISSED, DoseStatus.TAKEN), logs.map { it.status }.toSet())
        assertEquals(2, logs.size)
        db.close()
    }

    @Test
    fun asNeededDosesAreNeverTurnedIntoLate() = runBlocking {
        val db = db(); val dao = db.pillDao(); val repo = PillRepository(dao)
        val (pillId, _) = setup(dao)
        repo.logDose(taken(pillId, null, at(15)))

        val logs = dao.getLogsForPill(pillId).first()
        assertEquals(setOf(DoseStatus.MISSED, DoseStatus.TAKEN), logs.map { it.status }.toSet())
        db.close()
    }

    @Test
    fun deletingALateEntryGivesTheTabletBack() = runBlocking {
        val db = db(); val dao = db.pillDao(); val repo = PillRepository(dao)
        val (pillId, sched) = setup(dao)
        val id = repo.logDose(taken(pillId, sched, at(15)))
        repo.deleteDoseLog(id)

        assertEquals(0, dao.getLogsForPill(pillId).first().size)
        assertEquals(10.0, dao.getPillById(pillId)!!.supplyCount!!, 0.0)
        db.close()
    }

    @Test
    fun editingALateEntryKeepsSupplyConsistent() = runBlocking {
        val db = db(); val dao = db.pillDao(); val repo = PillRepository(dao)
        val (pillId, sched) = setup(dao)
        val id = repo.logDose(taken(pillId, sched, at(15)))

        repo.editDoseLog(id, DoseStatus.SKIPPED, at(15), 10.0)
        assertEquals("no longer taken: tablet returns", 10.0, dao.getPillById(pillId)!!.supplyCount!!, 0.0)
        repo.editDoseLog(id, DoseStatus.LATE, at(15), 10.0)
        assertEquals(9.0, dao.getPillById(pillId)!!.supplyCount!!, 0.0)
        repo.editDoseLog(id, DoseStatus.TAKEN, at(15), 10.0)
        assertEquals("late and taken both count: no change", 9.0, dao.getPillById(pillId)!!.supplyCount!!, 0.0)
        db.close()
    }

    @Test
    fun lateDosesCountInTheRollingTwentyFourHourTotals() = runBlocking {
        val db = db(); val dao = db.pillDao(); val repo = PillRepository(dao)
        val (pillId, sched) = setup(dao)
        repo.logDose(taken(pillId, sched, at(15)))

        val recent = dao.getTakenLogsSince(pillId, at(0, daysAgo = 2)).first()
        assertEquals(listOf(DoseStatus.LATE), recent.map { it.status })
        db.close()
    }
}
