package com.example.ledgerapp.transaction.ui

import com.example.ledgerapp.domain.repository.TransactionWithCreator

data class TransactionUiState(
    val transactions: List<TransactionWithCreator> = emptyList(),
    val isLoading: Boolean = false,
    val showAddDialog: Boolean = false,
    val addType: String = "debt", // 'debt' or 'payment'
    val amount: String = "",
    val note: String = "",
    val errorMessage: String? = null,
    val balance: Double = 0.0
)
