package com.example.ledgerapp.di

import com.example.ledgerapp.data.repository.CustomerRepositoryImpl
import com.example.ledgerapp.data.repository.TransactionRepositoryImpl
import com.example.ledgerapp.domain.repository.CustomerRepository
import com.example.ledgerapp.domain.repository.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindCustomerRepository(
        customerRepositoryImpl: CustomerRepositoryImpl
    ): CustomerRepository

    @Binds
    @Singleton
    abstract fun bindTransactionRepository(
        transactionRepositoryImpl: TransactionRepositoryImpl
    ): TransactionRepository
}
