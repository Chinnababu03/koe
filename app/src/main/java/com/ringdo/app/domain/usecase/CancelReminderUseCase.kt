package com.ringdo.app.domain.usecase

import com.ringdo.app.alarm.ReminderScheduler
import com.ringdo.app.data.repository.ReminderRepository
import javax.inject.Inject

class CancelReminderUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler
) {
    suspend operator fun invoke(reminderId: Int) {
        reminderRepository.setReminderActive(reminderId, false)
        reminderScheduler.cancel(reminderId)
    }
}
