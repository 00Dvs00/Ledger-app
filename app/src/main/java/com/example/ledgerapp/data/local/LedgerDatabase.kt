package com.example.ledgerapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.ledgerapp.data.local.dao.CustomerDao
import com.example.ledgerapp.data.local.dao.ShopDao
import com.example.ledgerapp.data.local.dao.SyncDao
import com.example.ledgerapp.data.local.dao.TransactionDao
import com.example.ledgerapp.data.local.entity.*

@Database(
    entities = [
        ShopEntity::class,
        ShopMemberEntity::class,
        CustomerEntity::class,
        TransactionEntity::class,
        AuditLogEntity::class,
        SyncOperationEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LedgerDatabase : RoomDatabase() {
    abstract fun shopDao(): ShopDao
    abstract fun customerDao(): CustomerDao
    abstract fun transactionDao(): TransactionDao
    abstract fun syncDao(): SyncDao
    abstract fun auditLogDao(): com.example.ledgerapp.data.local.dao.AuditLogDao
}
