package com.ringdo.app.di

import android.content.Context
import androidx.room.Room
import com.ringdo.app.data.local.AppDatabase
import com.ringdo.app.data.local.dao.FakeCallPresetDao
import com.ringdo.app.data.local.dao.ReminderDao
import com.ringdo.app.data.local.dao.ReminderLogDao
import com.ringdo.app.data.local.dao.SafetyContactDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "ringdo_database"
        )
            .fallbackToDestructiveMigrationFrom(1)
            .build()
    }

    @Provides
    @Singleton
    fun provideReminderDao(database: AppDatabase): ReminderDao = database.reminderDao()

    @Provides
    @Singleton
    fun provideReminderLogDao(database: AppDatabase): ReminderLogDao = database.reminderLogDao()

    @Provides
    @Singleton
    fun provideFakeCallPresetDao(database: AppDatabase): FakeCallPresetDao = database.fakeCallPresetDao()

    @Provides
    @Singleton
    fun provideSafetyContactDao(database: AppDatabase): SafetyContactDao = database.safetyContactDao()
}
