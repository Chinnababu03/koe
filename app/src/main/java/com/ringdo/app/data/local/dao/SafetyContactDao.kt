package com.ringdo.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ringdo.app.data.local.entity.SafetyContact
import kotlinx.coroutines.flow.Flow

@Dao
interface SafetyContactDao {

    @Query("SELECT * FROM safety_contacts ORDER BY name ASC")
    fun getAll(): Flow<List<SafetyContact>>

    @Query("SELECT * FROM safety_contacts WHERE isActive = 1 ORDER BY name ASC")
    fun getActive(): Flow<List<SafetyContact>>

    @Query("SELECT * FROM safety_contacts WHERE id = :id")
    suspend fun getById(id: Int): SafetyContact?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contact: SafetyContact): Long

    @Update
    suspend fun update(contact: SafetyContact)

    @Delete
    suspend fun delete(contact: SafetyContact)
}
