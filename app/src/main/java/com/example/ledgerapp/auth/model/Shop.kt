package com.example.ledgerapp.auth.model

import kotlinx.serialization.Serializable

@Serializable
data class Shop(
    val id: String, // Reverted from Long to String
    val name: String,
    val ownerUserId: String? = null,
    val createdAt: String? = null
)
