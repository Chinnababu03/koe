package com.ringdo.app.di

import com.ringdo.app.data.repository.FakeCallRepository
import com.ringdo.app.data.repository.FakeCallRepositoryImpl
import com.ringdo.app.data.repository.ReminderRepository
import com.ringdo.app.data.repository.ReminderRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindReminderRepository(impl: ReminderRepositoryImpl): ReminderRepository

    @Binds
    @Singleton
    abstract fun bindFakeCallRepository(impl: FakeCallRepositoryImpl): FakeCallRepository
}
