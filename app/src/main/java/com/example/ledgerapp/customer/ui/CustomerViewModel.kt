package com.example.ledgerapp.customer.ui

import androidx.lifecycle.viewModelScope
import com.example.ledgerapp.auth.domain.AuthShopRepository
import com.example.ledgerapp.auth.model.Customer
import com.example.ledgerapp.auth.model.Transaction
import com.example.ledgerapp.domain.repository.CustomerRepository
import com.example.ledgerapp.domain.repository.TransactionRepository
import com.example.ledgerapp.ui.base.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class CustomerViewModel @Inject constructor(
    private val customerRepository: CustomerRepository,
    private val transactionRepository: TransactionRepository,
    private val authShopRepository: AuthShopRepository
) : BaseViewModel<CustomerUiState>(CustomerUiState()) {

    private val _searchQuery = MutableStateFlow("")

    init {
        // Live search with debounce and normalization (4.3, 4.4)
        viewModelScope.launch {
            combine(
                authShopRepository.selectedShopIdFlow.filterNotNull(),
                _searchQuery.debounce(300).distinctUntilChanged()
            ) { shopId, query ->
                Pair(shopId, query)
            }.collectLatest { (shopId, query) ->
                val normalizedQuery = query.trim().lowercase(Locale.getDefault()).replace("\\s+".toRegex(), " ")
                if (normalizedQuery.isEmpty()) {
                    loadAllCustomers(shopId)
                } else {
                    searchCustomers(shopId, normalizedQuery)
                }
            }
        }
    }

    private fun loadAllCustomers(shopId: String) {
        viewModelScope.launch {
            customerRepository.getCustomersWithBalance(shopId).collect { customers ->
                _uiState.update { it.copy(customers = customers, isLoading = false) }
            }
        }
    }

    private fun searchCustomers(shopId: String, query: String) {
        viewModelScope.launch {
            customerRepository.searchCustomers(shopId, query).collect { customers ->
                _uiState.update { it.copy(customers = customers, isLoading = false) }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleCreateDialog(show: Boolean) {
        _uiState.update { it.copy(showCreateDialog = show, errorMessage = null, duplicateWarning = null) }
    }

    fun onFirstNameChange(name: String) {
        _uiState.update { it.copy(firstName = name) }
    }

    fun onLastNameChange(name: String) {
        _uiState.update { it.copy(lastName = name) }
    }

    fun onReferenceChange(ref: String) {
        _uiState.update { it.copy(reference = ref) }
    }

    fun onInitialAmountChange(amount: String) {
        if (amount.isEmpty() || amount.toDoubleOrNull() != null) {
            _uiState.update { it.copy(initialAmount = amount) }
        }
    }

    fun selectCustomer(customer: Customer?) {
        _uiState.update { it.copy(selectedCustomer = customer) }
    }

    fun archiveCustomer() {
        val customer = uiState.value.selectedCustomer ?: return
        viewModelScope.launch {
            val updated = customer.copy(status = "archived", updatedAt = System.currentTimeMillis().toString())
            customerRepository.updateCustomer(updated).onSuccess {
                _uiState.update { it.copy(selectedCustomer = updated) }
            }
        }
    }

    fun createCustomer() {
        val state = uiState.value
        val firstName = state.firstName.trim()
        val lastName = state.lastName.trim()
        val initialAmount = state.initialAmount.toDoubleOrNull() ?: 0.0

        if (firstName.isEmpty() || lastName.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "First and last names are required") }
            return
        }

        viewModelScope.launch {
            val shopId = authShopRepository.selectedShopIdFlow.first() ?: return@launch
            val session = authShopRepository.sessionFlow.first() ?: return@launch

            // Check for similar names (4.5)
            val isDuplicate = state.customers.any { 
                it.customer.firstName.equals(firstName, ignoreCase = true) && 
                it.customer.lastName.equals(lastName, ignoreCase = true)
            }

            if (isDuplicate && state.duplicateWarning == null) {
                _uiState.update { it.copy(duplicateWarning = "A customer with this name already exists. Create anyway?") }
                return@launch
            }

            val customerId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis().toString()
            val newCustomer = Customer(
                id = customerId,
                shopId = shopId,
                firstName = firstName,
                lastName = lastName,
                reference = state.reference.takeIf { it.isNotBlank() },
                status = "active",
                createdBy = session.userId,
                createdAt = now,
                updatedAt = now
            )

            customerRepository.createCustomer(newCustomer).onSuccess {
                // If initial amount > 0, create an initial debt transaction
                if (initialAmount > 0) {
                    val initialTransaction = Transaction(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        customerId = customerId,
                        type = "debt",
                        amount = state.initialAmount,
                        note = "Debt",
                        createdBy = session.userId,
                        version = 1,
                        isVoided = false,
                        createdAt = now,
                        updatedAt = now
                    )
                    transactionRepository.createTransaction(initialTransaction)
                }

                toggleCreateDialog(false)
                _uiState.update { it.copy(firstName = "", lastName = "", reference = "", initialAmount = "") }
            }.onFailure { t ->
                _uiState.update { it.copy(errorMessage = "Failed to create customer: ${t.message}") }
            }
        }
    }
}
