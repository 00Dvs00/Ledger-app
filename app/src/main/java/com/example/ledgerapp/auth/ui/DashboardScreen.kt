package com.example.ledgerapp.auth.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: AuthShopUiState,
    onInviteeEmailChange: (String) -> Unit,
    onSignOut: () -> Unit,
    onRefresh: () -> Unit,
    onTabChange: (Int) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Ledger App")
                        state.session?.email?.let {
                            Text(
                                text = "Logged in as: $it",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.currentTab == 0,
                    onClick = { onTabChange(0) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = state.currentTab == 1,
                    onClick = { onTabChange(1) },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Customers") },
                    label = { Text("Customers") }
                )
                NavigationBarItem(
                    selected = state.currentTab == 2,
                    onClick = { onTabChange(2) },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Shop") },
                    label = { Text("Shop") }
                )
            }
        }
    ) { padding ->
        when (state.currentTab) {
            0 -> HomeContent(state, padding)
            1 -> CustomersContent(state, padding)
            2 -> ShopTabContent(state, padding, onInviteeEmailChange)
        }
    }
}

@Composable
fun HomeContent(state: AuthShopUiState, padding: PaddingValues) {
    Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Welcome to Ledger App",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            state.currentShop?.let {
                Text(text = it.name, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("Select a tab below to manage your ledger.")
        }
    }
}

@Composable
fun CustomersContent(state: AuthShopUiState, padding: PaddingValues) {
    Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        Text("Customers List Coming Soon")
    }
}

@Composable
fun ShopTabContent(
    state: AuthShopUiState, 
    padding: PaddingValues,
    onInviteeEmailChange: (String) -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        state.currentShop?.let { shop ->
            item {
                Text(
                    text = "Shop Dashboard",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Dashboard Statistics (Moved here)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StatCard(
                        label = "Balance",
                        value = "₹${"%.2f".format(state.totalBalance)}",
                        containerColor = if (state.totalBalance >= 0) 
                            MaterialTheme.colorScheme.tertiaryContainer 
                        else 
                            MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        label = "Customers",
                        value = state.customerCount.toString(),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StatCard(
                        label = "Total Debt",
                        value = "₹${"%.2f".format(state.totalDebt)}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        label = "Total Paid",
                        value = "₹${"%.2f".format(state.totalPayment)}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Recent Transactions (Moved here)
            if (state.recentTransactions.isNotEmpty()) {
                item {
                    Text("Recent Transactions", style = MaterialTheme.typography.titleMedium)
                }
                items(state.recentTransactions) { transaction ->
                    TransactionItem(transaction = transaction)
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(text = "Management", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Home, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Shop Details", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        DetailRow(label = "Shop Name:", value = shop.name)
                        DetailRow(label = "Shop ID:", value = shop.id)
                        DetailRow(label = "Your Role:", value = state.currentUserRole ?: "owner")
                    }
                }
            }
            
            // Member Management (Visible to Owners)
            if (state.currentUserRole == "owner") {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Invite Team Member", style = MaterialTheme.typography.titleMedium)
                            Text("Send an invitation email from your account.", style = MaterialTheme.typography.bodySmall)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = state.inviteeIdentifier,
                                    onValueChange = onInviteeEmailChange,
                                    label = { Text("Invitee Email Address") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { 
                                        sendInvitationEmail(
                                            context = context,
                                            toEmail = state.inviteeIdentifier,
                                            shopName = shop.name,
                                            shopId = shop.id
                                        )
                                    },
                                    enabled = state.inviteeIdentifier.isNotBlank()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }
        }
        
        if (state.members.isNotEmpty()) {
            item {
                Text("Team Members", style = MaterialTheme.typography.titleMedium)
            }
            items(state.members) { member ->
                MemberItem(member = member)
            }
        }
    }
}

private fun sendInvitationEmail(context: Context, toEmail: String, shopName: String, shopId: String) {
    if (toEmail.isBlank()) {
        return
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "message/rfc822"
        putExtra(Intent.EXTRA_EMAIL, arrayOf(toEmail))
        putExtra(Intent.EXTRA_SUBJECT, "Join my shop on Ledger App: $shopName")
        putExtra(Intent.EXTRA_TEXT, """
            Hi,
            
            I'm inviting you to join my shop "$shopName" on the Ledger App.
            
            You can use this Shop ID to access the records:
            $shopId
            
            Steps to join:
            1. Download and install the Ledger App
            2. Sign in with your email address
            3. Choose "Join Existing Shop" and enter the Shop ID: $shopId
            4. You'll get access to all shared records immediately!
            
            Let's collaborate and manage the ledger together.
        """.trimIndent())
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Send Invitation Email"))
    } catch (e: Exception) {
        android.util.Log.e("SendEmail", "Error sending email", e)
    }
}

@Composable
fun StatCard(label: String, value: String, containerColor: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TransactionItem(transaction: com.example.ledgerapp.auth.model.Transaction) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val color = if (transaction.type == "debt") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            val prefix = if (transaction.type == "debt") "+" else "-"
            
            Column(modifier = Modifier.weight(1f)) {
                Text(text = transaction.note ?: "No note", fontWeight = FontWeight.Medium)
                Text(text = transaction.createdAt?.take(10) ?: "", style = MaterialTheme.typography.labelSmall)
            }
            Text(
                text = "$prefix ₹${transaction.amount}",
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun MemberItem(member: com.example.ledgerapp.auth.model.ShopMember) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = member.email ?: member.userId, fontWeight = FontWeight.Medium)
                Text(text = member.role.uppercase(), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
        Text(value, fontWeight = FontWeight.Medium)
    }
}
