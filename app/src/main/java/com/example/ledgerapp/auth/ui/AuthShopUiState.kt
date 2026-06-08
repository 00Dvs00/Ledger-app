package com.example.ledgerapp.auth.ui

import com.example.ledgerapp.auth.model.AuthSession

data class AuthShopUiState(
    val isLoading: Boolean = false,
    val session: AuthSession? = null,
    val firstName: String = "",
    val lastName: String = "",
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
    val members: List<com.example.ledgerapp.auth.model.ShopMember> = emptyList(),
    val currentShop: com.example.ledgerapp.auth.model.Shop? = null,
    val currentUserRole: String? = null,
    val showJoinShopOption: Boolean = false,
    val shopIdToJoin: String = "",
    val showPostSignUpOptions: Boolean = false,
    val hasResolvedShopState: Boolean = false,
    val setupStep: Int = 0, // 0: Profile, 1: Shop Selection/Creation
    
    // Dashboard Data
    val totalBalance: Double = 0.0,
    val totalDebt: Double = 0.0,
    val totalPayment: Double = 0.0,
    val customerCount: Int = 0,
    val recentTransactions: List<com.example.ledgerapp.domain.repository.TransactionWithCustomer> = emptyList(),
    
    // Navigation
    val currentTab: Int = 0
)


