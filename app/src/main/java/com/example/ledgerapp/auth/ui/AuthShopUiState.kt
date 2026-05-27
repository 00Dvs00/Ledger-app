package com.example.ledgerapp.auth.ui

import com.example.ledgerapp.auth.model.AuthSession

data class AuthShopUiState(
    val isLoading: Boolean = false,
    val session: AuthSession? = null,
    val email: String = "",
    val password: String = "",
    val isSigningUp: Boolean = false,
    val shopName: String = "",
    val shopId: String = "", // Keep this as String for the text field
    val inviteeIdentifier: String = "",
    val memberUserIdToRemove: String = "",
    val message: String? = null,
    val needsSetup: Boolean = false,
    val shops: List<com.example.ledgerapp.auth.model.Shop> = emptyList(),
    val currentShop: com.example.ledgerapp.auth.model.Shop? = null
)


