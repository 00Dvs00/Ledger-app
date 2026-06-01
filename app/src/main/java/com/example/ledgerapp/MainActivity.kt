package com.example.ledgerapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.ledgerapp.auth.ui.AuthShopRoute
import com.example.ledgerapp.sync.SyncManager
import com.example.ledgerapp.ui.theme.LedgerAppTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var syncManager: SyncManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        syncManager.startPeriodicSync()

        setContent {
            LedgerAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { _ ->
                    AuthShopRoute()
                }
            }
        }
    }
}
