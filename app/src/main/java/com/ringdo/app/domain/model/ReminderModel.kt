package com.ringdo.app.domain.model

import com.ringdo.app.data.local.entity.RecurrenceType
import com.ringdo.app.data.local.entity.VoiceType

data class ReminderModel(
    val id: Int = 0,
    val title: String,
    val callerName: String,
    val callerPhotoUri: String? = null,
    val ringtoneUri: String? = null,
    val voiceType: VoiceType = VoiceType.TTS,
    val voiceUri: String? = null,
    val ttsMessage: String,
    val triggerAtMillis: Long,
    val recurrenceType: RecurrenceType = RecurrenceType.ONCE,
    val recurrenceDays: String = "",
    val endDateMillis: Long? = null,
    val snoozeDurationMinutes: Int = 10,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
