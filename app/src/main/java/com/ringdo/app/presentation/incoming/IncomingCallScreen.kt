package com.ringdo.app.presentation.incoming

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ringdo.app.service.CallForegroundService
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomingCallScreen(
    callerName: String,
    callerPhotoUri: String?,
    ttsMessage: String,
    isFake: Boolean,
    phoneNumber: String = "Mobile +1 (555) 019-9999",
    voiceUri: String? = null,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onSnooze: (Int) -> Unit
) {
    val context = LocalContext.current
    var isAnswered by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeaker by remember { mutableStateOf(false) }
    var callSeconds by remember { mutableIntStateOf(0) }
    var showSnoozeSheet by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var hasSpoken by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var hasPlayedAudio by remember { mutableStateOf(false) }
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    LaunchedEffect(isAnswered) {
        if (isAnswered) {
            while (true) {
                delay(1000L)
                callSeconds++
            }
        }
    }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.getDefault()
                engine?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                ttsReady = true
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            try {
                mediaPlayer?.stop()
            } catch (_: Exception) {}
            try {
                mediaPlayer?.release()
            } catch (_: Exception) {}
            mediaPlayer = null
            audioManager.isSpeakerphoneOn = false
            audioManager.mode = AudioManager.MODE_NORMAL
        }
    }

    LaunchedEffect(isAnswered, ttsReady, ttsMessage, voiceUri) {
        if (!isAnswered) return@LaunchedEffect

        // Prefer custom pre-recorded / picked audio when available
        if (!voiceUri.isNullOrBlank() && !hasPlayedAudio) {
            hasPlayedAudio = true
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = isSpeaker
            val started = try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(context, Uri.parse(voiceUri))
                    prepare()
                    setOnCompletionListener {
                        try {
                            it.release()
                        } catch (_: Exception) {}
                        if (mediaPlayer === it) mediaPlayer = null
                    }
                    start()
                }
                mediaPlayer = player
                true
            } catch (_: Exception) {
                false
            }
            if (started) return@LaunchedEffect
        }

        if (voiceUri.isNullOrBlank() && ttsReady && !hasSpoken && ttsMessage.isNotBlank()) {
            hasSpoken = true
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = isSpeaker
            tts?.speak(ttsMessage, TextToSpeech.QUEUE_FLUSH, null, "ringdo_tts")
        } else if (!voiceUri.isNullOrBlank() && mediaPlayer == null && ttsReady && !hasSpoken && ttsMessage.isNotBlank()) {
            // Fallback to TTS if custom audio failed to play
            hasSpoken = true
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = isSpeaker
            tts?.speak(ttsMessage, TextToSpeech.QUEUE_FLUSH, null, "ringdo_tts")
        }
    }

    LaunchedEffect(isSpeaker, isAnswered) {
        if (isAnswered) {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = isSpeaker
        }
    }

    // Native Google Dialer / Realme dark slate background
    val dialerBackground = Color(0xFF1B1C22)
    val dialerPill = Color(0xFF2B2D36)
    val declineRed = Color(0xFFEA5445)
    val answerGreen = Color(0xFF56B870)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(dialerBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ── Top Caller Info (matches native Dialer layout) ───────────────
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(48.dp))
                val timerText = String.format(Locale.getDefault(), "%02d:%02d", callSeconds / 60, callSeconds % 60)
                Text(
                    text = if (isAnswered) timerText else "Call via SIM1 from",
                    color = Color(0xFFB8BBC4),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = callerName,
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = phoneNumber,
                    color = Color(0xFFB8BBC4),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            // ── Center Avatar ────────────────────────────────────────────────
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (callerPhotoUri != null) {
                    AsyncImage(
                        model = callerPhotoUri,
                        contentDescription = null,
                        modifier = Modifier
                            .size(168.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .background(Color(0xFF2E323D), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val initial = callerName.firstOrNull()?.uppercase()
                        if (initial != null) {
                            Text(
                                text = initial,
                                color = Color(0xFFD5D8E0),
                                fontSize = 64.sp,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = Color(0xFFD5D8E0),
                                modifier = Modifier.size(80.dp)
                            )
                        }
                    }
                }

                // Only show reminder note for real reminders (never on fake calls)
                if (isAnswered && !isFake && ttsMessage.isNotBlank()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = ttsMessage,
                        color = Color(0xFFB8BBC4),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // ── Bottom Controls ──────────────────────────────────────────────
            if (isAnswered) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 28.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        InCallControlButton(
                            icon = Icons.Default.MicOff,
                            label = "Mute",
                            isActive = isMuted,
                            activeBg = Color.White,
                            inactiveBg = dialerPill,
                            onClick = {
                                isMuted = !isMuted
                                if (isMuted) {
                                    tts?.stop()
                                    try {
                                        mediaPlayer?.stop()
                                        mediaPlayer?.release()
                                    } catch (_: Exception) {}
                                    mediaPlayer = null
                                }
                            }
                        )
                        InCallControlButton(
                            icon = Icons.Default.Dialpad,
                            label = "Keypad",
                            isActive = false,
                            activeBg = Color.White,
                            inactiveBg = dialerPill,
                            onClick = {}
                        )
                        InCallControlButton(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = "Speaker",
                            isActive = isSpeaker,
                            activeBg = Color.White,
                            inactiveBg = dialerPill,
                            onClick = { isSpeaker = !isSpeaker }
                        )
                    }
                    Spacer(modifier = Modifier.height(36.dp))
                    Button(
                        onClick = {
                            tts?.stop()
                            try {
                                mediaPlayer?.stop()
                                mediaPlayer?.release()
                            } catch (_: Exception) {}
                            mediaPlayer = null
                            context.stopService(Intent(context, CallForegroundService::class.java))
                            onAnswer()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = declineRed),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Icon(
                            Icons.Default.CallEnd,
                            contentDescription = "End Call",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 28.dp)
                ) {
                    // "Message" pill button (matches native Dialer)
                    Surface(
                        onClick = {
                            context.stopService(Intent(context, CallForegroundService::class.java))
                            onDecline()
                        },
                        shape = RoundedCornerShape(50),
                        color = dialerPill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.ChatBubbleOutline,
                                contentDescription = null,
                                tint = Color(0xFFD5D8E0),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Message",
                                color = Color(0xFFE6E8EE),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    // Decline & Answer row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Button(
                                onClick = {
                                    if (isFake) {
                                        context.stopService(Intent(context, CallForegroundService::class.java))
                                        onDecline()
                                    } else {
                                        showSnoozeSheet = true
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = declineRed),
                                modifier = Modifier.size(72.dp)
                            ) {
                                Icon(
                                    Icons.Default.CallEnd,
                                    contentDescription = "Decline",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Decline", color = Color(0xFFE6E8EE), fontSize = 14.sp)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Button(
                                onClick = {
                                    isAnswered = true
                                    context.stopService(Intent(context, CallForegroundService::class.java))
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = answerGreen),
                                modifier = Modifier.size(72.dp)
                            ) {
                                Icon(
                                    Icons.Default.Call,
                                    contentDescription = "Answer",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Answer", color = Color(0xFFE6E8EE), fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }

    if (showSnoozeSheet) {
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showSnoozeSheet = false },
            sheetState = sheetState,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Snooze Reminder",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                listOf(5, 15, 30).forEach { minutes ->
                    TextButton(
                        onClick = {
                            showSnoozeSheet = false
                            context.sendBroadcast(
                                Intent(CallForegroundService.ACTION_SNOOZE).apply {
                                    setPackage(context.packageName)
                                    putExtra("snooze_minutes", minutes)
                                }
                            )
                            onSnooze(minutes)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Snooze for $minutes minutes", fontSize = 16.sp)
                    }
                }
                TextButton(
                    onClick = {
                        showSnoozeSheet = false
                        context.stopService(Intent(context, CallForegroundService::class.java))
                        onDecline()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Dismiss", color = MaterialTheme.colorScheme.error, fontSize = 16.sp)
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun InCallControlButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    activeBg: Color,
    inactiveBg: Color,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onClick,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isActive) activeBg else inactiveBg
            ),
            modifier = Modifier.size(58.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (isActive) Color(0xFF1B1C22) else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, color = Color(0xFFB8BBC4), fontSize = 12.sp)
    }
}
