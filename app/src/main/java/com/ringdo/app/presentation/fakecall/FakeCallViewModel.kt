package com.ringdo.app.presentation.fakecall

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ringdo.app.data.local.entity.FakeCallPreset
import com.ringdo.app.data.repository.FakeCallRepository
import com.ringdo.app.domain.usecase.ArmFakeCallUseCase
import com.ringdo.app.domain.usecase.TriggerMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** All supported ways to arm the fake call — all work on any Android device */
sealed class FakeTriggerMode {
    data class Countdown(val delayMillis: Long) : FakeTriggerMode()
    data class ExactTime(val triggerAtMillis: Long) : FakeTriggerMode()
    /** Microphone amplitude threshold (cough / clap) via SoundTriggerService */
    object SoundTrigger : FakeTriggerMode()
    /** Double-shake via accelerometer via ShakeTriggerService */
    object ShakeTrigger : FakeTriggerMode()
    /** Triple-press Volume Down via VolumeButtonTriggerService */
    object VolumeTrigger : FakeTriggerMode()
}

data class FakeCallUiState(
    val selectedPreset: FakeCallPreset? = null,
    val triggerMode: FakeTriggerMode = FakeTriggerMode.Countdown(30_000L),
    val isArmed: Boolean = false,
    val safetyShareEnabled: Boolean = false,
    val armedServiceLabel: String = ""
)

@HiltViewModel
class FakeCallViewModel @Inject constructor(
    private val fakeCallRepository: FakeCallRepository,
    private val armFakeCallUseCase: ArmFakeCallUseCase
) : ViewModel() {

    val recentPresets: StateFlow<List<FakeCallPreset>> = fakeCallRepository.getRecentPresets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(FakeCallUiState())
    val uiState: StateFlow<FakeCallUiState> = _uiState.asStateFlow()

    private var seededDefaults = false

    init {
        viewModelScope.launch {
            recentPresets.collect { list ->
                if (list.isEmpty() && !seededDefaults) {
                    seededDefaults = true
                    val defaults = listOf(
                        FakeCallPreset(
                            callerName = "Mom",
                            scriptText = "Hey, can you come home right now? Something urgent came up."
                        ),
                        FakeCallPreset(
                            callerName = "Boss",
                            scriptText = "Hi, sorry to interrupt, we need you on a quick client call immediately."
                        ),
                        FakeCallPreset(
                            callerName = "Delivery",
                            scriptText = "Hello, I am outside your gate with your package. Please come down."
                        ),
                        FakeCallPreset(
                            callerName = "Doctor",
                            scriptText = "Calling from the clinic to confirm your appointment slot right now."
                        )
                    )
                    defaults.forEach { fakeCallRepository.insertPreset(it) }
                } else if (list.isNotEmpty() && _uiState.value.selectedPreset == null) {
                    _uiState.update { it.copy(selectedPreset = list.first()) }
                }
            }
        }
    }

    fun selectPreset(preset: FakeCallPreset) {
        _uiState.update { it.copy(selectedPreset = preset, isArmed = false) }
    }

    fun setTriggerMode(mode: FakeTriggerMode) {
        _uiState.update { it.copy(triggerMode = mode, isArmed = false) }
    }

    fun setSafetyShare(enabled: Boolean) {
        _uiState.update { it.copy(safetyShareEnabled = enabled) }
    }

    fun arm() {
        val preset = _uiState.value.selectedPreset ?: return
        viewModelScope.launch {
            when (val mode = _uiState.value.triggerMode) {
                is FakeTriggerMode.Countdown -> {
                    armFakeCallUseCase(preset, TriggerMode.Countdown(mode.delayMillis))
                }
                is FakeTriggerMode.ExactTime -> {
                    armFakeCallUseCase(preset, TriggerMode.ExactTime(mode.triggerAtMillis))
                }
                // Background services are started directly by FakeCallScreen; do NOT fire immediately
                FakeTriggerMode.SoundTrigger,
                FakeTriggerMode.ShakeTrigger,
                FakeTriggerMode.VolumeTrigger -> Unit
            }
            val label = when (_uiState.value.triggerMode) {
                FakeTriggerMode.SoundTrigger -> "Armed: cough or clap twice to ring"
                FakeTriggerMode.ShakeTrigger -> "Armed: shake phone twice to ring"
                FakeTriggerMode.VolumeTrigger -> "Armed: press Vol Down ×3 to ring"
                is FakeTriggerMode.Countdown -> "Armed: call will ring shortly"
                is FakeTriggerMode.ExactTime -> "Armed: scheduled at selected time"
            }
            _uiState.update { it.copy(isArmed = true, armedServiceLabel = label) }
        }
    }

    fun triggerNow() {
        val preset = _uiState.value.selectedPreset ?: return
        viewModelScope.launch {
            armFakeCallUseCase(preset, TriggerMode.Immediate)
        }
    }

    fun disarm() {
        _uiState.update { it.copy(isArmed = false, armedServiceLabel = "") }
    }

    fun saveNewPreset(
        callerName: String,
        phoneNumber: String = "",
        callerPhotoUri: String? = null,
        scriptText: String = "",
        voiceUri: String? = null
    ) {
        if (callerName.isBlank()) return
        viewModelScope.launch {
            val preset = FakeCallPreset(
                callerName = callerName.trim(),
                phoneNumber = phoneNumber.trim(),
                callerPhotoUri = callerPhotoUri,
                scriptText = scriptText.trim(),
                voiceUri = voiceUri,
                lastUsedAt = System.currentTimeMillis()
            )
            val id = fakeCallRepository.insertPreset(preset)
            _uiState.update { it.copy(selectedPreset = preset.copy(id = id.toInt()), isArmed = false) }
        }
    }

    fun updateSelectedPresetVoice(voiceUri: String?) {
        val current = _uiState.value.selectedPreset ?: return
        viewModelScope.launch {
            val updated = current.copy(voiceUri = voiceUri)
            fakeCallRepository.updatePreset(updated)
            _uiState.update { it.copy(selectedPreset = updated) }
        }
    }

    fun deletePreset(preset: FakeCallPreset) {
        viewModelScope.launch {
            if (_uiState.value.selectedPreset?.id == preset.id) {
                _uiState.update { it.copy(selectedPreset = null, isArmed = false) }
            }
            fakeCallRepository.deletePreset(preset)
        }
    }
}
