package com.example.ledgerapp.auth.model

import kotlinx.serialization.Serializable

@Serializable
data class Customer(
    val id: String,
    val shopId: String,
    val firstName: String,
    val lastName: String,
    val reference: String? = null,
    val status: String = "active", // 'active', 'settled', or 'archived'
    val mergedIntoCustomerId: String? = null,
    val settledAt: String? = null,
    val archivedAt: String? = null,
    val createdBy: String,
    val updatedBy: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
)
