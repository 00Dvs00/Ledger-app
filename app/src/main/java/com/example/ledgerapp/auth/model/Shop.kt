package com.example.ledgerapp.auth.model

import kotlinx.serialization.Serializable

@Serializable
data class Shop(
    val id: String,
    val name: String,
    val ownerUserId: String? = null,
    val status: String = "active", // 'active' or 'inactive'
    val createdAt: String? = null,
    val updatedAt: String? = null
)
