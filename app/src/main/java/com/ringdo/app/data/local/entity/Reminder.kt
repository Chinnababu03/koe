package com.ringdo.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val callerName: String,
    val callerPhotoUri: String? = null,
    val ringtoneUri: String? = null,
    val voiceType: VoiceType = VoiceType.TTS,
    val voiceUri: String? = null,
    val ttsMessage: String,
    val triggerAtMillis: Long,
    val recurrenceType: RecurrenceType = RecurrenceType.ONCE,
    val recurrenceDays: String = "",   // comma-separated day ints for WEEKLY
    val endDateMillis: Long? = null,
    val snoozeDurationMinutes: Int = 10,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

enum class VoiceType { TTS, RECORDED, AI }
enum class RecurrenceType { ONCE, DAILY, WEEKLY, MONTHLY, CUSTOM }
