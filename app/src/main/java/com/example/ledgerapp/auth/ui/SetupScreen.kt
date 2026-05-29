package com.example.ledgerapp.auth.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SetupScreen(
    state: AuthShopUiState,
    onShopNameChange: (String) -> Unit,
    onCreateShop: () -> Unit,
    onSignOut: () -> Unit,
    onToggleJoinShop: () -> Unit = {},
    onShopIdToJoinChange: (String) -> Unit = {},
    onJoinShop: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Home,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(24.dp))
        
        if (!state.showJoinShopOption) {
            // Create Shop Mode
            Text(
                text = "Set Up Your Shop",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Welcome! Let's get your ledger started. Please enter your shop details.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            OutlinedTextField(
                value = state.shopName,
                onValueChange = onShopNameChange,
                label = { Text("Shop Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("e.g. Divyesh's General Store") }
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            if (state.isLoading) {
                CircularProgressIndicator()
            } else {
                Button(
                    onClick = onCreateShop,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    enabled = state.shopName.isNotBlank()
                ) {
                    Text("Create New Shop")
                }
                
                TextButton(onClick = onToggleJoinShop) {
                    Text("Already have an invite? Join existing shop")
                }
                
                TextButton(onClick = onSignOut) {
                    Text("Sign out")
                }
            }
        } else {
            // Join Existing Shop Mode
            Text(
                text = "Join Existing Shop",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Enter the Shop ID provided by the shop owner.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            OutlinedTextField(
                value = state.shopIdToJoin,
                onValueChange = onShopIdToJoinChange,
                label = { Text("Shop ID") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("e.g. 550e8400-e29b-41d4-a716-446655440000") }
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            if (state.isLoading) {
                CircularProgressIndicator()
            } else {
                Button(
                    onClick = onJoinShop,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    enabled = state.shopIdToJoin.isNotBlank()
                ) {
                    Text("Join Shop")
                }
                
                TextButton(onClick = onToggleJoinShop) {
                    Text("Back to Create Shop")
                }
                
                TextButton(onClick = onSignOut) {
                    Text("Sign out")
                }
            }
        }

        state.message?.let {
            Text(
                text = it,
                color = if (it.contains("success", ignoreCase = true)) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
                modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
