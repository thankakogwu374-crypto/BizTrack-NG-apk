package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class SalesSummaryTuple(
    val saleCount: Int,
    val grossSalesKobo: Long,
    val discountTotalKobo: Long,
    val netSalesKobo: Long,
    val totalCogsKobo: Long,
    val cashCollectedKobo: Long,
    val transferCollectedKobo: Long,
    val creditIssuedKobo: Long
)

data class ExpenseCategorySummaryTuple(
    val category: String,
    val totalKobo: Long,
    val count: Int
)

data class BestSellingProductTuple(
    val productId: Long,
    val productName: String,
    val totalQtySold: Int,
    val grossRevenueKobo: Long,
    val totalCogsKobo: Long
)

@Dao
interface ReportDao {
    @Query(
        """
        SELECT
            COUNT(*) AS saleCount,
            COALESCE(SUM(subtotalKobo), 0) AS grossSalesKobo,
            COALESCE(SUM(discountKobo), 0) AS discountTotalKobo,
            COALESCE(SUM(netTotalKobo), 0) AS netSalesKobo,
            COALESCE(SUM(totalCogsKobo), 0) AS totalCogsKobo,
            COALESCE(SUM(cashPaidKobo), 0) AS cashCollectedKobo,
            COALESCE(SUM(transferPaidKobo), 0) AS transferCollectedKobo,
            COALESCE(SUM(creditAmountKobo), 0) AS creditIssuedKobo
        FROM sales
        WHERE soldAt BETWEEN :startMillis AND :endMillis
        """
    )
    fun observeSalesSummary(startMillis: Long, endMillis: Long): Flow<SalesSummaryTuple>

    @Query("SELECT COALESCE(SUM(amountKobo), 0) FROM expenses WHERE incurredAt BETWEEN :startMillis AND :endMillis")
    fun observeExpenseTotal(startMillis: Long, endMillis: Long): Flow<Long>

    @Query(
        """
        SELECT category, COALESCE(SUM(amountKobo), 0) AS totalKobo, COUNT(*) AS count
        FROM expenses
        WHERE incurredAt BETWEEN :startMillis AND :endMillis
        GROUP BY category
        ORDER BY totalKobo DESC
        """
    )
    fun observeExpenseByCategory(startMillis: Long, endMillis: Long): Flow<List<ExpenseCategorySummaryTuple>>

    @Query(
        """
        SELECT
            si.productId AS productId,
            si.productNameSnapshot AS productName,
            COALESCE(SUM(si.quantity), 0) AS totalQtySold,
            COALESCE(SUM(si.lineTotalKobo), 0) AS grossRevenueKobo,
            COALESCE(SUM(si.lineCogsKobo), 0) AS totalCogsKobo
        FROM sale_items si
        INNER JOIN sales s ON s.id = si.saleId
        WHERE s.soldAt BETWEEN :startMillis AND :endMillis
        GROUP BY si.productId, si.productNameSnapshot
        ORDER BY totalQtySold DESC, grossRevenueKobo DESC
        LIMIT :limit
        """
    )
    fun observeBestSellingProducts(
        startMillis: Long,
        endMillis: Long,
        limit: Int = 10
    ): Flow<List<BestSellingProductTuple>>

    @Query("SELECT COALESCE(SUM(outstandingDebtKobo), 0) FROM customers WHERE outstandingDebtKobo > 0")
    fun observeTotalOutstandingDebt(): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountKobo), 0) FROM payments WHERE paidAt BETWEEN :startMillis AND :endMillis")
    fun observeRepaymentsTotal(startMillis: Long, endMillis: Long): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(totalCostKobo), 0)
        FROM stock_movements
        WHERE movementType = 'RESTOCK_PURCHASE' AND createdAt BETWEEN :startMillis AND :endMillis
        """
    )
    fun observeRestockPurchasesTotal(startMillis: Long, endMillis: Long): Flow<Long>
}
