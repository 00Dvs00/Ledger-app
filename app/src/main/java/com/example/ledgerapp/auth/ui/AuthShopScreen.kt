package com.example.ledgerapp.auth.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AuthShopRoute(
    viewModel: AuthShopViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    
    when {
        state.session == null -> {
            AuthScreen(
                state = state,
                onEmailChange = viewModel::onEmailChange,
                onPasswordChange = viewModel::onPasswordChange,
                onToggleMode = viewModel::toggleSignUpMode,
                onAction = {
                    if (state.isSigningUp) viewModel.signUpWithEmail() else viewModel.signInWithEmail()
                }
            )
        }
        state.needsSetup -> {
            SetupScreen(
                state = state,
                onShopNameChange = viewModel::onShopNameChange,
                onCreateShop = viewModel::createShop,
                onSignOut = viewModel::signOut
            )
        }
        else -> {
            DashboardScreen(
                state = state,
                onSignOut = viewModel::signOut
            )
        }
    }
}
