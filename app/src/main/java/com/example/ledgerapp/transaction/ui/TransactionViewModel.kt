package com.example.ledgerapp.transaction.ui

import androidx.lifecycle.viewModelScope
import com.example.ledgerapp.auth.domain.AuthShopRepository
import com.example.ledgerapp.auth.model.Transaction
import com.example.ledgerapp.domain.repository.TransactionRepository
import com.example.ledgerapp.ui.base.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

@HiltViewModel
class TransactionViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val authShopRepository: AuthShopRepository
) : BaseViewModel<TransactionUiState>(TransactionUiState()) {

    fun loadTransactions(customerId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            transactionRepository.getTransactionsByCustomer(customerId).collectLatest { transactions ->
                _uiState.update { it.copy(transactions = transactions, isLoading = false) }
            }
        }
        viewModelScope.launch {
            transactionRepository.getCustomerBalance(customerId).collectLatest { balance ->
                _uiState.update { it.copy(balance = balance) }
            }
        }
    }

    fun toggleAddDialog(show: Boolean, type: String = "debt") {
        _uiState.update { it.copy(showAddDialog = show, addType = type, amount = "", note = "", errorMessage = null) }
    }

    fun onAmountChange(value: String) {
        if (value.isEmpty() || value.toDoubleOrNull() != null) {
            _uiState.update { it.copy(amount = value) }
        }
    }

    fun onNoteChange(value: String) {
        _uiState.update { it.copy(note = value) }
    }

    fun addTransaction(customerId: String) {
        val state = uiState.value
        val amountValue = state.amount.toDoubleOrNull()
        
        if (amountValue == null || amountValue <= 0) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid amount greater than zero") }
            return
        }

        viewModelScope.launch {
            val shopId = authShopRepository.selectedShopIdFlow.first() ?: return@launch
            val session = authShopRepository.sessionFlow.first() ?: return@launch

            val newTransaction = Transaction(
                id = UUID.randomUUID().toString(),
                shopId = shopId,
                customerId = customerId,
                type = state.addType,
                amount = state.amount,
                note = state.note.ifBlank { if (state.addType == "debt") "Debt" else "Payment" },
                createdBy = session.userId,
                version = 1,
                isVoided = false,
                createdAt = System.currentTimeMillis().toString(),
                updatedAt = System.currentTimeMillis().toString()
            )

            transactionRepository.createTransaction(newTransaction).onSuccess {
                toggleAddDialog(false)
            }.onFailure { t ->
                _uiState.update { it.copy(errorMessage = "Failed to add transaction: ${t.message}") }
            }
        }
    }
    
    fun voidTransaction(transactionId: String) {
        viewModelScope.launch {
            transactionRepository.voidTransaction(transactionId).onFailure { t ->
                _uiState.update { it.copy(errorMessage = "Failed to void transaction: ${t.message}") }
            }
        }
    }
}
