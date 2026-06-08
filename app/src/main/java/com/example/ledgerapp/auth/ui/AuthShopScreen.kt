package com.example.ledgerapp.auth.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
                onFirstNameChange = viewModel::onFirstNameChange,
                onLastNameChange = viewModel::onLastNameChange,
                onEmailChange = viewModel::onEmailChange,
                onPasswordChange = viewModel::onPasswordChange,
                onToggleMode = viewModel::toggleSignUpMode,
                onAction = {
                    if (state.isSigningUp) viewModel.signUpWithEmail() else viewModel.signInWithEmail()
                },
                onShopIdToJoinChange = viewModel::onShopIdToJoinChange,
                onClearPostSignUpOptions = viewModel::clearPostSignUpOptions
            )
        }
        state.isLoading && !state.hasResolvedShopState -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        state.needsSetup || state.currentShop == null -> {
            SetupScreen(
                state = state,
                onFirstNameChange = viewModel::onFirstNameChange,
                onLastNameChange = viewModel::onLastNameChange,
                onNextStep = viewModel::nextSetupStep,
                onBackStep = viewModel::previousSetupStep,
                onShopNameChange = viewModel::onShopNameChange,
                onCreateShop = viewModel::createShop,
                onSignOut = viewModel::signOut,
                onToggleJoinShop = viewModel::toggleJoinShopOption,
                onShopIdToJoinChange = viewModel::onShopIdToJoinChange,
                onJoinShop = viewModel::joinExistingShop
            )
        }
        else -> {
            DashboardScreen(
                state = state,
                onInviteeEmailChange = viewModel::onInviteeIdentifierChange,
                onSignOut = viewModel::signOut,
                onRefresh = viewModel::refreshDashboard,
                onTabChange = viewModel::onTabChange,
                onDeleteShop = viewModel::deleteCurrentShop,
                onClearMessage = viewModel::clearMessage
            )
        }
    }
}
