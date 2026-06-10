package com.example.ledgerapp.data.repository

import androidx.room.withTransaction
import com.example.ledgerapp.auth.model.Customer
import com.example.ledgerapp.auth.model.CustomerWithBalance
import com.example.ledgerapp.data.local.LedgerDatabase
import com.example.ledgerapp.data.local.dao.CustomerDao
import com.example.ledgerapp.data.local.dao.SyncDao
import com.example.ledgerapp.data.local.entity.SyncOperationEntity
import com.example.ledgerapp.data.mapper.toDomain
import com.example.ledgerapp.data.mapper.toEntity
import com.example.ledgerapp.domain.repository.CustomerRepository
import com.example.ledgerapp.sync.SyncManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomerRepositoryImpl @Inject constructor(
    private val database: LedgerDatabase,
    private val customerDao: CustomerDao,
    private val syncDao: SyncDao,
    private val syncManager: SyncManager,
    private val json: Json
) : CustomerRepository {

    override fun getCustomers(shopId: String): Flow<List<Customer>> {
        return customerDao.getCustomersByShop(shopId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getCustomersWithBalance(shopId: String): Flow<List<CustomerWithBalance>> {
        return customerDao.getCustomersWithBalanceByShop(shopId).map { entities ->
            entities.map { entity ->
                CustomerWithBalance(entity.customer.toDomain(), entity.balance)
            }
        }
    }

    override fun getCustomer(customerId: String): Flow<Customer?> {
        return customerDao.getCustomerById(customerId).map { it?.toDomain() }
    }

    override fun searchCustomers(shopId: String, query: String): Flow<List<CustomerWithBalance>> {
        return customerDao.searchCustomersWithBalance(shopId, query).map { entities ->
            entities.map { entity ->
                CustomerWithBalance(entity.customer.toDomain(), entity.balance)
            }
        }
    }

    override suspend fun createCustomer(customer: Customer): Result<Unit> = runCatching {
        database.withTransaction {
            val entity = customer.toEntity()
            customerDao.insertCustomer(entity)
            
            // Enqueue sync operation (3.6)
            val syncOp = SyncOperationEntity(
                id = UUID.randomUUID().toString(),
                deviceId = "current_device", 
                shopId = customer.shopId,
                entityType = "customer",
                entityId = customer.id,
                operationType = "INSERT",
                payload = json.encodeToString(Customer.serializer(), customer),
                operationStatus = "pending",
                retryCount = 0,
                version = 1,
                createdAt = java.time.Instant.now().toString(),
                syncedAt = null
            )
            syncDao.insertSyncOperation(syncOp)
        }
        syncManager.triggerImmediateSync()
    }

    override suspend fun updateCustomer(customer: Customer): Result<Unit> = runCatching {
        database.withTransaction {
            val entity = customer.toEntity()
            customerDao.insertCustomer(entity)
            
            val syncOp = SyncOperationEntity(
                id = UUID.randomUUID().toString(),
                deviceId = "current_device",
                shopId = customer.shopId,
                entityType = "customer",
                entityId = customer.id,
                operationType = "UPDATE",
                payload = json.encodeToString(Customer.serializer(), customer),
                operationStatus = "pending",
                retryCount = 0,
                version = 1,
                createdAt = java.time.Instant.now().toString(),
                syncedAt = null
            )
            syncDao.insertSyncOperation(syncOp)
        }
        syncManager.triggerImmediateSync()
    }
}
