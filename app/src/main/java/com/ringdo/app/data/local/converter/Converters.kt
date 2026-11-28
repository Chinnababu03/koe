package com.ringdo.app.data.local.converter

import androidx.room.TypeConverter
import com.ringdo.app.data.local.entity.Outcome
import com.ringdo.app.data.local.entity.RecurrenceType
import com.ringdo.app.data.local.entity.VoiceType

class Converters {

    // Long? <-> Long
    @TypeConverter
    fun fromNullableLong(value: Long?): Long = value ?: -1L

    @TypeConverter
    fun toNullableLong(value: Long): Long? = if (value == -1L) null else value

    // VoiceType
    @TypeConverter
    fun fromVoiceType(value: VoiceType): String = value.name

    @TypeConverter
    fun toVoiceType(value: String): VoiceType = VoiceType.valueOf(value)

    // RecurrenceType
    @TypeConverter
    fun fromRecurrenceType(value: RecurrenceType): String = value.name

    @TypeConverter
    fun toRecurrenceType(value: String): RecurrenceType = RecurrenceType.valueOf(value)

    // Outcome
    @TypeConverter
    fun fromOutcome(value: Outcome): String = value.name

    @TypeConverter
    fun toOutcome(value: String): Outcome = Outcome.valueOf(value)
}
