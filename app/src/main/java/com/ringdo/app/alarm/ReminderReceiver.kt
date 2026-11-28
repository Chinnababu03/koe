package com.ringdo.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ringdo.app.service.CallForegroundService

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            "com.ringdo.app.ACTION_REMINDER_ALARM" -> {
                val reminderId = intent.getIntExtra("reminder_id", -1)
                if (reminderId == -1) return
                startCallService(context, intent, isFake = false)
            }
            "com.ringdo.app.ACTION_FAKE_CALL_ALARM" -> {
                startCallService(context, intent, isFake = true)
            }
        }
    }

    private fun startCallService(context: Context, intent: Intent, isFake: Boolean) {
        val serviceIntent = Intent(context, CallForegroundService::class.java).apply {
            action = if (isFake) "ACTION_FAKE_CALL" else "ACTION_REAL_CALL"
            putExtra("reminder_id", intent.getIntExtra("reminder_id", -1))
            putExtra("preset_id", intent.getIntExtra("preset_id", -1))
            putExtra("caller_name", intent.getStringExtra("caller_name"))
            putExtra("phone_number", intent.getStringExtra("phone_number"))
            putExtra("caller_photo_uri", intent.getStringExtra("caller_photo_uri"))
            putExtra("ringtone_uri", intent.getStringExtra("ringtone_uri"))
            putExtra("tts_message", intent.getStringExtra("tts_message"))
            putExtra("script_text", intent.getStringExtra("script_text"))
            putExtra("snooze_duration", intent.getIntExtra("snooze_duration", 10))
            putExtra("is_fake", isFake)
        }
        context.startForegroundService(serviceIntent)
    }
}
