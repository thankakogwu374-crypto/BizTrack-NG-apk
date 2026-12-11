package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE isArchived = 0 ORDER BY name ASC")
    fun observeActiveProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY isArchived ASC, name ASC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isArchived = 0 AND stockQuantity <= lowStockThreshold ORDER BY stockQuantity ASC, name ASC")
    fun observeLowStockProducts(): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products WHERE isArchived = 0")
    fun observeActiveProductCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM products WHERE isArchived = 0 AND stockQuantity <= lowStockThreshold")
    fun observeLowStockCount(): Flow<Int>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE sku = :sku AND isArchived = 0 LIMIT 1")
    suspend fun findActiveBySku(sku: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)

    @Query(
        """
        UPDATE products
        SET stockQuantity = stockQuantity - :qty, updatedAt = :updatedAt
        WHERE id = :productId AND isArchived = 0 AND stockQuantity >= :qty
        """
    )
    suspend fun deductStockAtomically(productId: Long, qty: Int, updatedAt: Long): Int

    @Query(
        """
        UPDATE products
        SET stockQuantity = stockQuantity + :delta, updatedAt = :updatedAt
        WHERE id = :productId AND (stockQuantity + :delta) >= 0
        """
    )
    suspend fun adjustStockAtomically(productId: Long, delta: Int, updatedAt: Long): Int

    @Query(
        """
        UPDATE products
        SET stockQuantity = stockQuantity + :addedQty, purchaseCostKobo = :newCostKobo, updatedAt = :updatedAt
        WHERE id = :productId AND :addedQty > 0
        """
    )
    suspend fun restockWithCost(productId: Long, addedQty: Int, newCostKobo: Long, updatedAt: Long): Int

    @Query("SELECT COUNT(*) FROM sale_items WHERE productId = :productId")
    suspend fun countSaleItemsForProduct(productId: Long): Int

    @Query("SELECT COUNT(*) FROM stock_movements WHERE productId = :productId")
    suspend fun countMovementsForProduct(productId: Long): Int

    @Query("UPDATE products SET isArchived = 1, updatedAt = :updatedAt WHERE id = :productId")
    suspend fun archiveProduct(productId: Long, updatedAt: Long)

    @Query("UPDATE products SET isArchived = 0, updatedAt = :updatedAt WHERE id = :productId")
    suspend fun restoreProduct(productId: Long, updatedAt: Long)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProductById(productId: Long)

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE isArchived = 0 AND stockQuantity <= lowStockThreshold ORDER BY stockQuantity ASC")
    suspend fun getLowStockSnapshot(): List<ProductEntity>

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}
