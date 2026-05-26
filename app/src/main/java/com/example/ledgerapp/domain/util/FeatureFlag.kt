package com.example.ledgerapp.domain.util

enum class FeatureFlag(val defaultValue: Boolean) {
    OFFLINE_SYNC_RECOVERY(true),
    DETAILED_TRANSACTION_SHEET(false)
}

interface FeatureFlagProvider {
    fun isEnabled(flag: FeatureFlag): Boolean
}

class LocalFeatureFlagProvider : FeatureFlagProvider {
    override fun isEnabled(flag: FeatureFlag): Boolean = flag.defaultValue
}
