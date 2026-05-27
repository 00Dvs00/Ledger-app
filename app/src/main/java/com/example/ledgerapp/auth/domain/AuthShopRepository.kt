package com.example.ledgerapp.auth.domain

import com.example.ledgerapp.auth.model.AuthSession
import kotlinx.coroutines.flow.Flow

interface AuthShopRepository {
    val sessionFlow: Flow<AuthSession?>
    val selectedShopIdFlow: Flow<String?>

    suspend fun signUpWithEmail(email: String, password: String): Result<AuthSession>
    suspend fun signInWithEmail(email: String, password: String): Result<AuthSession>
    suspend fun refreshSessionIfNeeded(): Result<AuthSession?>
    suspend fun signOut()

    suspend fun createShop(shopName: String): Result<String>
    suspend fun getShops(): Result<List<com.example.ledgerapp.auth.model.Shop>>
    suspend fun selectShop(shopId: String)
    suspend fun inviteMember(shopId: String, inviteeIdentifier: String): Result<Unit>
    suspend fun removeMember(shopId: String, memberUserId: String): Result<Unit>
}


