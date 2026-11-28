package com.ringdo.app.presentation.create

import com.ringdo.app.data.local.entity.RecurrenceType
import com.ringdo.app.data.local.entity.Reminder
import com.ringdo.app.data.local.entity.VoiceType
import com.ringdo.app.domain.usecase.ScheduleReminderUseCase
import com.ringdo.app.domain.usecase.ScheduleResult
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreateReminderState(
    val title: String = "",
    val callerName: String = "",
    val callerPhotoUri: String? = null,
    val ttsMessage: String = "",
    val triggerAtMillis: Long = System.currentTimeMillis() + 3600000L, // 1 hour from now
    val recurrenceType: RecurrenceType = RecurrenceType.ONCE,
    val recurrenceDays: String = "",
    val snoozeDurationMinutes: Int = 10,
    val voiceType: VoiceType = VoiceType.TTS,
    val ringtoneUri: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
    val saveSuccess: Boolean = false
)

@HiltViewModel
class CreateReminderViewModel @Inject constructor(
    private val scheduleReminderUseCase: ScheduleReminderUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(CreateReminderState())
    val state: StateFlow<CreateReminderState> = _state.asStateFlow()

    fun setTitle(title: String) = _state.update { it.copy(title = title) }
    fun setCallerName(name: String) = _state.update { it.copy(callerName = name) }
    fun setCallerPhotoUri(uri: String?) = _state.update { it.copy(callerPhotoUri = uri) }
    fun setTtsMessage(msg: String) = _state.update { it.copy(ttsMessage = msg) }
    fun setTriggerTime(millis: Long) = _state.update { it.copy(triggerAtMillis = millis) }
    fun setRecurrence(type: RecurrenceType) = _state.update { it.copy(recurrenceType = type) }
    fun setRecurrenceDays(days: String) = _state.update { it.copy(recurrenceDays = days) }
    fun setSnoozeDuration(mins: Int) = _state.update { it.copy(snoozeDurationMinutes = mins) }
    fun setRingtoneUri(uri: String?) = _state.update { it.copy(ringtoneUri = uri) }

    fun save() {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, saveError = null) }
            val s = _state.value
            val reminder = Reminder(
                title = s.title,
                callerName = s.callerName,
                callerPhotoUri = s.callerPhotoUri,
                ttsMessage = s.ttsMessage,
                triggerAtMillis = s.triggerAtMillis,
                recurrenceType = s.recurrenceType,
                recurrenceDays = s.recurrenceDays,
                snoozeDurationMinutes = s.snoozeDurationMinutes,
                voiceType = s.voiceType,
                ringtoneUri = s.ringtoneUri
            )
            when (val result = scheduleReminderUseCase(reminder)) {
                is ScheduleResult.Success -> _state.update { it.copy(isSaving = false, saveSuccess = true) }
                is ScheduleResult.Error -> _state.update { it.copy(isSaving = false, saveError = result.message) }
            }
        }
    }

    fun clearError() = _state.update { it.copy(saveError = null) }
}
