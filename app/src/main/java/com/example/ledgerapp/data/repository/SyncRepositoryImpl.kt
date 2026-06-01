package com.example.ledgerapp.data.repository

import com.example.ledgerapp.data.local.dao.SyncDao
import com.example.ledgerapp.data.local.entity.SyncOperationEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncRepositoryImpl @Inject constructor(
    private val syncDao: SyncDao
) {
    fun getPendingOperations(): Flow<List<SyncOperationEntity>> = syncDao.getPendingOperations()

    suspend fun markAsSynced(id: String) {
        syncDao.updateSyncStatus(id, "synced", System.currentTimeMillis().toString())
    }

    suspend fun markAsFailed(id: String) {
        syncDao.updateSyncStatus(id, "failed", null)
    }
}
