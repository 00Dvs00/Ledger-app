package com.example.ledgerapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.ledgerapp.data.local.entity.SyncOperationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncOperation(operation: SyncOperationEntity)

    @Query("SELECT * FROM sync_operations WHERE operationStatus = 'pending' ORDER BY createdAt ASC")
    fun getPendingOperations(): Flow<List<SyncOperationEntity>>

    @Query("UPDATE sync_operations SET operationStatus = :status, syncedAt = :syncedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, syncedAt: String?)

    @Query("DELETE FROM sync_operations WHERE operationStatus = 'synced'")
    suspend fun clearSyncedOperations()

    @Query("DELETE FROM sync_operations WHERE shopId = :shopId")
    suspend fun deleteOperationsByShop(shopId: String)
}
