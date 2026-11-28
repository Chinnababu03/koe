package com.ringdo.app.di

import android.content.Context
import com.ringdo.app.alarm.ReminderScheduler
import com.ringdo.app.service.CallAudioManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideReminderScheduler(@ApplicationContext context: Context): ReminderScheduler {
        return ReminderScheduler(context)
    }

    @Provides
    @Singleton
    fun provideCallAudioManager(@ApplicationContext context: Context): CallAudioManager {
        return CallAudioManager(context)
    }
}
