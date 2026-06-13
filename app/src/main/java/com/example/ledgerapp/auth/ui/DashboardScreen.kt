package com.example.ledgerapp.auth.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ledgerapp.customer.ui.CustomerViewModel
import com.example.ledgerapp.customer.ui.CustomerUiState
import com.example.ledgerapp.transaction.ui.TransactionViewModel
import com.example.ledgerapp.transaction.ui.TransactionUiState
import com.example.ledgerapp.domain.repository.TransactionWithCustomer
import com.example.ledgerapp.domain.repository.TransactionWithCreator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: AuthShopUiState,
    onInviteeEmailChange: (String) -> Unit,
    onSignOut: () -> Unit,
    onRefresh: () -> Unit,
    onTabChange: (Int) -> Unit,
    onDeleteShop: () -> Unit = {},
    onClearMessage: () -> Unit = {},
    customerViewModel: CustomerViewModel = hiltViewModel(),
    transactionViewModel: TransactionViewModel = hiltViewModel()
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val customerState by customerViewModel.uiState.collectAsStateWithLifecycle()
    val transactionState by transactionViewModel.uiState.collectAsStateWithLifecycle()
    val creatorNameByUserId = remember(state.members) {
        state.members.associate { member ->
            val name = member.displayName?.trim()
            member.userId to (
                if (!name.isNullOrBlank() && !name.contains("@") && !isLikelyUuid(name)) {
                    name
                } else {
                    prettyPersonName(member.email) ?: member.email ?: member.userId
                }
            )
        }
    }
    val currentUserLabel = remember(state.firstName, state.lastName, state.session?.email) {
        val manualName = "${state.firstName} ${state.lastName}".trim()
        if (manualName.isNotBlank()) {
            manualName
        } else {
            prettyPersonName(state.session?.email) ?: state.session?.email ?: "You"
        }
    }

    // Reset selected customer and search query when switching tabs (User Request)
    androidx.compose.runtime.LaunchedEffect(state.currentTab) {
        customerViewModel.selectCustomer(null)
        customerViewModel.onSearchQueryChange("")
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(when(state.currentTab) {
                            0 -> "Ledger App"
                            1 -> "Customers"
                            else -> "Shop Dashboard"
                        })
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
        },
        floatingActionButton = {
            if (state.currentTab == 0) {
                FloatingActionButton(onClick = { customerViewModel.toggleCreateDialog(true) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Customer")
                }
            }
        }
    ) { padding ->
        // Show transient messages from ViewModel as snackbars
        val message = state.message
        androidx.compose.runtime.LaunchedEffect(message) {
            if (!message.isNullOrBlank()) {
                snackbarHostState.showSnackbar(message)
                onClearMessage()
            }
        }
        if (state.currentTab == 1 && customerState.selectedCustomer != null) {
            val selectedCustomer = customerState.selectedCustomer!!
            
            androidx.compose.runtime.LaunchedEffect(selectedCustomer.id) {
                transactionViewModel.loadTransactions(selectedCustomer.id)
            }

            CustomerProfileContent(
                customer = selectedCustomer,
                state = transactionState,
                creatorNameByUserId = creatorNameByUserId,
                currentUserId = state.session?.userId,
                currentUserLabel = currentUserLabel,
                padding = padding,
                onBack = { customerViewModel.selectCustomer(null) },
                onAddDebt = { transactionViewModel.toggleAddDialog(true, "debt") },
                onAddPayment = { transactionViewModel.toggleAddDialog(true, "payment") },
                onVoid = transactionViewModel::voidTransaction
            )

            if (transactionState.showAddDialog) {
                AddTransactionDialog(
                    state = transactionState,
                    onAmountChange = transactionViewModel::onAmountChange,
                    onDismiss = { transactionViewModel.toggleAddDialog(false) },
                    onConfirm = { transactionViewModel.addTransaction(selectedCustomer.id) }
                )
            }
        } else {
            when (state.currentTab) {
                0 -> HomeContent(state, padding)
                1 -> CustomersContent(
                    state = customerState, 
                    padding = padding,
                    onQueryChange = customerViewModel::onSearchQueryChange,
                    onCustomerClick = customerViewModel::selectCustomer
                )
                2 -> ShopTabContent(
                    state = state,
                    padding = padding,
                    onInviteeEmailChange = onInviteeEmailChange,
                    onDeleteShop = onDeleteShop
                )
            }
        }

        if (customerState.showCreateDialog) {
            ModalBottomSheet(
                onDismissRequest = { customerViewModel.toggleCreateDialog(false) },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                dragHandle = { BottomSheetDefaults.DragHandle() },
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 48.dp)
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "New Customer",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    if (customerState.duplicateWarning != null) {
                        Text(
                            text = customerState.duplicateWarning!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customerState.firstName,
                            onValueChange = customerViewModel::onFirstNameChange,
                            label = { Text("First Name *") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                autoCorrectEnabled = false,
                                imeAction = androidx.compose.ui.text.input.ImeAction.Next
                            )
                        )
                        
                        OutlinedTextField(
                            value = customerState.lastName,
                            onValueChange = customerViewModel::onLastNameChange,
                            label = { Text("Last Name *") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                autoCorrectEnabled = false,
                                imeAction = androidx.compose.ui.text.input.ImeAction.Next
                            )
                        )
                    }

                    OutlinedTextField(
                        value = customerState.initialAmount,
                        onValueChange = customerViewModel::onInitialAmountChange,
                        label = { Text("Amount") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                            autoCorrectEnabled = false,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done
                        ),
                        singleLine = true
                    )

                    if (customerState.errorMessage != null) {
                        Text(
                            text = customerState.errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Button(
                        onClick = customerViewModel::createCustomer,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            text = if (customerState.duplicateWarning != null) "Confirm Anyway" else "Create Customer",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeContent(state: AuthShopUiState, padding: PaddingValues) {
    val creatorNameByUserId = remember(state.members) {
        state.members.associate { member ->
            val name = member.displayName?.trim()
            member.userId to (
                if (!name.isNullOrBlank() && !name.contains("@") && !isLikelyUuid(name)) {
                    name
                } else {
                    prettyPersonName(member.email) ?: member.email ?: member.userId
                }
            )
        }
    }
    val currentUserLabel = remember(state.firstName, state.lastName, state.session?.email) {
        val manualName = "${state.firstName} ${state.lastName}".trim()
        if (manualName.isNotBlank()) {
            manualName
        } else {
            prettyPersonName(state.session?.email) ?: state.session?.email ?: "You"
        }
    }

    val groupedTransactions = remember(state.recentTransactions) {
        state.recentTransactions.groupBy { formatDateOnly(it.transaction.createdAt) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = "Recent Updates",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                state.currentShop?.let {
                    Text(text = it.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (state.recentTransactions.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillParentMaxHeight(0.7f), 
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No recent updates yet.")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Add customers and transactions to see them here.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            groupedTransactions.forEach { (date, transactions) ->
                item {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }
                items(transactions) { transactionItem ->
                    RecentTransactionItem(
                        item = transactionItem,
                        creatorNameByUserId = creatorNameByUserId,
                        currentUserId = state.session?.userId,
                        currentUserLabel = currentUserLabel
                    )
                }
            }
        }
    }
}

@Composable
fun CustomersContent(
    state: CustomerUiState, 
    padding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onCustomerClick: (com.example.ledgerapp.auth.model.Customer) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onQueryChange,
            label = { Text("Search Customers") },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.customers.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No customers found.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.customers) { item ->
                    CustomerItem(
                        customer = item.customer, 
                        balance = item.balance,
                        onClick = { onCustomerClick(item.customer) }
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerProfileContent(
    customer: com.example.ledgerapp.auth.model.Customer,
    state: TransactionUiState,
    creatorNameByUserId: Map<String, String>,
    currentUserId: String?,
    currentUserLabel: String,
    padding: PaddingValues,
    onBack: () -> Unit,
    onAddDebt: () -> Unit,
    onAddPayment: () -> Unit,
    onVoid: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "${customer.firstName} ${customer.lastName}",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Current Balance", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "₹${"%.2f".format(state.balance)}", 
                    fontSize = 32.sp, 
                    fontWeight = FontWeight.Bold,
                    color = if (state.balance >= 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Status: ${customer.status.uppercase()}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = onAddDebt,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Add Debt (+)")
            }
            Button(
                onClick = onAddPayment,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Add Payment (-)")
            }
        }

        Text("Transaction History", style = MaterialTheme.typography.titleMedium)
        
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.transactions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No transactions yet.")
            }
        } else {
            val groupedTransactions = remember(state.transactions) {
                state.transactions.groupBy { formatDateOnly(it.transaction.createdAt) }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                groupedTransactions.forEach { (date, transactions) ->
                    item {
                        Text(
                            text = date,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(transactions) { transactionItem ->
                        TransactionItem(
                            item = transactionItem,
                            creatorNameByUserId = creatorNameByUserId,
                            currentUserId = currentUserId,
                            currentUserLabel = currentUserLabel
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionDialog(
    state: TransactionUiState,
    onAmountChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 48.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (state.addType == "debt") "New Debt Entry" else "New Payment Entry",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = state.amount,
                onValueChange = onAmountChange,
                label = { Text("Amount (₹) *") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                    autoCorrectEnabled = false,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done
                ),
                singleLine = true
            )
            
            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.addType == "debt") 
                        MaterialTheme.colorScheme.error 
                    else 
                        MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = "Save Entry",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
fun CustomerItem(customer: com.example.ledgerapp.auth.model.Customer, balance: Double, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${customer.firstName} ${customer.lastName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "₹${"%.2f".format(balance)}",
                style = MaterialTheme.typography.titleMedium,
                color = if (balance >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
fun ShopTabContent(
    state: AuthShopUiState, 
    padding: PaddingValues,
    onInviteeEmailChange: (String) -> Unit,
    onDeleteShop: () -> Unit = {}
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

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

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete all data and members")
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

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete all data and members?") },
            text = { Text("This will permanently delete the shop, all its members, customers, and transactions. You will be logged out. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteShop()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete and Logout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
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
fun RecentTransactionItem(
    item: TransactionWithCustomer,
    creatorNameByUserId: Map<String, String>,
    currentUserId: String?,
    currentUserLabel: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val color = if (item.transaction.type == "debt") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            val prefix = if (item.transaction.type == "debt") "+" else "-"
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.customerFirstName} ${item.customerLastName}", 
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${formatTimeOnly(item.transaction.createdAt)} • By ${resolveCreatorLabel(item.transaction.createdBy, item.creatorName, creatorNameByUserId, currentUserId, currentUserLabel)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "$prefix ₹${item.transaction.amount}",
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun TransactionItem(
    item: TransactionWithCreator,
    creatorNameByUserId: Map<String, String>,
    currentUserId: String?,
    currentUserLabel: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val color = if (item.transaction.type == "debt") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            val prefix = if (item.transaction.type == "debt") "+" else "-"
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (item.transaction.type == "debt") "Debt" else "Payment",
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${formatTimeOnly(item.transaction.createdAt)} • By ${resolveCreatorLabel(item.transaction.createdBy, item.creatorName, creatorNameByUserId, currentUserId, currentUserLabel)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "$prefix ₹${item.transaction.amount}",
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatDateTime(timestamp: String?): String {
    if (timestamp.isNullOrBlank()) return ""
    return try {
        val instant = timestamp.toLongOrNull()?.let { java.time.Instant.ofEpochMilli(it) }
            ?: runCatching { java.time.OffsetDateTime.parse(timestamp).toInstant() }.getOrNull()
            ?: runCatching { java.time.Instant.parse(timestamp) }.getOrNull()
            ?: return timestamp

        val formatter = java.time.format.DateTimeFormatter.ofPattern(
            "dd MMM yyyy, h:mm a",
            java.util.Locale.ENGLISH
        )
        formatter.format(instant.atZone(java.time.ZoneId.systemDefault()))
    } catch (e: Exception) {
        timestamp.take(20)
    }
}

private fun formatTimeOnly(timestamp: String?): String {
    if (timestamp.isNullOrBlank()) return ""
    return try {
        val instant = timestamp.toLongOrNull()?.let { java.time.Instant.ofEpochMilli(it) }
            ?: runCatching { java.time.OffsetDateTime.parse(timestamp).toInstant() }.getOrNull()
            ?: runCatching { java.time.Instant.parse(timestamp) }.getOrNull()
            ?: return ""

        val formatter = java.time.format.DateTimeFormatter.ofPattern(
            "h:mm a",
            java.util.Locale.ENGLISH
        )
        formatter.format(instant.atZone(java.time.ZoneId.systemDefault()))
    } catch (e: Exception) {
        ""
    }
}

private fun formatDateOnly(timestamp: String?): String {
    if (timestamp.isNullOrBlank()) return "Unknown Date"
    return try {
        val instant = timestamp.toLongOrNull()?.let { java.time.Instant.ofEpochMilli(it) }
            ?: runCatching { java.time.OffsetDateTime.parse(timestamp).toInstant() }.getOrNull()
            ?: runCatching { java.time.Instant.parse(timestamp) }.getOrNull()
            ?: return "Unknown Date"

        val localDate = instant.atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        val today = java.time.LocalDate.now()
        val yesterday = today.minusDays(1)

        when (localDate) {
            today -> "Today"
            yesterday -> "Yesterday"
            else -> {
                val formatter = java.time.format.DateTimeFormatter.ofPattern(
                    "dd MMM yyyy",
                    java.util.Locale.ENGLISH
                )
                formatter.format(localDate)
            }
        }
    } catch (e: Exception) {
        "Unknown Date"
    }
}

private fun prettyPersonName(value: String?): String? {
    if (value.isNullOrBlank()) return null

    if (isLikelyUuid(value.trim())) return null

    val localPart = value.substringBefore('@').trim()
    val source = if (localPart.isNotBlank()) localPart else value.trim()
    val words = source
        .replace(Regex("[._-]+"), " ")
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }

    if (words.isEmpty()) return value.trim().takeIf { it.isNotBlank() }

    return words.joinToString(" ") { word ->
        word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}

private fun resolveCreatorLabel(
    createdByUserId: String?,
    joinedCreatorName: String?,
    creatorNameByUserId: Map<String, String>,
    currentUserId: String?,
    currentUserLabel: String
): String {
    // If we have a name from the database join, use it, 
    // unless it looks like an email or is just a UUID.
    val direct = joinedCreatorName?.trim()
    if (!direct.isNullOrBlank() && !direct.contains("@") && !isLikelyUuid(direct)) {
        return direct
    }

    // Try looking up in the current shop's members list
    if (!createdByUserId.isNullOrBlank()) {
        if (createdByUserId == currentUserId) return currentUserLabel
        val memberName = creatorNameByUserId[createdByUserId]
        if (!memberName.isNullOrBlank() && !memberName.contains("@") && !isLikelyUuid(memberName)) {
            return memberName
        }
        
        // Fallback to pretty version of ID/Email if available
        prettyPersonName(memberName ?: createdByUserId)?.let { return it }
    }

    return direct ?: "System"
}

private fun isLikelyUuid(value: String): Boolean {
    return Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
        .matches(value.trim())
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
                val memberLabel = member.displayName
                    ?: prettyPersonName(member.email)
                    ?: member.email
                    ?: member.userId
                Text(text = memberLabel, fontWeight = FontWeight.Medium)
                val roleLabel = if (member.role.lowercase() == "owner") "CREATOR" else member.role.uppercase()
                Text(text = roleLabel, style = MaterialTheme.typography.labelSmall)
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
