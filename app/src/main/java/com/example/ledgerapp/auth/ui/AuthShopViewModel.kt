package com.example.ledgerapp.auth.ui

import androidx.lifecycle.viewModelScope
import com.example.ledgerapp.auth.domain.AuthShopRepository
import com.example.ledgerapp.auth.model.AuthSession
import com.example.ledgerapp.ui.base.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AuthShopViewModel @Inject constructor(
    private val repository: AuthShopRepository
) : BaseViewModel<AuthShopUiState>(AuthShopUiState()) {

    init {
        viewModelScope.launch {
            repository.sessionFlow.collect { session: AuthSession? ->
                _uiState.update { it.copy(session = session) }
                if (session != null) {
                    checkUserShops()
                }
            }
        }
    }

    private fun checkUserShops() {
        viewModelScope.launch {
            runWithLoading {
                repository.getShops().fold(
                    onSuccess = { shops ->
                        if (shops.isEmpty()) {
                            _uiState.update { it.copy(needsSetup = true, shops = emptyList(), currentShop = null) }
                        } else {
                            val selectedShop = shops.first()
                            repository.selectShop(selectedShop.id)
                            _uiState.update { 
                                it.copy(
                                    needsSetup = false, 
                                    shops = shops, 
                                    currentShop = selectedShop,
                                    message = "Welcome to ${selectedShop.name}"
                                ) 
                            }
                        }
                    },
                    onFailure = { t ->
                        _uiState.update { it.copy(message = "Shop lookup failed: ${t.localizedMessage}") }
                    }
                )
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

    fun onShopIdChange(value: String) {
        _uiState.update { it.copy(shopId = value, message = null) }
    }

    fun onInviteeIdentifierChange(value: String) {
        _uiState.update { it.copy(inviteeIdentifier = value, message = null) }
    }

    fun onMemberUserIdToRemoveChange(value: String) {
        _uiState.update { it.copy(memberUserIdToRemove = value, message = null) }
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
                        _uiState.update { state -> state.copy(message = "Account created. Please check email or sign in.", isSigningUp = false) } 
                    },
                    onFailure = { _uiState.update { state -> state.copy(message = it.message ?: "Sign up failed") } }
                )
            }
        }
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

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _uiState.update { 
                it.copy(
                    session = null, 
                    message = "Signed out", 
                    needsSetup = false, 
                    currentShop = null,
                    shops = emptyList()
                ) 
            }
        }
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
