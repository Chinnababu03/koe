package com.ringdo.app.presentation.fakecall

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ringdo.app.presentation.incoming.IncomingCallScreen
import com.ringdo.app.presentation.theme.RingDoTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class FakeCallActivity : ComponentActivity() {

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
            val callerName = activeIntent.getStringExtra("caller_name") ?: "Unknown Caller"
            val rawPhone = activeIntent.getStringExtra("phone_number").orEmpty()
            val displayPhone = if (rawPhone.isNotBlank()) "Mobile $rawPhone" else "Mobile +1 (555) 019-9999"
            val callerPhotoUri = activeIntent.getStringExtra("caller_photo_uri")
            val scriptText = activeIntent.getStringExtra("script_text") ?: ""
            val voiceUri = activeIntent.getStringExtra("voice_uri")

            RingDoTheme {
                IncomingCallScreen(
                    callerName = callerName,
                    callerPhotoUri = callerPhotoUri,
                    ttsMessage = scriptText,
                    isFake = true,
                    phoneNumber = displayPhone,
                    voiceUri = voiceUri,
                    onAnswer = { finish() },
                    onDecline = { finish() },
                    onSnooze = { _ -> finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentIntent = intent
    }
}
