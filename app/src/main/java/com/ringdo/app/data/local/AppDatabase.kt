package com.ringdo.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ringdo.app.data.local.converter.Converters
import com.ringdo.app.data.local.dao.FakeCallPresetDao
import com.ringdo.app.data.local.dao.ReminderDao
import com.ringdo.app.data.local.dao.ReminderLogDao
import com.ringdo.app.data.local.dao.SafetyContactDao
import com.ringdo.app.data.local.entity.FakeCallPreset
import com.ringdo.app.data.local.entity.Reminder
import com.ringdo.app.data.local.entity.ReminderLog
import com.ringdo.app.data.local.entity.SafetyContact

@Database(
    entities = [
        Reminder::class,
        ReminderLog::class,
        FakeCallPreset::class,
        SafetyContact::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao
    abstract fun reminderLogDao(): ReminderLogDao
    abstract fun fakeCallPresetDao(): FakeCallPresetDao
    abstract fun safetyContactDao(): SafetyContactDao
}
