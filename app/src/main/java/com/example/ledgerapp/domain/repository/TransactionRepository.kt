package com.example.ledgerapp.domain.repository

import com.example.ledgerapp.auth.model.Transaction
import kotlinx.coroutines.flow.Flow

data class TransactionWithCustomer(
    val transaction: Transaction,
    val customerFirstName: String,
    val customerLastName: String,
    val creatorName: String?
)

data class TransactionWithCreator(
    val transaction: Transaction,
    val creatorName: String?
)

interface TransactionRepository {
    fun getTransactionsByShop(shopId: String): Flow<List<Transaction>>
    fun getTransactionsWithCustomerByShop(shopId: String): Flow<List<TransactionWithCustomer>>
    fun getTransactionsByCustomer(customerId: String): Flow<List<TransactionWithCreator>>
    fun getCustomerBalance(customerId: String): Flow<Double>
    suspend fun createTransaction(transaction: Transaction): Result<Unit>
    suspend fun voidTransaction(transactionId: String): Result<Unit>
}
