package com.ringdo.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ringdo.app.data.local.entity.Outcome
import com.ringdo.app.data.local.entity.ReminderLog
import kotlinx.coroutines.flow.Flow

data class OutcomeCount(val outcome: String, val count: Int)

@Dao
interface ReminderLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ReminderLog): Long

    @Query("SELECT * FROM reminder_logs WHERE reminderId = :reminderId ORDER BY triggeredAt DESC")
    fun getLogsForReminder(reminderId: Int): Flow<List<ReminderLog>>

    @Query("""
        SELECT outcome, COUNT(*) as count 
        FROM reminder_logs 
        WHERE triggeredAt BETWEEN :startMillis AND :endMillis
        GROUP BY outcome
    """)
    suspend fun getOutcomeCountsForRange(startMillis: Long, endMillis: Long): List<OutcomeCount>

    @Query("""
        SELECT * FROM reminder_logs
        WHERE triggeredAt BETWEEN :startMillis AND :endMillis
        ORDER BY triggeredAt ASC
    """)
    suspend fun getLogsForRange(startMillis: Long, endMillis: Long): List<ReminderLog>

    @Query("SELECT * FROM reminder_logs ORDER BY triggeredAt DESC LIMIT 100")
    fun getRecentLogs(): Flow<List<ReminderLog>>
}
