package com.example.ledgerapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shop_members")
data class ShopMemberEntity(
    @PrimaryKey val id: String,
    val shopId: String,
    val userId: String,
    val email: String?,
    val role: String,
    @androidx.room.ColumnInfo(name = "display_name") val displayName: String?,
    val membershipStatus: String,
    val addedBy: String?,
    val joinedAt: String,
    val removedAt: String?
)
