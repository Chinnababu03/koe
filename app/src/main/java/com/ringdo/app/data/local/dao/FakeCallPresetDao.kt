package com.ringdo.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ringdo.app.data.local.entity.FakeCallPreset
import kotlinx.coroutines.flow.Flow

@Dao
interface FakeCallPresetDao {

    @Query("SELECT * FROM fake_call_presets ORDER BY lastUsedAt DESC")
    fun getAll(): Flow<List<FakeCallPreset>>

    @Query("SELECT * FROM fake_call_presets ORDER BY lastUsedAt DESC LIMIT 5")
    fun getRecent(): Flow<List<FakeCallPreset>>

    @Query("SELECT * FROM fake_call_presets WHERE id = :id")
    suspend fun getById(id: Int): FakeCallPreset?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: FakeCallPreset): Long

    @Update
    suspend fun update(preset: FakeCallPreset)

    @Delete
    suspend fun delete(preset: FakeCallPreset)

    @Query("UPDATE fake_call_presets SET lastUsedAt = :timestamp WHERE id = :id")
    suspend fun updateLastUsed(id: Int, timestamp: Long)
}
