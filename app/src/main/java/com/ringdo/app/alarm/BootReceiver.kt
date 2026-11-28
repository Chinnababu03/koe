package com.ringdo.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ringdo.app.data.local.AppDatabase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Exported receiver dedicated exclusively to system boot and package-update broadcasts.
 * Alarm actions live in the non-exported [ReminderReceiver] so external apps cannot spoof them.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    @Inject
    lateinit var database: AppDatabase

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> restoreAllAlarms()
        }
    }

    private fun restoreAllAlarms() {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val reminderList = database.reminderDao().getActive().first()
                val now = System.currentTimeMillis()
                reminderList
                    .filter { it.triggerAtMillis > now }
                    .forEach { reminder ->
                        reminderScheduler.schedule(reminder)
                    }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
