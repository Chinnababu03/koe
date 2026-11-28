package com.ringdo.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fake_call_presets")
data class FakeCallPreset(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val callerName: String,
    val phoneNumber: String = "",
    val callerPhotoUri: String? = null,
    val ringtoneUri: String? = null,
    val scriptText: String = "",
    val voiceUri: String? = null,
    val lastUsedAt: Long = 0L
)
