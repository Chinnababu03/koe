package com.ringdo.app.presentation.home

import com.ringdo.app.data.local.entity.Reminder
import com.ringdo.app.data.local.entity.RecurrenceType
import com.ringdo.app.domain.usecase.CancelReminderUseCase
import com.ringdo.app.domain.usecase.GetRemindersUseCase
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ringdo.app.alarm.ReminderScheduler
import com.ringdo.app.data.repository.ReminderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ReminderFilter { ALL, TODAY, DAILY, WEEKLY, FINISHED }

data class HomeUiState(
    val reminders: List<Reminder> = emptyList(),
    val selectedFilter: ReminderFilter = ReminderFilter.ALL,
    val isLoading: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getRemindersUseCase: GetRemindersUseCase,
    private val cancelReminderUseCase: CancelReminderUseCase,
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val _filter = MutableStateFlow(ReminderFilter.ALL)
    private val _allReminders = getRemindersUseCase.getAllReminders()

    val uiState: StateFlow<HomeUiState> = combine(_allReminders, _filter) { reminders, filter ->
        val now = System.currentTimeMillis()
        val dayStart = now - (now % 86400000L)
        val dayEnd = dayStart + 86400000L

        val filtered = when (filter) {
            ReminderFilter.ALL -> reminders
            ReminderFilter.TODAY -> reminders.filter { it.triggerAtMillis in dayStart..dayEnd }
            ReminderFilter.DAILY -> reminders.filter { it.recurrenceType == RecurrenceType.DAILY }
            ReminderFilter.WEEKLY -> reminders.filter { it.recurrenceType == RecurrenceType.WEEKLY }
            ReminderFilter.FINISHED -> reminders.filter { !it.isActive }
        }
        HomeUiState(reminders = filtered, selectedFilter = filter)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        HomeUiState(isLoading = true)
    )

    fun setFilter(filter: ReminderFilter) {
        _filter.value = filter
    }

    fun toggleActive(reminder: Reminder) {
        viewModelScope.launch {
            if (reminder.isActive) {
                cancelReminderUseCase(reminder.id)
            } else {
                val now = System.currentTimeMillis()
                if (reminder.triggerAtMillis > now) {
                    reminderRepository.setReminderActive(reminder.id, true)
                    reminderScheduler.schedule(reminder.copy(isActive = true))
                } else if (reminder.recurrenceType != RecurrenceType.ONCE) {
                    val nextTrigger = reminderScheduler.computeNextFutureTrigger(reminder, now)
                    if (nextTrigger != null) {
                        val updated = reminder.copy(isActive = true, triggerAtMillis = nextTrigger)
                        reminderRepository.updateReminder(updated)
                        reminderScheduler.schedule(updated)
                    } else {
                        reminderRepository.setReminderActive(reminder.id, true)
                    }
                } else {
                    reminderRepository.setReminderActive(reminder.id, true)
                }
            }
        }
    }

    fun deleteReminder(reminder: Reminder) {
        viewModelScope.launch {
            cancelReminderUseCase(reminder.id)
            reminderRepository.deleteReminder(reminder)
        }
    }
}
