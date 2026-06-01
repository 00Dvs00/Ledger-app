package com.example.ledgerapp.customer.ui

import com.example.ledgerapp.auth.model.Customer
import com.example.ledgerapp.auth.model.CustomerWithBalance

data class CustomerUiState(
    val isLoading: Boolean = false,
    val customers: List<CustomerWithBalance> = emptyList(),
    val searchQuery: String = "",
    val showCreateDialog: Boolean = false,
    val firstName: String = "",
    val lastName: String = "",
    val reference: String = "",
    val initialAmount: String = "",
    val errorMessage: String? = null,
    val duplicateWarning: String? = null,
    val selectedCustomer: com.example.ledgerapp.auth.model.Customer? = null
)
