package com.ringdo.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.ringdo.app.R
import dagger.hilt.android.AndroidEntryPoint
import kotlin.math.sqrt

@AndroidEntryPoint
class ShakeTriggerService : Service(), SensorEventListener {

    companion object {
        const val ACTION_ARM = "com.ringdo.app.SHAKE_ARM"
        const val ACTION_DISARM = "com.ringdo.app.SHAKE_DISARM"
        const val EXTRA_PRESET_ID = "preset_id"
        const val EXTRA_CALLER_NAME = "caller_name"
        const val EXTRA_PHONE_NUMBER = "phone_number"
        const val EXTRA_PHOTO_URI = "caller_photo_uri"
        const val EXTRA_SCRIPT_TEXT = "script_text"
        const val EXTRA_VOICE_URI = "voice_uri"

        private const val CHANNEL_ID = "ringdo_shake_channel"
        private const val NOTIFICATION_ID = 2001

        private const val THRESHOLD = 1.85f      // g-force (comfortable double-shake)
        private const val WINDOW_MS = 1800L
        private const val MIN_GAP_MS = 280L
        private const val AUTO_DISARM_MS = 2 * 60 * 60 * 1000L
    }

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private val handler = Handler(Looper.getMainLooper())

    private var lastShakeTime = 0L
    private var firstShakeTime = 0L
    private var shakeCount = 0

    private var callerName = "Unknown"
    private var phoneNumber = ""
    private var callerPhotoUri: String? = null
    private var scriptText = ""
    private var voiceUri: String? = null
    private var presetId = -1

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_ARM -> {
                callerName = intent.getStringExtra(EXTRA_CALLER_NAME) ?: "Unknown"
                phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER) ?: ""
                callerPhotoUri = intent.getStringExtra(EXTRA_PHOTO_URI)
                scriptText = intent.getStringExtra(EXTRA_SCRIPT_TEXT) ?: ""
                voiceUri = intent.getStringExtra(EXTRA_VOICE_URI)
                presetId = intent.getIntExtra(EXTRA_PRESET_ID, -1)
                shakeCount = 0

                startForeground(NOTIFICATION_ID, buildNotification())
                startListening()
                scheduleAutoDisarm()
            }
            ACTION_DISARM -> stopSelf()
        }
        return START_STICKY
    }

    private fun startListening() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH

        if (gForce > THRESHOLD) {
            val now = System.currentTimeMillis()
            if (now - lastShakeTime < MIN_GAP_MS) return
            lastShakeTime = now

            if (shakeCount == 0 || now - firstShakeTime > WINDOW_MS) {
                firstShakeTime = now
                shakeCount = 1
            } else {
                shakeCount = 0
                triggerFakeCall()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun triggerFakeCall() {
        val serviceIntent = Intent(this, CallForegroundService::class.java).apply {
            action = "ACTION_FAKE_CALL"
            putExtra("preset_id", presetId)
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
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ stopSelf() }, AUTO_DISARM_MS)
    }

    private fun buildNotification(): Notification {
        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, ShakeTriggerService::class.java).apply { action = ACTION_DISARM },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_call)
            .setContentTitle("Shake Trigger Armed")
            .setContentText("Shake phone twice to receive call · tap Disarm to stop")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .addAction(R.drawable.ic_call_end, "Disarm", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "Shake Trigger", NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Shown while shake trigger is armed" }
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(channel)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        sensorManager.unregisterListener(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
