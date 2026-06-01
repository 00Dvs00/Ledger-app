package com.example.ledgerapp.auth.ui

import android.util.Log
import androidx.lifecycle.viewModelScope
import com.example.ledgerapp.auth.domain.AuthShopRepository
import com.example.ledgerapp.auth.model.AuthSession
import com.example.ledgerapp.domain.repository.CustomerRepository
import com.example.ledgerapp.domain.repository.TransactionRepository
import com.example.ledgerapp.ui.base.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@HiltViewModel
class AuthShopViewModel @Inject constructor(
    private val repository: AuthShopRepository,
    private val customerRepository: CustomerRepository,
    private val transactionRepository: TransactionRepository
) : BaseViewModel<AuthShopUiState>(AuthShopUiState()) {

    init {
        viewModelScope.launch {
            repository.sessionFlow.collect { session: AuthSession? ->
                _uiState.update {
                    it.copy(
                        session = session,
                        hasResolvedShopState = session == null,
                        needsSetup = if (session == null) false else it.needsSetup,
                        currentShop = if (session == null) null else it.currentShop,
                        shops = if (session == null) emptyList() else it.shops,
                        members = if (session == null) emptyList() else it.members,
                        currentUserRole = if (session == null) null else it.currentUserRole
                    )
                }
                if (session != null) {
                    checkUserShops()
                    // If a Shop ID was provided during signup flow, attempt to join it
                    val pending = _uiState.value.shopIdToJoin
                    if (!pending.isNullOrBlank()) {
                        joinExistingShop()
                    }
                }
            }
        }

        viewModelScope.launch {
            repository.selectedShopIdFlow.filterNotNull().collectLatest { shopId ->
                fetchDashboardData(shopId)
            }
        }
    }

    private fun checkUserShops() {
        viewModelScope.launch {
            runWithLoading {
                repository.getShops().fold(
                    onSuccess = { shops ->
                        if (shops.isEmpty()) {
                            _uiState.update {
                                it.copy(
                                    needsSetup = true,
                                    shops = emptyList(),
                                    currentShop = null,
                                    currentUserRole = null,
                                    hasResolvedShopState = true
                                )
                            }
                        } else {
                            val selectedShop = shops.first()
                            repository.selectShop(selectedShop.id)
                            _uiState.update {
                                it.copy(
                                    needsSetup = false,
                                    shops = shops,
                                    currentShop = selectedShop,
                                    hasResolvedShopState = true
                                )
                            }
                            fetchMembers(selectedShop.id)
                        }
                    },
                    onFailure = { t ->
                        _uiState.update {
                            it.copy(
                                message = "Shop lookup failed: ${t.localizedMessage}",
                                needsSetup = true,
                                currentShop = null,
                                shops = emptyList(),
                                members = emptyList(),
                                currentUserRole = null,
                                hasResolvedShopState = true
                            )
                        }
                    }
                )
            }
        }
    }

    private fun fetchMembers(shopId: String) {
        viewModelScope.launch {
            repository.getShopMembers(shopId).onSuccess { members ->
                val myUserId = _uiState.value.session?.userId
                val member = members.find { it.userId == myUserId }
                var myRole = member?.role
                
                // Fallback: If not in members list but I am the owner in shops table
                if (myRole == null && _uiState.value.currentShop?.ownerUserId == myUserId) {
                    myRole = "owner"
                }
                
                Log.d("AuthShopViewModel", "My UserId: $myUserId")
                Log.d("AuthShopViewModel", "Found Role: $myRole")
                
                _uiState.update { it.copy(members = members, currentUserRole = myRole ?: "member") }
            }.onFailure { t ->
                Log.e("AuthShopViewModel", "Fetch members failed", t)
                // Stop showing "Loading..." even on error
                _uiState.update { it.copy(currentUserRole = "member", message = "Failed to fetch team details") }
            }
        }
    }

    private fun fetchDashboardData(shopId: String) {
        viewModelScope.launch {
            // Fetch customers count reactively
            customerRepository.getCustomers(shopId).collect { customers ->
                _uiState.update { it.copy(customerCount = customers.size) }
            }
        }

        viewModelScope.launch {
            // Fetch transactions reactively and calculate metrics
            transactionRepository.getTransactionsWithCustomerByShop(shopId).collect { transactions ->
                var debt = 0.0
                var payment = 0.0
                
                transactions.filter { !it.transaction.isVoided }.forEach { item ->
                    val amount = item.transaction.amount.toDoubleOrNull() ?: 0.0
                    when (item.transaction.type) {
                        "debt" -> debt += amount
                        "payment" -> payment += amount
                    }
                }
                
                _uiState.update { 
                    it.copy(
                        totalDebt = debt,
                        totalPayment = payment,
                        totalBalance = debt - payment,
                        recentTransactions = transactions.take(10)
                    )
                }
            }
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, message = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, message = null) }
    }

    fun toggleSignUpMode() {
        _uiState.update { it.copy(isSigningUp = !it.isSigningUp, message = null) }
    }

    fun onShopNameChange(value: String) {
        _uiState.update { it.copy(shopName = value, message = null) }
    }

    fun onInviteeIdentifierChange(value: String) {
        _uiState.update { it.copy(inviteeIdentifier = value, message = null) }
    }

    fun toggleJoinShopOption() {
        _uiState.update { it.copy(showJoinShopOption = !it.showJoinShopOption, shopIdToJoin = "", message = null) }
    }

    fun onShopIdToJoinChange(value: String) {
        _uiState.update { it.copy(shopIdToJoin = value, message = null) }
    }

    fun signUpWithEmail() {
        val state = uiState.value
        val email = state.email.trim()
        val password = state.password
        if (email.isEmpty() || password.isEmpty()) {
            _uiState.update { it.copy(message = "Email and password are required") }
            return
        }
        viewModelScope.launch {
            runWithLoading {
                val result = repository.signUpWithEmail(email, password)
                result.fold(
                    onSuccess = {
                        // Account created. If backend returned a session we'd be signed in; otherwise
                        // prompt the user with post-signup options (create or join shop).
                        _uiState.update { state ->
                            state.copy(
                                message = "Account created. Please check email or sign in.",
                                isSigningUp = false,
                                showPostSignUpOptions = true
                            )
                        }
                    },
                    onFailure = {
                        val msg = it.message ?: "Sign up failed"
                        if (msg.contains("Account created", ignoreCase = true)) {
                            // Backend created the account but did not return a session (email confirmation required).
                            _uiState.update { state -> state.copy(message = msg, isSigningUp = false, showPostSignUpOptions = true) }
                        } else {
                            _uiState.update { state -> state.copy(message = msg) }
                        }
                    }
                )
            }
        }
    }

    fun clearPostSignUpOptions() {
        _uiState.update { it.copy(showPostSignUpOptions = false, shopIdToJoin = "", message = null) }
    }

    fun signInWithEmail() {
        val state = uiState.value
        val email = state.email.trim()
        val password = state.password
        if (email.isEmpty() || password.isEmpty()) {
            _uiState.update { it.copy(message = "Email and password are required") }
            return
        }
        viewModelScope.launch {
            runWithLoading {
                val result = repository.signInWithEmail(email, password)
                result.fold(
                    onSuccess = { 
                        _uiState.update { state -> state.copy(message = "Signing in...") } 
                    },
                    onFailure = { _uiState.update { state -> state.copy(message = it.message ?: "Sign in failed") } }
                )
            }
        }
    }

    fun createShop() {
        val name = uiState.value.shopName.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(message = "Shop name is required") }
            return
        }
        viewModelScope.launch {
            runWithLoading {
                repository.createShop(name).fold(
                    onSuccess = {
                        checkUserShops()
                    },
                    onFailure = { t ->
                        _uiState.update { it.copy(message = "Shop creation failed: ${t.localizedMessage}") }
                    }
                )
            }
        }
    }

    fun joinExistingShop() {
        val shopId = uiState.value.shopIdToJoin.trim()
        if (shopId.isEmpty()) {
            _uiState.update { it.copy(message = "Shop ID is required") }
            return
        }
        viewModelScope.launch {
            runWithLoading {
                repository.joinShop(shopId).fold(
                    onSuccess = {
                        checkUserShops()
                        _uiState.update { it.copy(message = "Joined shop successfully!", showJoinShopOption = false, shopIdToJoin = "") }
                    },
                    onFailure = { t ->
                        _uiState.update { it.copy(message = "Join failed: ${t.localizedMessage}") }
                    }
                )
            }
        }
    }

    fun inviteMember() {
        val state = uiState.value
        val shopId = state.currentShop?.id ?: return
        val invitee = state.inviteeIdentifier.trim()
        if (invitee.isEmpty()) return
        
        viewModelScope.launch {
            runWithLoading {
                repository.inviteMember(shopId, invitee).fold(
                    onSuccess = {
                        _uiState.update { it.copy(message = "Member invited", inviteeIdentifier = "") }
                        fetchMembers(shopId)
                    },
                    onFailure = { t ->
                        _uiState.update { it.copy(message = "Invite failed: ${t.message}") }
                    }
                )
            }
        }
    }

    fun removeMember(memberUserId: String) {
        val state = uiState.value
        val shopId = state.currentShop?.id ?: return
        
        viewModelScope.launch {
            runWithLoading {
                repository.removeMember(shopId, memberUserId).fold(
                    onSuccess = {
                        _uiState.update { it.copy(message = "Member removed") }
                        fetchMembers(shopId)
                    },
                    onFailure = { t ->
                        _uiState.update { it.copy(message = "Removal failed: ${t.message}") }
                    }
                )
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _uiState.update {
                it.copy(
                    session = null,
                    message = "Signed out",
                    needsSetup = false,
                    currentShop = null,
                    shops = emptyList(),
                    members = emptyList(),
                    currentUserRole = null,
                    hasResolvedShopState = false
                )
            }
        }
    }

    fun refreshDashboard() {
        val shopId = _uiState.value.currentShop?.id ?: return
        fetchMembers(shopId)
        fetchDashboardData(shopId)
    }

    fun onTabChange(index: Int) {
        _uiState.update { it.copy(currentTab = index) }
    }

    private suspend fun runWithLoading(block: suspend () -> Unit) {
        _uiState.update { it.copy(isLoading = true) }
        try {
            block()
        } finally {
            _uiState.update { it.copy(isLoading = false) }
        }
    }
}
