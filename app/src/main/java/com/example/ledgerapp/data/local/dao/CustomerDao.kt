package com.example.ledgerapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.ledgerapp.data.local.entity.CustomerEntity
import kotlinx.coroutines.flow.Flow

data class CustomerWithBalanceEntity(
    @androidx.room.Embedded val customer: CustomerEntity,
    val balance: Double
)

@Dao
interface CustomerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Query("SELECT * FROM customers WHERE shopId = :shopId")
    fun getCustomersByShop(shopId: String): Flow<List<CustomerEntity>>

    @Query("DELETE FROM customers WHERE shopId = :shopId")
    suspend fun deleteCustomersByShop(shopId: String)
    @Query("""
        SELECT customers.*, 
            COALESCE(SUM(CASE WHEN transactions.type = 'debt' AND transactions.isVoided = 0 THEN transactions.amount ELSE 0 END), 0) - 
            COALESCE(SUM(CASE WHEN transactions.type = 'payment' AND transactions.isVoided = 0 THEN transactions.amount ELSE 0 END), 0) as balance
        FROM customers 
        LEFT JOIN transactions ON customers.id = transactions.customerId
        WHERE customers.shopId = :shopId
        GROUP BY customers.id
    """)
    fun getCustomersWithBalanceByShop(shopId: String): Flow<List<CustomerWithBalanceEntity>>

    @Query("SELECT * FROM customers WHERE id = :customerId")
    fun getCustomerById(customerId: String): Flow<CustomerEntity?>

    @Query("""
        SELECT customers.*, 
            COALESCE(SUM(CASE WHEN transactions.type = 'debt' AND transactions.isVoided = 0 THEN transactions.amount ELSE 0 END), 0) - 
            COALESCE(SUM(CASE WHEN transactions.type = 'payment' AND transactions.isVoided = 0 THEN transactions.amount ELSE 0 END), 0) as balance
        FROM customers 
        LEFT JOIN transactions ON customers.id = transactions.customerId
        WHERE customers.shopId = :shopId 
        AND (firstName || ' ' || lastName LIKE '%' || :query || '%' 
             OR firstName LIKE :query || '%' 
             OR lastName LIKE :query || '%' 
             OR reference LIKE '%' || :query || '%')
        GROUP BY customers.id
    """)
    fun searchCustomersWithBalance(shopId: String, query: String): Flow<List<CustomerWithBalanceEntity>>
}
