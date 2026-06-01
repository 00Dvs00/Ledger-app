package com.example.ledgerapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_operations")
data class SyncOperationEntity(
    @PrimaryKey val id: String,
    val deviceId: String,
    val shopId: String,
    val entityType: String,
    val entityId: String,
    val operationType: String,
    val payload: String, // Store JSON as String
    val operationStatus: String,
    val retryCount: Int,
    val version: Int,
    val createdAt: String,
    val syncedAt: String?
)
