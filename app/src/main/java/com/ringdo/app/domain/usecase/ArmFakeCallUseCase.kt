package com.ringdo.app.domain.usecase

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.ringdo.app.alarm.ReminderReceiver
import com.ringdo.app.data.local.entity.FakeCallPreset
import com.ringdo.app.data.repository.FakeCallRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

sealed class TriggerMode {
    data class Countdown(val delayMillis: Long) : TriggerMode()
    data class ExactTime(val triggerAtMillis: Long) : TriggerMode()
    object Immediate : TriggerMode()
}

class ArmFakeCallUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fakeCallRepository: FakeCallRepository
) {
    suspend operator fun invoke(preset: FakeCallPreset, mode: TriggerMode) {
        // Update last used
        fakeCallRepository.updateLastUsed(preset.id, System.currentTimeMillis())

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.ringdo.app.ACTION_FAKE_CALL_ALARM"
            putExtra("preset_id", preset.id)
            putExtra("caller_name", preset.callerName)
            putExtra("phone_number", preset.phoneNumber)
            putExtra("caller_photo_uri", preset.callerPhotoUri)
            putExtra("ringtone_uri", preset.ringtoneUri)
            putExtra("script_text", preset.scriptText)
            putExtra("voice_uri", preset.voiceUri)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            preset.id + 10000, // offset to avoid collision with reminders
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        when (mode) {
            is TriggerMode.Immediate -> {
                val serviceIntent = Intent(context, com.ringdo.app.service.CallForegroundService::class.java).apply {
                    action = "ACTION_FAKE_CALL"
                    putExtra("preset_id", preset.id)
                    putExtra("caller_name", preset.callerName)
                    putExtra("phone_number", preset.phoneNumber)
                    putExtra("caller_photo_uri", preset.callerPhotoUri)
                    putExtra("ringtone_uri", preset.ringtoneUri)
                    putExtra("script_text", preset.scriptText)
                    putExtra("voice_uri", preset.voiceUri)
                    putExtra("is_fake", true)
                }
                context.startForegroundService(serviceIntent)
            }
            is TriggerMode.Countdown -> {
                val triggerAt = System.currentTimeMillis() + mode.delayMillis
                scheduleExactOrFallback(alarmManager, triggerAt, pendingIntent)
            }
            is TriggerMode.ExactTime -> {
                scheduleExactOrFallback(alarmManager, mode.triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun scheduleExactOrFallback(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
            ) {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, pendingIntent),
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }
}
