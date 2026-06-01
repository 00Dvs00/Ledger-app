package com.example.ledgerapp.domain.repository

import com.example.ledgerapp.auth.model.Customer
import com.example.ledgerapp.auth.model.CustomerWithBalance
import kotlinx.coroutines.flow.Flow

interface CustomerRepository {
    fun getCustomers(shopId: String): Flow<List<Customer>>
    fun getCustomersWithBalance(shopId: String): Flow<List<CustomerWithBalance>>
    fun getCustomer(customerId: String): Flow<Customer?>
    fun searchCustomers(shopId: String, query: String): Flow<List<CustomerWithBalance>>
    suspend fun createCustomer(customer: Customer): Result<Unit>
    suspend fun updateCustomer(customer: Customer): Result<Unit>
}
