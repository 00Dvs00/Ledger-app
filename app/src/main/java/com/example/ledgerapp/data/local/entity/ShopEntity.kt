package com.example.ledgerapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shops")
data class ShopEntity(
    @PrimaryKey val id: String,
    val name: String,
    val ownerUserId: String?,
    val status: String,
    val createdAt: String,
    val updatedAt: String
)
