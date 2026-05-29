package com.example.ledgerapp.auth.data

import android.util.Log
import com.example.ledgerapp.auth.domain.AuthShopRepository
import com.example.ledgerapp.auth.model.AuthSession
import com.example.ledgerapp.auth.model.Shop
import com.example.ledgerapp.auth.model.Customer
import com.example.ledgerapp.auth.model.Transaction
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
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : AuthShopRepository {

    override val sessionFlow: Flow<AuthSession?> = sessionStore.sessionFlow
    override val selectedShopIdFlow: Flow<String?> = sessionStore.selectedShopIdFlow

    override suspend fun signUpWithEmail(email: String, password: String): Result<AuthSession> = withContext(ioDispatcher) {
        runCatching {
            val session = restApi.signUpWithEmail(email, password)
            sessionStore.save(session)
            session
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthSession> = withContext(ioDispatcher) {
        runCatching {
            val session = restApi.signInWithEmail(email, password)
            sessionStore.save(session)
            session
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

    override suspend fun createShop(shopName: String): Result<String> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            val shopId = restApi.createShop(
                accessToken = session.accessToken,
                ownerUserId = session.userId,
                shopName = shopName
            )
            sessionStore.saveSelectedShopId(shopId)
            shopId
        }
    }

    override suspend fun selectShop(shopId: String) {
        sessionStore.saveSelectedShopId(shopId)
    }

    override suspend fun joinShop(shopId: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.joinShop(
                accessToken = session.accessToken,
                userId = session.userId,
                shopId = shopId
            )
            sessionStore.saveSelectedShopId(shopId)
        }
    }

    override suspend fun getShops(): Result<List<Shop>> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            val shopsJson = restApi.getShops(session.accessToken)
            shopsJson.map { json ->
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
        }
    }

    override suspend fun getShopMembers(shopId: String): Result<List<com.example.ledgerapp.auth.model.ShopMember>> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            val membersJson = restApi.getShopMembers(session.accessToken, shopId)
            membersJson.map { json ->
                com.example.ledgerapp.auth.model.ShopMember(
                    id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
                    shopId = json["shop_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    userId = json["user_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    role = json["role"]?.jsonPrimitive?.contentOrNull ?: "member",
                    email = json["email"]?.jsonPrimitive?.contentOrNull,
                    membershipStatus = json["membership_status"]?.jsonPrimitive?.contentOrNull ?: "active",
                    addedBy = json["added_by"]?.jsonPrimitive?.contentOrNull,
                    joinedAt = json["joined_at"]?.jsonPrimitive?.contentOrNull,
                    removedAt = json["removed_at"]?.jsonPrimitive?.contentOrNull
                )
            }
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

    override suspend fun createCustomer(shopId: String, firstName: String, lastName: String, reference: String?): Result<String> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.createCustomer(
                accessToken = session.accessToken,
                shopId = shopId,
                firstName = firstName,
                lastName = lastName,
                reference = reference,
                createdBy = session.userId
            )
        }
    }

    override suspend fun updateCustomer(customerId: String, firstName: String?, lastName: String?, status: String?): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.updateCustomer(
                accessToken = session.accessToken,
                customerId = customerId,
                firstName = firstName,
                lastName = lastName,
                status = status,
                updatedBy = session.userId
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

    override suspend fun createTransaction(shopId: String, customerId: String, type: String, amount: String, note: String?): Result<String> = withContext(ioDispatcher) {
        runCatching {
            val session = requireSession()
            restApi.createTransaction(
                accessToken = session.accessToken,
                shopId = shopId,
                customerId = customerId,
                type = type,
                amount = amount,
                note = note,
                createdBy = session.userId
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
        }
    }

    private suspend fun requireSession(): AuthSession {
        val session = refreshSessionIfNeeded().getOrNull() ?: sessionStore.sessionFlow.first()
        return checkNotNull(session) { "No active session. Sign in first." }
    }
}
