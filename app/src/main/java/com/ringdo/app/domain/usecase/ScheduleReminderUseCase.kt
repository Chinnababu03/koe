package com.ringdo.app.domain.usecase

import com.ringdo.app.alarm.ReminderScheduler
import com.ringdo.app.data.local.entity.Reminder
import com.ringdo.app.data.repository.ReminderRepository
import javax.inject.Inject

sealed class ScheduleResult {
    data class Success(val reminderId: Long) : ScheduleResult()
    data class Error(val message: String) : ScheduleResult()
}

class ScheduleReminderUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler
) {
    suspend operator fun invoke(reminder: Reminder): ScheduleResult {
        // Validate
        if (reminder.title.isBlank()) {
            return ScheduleResult.Error("Title cannot be empty")
        }
        if (reminder.callerName.isBlank()) {
            return ScheduleResult.Error("Caller name cannot be empty")
        }
        if (reminder.triggerAtMillis <= System.currentTimeMillis()) {
            return ScheduleResult.Error("Trigger time must be in the future")
        }

        // Save or update in DB
        val savedReminder = if (reminder.id != 0) {
            reminderScheduler.cancel(reminder.id)
            reminderRepository.updateReminder(reminder)
            reminder
        } else {
            val id = reminderRepository.insertReminder(reminder)
            reminder.copy(id = id.toInt())
        }

        // Schedule alarm
        reminderScheduler.schedule(savedReminder)

        return ScheduleResult.Success(savedReminder.id.toLong())
    }
}
