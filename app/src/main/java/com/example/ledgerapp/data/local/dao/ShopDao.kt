package com.example.ledgerapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.ledgerapp.data.local.entity.ShopEntity
import com.example.ledgerapp.data.local.entity.ShopMemberEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShopDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShop(shop: ShopEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShopMembers(members: List<ShopMemberEntity>)

    @Query("SELECT * FROM shops WHERE id = :shopId")
    fun getShopById(shopId: String): Flow<ShopEntity?>

    @Query("SELECT * FROM shops")
    fun getAllShops(): Flow<List<ShopEntity>>

    @Query("SELECT * FROM shop_members WHERE shopId = :shopId")
    fun getShopMembers(shopId: String): Flow<List<ShopMemberEntity>>
}
