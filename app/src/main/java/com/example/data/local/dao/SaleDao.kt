package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.example.data.local.entity.SaleEntity
import com.example.data.local.entity.SaleItemEntity
import kotlinx.coroutines.flow.Flow

data class SaleWithItems(
    @Embedded val sale: SaleEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "saleId"
    )
    val items: List<SaleItemEntity>
)

@Dao
interface SaleDao {
    @Transaction
    @Query("SELECT * FROM sales ORDER BY soldAt DESC, id DESC")
    fun observeAllSalesWithItems(): Flow<List<SaleWithItems>>

    @Transaction
    @Query("SELECT * FROM sales ORDER BY soldAt DESC, id DESC LIMIT :limit")
    fun observeRecentSalesWithItems(limit: Int): Flow<List<SaleWithItems>>

    @Transaction
    @Query("SELECT * FROM sales WHERE id = :saleId LIMIT 1")
    fun observeSaleWithItems(saleId: Long): Flow<SaleWithItems?>

    @Transaction
    @Query("SELECT * FROM sales WHERE customerId = :customerId ORDER BY soldAt DESC, id DESC")
    fun observeCustomerSalesWithItems(customerId: Long): Flow<List<SaleWithItems>>

    @Query("SELECT * FROM sales WHERE soldAt BETWEEN :startMillis AND :endMillis ORDER BY soldAt DESC")
    fun observeSalesInRange(startMillis: Long, endMillis: Long): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE idempotencyKey = :key LIMIT 1")
    suspend fun findByIdempotencyKey(key: String): SaleEntity?

    @Query("SELECT COUNT(*) FROM sales WHERE receiptNumber LIKE :prefix || '%'")
    suspend fun countReceiptsWithPrefix(prefix: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSale(sale: SaleEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesSnapshot(sales: List<SaleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItemsSnapshot(items: List<SaleItemEntity>)

    @Query("SELECT * FROM sales ORDER BY id ASC")
    suspend fun getAllSalesSnapshot(): List<SaleEntity>

    @Query("SELECT * FROM sale_items ORDER BY id ASC")
    suspend fun getAllSaleItemsSnapshot(): List<SaleItemEntity>

    @Query("DELETE FROM sale_items")
    suspend fun deleteAllSaleItems()

    @Query("DELETE FROM sales")
    suspend fun deleteAllSales()
}
