package com.ringdo.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminder_logs")
data class ReminderLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val reminderId: Int,
    val triggeredAt: Long,
    val outcome: Outcome,
    val snoozeCount: Int = 0
)

enum class Outcome { ANSWERED, SNOOZED, MISSED }
