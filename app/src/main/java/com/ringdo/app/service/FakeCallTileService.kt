package com.ringdo.app.service

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.ringdo.app.data.local.AppDatabase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class FakeCallTileService : TileService() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface TileEntryPoint {
        fun database(): AppDatabase
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "Fake Call"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = "Tap to ring"
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val appContext = applicationContext
        scope.launch {
            val entryPoint = EntryPointAccessors.fromApplication(appContext, TileEntryPoint::class.java)
            val preset = entryPoint.database().fakeCallPresetDao().getRecent().firstOrNull()?.firstOrNull()

            val serviceIntent = Intent(appContext, CallForegroundService::class.java).apply {
                action = "ACTION_FAKE_CALL"
                putExtra("preset_id", preset?.id ?: -1)
                putExtra("caller_name", preset?.callerName ?: "Mom")
                putExtra("phone_number", preset?.phoneNumber ?: "")
                putExtra("caller_photo_uri", preset?.callerPhotoUri)
                putExtra("ringtone_uri", preset?.ringtoneUri)
                putExtra("script_text", preset?.scriptText ?: "")
                putExtra("is_fake", true)
            }
            appContext.startForegroundService(serviceIntent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
