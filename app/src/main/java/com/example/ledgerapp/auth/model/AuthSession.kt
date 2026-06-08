package com.example.ledgerapp.auth.model

import kotlinx.serialization.Serializable

@Serializable
data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String? = null,
    val displayName: String? = null,
    val expiresAtEpochSeconds: Long
)
