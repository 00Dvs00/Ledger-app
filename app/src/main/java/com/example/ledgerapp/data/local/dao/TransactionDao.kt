package com.example.ledgerapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.ledgerapp.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

data class TransactionWithCustomer(
    @androidx.room.Embedded val transaction: TransactionEntity,
    val firstName: String,
    val lastName: String,
    val creatorName: String?
)

data class TransactionWithCreator(
    @androidx.room.Embedded val transaction: TransactionEntity,
    val creatorName: String?
)

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Query("""
        SELECT transactions.*, COALESCE(shop_members.display_name, shop_members.email) as creatorName
        FROM transactions 
        LEFT JOIN shop_members ON transactions.createdBy = shop_members.userId AND transactions.shopId = shop_members.shopId
        WHERE transactions.customerId = :customerId 
        ORDER BY transactions.createdAt DESC
    """)
    fun getTransactionsWithCreatorByCustomer(customerId: String): Flow<List<TransactionWithCreator>>

    @Query("SELECT * FROM transactions WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun getTransactionsByCustomer(customerId: String): Flow<List<TransactionEntity>>

    @Query("""
        SELECT transactions.*, customers.firstName, customers.lastName, COALESCE(shop_members.display_name, shop_members.email) as creatorName
        FROM transactions 
        JOIN customers ON transactions.customerId = customers.id 
        LEFT JOIN shop_members ON transactions.createdBy = shop_members.userId AND transactions.shopId = shop_members.shopId
        WHERE transactions.shopId = :shopId 
        ORDER BY transactions.createdAt DESC
    """)
    fun getTransactionsWithCustomerByShop(shopId: String): Flow<List<TransactionWithCustomer>>

    @Query("SELECT * FROM transactions WHERE shopId = :shopId ORDER BY createdAt DESC")
    fun getTransactionsByShop(shopId: String): Flow<List<TransactionEntity>>

    @Query("DELETE FROM transactions WHERE shopId = :shopId")
    suspend fun deleteTransactionsByShop(shopId: String)

    @Query("""
        SELECT 
            SUM(CASE WHEN type = 'debt' THEN amount ELSE 0 END) - 
            SUM(CASE WHEN type = 'payment' THEN amount ELSE 0 END) 
        FROM transactions 
        WHERE customerId = :customerId AND isVoided = 0
    """)
    fun getCustomerBalance(customerId: String): Flow<Double?>
}
