package com.example.ledgerapp.di

import android.content.Context
import androidx.room.Room
import com.example.ledgerapp.data.local.LedgerDatabase
import com.example.ledgerapp.data.local.dao.CustomerDao
import com.example.ledgerapp.data.local.dao.ShopDao
import com.example.ledgerapp.data.local.dao.SyncDao
import com.example.ledgerapp.data.local.dao.AuditLogDao
import com.example.ledgerapp.data.local.dao.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LedgerDatabase {
        return Room.databaseBuilder(
            context,
            LedgerDatabase::class.java,
            "ledger_db"
        ).fallbackToDestructiveMigration() // For development; change for production (3.8)
        .build()
    }

    @Provides
    fun provideShopDao(database: LedgerDatabase): ShopDao = database.shopDao()

    @Provides
    fun provideCustomerDao(database: LedgerDatabase): CustomerDao = database.customerDao()

    @Provides
    fun provideTransactionDao(database: LedgerDatabase): TransactionDao = database.transactionDao()

    @Provides
    fun provideSyncDao(database: LedgerDatabase): SyncDao = database.syncDao()

    @Provides
    fun provideAuditLogDao(database: LedgerDatabase): AuditLogDao = database.auditLogDao()
}
