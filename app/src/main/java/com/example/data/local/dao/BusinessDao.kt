package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.BusinessEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BusinessDao {
    @Query("SELECT * FROM businesses WHERE id = 1 LIMIT 1")
    fun observeBusiness(): Flow<BusinessEntity?>

    @Query("SELECT * FROM businesses WHERE id = 1 LIMIT 1")
    suspend fun getBusiness(): BusinessEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBusiness(business: BusinessEntity)

    @Query("UPDATE businesses SET pinSalt = :salt, pinHash = :hash, pinEnabled = :enabled, updatedAt = :updatedAt WHERE id = 1")
    suspend fun updatePin(salt: String, hash: String, enabled: Boolean, updatedAt: Long)

    @Query("UPDATE businesses SET currencySymbol = :symbol, currencyCode = :code, updatedAt = :updatedAt WHERE id = 1")
    suspend fun updateCurrency(symbol: String, code: String, updatedAt: Long)

    @Query("DELETE FROM businesses")
    suspend fun deleteAll()
}
