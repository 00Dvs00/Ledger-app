package com.example.ledgerapp.auth.model

import kotlinx.serialization.Serializable

@Serializable
data class Transaction(
    val id: String,
    val shopId: String,
    val customerId: String,
    val type: String, // 'debt', 'payment', or 'void'
    val amount: String, // numeric as string for precision
    val note: String? = null,
    val parentTransactionId: String? = null,
    val createdBy: String,
    val updatedBy: String? = null,
    val version: Int = 1,
    val isVoided: Boolean = false,
    val createdAt: String? = null,
    val updatedAt: String? = null
)
