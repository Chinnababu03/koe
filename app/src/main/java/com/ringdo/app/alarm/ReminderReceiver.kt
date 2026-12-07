package com.ringdo.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ringdo.app.data.local.AppDatabase
import com.ringdo.app.data.local.entity.RecurrenceType
import com.ringdo.app.service.CallForegroundService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var database: AppDatabase

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            "com.ringdo.app.ACTION_REMINDER_ALARM" -> {
                val reminderId = intent.getIntExtra("reminder_id", -1)
                if (reminderId == -1) return
                startCallService(context, intent, isFake = false)
                rescheduleIfRepeating(reminderId)
            }
            "com.ringdo.app.ACTION_FAKE_CALL_ALARM" -> {
                startCallService(context, intent, isFake = true)
            }
        }
    }

    private fun rescheduleIfRepeating(reminderId: Int) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = database.reminderDao()
                val reminder = dao.getById(reminderId) ?: return@launch
                if (!reminder.isActive) return@launch

                if (reminder.recurrenceType == RecurrenceType.ONCE) {
                    dao.setActive(reminderId, false)
                } else {
                    val nextTrigger = reminderScheduler.computeNextFutureTrigger(
                        reminder = reminder,
                        afterMillis = System.currentTimeMillis()
                    )
                    if (nextTrigger != null) {
                        val updated = reminder.copy(triggerAtMillis = nextTrigger)
                        dao.update(updated)
                        reminderScheduler.schedule(updated)
                    } else {
                        dao.setActive(reminderId, false)
                    }
                }
            } finally {
                pendingResult.finish()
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
            putExtra("voice_uri", intent.getStringExtra("voice_uri"))
            putExtra("snooze_duration", intent.getIntExtra("snooze_duration", 10))
            putExtra("is_fake", isFake)
        }
        context.startForegroundService(serviceIntent)
    }
}
