// SPDX-License-Identifier: GPL-3.0-or-later
package cc.jagger.jpill.core.data.repository

import cc.jagger.jpill.core.data.local.dao.DoseHistoryRow
import cc.jagger.jpill.core.data.local.dao.PillDao
import cc.jagger.jpill.core.data.local.entity.DoseLogEntity
import cc.jagger.jpill.core.data.local.entity.DoseStatus
import kotlinx.coroutines.flow.first
import cc.jagger.jpill.core.data.local.entity.PillEntity
import cc.jagger.jpill.core.data.local.entity.ScheduleEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PillRepository @Inject constructor(
    private val pillDao: PillDao
) {
    fun getAllPills(): Flow<List<PillEntity>> = pillDao.getAllPills()

    suspend fun getPillById(id: Long): PillEntity? = pillDao.getPillById(id)

    suspend fun updateLook(id: Long, look: cc.jagger.jpill.core.util.StickerLook) =
        pillDao.updateLook(id, look.border.key, look.borderColor.argb, look.icon.key, look.iconColor.argb)

    suspend fun getPillByNfcTag(tagId: String): PillEntity? = pillDao.getPillByNfcTag(tagId)

    suspend fun savePillWithSchedule(pill: PillEntity, schedule: ScheduleEntity): Long =
        pillDao.savePillWithSchedule(pill, schedule)

    fun getAllPillsIncludingArchived(): Flow<List<PillEntity>> = pillDao.getAllPillsIncludingArchived()

    fun getHistory(pillId: Long, status: String, limit: Int): Flow<List<DoseHistoryRow>> =
        pillDao.getHistory(pillId, status, limit)

    fun getHistorySince(pillId: Long, sinceMillis: Long): Flow<List<DoseHistoryRow>> = pillDao.getHistorySince(pillId, sinceMillis)

    fun getArchivedPills(): Flow<List<PillEntity>> = pillDao.getArchivedPills()

    suspend fun setArchived(pillId: Long, archived: Boolean, at: Long?) = pillDao.setArchived(pillId, archived, at)

    fun getAsNeededPills(): Flow<List<PillEntity>> = pillDao.getAsNeededPills()

    /** Saves an as-needed pill; drops any schedules it had. Cancel its alarms first. */
    suspend fun saveAsNeededPill(pill: PillEntity): Long = pillDao.saveAsNeededPill(pill)

    fun getTakenLogsSince(pillId: Long, sinceMillis: Long): Flow<List<DoseLogEntity>> =
        pillDao.getTakenLogsSince(pillId, sinceMillis)

    suspend fun deletePill(pill: PillEntity) = pillDao.deletePill(pill)

    fun getSchedulesForPill(pillId: Long): Flow<List<ScheduleEntity>> =
        pillDao.getSchedulesForPill(pillId)

    fun getLogsForPill(pillId: Long): Flow<List<DoseLogEntity>> = pillDao.getLogsForPill(pillId)

    /**
     * Logs a dose; a TAKEN dose also decrements the pill's supply, atomically. A scheduled dose taken after it was already
     * logged as MISSED does not add a second entry: the MISSED one becomes LATE ([LateDoseResolver]), and its id is returned.
     */
    suspend fun logDose(log: DoseLogEntity): Long {
        if (log.status == DoseStatus.TAKEN && log.scheduleId != null) {
            val schedule = pillDao.getSchedulesForPill(log.pillId).first().firstOrNull { it.id == log.scheduleId }
            if (schedule != null) {
                val missed = cc.jagger.jpill.core.util.LateDoseResolver.findMissedToConvert(
                    pillDao.getLogsForPill(log.pillId).first(), schedule, log.timestamp
                )
                if (missed != null) {
                    val late = pillDao.convertMissedToLate(
                        missed.id, log.timestamp, log.amount, cc.jagger.jpill.core.util.LateDoseResolver.dueNote(missed)
                    )
                    if (late != null) return late.id
                }
            }
        }
        return pillDao.logDoseAndAdjustSupply(log)
    }

    suspend fun deleteDoseLog(logId: Long): DoseLogEntity? = pillDao.deleteDoseLogAndRestoreSupply(logId)

    suspend fun editDoseLog(logId: Long, status: DoseStatus, timestamp: Long, amount: Double?): DoseLogEntity? =
        pillDao.editDoseLogAdjustingSupply(logId, status, timestamp, amount)

    suspend fun setSupply(pillId: Long, supply: Double?) = pillDao.updateSupply(pillId, supply)

    fun getRecentLogs(limit: Int): Flow<List<DoseLogEntity>> = pillDao.getRecentLogs(limit)
}
