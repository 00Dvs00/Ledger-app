package com.example.ledgerapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val shopId: String,
    val customerId: String,
    val type: String,
    val amount: Double,
    val note: String?,
    val parentTransactionId: String?,
    val createdBy: String,
    val updatedBy: String?,
    val version: Int,
    val isVoided: Boolean,
    val createdAt: String,
    val updatedAt: String
)
