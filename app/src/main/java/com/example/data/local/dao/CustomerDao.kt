package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY outstandingDebtKobo DESC, name ASC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE outstandingDebtKobo > 0 ORDER BY outstandingDebtKobo DESC, name ASC")
    fun observeDebtors(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :customerId LIMIT 1")
    fun observeCustomerById(customerId: Long): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE id = :customerId LIMIT 1")
    suspend fun getById(customerId: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomersSnapshot(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query(
        """
        UPDATE customers
        SET outstandingDebtKobo = outstandingDebtKobo + :deltaKobo, updatedAt = :updatedAt
        WHERE id = :customerId
        """
    )
    suspend fun incrementDebt(customerId: Long, deltaKobo: Long, updatedAt: Long): Int

    @Query(
        """
        UPDATE customers
        SET outstandingDebtKobo = outstandingDebtKobo - :amountKobo, updatedAt = :updatedAt
        WHERE id = :customerId AND outstandingDebtKobo >= :amountKobo
        """
    )
    suspend fun decrementDebtSafely(customerId: Long, amountKobo: Long, updatedAt: Long): Int

    @Query("SELECT * FROM payments WHERE idempotencyKey = :key LIMIT 1")
    suspend fun findPaymentByIdempotencyKey(key: String): PaymentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentsSnapshot(payments: List<PaymentEntity>)

    @Query("SELECT * FROM payments WHERE customerId = :customerId ORDER BY paidAt DESC, id DESC")
    fun observePaymentsForCustomer(customerId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY paidAt DESC, id DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT COUNT(*) FROM sales WHERE customerId = :customerId")
    suspend fun countSalesForCustomer(customerId: Long): Int

    @Query("DELETE FROM customers WHERE id = :customerId")
    suspend fun deleteCustomerById(customerId: Long)

    @Query("SELECT * FROM customers ORDER BY id ASC")
    suspend fun getAllCustomersSnapshot(): List<CustomerEntity>

    @Query("SELECT * FROM payments ORDER BY id ASC")
    suspend fun getAllPaymentsSnapshot(): List<PaymentEntity>

    @Query("SELECT * FROM customers WHERE outstandingDebtKobo > 0 ORDER BY outstandingDebtKobo DESC")
    suspend fun getDebtorsSnapshot(): List<CustomerEntity>

    @Query("DELETE FROM payments")
    suspend fun deleteAllPayments()

    @Query("DELETE FROM customers")
    suspend fun deleteAllCustomers()
}
