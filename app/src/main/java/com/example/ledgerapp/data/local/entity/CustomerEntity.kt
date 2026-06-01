package com.example.ledgerapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val shopId: String,
    val firstName: String,
    val lastName: String,
    val reference: String?,
    val status: String,
    val mergedIntoCustomerId: String?,
    val settledAt: String?,
    val archivedAt: String?,
    val createdBy: String,
    val updatedBy: String?,
    val createdAt: String,
    val updatedAt: String
)
