package com.example.ledgerapp.sync.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.ledgerapp.auth.domain.AuthShopRepository
import com.example.ledgerapp.auth.model.Customer
import com.example.ledgerapp.auth.model.Transaction
import com.example.ledgerapp.data.local.dao.SyncDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncDao: SyncDao,
    private val authShopRepository: AuthShopRepository,
    private val json: Json
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val pendingOps = syncDao.getPendingOperations().first()
        if (pendingOps.isEmpty()) return Result.success()

        var hasError = false

        for (op in pendingOps) {
            try {
                val success = when (op.entityType) {
                    "customer" -> syncCustomer(op.operationType, op.payload)
                    "transaction" -> syncTransaction(op.operationType, op.payload)
                    else -> true
                }

                if (success) {
                    syncDao.updateSyncStatus(op.id, "synced", System.currentTimeMillis().toString())
                } else {
                    hasError = true
                }
            } catch (e: Exception) {
                hasError = true
            }
        }

        return if (hasError) Result.retry() else Result.success()
    }

    private suspend fun syncCustomer(type: String, payload: String): Boolean {
        val customer = json.decodeFromString(Customer.serializer(), payload)
        return when (type) {
            "INSERT" -> authShopRepository.createCustomer(
                customer.shopId,
                customer.firstName,
                customer.lastName,
                customer.reference
            ).isSuccess
            "UPDATE" -> authShopRepository.updateCustomer(
                customer.id,
                customer.firstName,
                customer.lastName,
                customer.status
            ).isSuccess
            else -> true
        }
    }

    private suspend fun syncTransaction(type: String, payload: String): Boolean {
        val transaction = json.decodeFromString(Transaction.serializer(), payload)
        return when (type) {
            "INSERT" -> authShopRepository.createTransaction(
                transaction.shopId,
                transaction.customerId,
                transaction.type,
                transaction.amount,
                transaction.note
            ).isSuccess
            "VOID" -> authShopRepository.voidTransaction(transaction.id).isSuccess
            else -> true
        }
    }
}
