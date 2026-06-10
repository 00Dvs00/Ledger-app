package com.example.ledgerapp.data.repository

import androidx.room.withTransaction
import com.example.ledgerapp.auth.model.Transaction
import com.example.ledgerapp.data.local.LedgerDatabase
import com.example.ledgerapp.data.local.dao.SyncDao
import com.example.ledgerapp.data.local.dao.TransactionDao
import com.example.ledgerapp.data.local.entity.SyncOperationEntity
import com.example.ledgerapp.data.mapper.toDomain
import com.example.ledgerapp.data.mapper.toEntity
import com.example.ledgerapp.domain.repository.TransactionRepository
import com.example.ledgerapp.domain.repository.TransactionWithCreator
import com.example.ledgerapp.domain.repository.TransactionWithCustomer
import com.example.ledgerapp.sync.SyncManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val database: LedgerDatabase,
    private val transactionDao: TransactionDao,
    private val syncDao: SyncDao,
    private val syncManager: SyncManager,
    private val json: Json
) : TransactionRepository {

    override fun getTransactionsByShop(shopId: String): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByShop(shopId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getTransactionsWithCustomerByShop(shopId: String): Flow<List<TransactionWithCustomer>> {
        return transactionDao.getTransactionsWithCustomerByShop(shopId).map { entities ->
            entities.map { entity ->
                TransactionWithCustomer(
                    transaction = entity.transaction.toDomain(),
                    customerFirstName = entity.firstName,
                    customerLastName = entity.lastName,
                    creatorName = entity.creatorName
                )
            }
        }
    }

    override fun getTransactionsByCustomer(customerId: String): Flow<List<TransactionWithCreator>> {
        return transactionDao.getTransactionsWithCreatorByCustomer(customerId).map { entities ->
            entities.map { entity ->
                TransactionWithCreator(
                    transaction = entity.transaction.toDomain(),
                    creatorName = entity.creatorName
                )
            }
        }
    }

    override fun getCustomerBalance(customerId: String): Flow<Double> {
        return transactionDao.getCustomerBalance(customerId).map { it ?: 0.0 }
    }

    override suspend fun createTransaction(transaction: Transaction): Result<Unit> = runCatching {
        database.withTransaction {
            val entity = transaction.toEntity()
            transactionDao.insertTransaction(entity)
            
            val syncOp = SyncOperationEntity(
                id = UUID.randomUUID().toString(),
                deviceId = "current_device",
                shopId = transaction.shopId,
                entityType = "transaction",
                entityId = transaction.id,
                operationType = "INSERT",
                payload = json.encodeToString(com.example.ledgerapp.auth.model.Transaction.serializer(), transaction),
                operationStatus = "pending",
                retryCount = 0,
                version = transaction.version,
                createdAt = java.time.Instant.now().toString(),
                syncedAt = null
            )
            syncDao.insertSyncOperation(syncOp)
        }
        syncManager.triggerImmediateSync()
    }

    override suspend fun voidTransaction(transactionId: String): Result<Unit> = runCatching {
        // Implementation for voiding (Module 5)
    }
}
