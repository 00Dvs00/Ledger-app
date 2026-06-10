package com.example.ledgerapp.auth.data

import android.util.Log
import com.example.ledgerapp.auth.domain.AuthShopRepository
import com.example.ledgerapp.auth.model.AuthSession
import com.example.ledgerapp.auth.model.Shop
import com.example.ledgerapp.auth.model.Customer
import com.example.ledgerapp.auth.model.Transaction
import com.example.ledgerapp.data.local.dao.ShopDao
import com.example.ledgerapp.data.local.dao.CustomerDao
import com.example.ledgerapp.data.local.dao.TransactionDao
import com.example.ledgerapp.data.local.dao.SyncDao
import com.example.ledgerapp.data.local.dao.AuditLogDao
import com.example.ledgerapp.data.local.entity.ShopMemberEntity
import com.example.ledgerapp.data.local.entity.ShopEntity
import com.example.ledgerapp.data.mapper.toEntity
import com.example.ledgerapp.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthShopRepositoryImpl @Inject constructor(
    private val restApi: SupabaseRestApi,
    private val sessionStore: AuthSessionStore,
    private val shopDao: ShopDao,
    private val customerDao: CustomerDao,
    private val transactionDao: TransactionDao,
    private val syncDao: SyncDao,
    private val auditLogDao: AuditLogDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : AuthShopRepository {

    override val sessionFlow: Flow<AuthSession?> = sessionStore.sessionFlow
    override val selectedShopIdFlow: Flow<String?> = sessionStore.selectedShopIdFlow

    override suspend fun signUpWithEmail(email: String, password: String, displayName: String?): Result<AuthSession> = withContext(ioDispatcher) {
        runCatching {
            val session = restApi.signUpWithEmail(email, password, displayName)
            val resolvedSession = session.copy(displayName = session.displayName ?: displayName?.takeIf { it.isNotBlank() })
            sessionStore.save(resolvedSession)
            resolvedSession
        }
    }

    override suspend fun signInWithEmail(email: String, password: String, displayName: String?): Result<AuthSession> = withContext(ioDispatcher) {
        runCatching {
            val session = restApi.signInWithEmail(email, password, displayName)
            val resolvedSession = session.copy(displayName = session.displayName ?: displayName?.takeIf { it.isNotBlank() })
            sessionStore.save(resolvedSession)
            resolvedSession
        }
    }

    override suspend fun refreshSessionIfNeeded(): Result<AuthSession?> = withContext(ioDispatcher) {
        runCatching {
            val current = sessionStore.sessionFlow.first() ?: return@runCatching null
            val nowSeconds = System.currentTimeMillis() / 1000L
            if (current.expiresAtEpochSeconds - nowSeconds > 60) {
                return@runCatching current
            }
            val refreshed = restApi.refreshSession(current.refreshToken)
            sessionStore.save(refreshed)
            refreshed
        }
    }

    override suspend fun signOut() {
        sessionStore.clear()
    }

    override suspend fun createShop(shopName: String, displayName: String?): Result<String> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            val finalDisplayName = displayName?.takeIf { it.isNotBlank() } ?: session.displayName
            
            val shopId = restApi.createShop(
                accessToken = session.accessToken,
                ownerUserId = session.userId,
                shopName = shopName,
                displayName = finalDisplayName
            )

            // Save shop locally
            shopDao.insertShop(
                ShopEntity(
                    id = shopId,
                    name = shopName,
                    ownerUserId = session.userId,
                    status = "active",
                    createdAt = java.time.Instant.now().toString(),
                    updatedAt = java.time.Instant.now().toString()
                )
            )

            sessionStore.saveSelectedShopId(shopId)
            shopId
        }
    }

    override suspend fun selectShop(shopId: String) {
        sessionStore.saveSelectedShopId(shopId)
    }

    override suspend fun joinShop(shopId: String, displayName: String?): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.joinShop(
                accessToken = session.accessToken,
                userId = session.userId,
                shopId = shopId,
                displayName = displayName?.takeIf { it.isNotBlank() } ?: session.displayName
            )
            sessionStore.saveSelectedShopId(shopId)
        }
    }

    override suspend fun getShops(): Result<List<Shop>> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            val shopsJson = restApi.getShops(session.accessToken)
            val shops = shopsJson.map { json ->
                Shop(
                    id = json["id"]?.jsonPrimitive?.contentOrNull 
                        ?: json["shop_id"]?.jsonPrimitive?.contentOrNull 
                        ?: "",
                    name = json["name"]?.jsonPrimitive?.contentOrNull ?: "",
                    ownerUserId = json["owner_id"]?.jsonPrimitive?.contentOrNull 
                        ?: json["user_id"]?.jsonPrimitive?.contentOrNull
                        ?: json["owner_user_id"]?.jsonPrimitive?.contentOrNull
                )
            }

            // Save shops locally
            shops.forEach { shop ->
                shopDao.insertShop(
                    ShopEntity(
                        id = shop.id,
                        name = shop.name,
                        ownerUserId = shop.ownerUserId,
                        status = "active",
                        createdAt = java.time.Instant.now().toString(),
                        updatedAt = java.time.Instant.now().toString()
                    )
                )
            }

            shops
        }
    }

    override suspend fun getShopMembers(shopId: String): Result<List<com.example.ledgerapp.auth.model.ShopMember>> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            val membersJson = restApi.getShopMembers(session.accessToken, shopId)
            val members = membersJson.map { json ->
                val firstName = json["first_name"]?.jsonPrimitive?.contentOrNull
                val lastName = json["last_name"]?.jsonPrimitive?.contentOrNull
                val combinedName = listOfNotNull(firstName, lastName)
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .joinToString(" ")

                com.example.ledgerapp.auth.model.ShopMember(
                    id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
                    shopId = json["shop_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    userId = json["user_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    role = json["role"]?.jsonPrimitive?.contentOrNull ?: "member",
                    email = json["email"]?.jsonPrimitive?.contentOrNull,
                    displayName = json["display_name"]?.jsonPrimitive?.contentOrNull
                        ?: json["full_name"]?.jsonPrimitive?.contentOrNull
                        ?: json["name"]?.jsonPrimitive?.contentOrNull
                        ?: combinedName.ifBlank { null },
                    membershipStatus = json["membership_status"]?.jsonPrimitive?.contentOrNull ?: "active",
                    addedBy = json["added_by"]?.jsonPrimitive?.contentOrNull,
                    joinedAt = json["joined_at"]?.jsonPrimitive?.contentOrNull,
                    removedAt = json["removed_at"]?.jsonPrimitive?.contentOrNull
                )
            }

            // Sync with local DB
            shopDao.insertShopMembers(members.map { m ->
                ShopMemberEntity(
                    id = m.id,
                    shopId = m.shopId,
                    userId = m.userId,
                    email = m.email,
                    role = m.role,
                    displayName = m.displayName,
                    membershipStatus = m.membershipStatus,
                    addedBy = m.addedBy,
                    joinedAt = m.joinedAt ?: java.time.Instant.now().toString(),
                    removedAt = m.removedAt
                )
            })

            members
        }
    }

    override suspend fun inviteMember(shopId: String, inviteeIdentifier: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.inviteMember(
                accessToken = session.accessToken,
                ownerUserId = session.userId,
                shopId = shopId,
                inviteeIdentifier = inviteeIdentifier
            )
        }
    }

    override suspend fun removeMember(shopId: String, memberUserId: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.removeMember(
                accessToken = session.accessToken,
                ownerUserId = session.userId,
                shopId = shopId,
                memberUserId = memberUserId
            )
        }
    }

    override suspend fun deleteShop(shopId: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.deleteShop(session.accessToken, shopId)
            sessionStore.saveSelectedShopId(null)
        }
    }

    // ========== CUSTOMER OPERATIONS ==========
    override suspend fun getCustomers(shopId: String): Result<List<Customer>> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            val customersJson = restApi.getCustomers(session.accessToken, shopId)
            customersJson.map { json ->
                Customer(
                    id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
                    shopId = json["shop_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    firstName = json["first_name"]?.jsonPrimitive?.contentOrNull ?: "",
                    lastName = json["last_name"]?.jsonPrimitive?.contentOrNull ?: "",
                    reference = json["reference"]?.jsonPrimitive?.contentOrNull,
                    status = json["status"]?.jsonPrimitive?.contentOrNull ?: "active",
                    mergedIntoCustomerId = json["merged_into_customer_id"]?.jsonPrimitive?.contentOrNull,
                    settledAt = json["settled_at"]?.jsonPrimitive?.contentOrNull,
                    archivedAt = json["archived_at"]?.jsonPrimitive?.contentOrNull,
                    createdBy = json["created_by"]?.jsonPrimitive?.contentOrNull ?: "",
                    updatedBy = json["updated_by"]?.jsonPrimitive?.contentOrNull,
                    createdAt = json["created_at"]?.jsonPrimitive?.contentOrNull,
                    updatedAt = json["updated_at"]?.jsonPrimitive?.contentOrNull
                )
            }
        }
    }

    override suspend fun createCustomer(shopId: String, firstName: String, lastName: String, reference: String?, id: String?): Result<String> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.createCustomer(
                accessToken = session.accessToken,
                shopId = shopId,
                firstName = firstName,
                lastName = lastName,
                reference = reference,
                createdBy = session.userId,
                updatedBy = session.userId,
                id = id
            )
        }
    }

    override suspend fun updateCustomer(customer: Customer): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.updateCustomer(
                accessToken = session.accessToken,
                customer = customer.copy(updatedBy = session.userId)
            )
        }
    }

    // ========== TRANSACTION OPERATIONS ==========
    override suspend fun getTransactions(shopId: String): Result<List<Transaction>> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            val transactionsJson = restApi.getTransactions(session.accessToken, shopId)
            transactionsJson.map { json ->
                Transaction(
                    id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
                    shopId = json["shop_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    customerId = json["customer_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    type = json["type"]?.jsonPrimitive?.contentOrNull ?: "debt",
                    amount = json["amount"]?.jsonPrimitive?.contentOrNull ?: "0",
                    note = json["note"]?.jsonPrimitive?.contentOrNull,
                    parentTransactionId = json["parent_transaction_id"]?.jsonPrimitive?.contentOrNull,
                    createdBy = json["created_by"]?.jsonPrimitive?.contentOrNull ?: "",
                    updatedBy = json["updated_by"]?.jsonPrimitive?.contentOrNull,
                    version = json["version"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 1,
                    isVoided = json["is_voided"]?.jsonPrimitive?.contentOrNull?.toBoolean() ?: false,
                    createdAt = json["created_at"]?.jsonPrimitive?.contentOrNull,
                    updatedAt = json["updated_at"]?.jsonPrimitive?.contentOrNull
                )
            }
        }
    }

    override suspend fun getCustomerTransactions(customerId: String): Result<List<Transaction>> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            val transactionsJson = restApi.getCustomerTransactions(session.accessToken, customerId)
            transactionsJson.map { json ->
                Transaction(
                    id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
                    shopId = json["shop_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    customerId = json["customer_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    type = json["type"]?.jsonPrimitive?.contentOrNull ?: "debt",
                    amount = json["amount"]?.jsonPrimitive?.contentOrNull ?: "0",
                    note = json["note"]?.jsonPrimitive?.contentOrNull,
                    parentTransactionId = json["parent_transaction_id"]?.jsonPrimitive?.contentOrNull,
                    createdBy = json["created_by"]?.jsonPrimitive?.contentOrNull ?: "",
                    updatedBy = json["updated_by"]?.jsonPrimitive?.contentOrNull,
                    version = json["version"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 1,
                    isVoided = json["is_voided"]?.jsonPrimitive?.contentOrNull?.toBoolean() ?: false,
                    createdAt = json["created_at"]?.jsonPrimitive?.contentOrNull,
                    updatedAt = json["updated_at"]?.jsonPrimitive?.contentOrNull
                )
            }
        }
    }

    override suspend fun createTransaction(shopId: String, customerId: String, type: String, amount: String, note: String?, id: String?): Result<String> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.createTransaction(
                accessToken = session.accessToken,
                shopId = shopId,
                customerId = customerId,
                type = type,
                amount = amount,
                note = note,
                createdBy = session.userId,
                updatedBy = session.userId,
                id = id
            )
        }
    }

    override suspend fun updateTransaction(transactionId: String, note: String?): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.updateTransaction(
                accessToken = session.accessToken,
                transactionId = transactionId,
                note = note,
                updatedBy = session.userId
            )
        }
    }

    override suspend fun voidTransaction(transactionId: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.voidTransaction(
                accessToken = session.accessToken,
                transactionId = transactionId,
                updatedBy = session.userId
            )
        }
    }

    // ========== DATA MANAGEMENT ==========
    override suspend fun clearAllShopData(shopId: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            Log.w("AuthShopRepositoryImpl", "CLEARING ALL DATA FOR SHOP: $shopId")
            restApi.clearShopData(session.accessToken, shopId)
            // Also clear local database tables so UI reflects the change immediately
            // Transactions must be deleted before customers due to FK relations in queries
            transactionDao.deleteTransactionsByShop(shopId)
            customerDao.deleteCustomersByShop(shopId)
            auditLogDao.deleteAuditLogsByShop(shopId)
            syncDao.deleteOperationsByShop(shopId)
        }
    }

    override suspend fun syncRemoteData(shopId: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            Log.d("AuthShopRepositoryImpl", "Syncing remote data for shop: $shopId")
            
            // 0. Fetch Members (to ensure we can resolve creator names)
            getShopMembers(shopId).getOrThrow()

            // 1. Fetch Customers
            val customers = getCustomers(shopId).getOrThrow()
            customerDao.insertCustomers(customers.map { it.toEntity() })
            
            // 2. Fetch Transactions
            val transactions = getTransactions(shopId).getOrThrow()
            transactionDao.insertTransactions(transactions.map { it.toEntity() })
            
            Log.i("AuthShopRepositoryImpl", "Remote data sync completed: ${customers.size} customers, ${transactions.size} transactions")
            Unit
        }
    }

    override suspend fun uploadSyncOperation(operation: com.example.ledgerapp.data.local.entity.SyncOperationEntity): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.createSyncOperation(session.accessToken, operation)
        }
    }

    private suspend fun requireSession(): AuthSession {
        val session = refreshSessionIfNeeded().getOrNull() ?: sessionStore.sessionFlow.first()
        return checkNotNull(session) { "No active session. Sign in first." }
    }
}
