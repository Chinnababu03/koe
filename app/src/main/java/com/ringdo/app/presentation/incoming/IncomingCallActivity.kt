package com.ringdo.app.presentation.incoming

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.ringdo.app.data.local.AppDatabase
import com.ringdo.app.data.local.entity.Outcome
import com.ringdo.app.data.local.entity.Reminder
import com.ringdo.app.data.local.entity.ReminderLog
import com.ringdo.app.presentation.theme.RingDoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class IncomingCallActivity : ComponentActivity() {

    @Inject
    lateinit var database: AppDatabase

    private var currentIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setShowWhenLocked(true)
        setTurnScreenOn(true)
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        keyguardManager.requestDismissKeyguard(this, null)

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )

        currentIntent = intent

        setContent {
            val activeIntent = currentIntent ?: intent
            val reminderId = activeIntent.getIntExtra("reminder_id", -1)
            val fallbackCallerName = activeIntent.getStringExtra("caller_name") ?: "Unknown"
            val fallbackPhotoUri = activeIntent.getStringExtra("caller_photo_uri")
            val fallbackTtsMessage = activeIntent.getStringExtra("tts_message") ?: ""
            val fallbackVoiceUri = activeIntent.getStringExtra("voice_uri")

            var reminder by remember(reminderId) { mutableStateOf<Reminder?>(null) }

            LaunchedEffect(reminderId) {
                if (reminderId != -1) {
                    reminder = withContext(Dispatchers.IO) {
                        database.reminderDao().getById(reminderId)
                    }
                }
            }

            val displayName = reminder?.callerName?.takeIf { it.isNotBlank() } ?: fallbackCallerName
            val displayMessage = reminder?.let { r ->
                r.ttsMessage.ifBlank { r.title }
            } ?: fallbackTtsMessage
            val displayPhoto = reminder?.callerPhotoUri ?: fallbackPhotoUri
            val displayVoiceUri = reminder?.voiceUri ?: fallbackVoiceUri

            RingDoTheme {
                IncomingCallScreen(
                    callerName = displayName,
                    callerPhotoUri = displayPhoto,
                    ttsMessage = displayMessage,
                    isFake = false,
                    voiceUri = displayVoiceUri,
                    onAnswer = {
                        logOutcome(reminderId, Outcome.ANSWERED)
                        finish()
                    },
                    onDecline = {
                        logOutcome(reminderId, Outcome.MISSED)
                        finish()
                    },
                    onSnooze = { _ ->
                        logOutcome(reminderId, Outcome.SNOOZED)
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentIntent = intent
    }

    private fun logOutcome(reminderId: Int, outcome: Outcome) {
        if (reminderId == -1) return
        lifecycleScope.launch(Dispatchers.IO) {
            database.reminderLogDao().insert(
                ReminderLog(
                    reminderId = reminderId,
                    triggeredAt = System.currentTimeMillis(),
                    outcome = outcome
                )
            )
        }
    }
}
