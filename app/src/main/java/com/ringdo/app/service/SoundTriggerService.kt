package com.ringdo.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ringdo.app.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

@AndroidEntryPoint
class SoundTriggerService : Service() {

    companion object {
        const val ACTION_ARM = "com.ringdo.app.SOUND_ARM"
        const val ACTION_DISARM = "com.ringdo.app.SOUND_DISARM"
        const val CHANNEL_ID = "ringdo_sound_trigger_channel"
        const val NOTIFICATION_ID = 1002
        const val AMPLITUDE_THRESHOLD = 5000
        const val TRIGGER_COUNT_REQUIRED = 2
        const val TRIGGER_WINDOW_MS = 2500L
        const val MIN_GAP_MS = 350L
        const val AUTO_DISARM_MS = 2 * 60 * 60 * 1000L
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var recordingJob: Job? = null
    private var disarmJob: Job? = null

    private val triggerTimestamps = mutableListOf<Long>()
    private var lastTriggerTime = 0L

    private var callerName = "Unknown"
    private var phoneNumber = ""
    private var callerPhotoUri: String? = null
    private var scriptText = ""
    private var voiceUri: String? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISARM) {
            stop()
            return START_NOT_STICKY
        }
        callerName = intent?.getStringExtra("caller_name") ?: "Unknown"
        phoneNumber = intent?.getStringExtra("phone_number") ?: ""
        callerPhotoUri = intent?.getStringExtra("caller_photo_uri")
        scriptText = intent?.getStringExtra("script_text") ?: ""
        voiceUri = intent?.getStringExtra("voice_uri")
        triggerTimestamps.clear()

        startForeground(NOTIFICATION_ID, buildNotification())
        start()
        scheduleAutoDisarm()
        return START_STICKY
    }

    fun start() {
        recordingJob?.cancel()
        recordingJob = serviceScope.launch {
            val sampleRate = 16000
            val bufferSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val audioRecord = try {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize
                )
            } catch (e: SecurityException) {
                return@launch
            }

            if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                audioRecord.release()
                return@launch
            }

            audioRecord.startRecording()
            val buffer = ShortArray(bufferSize)

            try {
                while (isActive) {
                    val read = audioRecord.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var maxAmp = 0
                        for (i in 0 until read) {
                            val a = abs(buffer[i].toInt())
                            if (a > maxAmp) maxAmp = a
                        }
                        if (maxAmp > AMPLITUDE_THRESHOLD) {
                            onSoundDetected()
                        }
                    }
                }
            } finally {
                try {
                    audioRecord.stop()
                } catch (_: Exception) {}
                audioRecord.release()
            }
        }
    }

    private fun onSoundDetected() {
        val now = System.currentTimeMillis()
        if (now - lastTriggerTime < MIN_GAP_MS) return
        lastTriggerTime = now

        triggerTimestamps.add(now)
        triggerTimestamps.removeAll { now - it > TRIGGER_WINDOW_MS }

        if (triggerTimestamps.size >= TRIGGER_COUNT_REQUIRED) {
            triggerTimestamps.clear()
            fireFakeCall()
        }
    }

    private fun fireFakeCall() {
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

    fun stop() {
        recordingJob?.cancel()
        disarmJob?.cancel()
        stopSelf()
    }

    private fun scheduleAutoDisarm() {
        disarmJob?.cancel()
        disarmJob = serviceScope.launch {
            delay(AUTO_DISARM_MS)
            stop()
        }
    }

    private fun buildNotification(): android.app.Notification {
        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, SoundTriggerService::class.java).apply { action = ACTION_DISARM },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_call)
            .setContentTitle("Sound Trigger Armed")
            .setContentText("Clap or cough twice to receive call · tap Disarm to stop")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .addAction(R.drawable.ic_call_end, "Disarm", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Sound Trigger",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Microphone listening for fake call trigger"
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        super.onDestroy()
        recordingJob?.cancel()
        disarmJob?.cancel()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
