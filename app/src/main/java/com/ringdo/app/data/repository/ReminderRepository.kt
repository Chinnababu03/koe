package com.ringdo.app.data.repository

import com.ringdo.app.data.local.dao.OutcomeCount
import com.ringdo.app.data.local.dao.ReminderDao
import com.ringdo.app.data.local.dao.ReminderLogDao
import com.ringdo.app.data.local.entity.Reminder
import com.ringdo.app.data.local.entity.ReminderLog
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface ReminderRepository {
    fun getAllReminders(): Flow<List<Reminder>>
    fun getActiveReminders(): Flow<List<Reminder>>
    suspend fun getReminderById(id: Int): Reminder?
    fun getRemindersByDateRange(startMillis: Long, endMillis: Long): Flow<List<Reminder>>
    suspend fun insertReminder(reminder: Reminder): Long
    suspend fun updateReminder(reminder: Reminder)
    suspend fun deleteReminder(reminder: Reminder)
    suspend fun deleteReminderById(id: Int)
    suspend fun setReminderActive(id: Int, isActive: Boolean)
    suspend fun insertLog(log: ReminderLog): Long
    fun getLogsForReminder(reminderId: Int): Flow<List<ReminderLog>>
    suspend fun getOutcomeCountsForRange(startMillis: Long, endMillis: Long): List<OutcomeCount>
    suspend fun getLogsForRange(startMillis: Long, endMillis: Long): List<ReminderLog>
}

class ReminderRepositoryImpl @Inject constructor(
    private val reminderDao: ReminderDao,
    private val reminderLogDao: ReminderLogDao
) : ReminderRepository {

    override fun getAllReminders(): Flow<List<Reminder>> = reminderDao.getAll()

    override fun getActiveReminders(): Flow<List<Reminder>> = reminderDao.getActive()

    override suspend fun getReminderById(id: Int): Reminder? = reminderDao.getById(id)

    override fun getRemindersByDateRange(startMillis: Long, endMillis: Long): Flow<List<Reminder>> =
        reminderDao.getByDateRange(startMillis, endMillis)

    override suspend fun insertReminder(reminder: Reminder): Long = reminderDao.insert(reminder)

    override suspend fun updateReminder(reminder: Reminder) = reminderDao.update(reminder)

    override suspend fun deleteReminder(reminder: Reminder) = reminderDao.delete(reminder)

    override suspend fun deleteReminderById(id: Int) = reminderDao.deleteById(id)

    override suspend fun setReminderActive(id: Int, isActive: Boolean) =
        reminderDao.setActive(id, isActive)

    override suspend fun insertLog(log: ReminderLog): Long = reminderLogDao.insert(log)

    override fun getLogsForReminder(reminderId: Int): Flow<List<ReminderLog>> =
        reminderLogDao.getLogsForReminder(reminderId)

    override suspend fun getOutcomeCountsForRange(
        startMillis: Long,
        endMillis: Long
    ): List<OutcomeCount> = reminderLogDao.getOutcomeCountsForRange(startMillis, endMillis)

    override suspend fun getLogsForRange(startMillis: Long, endMillis: Long): List<ReminderLog> =
        reminderLogDao.getLogsForRange(startMillis, endMillis)
}
