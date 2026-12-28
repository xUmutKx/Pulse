package com.umutk.pulse.extras.lucid.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

/** The saved timers. Lucid keeps them in Room; here they are JSON in a file of their own ("lucid_timers.json"), so a ticking timer never rewrites the alarms. Same methods as Lucid's DAO. */
class TimerDao internal constructor(private val db: AppDatabase) {
    private fun edit(ids: Collection<Long>, f: (TimerEntity) -> TimerEntity) = db.editTimers { l -> l.map { if (it.id in ids) f(it) else it } }

    fun getActiveTimers(): Flow<List<TimerEntity>> = db.timerFlow { l -> l.filterNot { it.isDeleted }.sortedWith(compareBy({ it.orderIndex }, { it.id })) }.distinctUntilChanged()
    fun getDeletedTimers(): Flow<List<TimerEntity>> = db.timerFlow { l -> l.filter { it.isDeleted }.sortedByDescending { it.deletedAt ?: 0L } }.distinctUntilChanged()
    fun getTimerById(id: Long): TimerEntity? = db.timers.value.firstOrNull { it.id == id }
    fun getActiveCount(): Int = db.timers.value.count { !it.isDeleted }
    fun getTotalCount(): Int = db.timers.value.size

    /** Adds the timer (a new id when it has none) or replaces the one with its id; returns the id. */
    fun insert(timer: TimerEntity): Long {
        var id = timer.id
        db.editTimers { l ->
            if (id == 0L) id = (l.maxOfOrNull { it.id } ?: 0L) + 1L
            l.filterNot { it.id == id } + timer.copy(id = id)
        }
        return id
    }
    fun insertAll(timers: List<TimerEntity>) = timers.forEach { insert(it) }
    fun update(timer: TimerEntity) = db.editTimers { l -> l.map { if (it.id == timer.id) timer else it } }
    fun updateAll(timers: List<TimerEntity>) { val byId = timers.associateBy { it.id }; db.editTimers { l -> l.map { byId[it.id] ?: it } } }

    fun softDelete(ids: List<Long>, deletedAt: Long) = edit(ids) { it.copy(isDeleted = true, deletedAt = deletedAt, isRunning = false, isPaused = false, endTimestamp = 0L) }
    fun restore(ids: List<Long>) = edit(ids) { it.copy(isDeleted = false, deletedAt = null) }
    fun deletePermanently(ids: List<Long>) = db.editTimers { l -> l.filterNot { it.id in ids } }
    fun emptyRecycleBin() = db.editTimers { l -> l.filterNot { it.isDeleted } }
    fun purgeExpired(threshold: Long) { if (db.timers.value.any { it.isDeleted && (it.deletedAt ?: Long.MAX_VALUE) < threshold }) db.editTimers { l -> l.filterNot { it.isDeleted && (it.deletedAt ?: Long.MAX_VALUE) < threshold } } }
    fun getRunningOrPausedTimers(): List<TimerEntity> = db.timers.value.filter { !it.isDeleted && (it.isRunning || it.isPaused) }

    fun updateTimerState(id: Long, remainingMillis: Long, endTimestamp: Long, isRunning: Boolean, isPaused: Boolean) =
        edit(listOf(id)) { it.copy(remainingMillis = remainingMillis, endTimestamp = endTimestamp, isRunning = isRunning, isPaused = isPaused) }
    fun updateTimerDurationAndState(id: Long, durationMillis: Long, remainingMillis: Long, endTimestamp: Long, isRunning: Boolean, isPaused: Boolean) =
        edit(listOf(id)) { it.copy(durationMillis = durationMillis, remainingMillis = remainingMillis, endTimestamp = endTimestamp, isRunning = isRunning, isPaused = isPaused) }
    fun updateOrderIndex(id: Long, orderIndex: Int) = edit(listOf(id)) { it.copy(orderIndex = orderIndex) }
}
