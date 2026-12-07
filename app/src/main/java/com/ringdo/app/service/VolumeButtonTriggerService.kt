package com.ringdo.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.ringdo.app.R
import dagger.hilt.android.AndroidEntryPoint

/**
 * Listens for VOLUME_CHANGED_ACTION broadcasts when the user presses Volume Down
 * 3 times within 2.5 seconds and fires CallForegroundService.
 */
@AndroidEntryPoint
class VolumeButtonTriggerService : Service() {

    companion object {
        const val ACTION_ARM = "com.ringdo.app.VOLUME_ARM"
        const val ACTION_DISARM = "com.ringdo.app.VOLUME_DISARM"
        const val EXTRA_CALLER_NAME = "caller_name"
        const val EXTRA_PHONE_NUMBER = "phone_number"
        const val EXTRA_PHOTO_URI = "caller_photo_uri"
        const val EXTRA_SCRIPT_TEXT = "script_text"
        const val EXTRA_VOICE_URI = "voice_uri"

        private const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
        private const val CHANNEL_ID = "ringdo_volume_channel"
        private const val NOTIFICATION_ID = 2002
        private const val PRESS_COUNT_REQUIRED = 3
        private const val WINDOW_MS = 2500L
        private const val MIN_GAP_MS = 120L
        private const val AUTO_DISARM_MS = 2 * 60 * 60 * 1000L
    }

    private var callerName = "Unknown"
    private var phoneNumber = ""
    private var callerPhotoUri: String? = null
    private var scriptText = ""
    private var voiceUri: String? = null

    private var pressCount = 0
    private var firstPressTime = 0L
    private var lastPressTime = 0L
    private val handler = Handler(Looper.getMainLooper())

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != VOLUME_CHANGED_ACTION) return
            val newVol = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1)
            val prevVol = intent.getIntExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", -1)
            // Count volume-down presses (or repeated presses at min volume)
            if (newVol <= prevVol) {
                onVolumeDown()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        registerReceiver(
            volumeReceiver,
            IntentFilter(VOLUME_CHANGED_ACTION),
            RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_ARM -> {
                callerName = intent.getStringExtra(EXTRA_CALLER_NAME) ?: "Unknown"
                phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER) ?: ""
                callerPhotoUri = intent.getStringExtra(EXTRA_PHOTO_URI)
                scriptText = intent.getStringExtra(EXTRA_SCRIPT_TEXT) ?: ""
                voiceUri = intent.getStringExtra(EXTRA_VOICE_URI)
                pressCount = 0
                startForeground(NOTIFICATION_ID, buildNotification())
                scheduleAutoDisarm()
            }
            ACTION_DISARM -> stopSelf()
        }
        return START_STICKY
    }

    private fun onVolumeDown() {
        val now = System.currentTimeMillis()
        if (now - lastPressTime < MIN_GAP_MS) return
        lastPressTime = now

        if (pressCount == 0 || now - firstPressTime > WINDOW_MS) {
            pressCount = 1
            firstPressTime = now
        } else {
            pressCount++
            if (pressCount >= PRESS_COUNT_REQUIRED) {
                pressCount = 0
                triggerFakeCall()
            }
        }
    }

    private fun triggerFakeCall() {
        val serviceIntent = Intent(this, CallForegroundService::class.java).apply {
            action = "ACTION_FAKE_CALL"
            putExtra("caller_name", callerName)
            putExtra("phone_number", phoneNumber)
            putExtra("caller_photo_uri", callerPhotoUri)
            putExtra("script_text", scriptText)
            putExtra("voice_uri", voiceUri)
            putExtra("is_fake", true)
        }
        startForegroundService(serviceIntent)
        stopSelf()
    }

    private fun scheduleAutoDisarm() {
        handler.postDelayed({ stopSelf() }, AUTO_DISARM_MS)
    }

    private fun buildNotification(): Notification {
        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, VolumeButtonTriggerService::class.java).apply { action = ACTION_DISARM },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_call)
            .setContentTitle("Volume Trigger Armed")
            .setContentText("Press Vol Down ×3 to receive call · tap Disarm to stop")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .addAction(R.drawable.ic_call_end, "Disarm", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "Volume Trigger", NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Shown while volume-button trigger is armed" }
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(channel)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        try {
            unregisterReceiver(volumeReceiver)
        } catch (e: Exception) { /* ignore */ }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
