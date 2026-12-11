package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "businesses")
data class BusinessEntity(
    @PrimaryKey val id: Long = 1L,
    val businessName: String,
    val ownerName: String,
    val phoneNumber: String,
    val address: String,
    val businessType: String,
    val currencySymbol: String = "₦",
    val currencyCode: String = "NGN",
    val pinSalt: String = "",
    val pinHash: String = "",
    val pinEnabled: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "products",
    indices = [
        Index(value = ["sku"]),
        Index(value = ["name"]),
        Index(value = ["isArchived"])
    ]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sku: String,
    val category: String = "Provisions",
    val purchaseCostKobo: Long,
    val sellingPriceKobo: Long,
    val stockQuantity: Int,
    val lowStockThreshold: Int,
    val isArchived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
) {
    val stockValueAtCostKobo: Long get() = purchaseCostKobo * stockQuantity.toLong()
    val stockValueAtRetailKobo: Long get() = sellingPriceKobo * stockQuantity.toLong()
    val isLowStock: Boolean get() = !isArchived && stockQuantity <= lowStockThreshold
}

@Entity(
    tableName = "customers",
    indices = [
        Index(value = ["name"]),
        Index(value = ["phoneNumber"])
    ]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phoneNumber: String,
    val notes: String = "",
    val outstandingDebtKobo: Long = 0L,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "sales",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["receiptNumber"], unique = true),
        Index(value = ["idempotencyKey"], unique = true),
        Index(value = ["customerId"]),
        Index(value = ["soldAt"])
    ]
)
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val receiptNumber: String,
    val idempotencyKey: String,
    val customerId: Long?,
    val customerNameSnapshot: String?,
    val subtotalKobo: Long,
    val discountKobo: Long,
    val netTotalKobo: Long,
    val totalCogsKobo: Long,
    val cashPaidKobo: Long,
    val transferPaidKobo: Long,
    val creditAmountKobo: Long,
    val paymentMode: String,
    val notes: String = "",
    val soldAt: Long
) {
    val cashReceivedKobo: Long get() = cashPaidKobo + transferPaidKobo
    val grossProfitKobo: Long get() = netTotalKobo - totalCogsKobo
}

@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["saleId"]),
        Index(value = ["productId"])
    ]
)
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val saleId: Long,
    val productId: Long,
    val productNameSnapshot: String,
    val productSkuSnapshot: String,
    val quantity: Int,
    val unitCostKobo: Long,
    val unitSellingPriceKobo: Long,
    val lineTotalKobo: Long,
    val lineCogsKobo: Long
)

@Entity(
    tableName = "expenses",
    indices = [
        Index(value = ["idempotencyKey"], unique = true),
        Index(value = ["category"]),
        Index(value = ["incurredAt"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val idempotencyKey: String,
    val category: String,
    val amountKobo: Long,
    val description: String,
    val paymentMethod: String,
    val incurredAt: Long,
    val createdAt: Long
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["idempotencyKey"], unique = true),
        Index(value = ["customerId"]),
        Index(value = ["saleId"]),
        Index(value = ["paidAt"])
    ]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val idempotencyKey: String,
    val customerId: Long,
    val saleId: Long? = null,
    val amountKobo: Long,
    val paymentMethod: String,
    val notes: String = "",
    val paidAt: Long
)

@Entity(
    tableName = "stock_movements",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["productId"]),
        Index(value = ["movementType"]),
        Index(value = ["createdAt"])
    ]
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productId: Long,
    val productNameSnapshot: String,
    val movementType: String,
    val quantityDelta: Int,
    val stockAfter: Int,
    val unitCostKobo: Long,
    val totalCostKobo: Long,
    val referenceType: String? = null,
    val referenceId: Long? = null,
    val reason: String,
    val createdAt: Long
)
