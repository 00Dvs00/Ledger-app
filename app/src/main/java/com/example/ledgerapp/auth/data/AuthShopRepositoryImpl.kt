package com.example.ledgerapp.auth.data

import com.example.ledgerapp.auth.domain.AuthShopRepository
import com.example.ledgerapp.auth.model.AuthSession
import com.example.ledgerapp.auth.model.Shop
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
                    ownerUserId = json["user_id"]?.jsonPrimitive?.contentOrNull 
                        ?: json["owner_user_id"]?.jsonPrimitive?.contentOrNull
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

    private suspend fun requireSession(): AuthSession {
        val session = refreshSessionIfNeeded().getOrNull() ?: sessionStore.sessionFlow.first()
        return checkNotNull(session) { "No active session. Sign in first." }
    }
}
