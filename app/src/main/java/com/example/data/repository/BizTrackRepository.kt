package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.BizTrackDatabase
import com.example.data.local.dao.BestSellingProductTuple
import com.example.data.local.dao.ExpenseCategorySummaryTuple
import com.example.data.local.dao.SaleWithItems
import com.example.data.local.dao.SalesSummaryTuple
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.SaleEntity
import com.example.data.local.entity.SaleItemEntity
import com.example.data.local.entity.SalePaymentMode
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.StockMovementType
import com.example.security.PinHasher
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

data class CartLineRequest(
    val productId: Long,
    val quantity: Int
)

data class FinancialPeriodReport(
    val salesSummary: SalesSummaryTuple,
    val operatingExpensesKobo: Long,
    val repaymentsCollectedKobo: Long,
    val restockPurchasesKobo: Long,
    val expenseBreakdown: List<ExpenseCategorySummaryTuple>,
    val bestSellingProducts: List<BestSellingProductTuple>
) {
    val grossProfitKobo: Long
        get() = salesSummary.netSalesKobo - salesSummary.totalCogsKobo

    val estimatedOperatingProfitKobo: Long
        get() = grossProfitKobo - operatingExpensesKobo

    val totalCashInflowKobo: Long
        get() = salesSummary.cashCollectedKobo + salesSummary.transferCollectedKobo + repaymentsCollectedKobo
}

sealed interface DeleteProductResult {
    data object Deleted : DeleteProductResult
    data object Archived : DeleteProductResult
}

sealed interface DeleteCustomerResult {
    data object Deleted : DeleteCustomerResult
    data class Blocked(val reason: String) : DeleteCustomerResult
}

class BizTrackRepository(private val database: BizTrackDatabase) {

    private val businessDao = database.businessDao()
    private val productDao = database.productDao()
    private val saleDao = database.saleDao()
    private val expenseDao = database.expenseDao()
    private val customerDao = database.customerDao()
    private val stockMovementDao = database.stockMovementDao()
    private val reportDao = database.reportDao()

    // region Business & Security
    fun observeBusiness(): Flow<BusinessEntity?> = businessDao.observeBusiness()

    suspend fun getBusiness(): BusinessEntity? = businessDao.getBusiness()

    suspend fun saveBusinessProfile(
        businessName: String,
        ownerName: String,
        phoneNumber: String,
        address: String,
        businessType: String
    ) {
        val trimmedName = businessName.trim()
        val trimmedOwner = ownerName.trim()
        val trimmedPhone = phoneNumber.trim()
        val trimmedAddress = address.trim()
        val trimmedType = businessType.trim()
        require(trimmedName.isNotEmpty()) { "Business name is required." }
        require(trimmedOwner.isNotEmpty()) { "Owner name is required." }
        require(trimmedPhone.isNotEmpty()) { "Phone number is required." }
        require(trimmedAddress.isNotEmpty()) { "Business address is required." }
        require(trimmedType.isNotEmpty()) { "Business type is required." }

        val now = System.currentTimeMillis()
        val existing = businessDao.getBusiness()
        val entity = if (existing == null) {
            BusinessEntity(
                id = 1L,
                businessName = trimmedName,
                ownerName = trimmedOwner,
                phoneNumber = trimmedPhone,
                address = trimmedAddress,
                businessType = trimmedType,
                createdAt = now,
                updatedAt = now
            )
        } else {
            existing.copy(
                businessName = trimmedName,
                ownerName = trimmedOwner,
                phoneNumber = trimmedPhone,
                address = trimmedAddress,
                businessType = trimmedType,
                updatedAt = now
            )
        }
        businessDao.upsertBusiness(entity)
    }

