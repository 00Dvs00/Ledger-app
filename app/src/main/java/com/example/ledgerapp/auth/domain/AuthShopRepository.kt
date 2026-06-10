package com.example.ledgerapp.auth.domain

import com.example.ledgerapp.auth.model.AuthSession
import com.example.ledgerapp.auth.model.Customer
import com.example.ledgerapp.auth.model.Transaction
import kotlinx.coroutines.flow.Flow

interface AuthShopRepository {
    val sessionFlow: Flow<AuthSession?>
    val selectedShopIdFlow: Flow<String?>

    suspend fun signUpWithEmail(email: String, password: String, displayName: String? = null): Result<AuthSession>
    suspend fun signInWithEmail(email: String, password: String, displayName: String? = null): Result<AuthSession>
    suspend fun refreshSessionIfNeeded(): Result<AuthSession?>
    suspend fun signOut()

    suspend fun createShop(shopName: String, displayName: String? = null): Result<String>
    suspend fun getShops(): Result<List<com.example.ledgerapp.auth.model.Shop>>
    suspend fun getShopMembers(shopId: String): Result<List<com.example.ledgerapp.auth.model.ShopMember>>
    suspend fun selectShop(shopId: String)
    suspend fun joinShop(shopId: String, displayName: String? = null): Result<Unit>
    suspend fun inviteMember(shopId: String, inviteeIdentifier: String): Result<Unit>
    suspend fun removeMember(shopId: String, memberUserId: String): Result<Unit>
    suspend fun deleteShop(shopId: String): Result<Unit>

    // Customer operations
    suspend fun getCustomers(shopId: String): Result<List<Customer>>
    suspend fun createCustomer(shopId: String, firstName: String, lastName: String, reference: String? = null, id: String? = null): Result<String>
    suspend fun updateCustomer(customer: Customer): Result<Unit>

    // Transaction operations
    suspend fun getTransactions(shopId: String): Result<List<Transaction>>
    suspend fun getCustomerTransactions(customerId: String): Result<List<Transaction>>
    suspend fun createTransaction(shopId: String, customerId: String, type: String, amount: String, note: String? = null, id: String? = null): Result<String>
    suspend fun updateTransaction(transactionId: String, note: String? = null): Result<Unit>
    suspend fun voidTransaction(transactionId: String): Result<Unit>

    // Data management
    suspend fun clearAllShopData(shopId: String): Result<Unit>
    suspend fun syncRemoteData(shopId: String): Result<Unit>
    suspend fun uploadSyncOperation(operation: com.example.ledgerapp.data.local.entity.SyncOperationEntity): Result<Unit>
}