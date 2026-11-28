package com.ringdo.app.data.repository

import com.ringdo.app.data.local.dao.FakeCallPresetDao
import com.ringdo.app.data.local.dao.SafetyContactDao
import com.ringdo.app.data.local.entity.FakeCallPreset
import com.ringdo.app.data.local.entity.SafetyContact
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface FakeCallRepository {
    fun getAllPresets(): Flow<List<FakeCallPreset>>
    fun getRecentPresets(): Flow<List<FakeCallPreset>>
    suspend fun getPresetById(id: Int): FakeCallPreset?
    suspend fun insertPreset(preset: FakeCallPreset): Long
    suspend fun updatePreset(preset: FakeCallPreset)
    suspend fun deletePreset(preset: FakeCallPreset)
    suspend fun updateLastUsed(id: Int, timestamp: Long)

    fun getAllContacts(): Flow<List<SafetyContact>>
    fun getActiveContacts(): Flow<List<SafetyContact>>
    suspend fun insertContact(contact: SafetyContact): Long
    suspend fun updateContact(contact: SafetyContact)
    suspend fun deleteContact(contact: SafetyContact)
}

class FakeCallRepositoryImpl @Inject constructor(
    private val fakeCallPresetDao: FakeCallPresetDao,
    private val safetyContactDao: SafetyContactDao
) : FakeCallRepository {

    override fun getAllPresets(): Flow<List<FakeCallPreset>> = fakeCallPresetDao.getAll()

    override fun getRecentPresets(): Flow<List<FakeCallPreset>> = fakeCallPresetDao.getRecent()

    override suspend fun getPresetById(id: Int): FakeCallPreset? =
        fakeCallPresetDao.getById(id)

    override suspend fun insertPreset(preset: FakeCallPreset): Long =
        fakeCallPresetDao.insert(preset)

    override suspend fun updatePreset(preset: FakeCallPreset) =
        fakeCallPresetDao.update(preset)

    override suspend fun deletePreset(preset: FakeCallPreset) =
        fakeCallPresetDao.delete(preset)

    override suspend fun updateLastUsed(id: Int, timestamp: Long) =
        fakeCallPresetDao.updateLastUsed(id, timestamp)

    override fun getAllContacts(): Flow<List<SafetyContact>> = safetyContactDao.getAll()

    override fun getActiveContacts(): Flow<List<SafetyContact>> = safetyContactDao.getActive()

    override suspend fun insertContact(contact: SafetyContact): Long =
        safetyContactDao.insert(contact)

    override suspend fun updateContact(contact: SafetyContact) =
        safetyContactDao.update(contact)

    override suspend fun deleteContact(contact: SafetyContact) =
        safetyContactDao.delete(contact)
}
