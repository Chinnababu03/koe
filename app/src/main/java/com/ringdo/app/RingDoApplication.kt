package com.ringdo.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class RingDoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
