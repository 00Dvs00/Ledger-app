package com.example.ledgerapp.transaction.ui

import com.example.ledgerapp.auth.model.Transaction

data class TransactionUiState(
    val transactions: List<Transaction> = emptyList(),
    val isLoading: Boolean = false,
    val showAddDialog: Boolean = false,
    val addType: String = "debt", // 'debt' or 'payment'
    val amount: String = "",
    val note: String = "",
    val errorMessage: String? = null,
    val balance: Double = 0.0
)
