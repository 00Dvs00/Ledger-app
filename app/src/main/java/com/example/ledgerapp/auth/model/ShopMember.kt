package com.example.ledgerapp.auth.model

import kotlinx.serialization.Serializable

@Serializable
data class ShopMember(
    val id: String,
    val shopId: String,
    val userId: String,
    val role: String, // 'owner' or 'member'
    val email: String? = null,
    val displayName: String? = null,
    val membershipStatus: String = "active", // 'active', 'inactive', or 'removed'
    val addedBy: String? = null,
    val joinedAt: String? = null,
    val removedAt: String? = null
)