    suspend fun setLocalPin(pin: String) {
        require(pin.length in 4..6 && pin.all { it.isDigit() }) {
            "PIN must be 4 to 6 digits."
        }
        val digest = PinHasher.hashPin(pin)
        businessDao.updatePin(
            salt = digest.saltBase64,
            hash = digest.hashBase64,
            enabled = true,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun disablePin() {
        businessDao.updatePin(
            salt = "",
            hash = "",
            enabled = false,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun verifyLocalPin(enteredPin: String): Boolean {
        val business = businessDao.getBusiness() ?: return false
        if (!business.pinEnabled) return true
        return PinHasher.verifyPin(enteredPin, business.pinSalt, business.pinHash)
    }

    suspend fun updateCurrencySettings(symbol: String, code: String) {
        require(symbol.isNotBlank() && code.isNotBlank()) { "Currency symbol and code are required." }
        businessDao.updateCurrency(symbol.trim(), code.trim(), System.currentTimeMillis())
    }
    // endregion

    // region Products
    fun observeActiveProducts(): Flow<List<ProductEntity>> = productDao.observeActiveProducts()
    fun observeAllProducts(): Flow<List<ProductEntity>> = productDao.observeAllProducts()
    fun observeLowStockProducts(): Flow<List<ProductEntity>> = productDao.observeLowStockProducts()
    fun observeActiveProductCount(): Flow<Int> = productDao.observeActiveProductCount()
    fun observeLowStockCount(): Flow<Int> = productDao.observeLowStockCount()

    suspend fun saveProduct(
        id: Long = 0L,
        name: String,
        sku: String,
        category: String,
        purchaseCostKobo: Long,
        sellingPriceKobo: Long,
        stockQuantity: Int,
        lowStockThreshold: Int
    ): Long {
        val trimmedName = name.trim()
        val finalSku = sku.trim().ifEmpty { generateSku(trimmedName) }
        val trimmedCategory = category.trim().ifEmpty { "Provisions" }

        require(trimmedName.isNotEmpty()) { "Product name is required." }
        require(purchaseCostKobo >= 0L) { "Purchase cost cannot be negative." }
        require(sellingPriceKobo > 0L) { "Selling price must be greater than zero." }
        require(stockQuantity >= 0) { "Stock quantity cannot be negative." }
        require(lowStockThreshold >= 0) { "Low-stock threshold cannot be negative." }

        val duplicateSku = productDao.findActiveBySku(finalSku)
        if (duplicateSku != null && duplicateSku.id != id) {
            throw IllegalArgumentException("Another product already uses SKU '$finalSku'.")
        }

        val now = System.currentTimeMillis()
        return database.withTransaction {
            if (id == 0L) {
                val productId = productDao.insert(
                    ProductEntity(
                        name = trimmedName,
                        sku = finalSku,
                        category = trimmedCategory,
                        purchaseCostKobo = purchaseCostKobo,
                        sellingPriceKobo = sellingPriceKobo,
                        stockQuantity = stockQuantity,
                        lowStockThreshold = lowStockThreshold,
                        isArchived = false,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                if (stockQuantity > 0) {
                    stockMovementDao.insertMovement(
                        StockMovementEntity(
                            productId = productId,
                            productNameSnapshot = trimmedName,
                            movementType = StockMovementType.INITIAL_STOCK.name,
                            quantityDelta = stockQuantity,
                            stockAfter = stockQuantity,
                            unitCostKobo = purchaseCostKobo,
                            totalCostKobo = purchaseCostKobo * stockQuantity.toLong(),
                            referenceType = "INITIAL",
                            referenceId = productId,
                            reason = "Initial opening stock",
                            createdAt = now
                        )
                    )
                }
                productId
            } else {
                val existing = productDao.getById(id)
                    ?: throw IllegalArgumentException("Product not found.")
                productDao.update(
                    existing.copy(
                        name = trimmedName,
                        sku = finalSku,
                        category = trimmedCategory,
                        purchaseCostKobo = purchaseCostKobo,
                        sellingPriceKobo = sellingPriceKobo,
                        lowStockThreshold = lowStockThreshold,
                        updatedAt = now
                    )
                )
                // If user adjusted stock directly in edit dialog, record traceable movement
                val diff = stockQuantity - existing.stockQuantity
                if (diff != 0) {
                    val updated = productDao.adjustStockAtomically(id, diff, now)
                    if (updated != 1) throw IllegalStateException("Failed to adjust product stock.")
                    val type = if (diff > 0) StockMovementType.MANUAL_ADD else StockMovementType.MANUAL_DEDUCT
                    stockMovementDao.insertMovement(
                        StockMovementEntity(
                            productId = id,
                            productNameSnapshot = trimmedName,
                            movementType = type.name,
                            quantityDelta = diff,
                            stockAfter = stockQuantity,
                            unitCostKobo = purchaseCostKobo,
                            totalCostKobo = purchaseCostKobo * kotlin.math.abs(diff).toLong(),
                            referenceType = "ADJUSTMENT",
                            referenceId = id,
                            reason = "Updated from product editor",
                            createdAt = now
                        )
                    )
                }
                id
            }
        }
    }

    suspend fun deleteOrArchiveProduct(productId: Long): DeleteProductResult {
        return database.withTransaction {
            val salesCount = productDao.countSaleItemsForProduct(productId)
            if (salesCount > 0) {
                productDao.archiveProduct(productId, System.currentTimeMillis())
                DeleteProductResult.Archived
            } else {
                productDao.deleteProductById(productId)
                DeleteProductResult.Deleted
            }
        }
    }

    suspend fun restoreProduct(productId: Long) {
        productDao.restoreProduct(productId, System.currentTimeMillis())
    }

    private fun generateSku(name: String): String {
        val prefix = name.uppercase()
            .filter { it.isLetterOrDigit() }
            .take(4)
            .ifEmpty { "ITEM" }
        val suffix = UUID.randomUUID().toString().take(4).uppercase()
        return "$prefix-$suffix"
    }
    // endregion

    // region Inventory Movements
    fun observeAllStockMovements(): Flow<List<StockMovementEntity>> =
        stockMovementDao.observeAllMovements()

    fun observeProductStockMovements(productId: Long): Flow<List<StockMovementEntity>> =
        stockMovementDao.observeMovementsForProduct(productId)

    suspend fun recordStockPurchase(
        productId: Long,
        addedQuantity: Int,
        unitPurchaseCostKobo: Long,
        supplierNote: String
    ) {
        require(addedQuantity > 0) { "Restock quantity must be greater than zero." }
        require(unitPurchaseCostKobo >= 0L) { "Unit purchase cost cannot be negative." }

        val now = System.currentTimeMillis()
        database.withTransaction {
            val product = productDao.getById(productId)
                ?: throw IllegalArgumentException("Product not found.")
            val rows = productDao.restockWithCost(
                productId = productId,
                addedQty = addedQuantity,
                newCostKobo = unitPurchaseCostKobo,
                updatedAt = now
            )
            if (rows != 1) throw IllegalStateException("Could not update product inventory.")

            val newStock = product.stockQuantity + addedQuantity
            stockMovementDao.insertMovement(
                StockMovementEntity(
                    productId = productId,
                    productNameSnapshot = product.name,
                    movementType = StockMovementType.RESTOCK_PURCHASE.name,
                    quantityDelta = addedQuantity,
                    stockAfter = newStock,
                    unitCostKobo = unitPurchaseCostKobo,
                    totalCostKobo = unitPurchaseCostKobo * addedQuantity.toLong(),
                    referenceType = "PURCHASE",
                    referenceId = null,
                    reason = supplierNote.trim().ifEmpty { "Inventory restock purchase" },
                    createdAt = now
                )
            )
        }
    }

    suspend fun recordManualStockAdjustment(
        productId: Long,
        movementType: StockMovementType,
        quantity: Int,
        reason: String
    ) {
        require(quantity > 0) { "Adjustment quantity must be greater than zero." }
        require(reason.trim().isNotEmpty()) { "Please enter a reason for this stock adjustment." }
        require(movementType != StockMovementType.SALE_DEDUCTION) {
            "Use the Sales screen to record product sales."
        }

        val delta = if (movementType.isAddition) quantity else -quantity
        val now = System.currentTimeMillis()

        database.withTransaction {
            val product = productDao.getById(productId)
                ?: throw IllegalArgumentException("Product not found.")
            if (!movementType.isAddition && product.stockQuantity < quantity) {
                throw IllegalArgumentException(
                    "Cannot deduct $quantity units; only ${product.stockQuantity} in stock."
                )
            }
            val rows = productDao.adjustStockAtomically(productId, delta, now)
            if (rows != 1) throw IllegalStateException("Failed to update stock balance.")

            stockMovementDao.insertMovement(
                StockMovementEntity(
                    productId = productId,
                    productNameSnapshot = product.name,
                    movementType = movementType.name,
                    quantityDelta = delta,
                    stockAfter = product.stockQuantity + delta,
                    unitCostKobo = product.purchaseCostKobo,
                    totalCostKobo = product.purchaseCostKobo * quantity.toLong(),
                    referenceType = "ADJUSTMENT",
                    referenceId = null,
                    reason = reason.trim(),
                    createdAt = now
                )
            )
        }
    }
    // endregion

    // region Sales
    fun observeAllSalesWithItems(): Flow<List<SaleWithItems>> =
        saleDao.observeAllSalesWithItems()

    fun observeRecentSalesWithItems(limit: Int = 8): Flow<List<SaleWithItems>> =
        saleDao.observeRecentSalesWithItems(limit)

    fun observeSaleWithItems(saleId: Long): Flow<SaleWithItems?> =
        saleDao.observeSaleWithItems(saleId)

    fun observeCustomerSalesWithItems(customerId: Long): Flow<List<SaleWithItems>> =
        saleDao.observeCustomerSalesWithItems(customerId)

    suspend fun completeSale(
        lines: List<CartLineRequest>,
        discountKobo: Long,
        cashPaidKobo: Long,
        transferPaidKobo: Long,
        creditAmountKobo: Long,
        paymentMode: SalePaymentMode,
        customerId: Long?,
        notes: String,
        idempotencyKey: String
    ): Long {
        require(lines.isNotEmpty()) { "Add at least one product to complete a sale." }
        require(lines.all { it.quantity > 0 }) { "All item quantities must be at least 1." }
        require(discountKobo >= 0L) { "Discount cannot be negative." }
        require(cashPaidKobo >= 0L && transferPaidKobo >= 0L && creditAmountKobo >= 0L) {
            "Payment amounts cannot be negative."
        }
        if (creditAmountKobo > 0L) {
            require(customerId != null) { "Select a registered customer for credit sales." }
        }

        val now = System.currentTimeMillis()
        return database.withTransaction {
            val duplicate = saleDao.findByIdempotencyKey(idempotencyKey)
            if (duplicate != null) {
                return@withTransaction duplicate.id
            }

            // Merge duplicate product lines safely
            val mergedLines = lines.groupBy { it.productId }
                .map { (prodId, group) -> CartLineRequest(prodId, group.sumOf { it.quantity }) }

            var subtotalKobo = 0L
            var totalCogsKobo = 0L
            val resolvedItems = mutableListOf<Triple<ProductEntity, Int, Int>>() // product, qty, stockAfter

            for (line in mergedLines) {
                val product = productDao.getById(line.productId)
                    ?: throw IllegalArgumentException("One of the selected products no longer exists.")
                if (product.isArchived) {
                    throw IllegalArgumentException("${product.name} is archived and cannot be sold.")
                }
                if (product.stockQuantity < line.quantity) {
                    throw IllegalArgumentException(
                        "Insufficient stock for ${product.name}: available ${product.stockQuantity}, requested ${line.quantity}."
                    )
                }
                val updatedRows = productDao.deductStockAtomically(
                    productId = product.id,
                    qty = line.quantity,
                    updatedAt = now
                )
                if (updatedRows != 1) {
                    throw IllegalStateException("Concurrent stock conflict for ${product.name}.")
                }
                subtotalKobo += product.sellingPriceKobo * line.quantity.toLong()
                totalCogsKobo += product.purchaseCostKobo * line.quantity.toLong()
                resolvedItems.add(Triple(product, line.quantity, product.stockQuantity - line.quantity))
            }

            if (discountKobo > subtotalKobo) {
                throw IllegalArgumentException("Discount cannot exceed sale subtotal.")
            }

            val netTotalKobo = subtotalKobo - discountKobo
            val allocatedPayment = cashPaidKobo + transferPaidKobo + creditAmountKobo
            if (allocatedPayment != netTotalKobo) {
                throw IllegalArgumentException("Payment breakdown must equal the net sale total.")
            }

            val customer = if (customerId != null) {
                customerDao.getById(customerId)
                    ?: throw IllegalArgumentException("Selected customer was not found.")
            } else {
                null
            }

            val dateStamp = DateUtils.receiptDateStamp(now)
            val prefix = "BT-$dateStamp-"
            val nextSeq = saleDao.countReceiptsWithPrefix(prefix) + 1
            val receiptNumber = "$prefix${nextSeq.toString().padStart(4, '0')}"

            val saleId = saleDao.insertSale(
                SaleEntity(
                    receiptNumber = receiptNumber,
                    idempotencyKey = idempotencyKey,
                    customerId = customer?.id,
                    customerNameSnapshot = customer?.name,
                    subtotalKobo = subtotalKobo,
                    discountKobo = discountKobo,
                    netTotalKobo = netTotalKobo,
                    totalCogsKobo = totalCogsKobo,
                    cashPaidKobo = cashPaidKobo,
                    transferPaidKobo = transferPaidKobo,
                    creditAmountKobo = creditAmountKobo,
                    paymentMode = paymentMode.name,
                    notes = notes.trim(),
                    soldAt = now
                )
            )

            val saleItems = resolvedItems.map { (product, qty, _) ->
                SaleItemEntity(
                    saleId = saleId,
                    productId = product.id,
                    productNameSnapshot = product.name,
                    productSkuSnapshot = product.sku,
                    quantity = qty,
                    unitCostKobo = product.purchaseCostKobo,
                    unitSellingPriceKobo = product.sellingPriceKobo,
                    lineTotalKobo = product.sellingPriceKobo * qty.toLong(),
                    lineCogsKobo = product.purchaseCostKobo * qty.toLong()
                )
            }
            saleDao.insertSaleItems(saleItems)

            for ((product, qty, stockAfter) in resolvedItems) {
                stockMovementDao.insertMovement(
                    StockMovementEntity(
                        productId = product.id,
                        productNameSnapshot = product.name,
                        movementType = StockMovementType.SALE_DEDUCTION.name,
                        quantityDelta = -qty,
                        stockAfter = stockAfter,
                        unitCostKobo = product.purchaseCostKobo,
                        totalCostKobo = product.purchaseCostKobo * qty.toLong(),
                        referenceType = "SALE",
                        referenceId = saleId,
                        reason = "Sale $receiptNumber",
                        createdAt = now
                    )
                )
            }

            if (creditAmountKobo > 0L && customer != null) {
                val debtRows = customerDao.incrementDebt(customer.id, creditAmountKobo, now)
                if (debtRows != 1) throw IllegalStateException("Failed to update customer debt balance.")
            }

            saleId
        }
    }
    // endregion

    // region Expenses
    fun observeAllExpenses(): Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()

    suspend fun recordExpense(
        category: ExpenseCategory,
        amountKobo: Long,
        description: String,
        paymentMethod: PaymentMethod,
        incurredAt: Long,
        idempotencyKey: String
    ): Long {
        require(amountKobo > 0L) { "Expense amount must be greater than zero." }
        val trimmedDesc = description.trim()
        require(trimmedDesc.isNotEmpty()) { "Expense description is required." }

        return database.withTransaction {
            val existing = expenseDao.findByIdempotencyKey(idempotencyKey)
            if (existing != null) return@withTransaction existing.id

            expenseDao.insertExpense(
                ExpenseEntity(
                    idempotencyKey = idempotencyKey,
                    category = category.name,
                    amountKobo = amountKobo,
                    description = trimmedDesc,
                    paymentMethod = paymentMethod.name,
                    incurredAt = incurredAt,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteExpense(expenseId: Long) {
        expenseDao.deleteExpenseById(expenseId)
    }
    // endregion

    // region Customers & Repayments
    fun observeAllCustomers(): Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()
    fun observeDebtors(): Flow<List<CustomerEntity>> = customerDao.observeDebtors()
    fun observeCustomerById(customerId: Long): Flow<CustomerEntity?> =
        customerDao.observeCustomerById(customerId)

    fun observeCustomerPayments(customerId: Long): Flow<List<PaymentEntity>> =
        customerDao.observePaymentsForCustomer(customerId)

    fun observeAllPayments(): Flow<List<PaymentEntity>> = customerDao.observeAllPayments()

    suspend fun saveCustomer(
        id: Long = 0L,
        name: String,
        phoneNumber: String,
        notes: String
    ): Long {
        val trimmedName = name.trim()
        val trimmedPhone = phoneNumber.trim()
        require(trimmedName.isNotEmpty()) { "Customer name is required." }
        require(trimmedPhone.isNotEmpty()) { "Phone number is required." }

        val now = System.currentTimeMillis()
        return if (id == 0L) {
            customerDao.insertCustomer(
                CustomerEntity(
                    name = trimmedName,
                    phoneNumber = trimmedPhone,
                    notes = notes.trim(),
                    outstandingDebtKobo = 0L,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            val existing = customerDao.getById(id)
                ?: throw IllegalArgumentException("Customer not found.")
            customerDao.updateCustomer(
                existing.copy(
                    name = trimmedName,
                    phoneNumber = trimmedPhone,
                    notes = notes.trim(),
                    updatedAt = now
                )
            )
            id
        }
    }

    suspend fun deleteCustomerSafely(customerId: Long): DeleteCustomerResult {
        return database.withTransaction {
            val customer = customerDao.getById(customerId)
                ?: return@withTransaction DeleteCustomerResult.Blocked("Customer not found.")
            if (customer.outstandingDebtKobo > 0L) {
                return@withTransaction DeleteCustomerResult.Blocked(
                    "Cannot delete customer with an outstanding debt balance."
                )
            }
            val linkedSales = customerDao.countSalesForCustomer(customerId)
            if (linkedSales > 0) {
                return@withTransaction DeleteCustomerResult.Blocked(
                    "Cannot delete customer with historical sales records."
                )
            }
            customerDao.deleteCustomerById(customerId)
            DeleteCustomerResult.Deleted
        }
    }

    suspend fun recordCustomerRepayment(
        customerId: Long,
        amountKobo: Long,
        paymentMethod: PaymentMethod,
        notes: String,
        idempotencyKey: String
    ): Long {
        require(amountKobo > 0L) { "Repayment amount must be greater than zero." }
        val now = System.currentTimeMillis()

        return database.withTransaction {
            val existing = customerDao.findPaymentByIdempotencyKey(idempotencyKey)
            if (existing != null) return@withTransaction existing.id

            val customer = customerDao.getById(customerId)
                ?: throw IllegalArgumentException("Customer not found.")
            if (customer.outstandingDebtKobo <= 0L) {
                throw IllegalArgumentException("${customer.name} has no outstanding debt.")
            }
            if (amountKobo > customer.outstandingDebtKobo) {
                throw IllegalArgumentException(
                    "Repayment cannot exceed outstanding balance."
                )
            }

            val updated = customerDao.decrementDebtSafely(customerId, amountKobo, now)
            if (updated != 1) throw IllegalStateException("Could not update customer debt balance.")

            customerDao.insertPayment(
                PaymentEntity(
                    idempotencyKey = idempotencyKey,
                    customerId = customerId,
                    saleId = null,
                    amountKobo = amountKobo,
                    paymentMethod = paymentMethod.name,
                    notes = notes.trim().ifEmpty { "Debt repayment" },
                    paidAt = now
                )
            )
        }
    }
    // endregion

    // region Reports & Dashboard Metrics
    fun observeTotalOutstandingDebt(): Flow<Long> = reportDao.observeTotalOutstandingDebt()

    fun observeFinancialReport(startMillis: Long, endMillis: Long): Flow<FinancialPeriodReport> {
        return combine(
            reportDao.observeSalesSummary(startMillis, endMillis),
            reportDao.observeExpenseTotal(startMillis, endMillis),
            reportDao.observeRepaymentsTotal(startMillis, endMillis),
            reportDao.observeRestockPurchasesTotal(startMillis, endMillis),
            reportDao.observeExpenseByCategory(startMillis, endMillis),
            reportDao.observeBestSellingProducts(startMillis, endMillis)
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            FinancialPeriodReport(
                salesSummary = values[0] as SalesSummaryTuple,
                operatingExpensesKobo = values[1] as Long,
                repaymentsCollectedKobo = values[2] as Long,
                restockPurchasesKobo = values[3] as Long,
                expenseBreakdown = values[4] as List<ExpenseCategorySummaryTuple>,
                bestSellingProducts = values[5] as List<BestSellingProductTuple>
            )
        }
    }
    // endregion
}
