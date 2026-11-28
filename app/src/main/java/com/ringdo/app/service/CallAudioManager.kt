package com.ringdo.app.service

import android.bluetooth.BluetoothHeadset
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallAudioManager @Inject constructor(
    private val context: Context
) {
    private val audioManager: AudioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var focusRequest: AudioFocusRequest? = null
    private var scoReceiver: BroadcastReceiver? = null
    private var scoConnected = false

    fun startAudio() {
        requestAudioFocus()
        if (audioManager.isBluetoothScoAvailableOffCall) {
            startBluetoothSco()
        } else {
            routeToSpeaker()
        }
    }

    private fun requestAudioFocus() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attrs)
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener {}
            .build()
        audioManager.requestAudioFocus(focusRequest!!)
    }

    private fun startBluetoothSco() {
        scoReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val state = intent.getIntExtra(
                    AudioManager.EXTRA_SCO_AUDIO_STATE,
                    AudioManager.SCO_AUDIO_STATE_DISCONNECTED
                )
                when (state) {
                    AudioManager.SCO_AUDIO_STATE_CONNECTED -> {
                        scoConnected = true
                        audioManager.isBluetoothScoOn = true
                        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                    }
                    AudioManager.SCO_AUDIO_STATE_DISCONNECTED -> {
                        if (scoConnected) {
                            routeToSpeaker()
                        }
                        scoConnected = false
                    }
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            scoReceiver,
            IntentFilter(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        audioManager.startBluetoothSco()
    }

    private fun routeToSpeaker() {
        audioManager.mode = AudioManager.MODE_RINGTONE
        audioManager.isSpeakerphoneOn = true
    }

    fun stopAudio() {
        try {
            scoReceiver?.let { context.unregisterReceiver(it) }
        } catch (e: IllegalArgumentException) {
            // Not registered
        }
        scoReceiver = null

        if (audioManager.isBluetoothScoOn) {
            audioManager.isBluetoothScoOn = false
            audioManager.stopBluetoothSco()
        }
        audioManager.isSpeakerphoneOn = false
        audioManager.mode = AudioManager.MODE_NORMAL
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
        scoConnected = false
    }
}
