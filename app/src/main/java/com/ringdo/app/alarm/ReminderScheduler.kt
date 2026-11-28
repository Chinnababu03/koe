package com.ringdo.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.ringdo.app.data.local.entity.Reminder
import com.ringdo.app.data.local.entity.RecurrenceType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(reminder: Reminder) {
        if (!reminder.isActive) return
        val triggerAtMillis = reminder.triggerAtMillis
        if (triggerAtMillis <= System.currentTimeMillis()) return

        val pendingIntent = buildPendingIntent(reminder)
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

    fun cancel(reminderId: Int) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.ringdo.app.ACTION_REMINDER_ALARM"
            putExtra("reminder_id", reminderId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun scheduleNext(reminder: Reminder) {
        if (!reminder.isActive) return

        val nextTrigger = computeNextTrigger(reminder) ?: return

        // Check end date
        if (reminder.endDateMillis != null && nextTrigger > reminder.endDateMillis) return

        val updatedReminder = reminder.copy(triggerAtMillis = nextTrigger)
        schedule(updatedReminder)
    }

    private fun computeNextTrigger(reminder: Reminder): Long? {
        val cal = Calendar.getInstance().apply {
            timeInMillis = reminder.triggerAtMillis
        }
        return when (reminder.recurrenceType) {
            RecurrenceType.ONCE -> null
            RecurrenceType.DAILY -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                cal.timeInMillis
            }
            RecurrenceType.WEEKLY -> {
                val days = reminder.recurrenceDays
                    .split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .sorted()
                if (days.isEmpty()) {
                    cal.add(Calendar.WEEK_OF_YEAR, 1)
                    cal.timeInMillis
                } else {
                    val currentDay = cal.get(Calendar.DAY_OF_WEEK)
                    val nextDay = days.firstOrNull { it > currentDay } ?: days.first()
                    val daysToAdd = if (nextDay > currentDay) {
                        nextDay - currentDay
                    } else {
                        7 - currentDay + nextDay
                    }
                    cal.add(Calendar.DAY_OF_YEAR, daysToAdd)
                    cal.timeInMillis
                }
            }
            RecurrenceType.MONTHLY -> {
                cal.add(Calendar.MONTH, 1)
                cal.timeInMillis
            }
            RecurrenceType.CUSTOM -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                cal.timeInMillis
            }
        }
    }

    private fun buildPendingIntent(reminder: Reminder): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.ringdo.app.ACTION_REMINDER_ALARM"
            putExtra("reminder_id", reminder.id)
            putExtra("title", reminder.title)
            putExtra("caller_name", reminder.callerName)
            putExtra("caller_photo_uri", reminder.callerPhotoUri)
            putExtra("ringtone_uri", reminder.ringtoneUri)
            putExtra("tts_message", reminder.ttsMessage)
            putExtra("snooze_duration", reminder.snoozeDurationMinutes)
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
