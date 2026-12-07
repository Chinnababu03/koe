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
import android.media.RingtoneManager
import android.net.Uri
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.ringdo.app.R
import com.ringdo.app.presentation.fakecall.FakeCallActivity
import com.ringdo.app.presentation.incoming.IncomingCallActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class CallForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "ringdo_call_silent_v2"
        const val NOTIFICATION_ID = 1001
        const val ACTION_ANSWER = "com.ringdo.app.ACTION_ANSWER"
        const val ACTION_DECLINE = "com.ringdo.app.ACTION_DECLINE"
        const val ACTION_SNOOZE = "com.ringdo.app.ACTION_SNOOZE"
    }

    @Inject
    lateinit var callAudioManager: CallAudioManager

    private var isFake = false
    private var callerName = "Unknown"
    private var phoneNumber = ""
    private var callerPhotoUri: String? = null
    private var ttsMessage = ""
    private var scriptText = ""
    private var voiceUri: String? = null
    private var reminderId = -1
    private var snoozeDuration = 10
    private var activeRingtone: android.media.Ringtone? = null
    private var activeVibrator: Vibrator? = null

    private val actionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                ACTION_ANSWER -> handleAnswer()
                ACTION_DECLINE -> handleDecline()
                ACTION_SNOOZE -> handleSnooze(intent.getIntExtra("snooze_minutes", snoozeDuration))
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val filter = IntentFilter().apply {
            addAction(ACTION_ANSWER)
            addAction(ACTION_DECLINE)
            addAction(ACTION_SNOOZE)
        }
        registerReceiver(actionReceiver, filter, RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        isFake = intent?.getBooleanExtra("is_fake", false) ?: false
        callerName = intent?.getStringExtra("caller_name") ?: "Unknown"
        phoneNumber = intent?.getStringExtra("phone_number") ?: ""
        callerPhotoUri = intent?.getStringExtra("caller_photo_uri")
        ttsMessage = intent?.getStringExtra("tts_message") ?: ""
        scriptText = intent?.getStringExtra("script_text") ?: ""
        voiceUri = intent?.getStringExtra("voice_uri")
        reminderId = intent?.getIntExtra("reminder_id", -1) ?: -1
        snoozeDuration = intent?.getIntExtra("snooze_duration", 10) ?: 10

        val ringtoneUri = intent?.getStringExtra("ringtone_uri")

        if (isFake) {
            com.ringdo.app.util.SafetyShareHelper.sendSafetyAlertIfEnabled(this, callerName)
        }

        val notification = buildCallNotification(callerName)
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            // Fallback: post notification directly if FGS start is restricted by OEM/OS
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, notification)
        }

        // Launch full-screen activity
        val activityClass = if (isFake) FakeCallActivity::class.java else IncomingCallActivity::class.java
        val activityIntent = Intent(this, activityClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
            putExtra("reminder_id", reminderId)
            putExtra("caller_name", callerName)
            putExtra("phone_number", intent?.getStringExtra("phone_number"))
            putExtra("caller_photo_uri", callerPhotoUri)
            putExtra("ringtone_uri", ringtoneUri)
            putExtra("tts_message", intent?.getStringExtra("tts_message"))
            putExtra("script_text", intent?.getStringExtra("script_text"))
            putExtra("voice_uri", voiceUri)
            putExtra("is_fake", isFake)
        }
        startActivity(activityIntent)

        // Start audio
        callAudioManager.startAudio()
        playRingtone(ringtoneUri)
        vibrate()

        return START_NOT_STICKY
    }

    private fun buildCallNotification(callerName: String): Notification {
        val fullScreenIntent = Intent(this,
            if (isFake) FakeCallActivity::class.java else IncomingCallActivity::class.java
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
            putExtra("reminder_id", reminderId)
            putExtra("caller_name", callerName)
            putExtra("phone_number", phoneNumber)
            putExtra("caller_photo_uri", callerPhotoUri)
            putExtra("tts_message", ttsMessage)
            putExtra("script_text", scriptText)
            putExtra("voice_uri", voiceUri)
            putExtra("is_fake", isFake)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this, 0, fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val answerIntent = PendingIntent.getBroadcast(
            this, 1,
            Intent(ACTION_ANSWER).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val declineIntent = PendingIntent.getBroadcast(
            this, 2,
            Intent(ACTION_DECLINE).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_call)
            .setContentTitle(callerName)
            .setContentText("Incoming call")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setOngoing(true)
            .setAutoCancel(false)
            .addAction(R.drawable.ic_call_end, "Decline", declineIntent)
            .addAction(R.drawable.ic_call, "Answer", answerIntent)
            .setStyle(
                NotificationCompat.CallStyle.forIncomingCall(
                    androidx.core.app.Person.Builder().setName(callerName).build(),
                    declineIntent,
                    answerIntent
                )
            )
            .build()
    }

    private fun playRingtone(ringtoneUriStr: String?) {
        try {
            activeRingtone?.stop()
            val uri = ringtoneUriStr?.let { Uri.parse(it) }
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            activeRingtone = RingtoneManager.getRingtone(this, uri)
            activeRingtone?.play()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun vibrate() {
        try {
            val pattern = longArrayOf(0, 1000, 500, 1000, 500)
            activeVibrator = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            activeVibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun handleAnswer() {
        stopSelf()
    }

    private fun handleDecline() {
        stopSelf()
    }

    private fun handleSnooze(minutes: Int) {
        // Schedule snooze alarm via AlarmManager
        val snoozeIntent = Intent(this, com.ringdo.app.alarm.ReminderReceiver::class.java).apply {
            action = "com.ringdo.app.ACTION_REMINDER_ALARM"
            putExtra("reminder_id", reminderId)
            putExtra("caller_name", callerName)
            putExtra("caller_photo_uri", callerPhotoUri)
            putExtra("tts_message", ttsMessage)
            putExtra("snooze_duration", snoozeDuration)
            putExtra("is_snooze", true)
        }
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val pendingIntent = PendingIntent.getBroadcast(
            this, reminderId + 50000, snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + minutes * 60 * 1000L
        alarmManager.setAlarmClock(
            android.app.AlarmManager.AlarmClockInfo(triggerAt, pendingIntent),
            pendingIntent
        )
        stopSelf()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Incoming Calls",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Active call notifications"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        super.onDestroy()
        try { activeRingtone?.stop() } catch (_: Exception) {}
        try { activeVibrator?.cancel() } catch (_: Exception) {}
        callAudioManager.stopAudio()
        try {
            unregisterReceiver(actionReceiver)
        } catch (e: IllegalArgumentException) {
            // not registered
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
