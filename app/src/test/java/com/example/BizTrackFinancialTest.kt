package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BizTrackDatabase
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.SalePaymentMode
import com.example.data.local.entity.StockMovementType
import com.example.data.repository.BackupRepository
import com.example.data.repository.BizTrackRepository
import com.example.data.repository.CartLineRequest
import com.example.security.PinHasher
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BizTrackFinancialTest {

    private lateinit var db: BizTrackDatabase
    private lateinit var repository: BizTrackRepository
    private lateinit var backupRepository: BackupRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, BizTrackDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = BizTrackRepository(db)
        backupRepository = BackupRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `currency formatter parses and formats integer kobo accurately`() {
        assertEquals(150050L, CurrencyFormatter.parseNairaToKobo("1500.50"))
        assertEquals(250000L, CurrencyFormatter.parseNairaToKobo("2,500"))
        assertEquals("₦1,500.50", CurrencyFormatter.formatKobo(150050L))
        assertEquals("-₦500.00", CurrencyFormatter.formatKobo(-50000L))
    }

    @Test
    fun `pin hasher never stores plaintext and verifies salted digest`() {
        val digest = PinHasher.hashPin("4829")
        assertNotEquals("4829", digest.hashBase64)
        assertFalse(digest.hashBase64.contains("4829"))
        assertTrue(PinHasher.verifyPin("4829", digest.saltBase64, digest.hashBase64))
        assertFalse(PinHasher.verifyPin("0000", digest.saltBase64, digest.hashBase64))
    }

    @Test
    fun `financial accounting calculates COGS, gross profit, operating profit, credit, repayments, and restocks accurately`() = runTest {
        repository.saveBusinessProfile(
            businessName = "Amina Provision Store",
            ownerName = "Amina Bello",
            phoneNumber = "08030001111",
            address = "10 Sabo Market, Kaduna",
            businessType = "Provision Store"
        )

        // Add product: Cost ₦1,000 (100_000 kobo), Sell ₦1,500 (150_000 kobo), Qty 10
        val indomieId = repository.saveProduct(
            name = "Indomie Carton",
            sku = "IND-01",
            category = "Noodles",
            purchaseCostKobo = 100_000L,
            sellingPriceKobo = 150_000L,
            stockQuantity = 10,
            lowStockThreshold = 3
        )

        // Register customer
        val customerId = repository.saveCustomer(
            name = "Tunde Musa",
            phoneNumber = "08099998888",
            notes = "Regular buyer"
        )

        // Sale 1: 2 cartons = ₦3,000 subtotal, ₦200 discount -> ₦2,800 net.
        // Split: ₦1,800 cash + ₦1,000 credit. COGS = 2 * ₦1,000 = ₦2,000.
        val saleId = repository.completeSale(
            lines = listOf(CartLineRequest(indomieId, 2)),
            discountKobo = 20_000L,
            cashPaidKobo = 180_000L,
            transferPaidKobo = 0L,
            creditAmountKobo = 100_000L,
            paymentMode = SalePaymentMode.SPLIT,
            customerId = customerId,
            notes = "Split checkout",
            idempotencyKey = "sale-key-1"
        )

        // Duplicate idempotencyKey should NOT deduct stock or add debt again
        val duplicateId = repository.completeSale(
            lines = listOf(CartLineRequest(indomieId, 2)),
            discountKobo = 20_000L,
            cashPaidKobo = 180_000L,
            transferPaidKobo = 0L,
            creditAmountKobo = 100_000L,
            paymentMode = SalePaymentMode.SPLIT,
            customerId = customerId,
            notes = "Split checkout",
            idempotencyKey = "sale-key-1"
        )
        assertEquals(saleId, duplicateId)

        // Stock should be 8
        assertEquals(8, db.productDao().getById(indomieId)?.stockQuantity)
        // Customer debt should be ₦1,000 (100_000 kobo)
        assertEquals(100_000L, db.customerDao().getById(customerId)?.outstandingDebtKobo)

        // Customer repays ₦400 (40_000 kobo)
        repository.recordCustomerRepayment(
            customerId = customerId,
            amountKobo = 40_000L,
            paymentMethod = PaymentMethod.TRANSFER,
            notes = "Part payment",
            idempotencyKey = "pay-key-1"
        )
        // Remaining debt = ₦600 (60_000 kobo)
        assertEquals(60_000L, db.customerDao().getById(customerId)?.outstandingDebtKobo)

        // Record operating expense: Electricity ₦300 (30_000 kobo)
        repository.recordExpense(
            category = ExpenseCategory.ELECTRICITY,
            amountKobo = 30_000L,
            description = "Prepaid meter token",
            paymentMethod = PaymentMethod.CASH,
            incurredAt = System.currentTimeMillis(),
            idempotencyKey = "exp-key-1"
        )

        // Record inventory restock purchase: 5 cartons @ new cost ₦1,200 (120_000 kobo) = ₦6,000.
        // Must increase inventory to 13, MUST NOT change historical sale COGS (still ₦2,000),
        // and MUST NOT be double-counted as operating expense!
        repository.recordStockPurchase(
            productId = indomieId,
            addedQuantity = 5,
            unitPurchaseCostKobo = 120_000L,
            supplierNote = "Market restock"
        )
        assertEquals(13, db.productDao().getById(indomieId)?.stockQuantity)

        val report = repository.observeFinancialReport(
            DateUtils.startOfTodayMillis(),
            DateUtils.endOfTodayMillis()
        ).first()

        // Net Sales = ₦2,800 (280_000)
        assertEquals(280_000L, report.salesSummary.netSalesKobo)
        // COGS = ₦2,000 (200_000) using historical unit cost at time of sale
        assertEquals(200_000L, report.salesSummary.totalCogsKobo)
        // Gross Profit = 280_000 - 200_000 = 80_000 (₦800)
        assertEquals(80_000L, report.grossProfitKobo)
        // Operating Expenses = 30_000 (₦300) — restock ₦6,000 is excluded!
        assertEquals(30_000L, report.operatingExpensesKobo)
        // Estimated Operating Profit = 80_000 - 30_000 = 50_000 (₦500)
        assertEquals(50_000L, report.estimatedOperatingProfitKobo)
        // Cash collected from sales = 180_000 (credit 100_000 not counted as cash!)
        assertEquals(180_000L, report.salesSummary.cashCollectedKobo)
        // Repayment collected = 40_000
        assertEquals(40_000L, report.repaymentsCollectedKobo)
        // Restock purchases tracked separately = 600_000
        assertEquals(600_000L, report.restockPurchasesKobo)

        // Verify JSON backup & restore round-trip
        val backupJson = backupRepository.exportToJson()
        db.saleDao().deleteAllSaleItems()
        db.saleDao().deleteAllSales()
        backupRepository.restoreFromJson(backupJson)

        val restoredReport = repository.observeFinancialReport(
            DateUtils.startOfTodayMillis(),
            DateUtils.endOfTodayMillis()
        ).first()
        assertEquals(280_000L, restoredReport.salesSummary.netSalesKobo)
        assertEquals(50_000L, restoredReport.estimatedOperatingProfitKobo)
        assertEquals(60_000L, db.customerDao().getById(customerId)?.outstandingDebtKobo)

        // Verify manual damaged goods stock deduction
        repository.recordManualStockAdjustment(
            productId = indomieId,
            movementType = StockMovementType.DAMAGED,
            quantity = 1,
            reason = "Water damaged carton"
        )
        assertEquals(12, db.productDao().getById(indomieId)?.stockQuantity)
    }
}
