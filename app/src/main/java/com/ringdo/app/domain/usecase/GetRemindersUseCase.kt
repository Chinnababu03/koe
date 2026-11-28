package com.ringdo.app.domain.usecase

import com.ringdo.app.data.local.entity.Reminder
import com.ringdo.app.data.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetRemindersUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository
) {
    fun getAllReminders(): Flow<List<Reminder>> = reminderRepository.getAllReminders()
    fun getActiveReminders(): Flow<List<Reminder>> = reminderRepository.getActiveReminders()
}
