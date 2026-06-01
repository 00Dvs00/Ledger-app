package com.example.ledgerapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val shopId: String,
    val actorUserId: String,
    val actionType: String,
    val entityType: String,
    val entityId: String,
    val metadata: String?, // Store JSON as String
    val createdAt: String
)
