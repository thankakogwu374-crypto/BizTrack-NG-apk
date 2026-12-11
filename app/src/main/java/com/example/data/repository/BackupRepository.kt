package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.BizTrackDatabase
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.SaleEntity
import com.example.data.local.entity.SaleItemEntity
import com.example.data.local.entity.StockMovementEntity
import org.json.JSONArray
import org.json.JSONObject

class BackupRepository(private val database: BizTrackDatabase) {

    suspend fun exportToJson(): String {
        val business = database.businessDao().getBusiness()
        val products = database.productDao().getAllSnapshot()
        val customers = database.customerDao().getAllCustomersSnapshot()
        val sales = database.saleDao().getAllSalesSnapshot()
        val saleItems = database.saleDao().getAllSaleItemsSnapshot()
        val expenses = database.expenseDao().getAllSnapshot()
        val payments = database.customerDao().getAllPaymentsSnapshot()
        val movements = database.stockMovementDao().getAllSnapshot()

        val root = JSONObject().apply {
            put("app", "BizTrack NG")
            put("schemaVersion", 1)
            put("exportedAt", System.currentTimeMillis())

            if (business != null) {
                put("business", JSONObject().apply {
                    put("id", business.id)
                    put("businessName", business.businessName)
                    put("ownerName", business.ownerName)
                    put("phoneNumber", business.phoneNumber)
                    put("address", business.address)
                    put("businessType", business.businessType)
                    put("currencySymbol", business.currencySymbol)
                    put("currencyCode", business.currencyCode)
                    put("pinSalt", business.pinSalt)
                    put("pinHash", business.pinHash)
                    put("pinEnabled", business.pinEnabled)
                    put("createdAt", business.createdAt)
                    put("updatedAt", business.updatedAt)
                })
            }

            put("products", JSONArray().apply {
                products.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("sku", p.sku)
                        put("category", p.category)
                        put("purchaseCostKobo", p.purchaseCostKobo)
                        put("sellingPriceKobo", p.sellingPriceKobo)
                        put("stockQuantity", p.stockQuantity)
                        put("lowStockThreshold", p.lowStockThreshold)
                        put("isArchived", p.isArchived)
                        put("createdAt", p.createdAt)
                        put("updatedAt", p.updatedAt)
                    })
                }
            })

            put("customers", JSONArray().apply {
                customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("phoneNumber", c.phoneNumber)
                        put("notes", c.notes)
                        put("outstandingDebtKobo", c.outstandingDebtKobo)
                        put("createdAt", c.createdAt)
                        put("updatedAt", c.updatedAt)
                    })
                }
            })

            put("sales", JSONArray().apply {
                sales.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("receiptNumber", s.receiptNumber)
                        put("idempotencyKey", s.idempotencyKey)
                        put("customerId", s.customerId ?: JSONObject.NULL)
                        put("customerNameSnapshot", s.customerNameSnapshot ?: JSONObject.NULL)
                        put("subtotalKobo", s.subtotalKobo)
                        put("discountKobo", s.discountKobo)
                        put("netTotalKobo", s.netTotalKobo)
                        put("totalCogsKobo", s.totalCogsKobo)
                        put("cashPaidKobo", s.cashPaidKobo)
                        put("transferPaidKobo", s.transferPaidKobo)
                        put("creditAmountKobo", s.creditAmountKobo)
                        put("paymentMode", s.paymentMode)
                        put("notes", s.notes)
                        put("soldAt", s.soldAt)
                    })
                }
            })

            put("saleItems", JSONArray().apply {
                saleItems.forEach { si ->
                    put(JSONObject().apply {
                        put("id", si.id)
                        put("saleId", si.saleId)
                        put("productId", si.productId)
                        put("productNameSnapshot", si.productNameSnapshot)
                        put("productSkuSnapshot", si.productSkuSnapshot)
                        put("quantity", si.quantity)
                        put("unitCostKobo", si.unitCostKobo)
                        put("unitSellingPriceKobo", si.unitSellingPriceKobo)
                        put("lineTotalKobo", si.lineTotalKobo)
                        put("lineCogsKobo", si.lineCogsKobo)
                    })
                }
            })

            put("expenses", JSONArray().apply {
                expenses.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("idempotencyKey", e.idempotencyKey)
                        put("category", e.category)
                        put("amountKobo", e.amountKobo)
                        put("description", e.description)
                        put("paymentMethod", e.paymentMethod)
                        put("incurredAt", e.incurredAt)
                        put("createdAt", e.createdAt)
                    })
                }
            })

            put("payments", JSONArray().apply {
                payments.forEach { pm ->
                    put(JSONObject().apply {
                        put("id", pm.id)
                        put("idempotencyKey", pm.idempotencyKey)
                        put("customerId", pm.customerId)
                        put("saleId", pm.saleId ?: JSONObject.NULL)
                        put("amountKobo", pm.amountKobo)
                        put("paymentMethod", pm.paymentMethod)
                        put("notes", pm.notes)
                        put("paidAt", pm.paidAt)
                    })
                }
            })

            put("stockMovements", JSONArray().apply {
                movements.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("productId", m.productId)
                        put("productNameSnapshot", m.productNameSnapshot)
                        put("movementType", m.movementType)
                        put("quantityDelta", m.quantityDelta)
                        put("stockAfter", m.stockAfter)
                        put("unitCostKobo", m.unitCostKobo)
                        put("totalCostKobo", m.totalCostKobo)
                        put("referenceType", m.referenceType ?: JSONObject.NULL)
                        put("referenceId", m.referenceId ?: JSONObject.NULL)
                        put("reason", m.reason)
                        put("createdAt", m.createdAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun restoreFromJson(jsonString: String) {
        val root = JSONObject(jsonString)
        require(root.optString("app") == "BizTrack NG") {
            "Invalid backup file. Expected a BizTrack NG backup."
        }
        require(root.optInt("schemaVersion", -1) == 1) {
            "Unsupported backup schema version."
        }

        val businessObj = root.optJSONObject("business")
        val business = businessObj?.let { b ->
            BusinessEntity(
                id = b.optLong("id", 1L),
                businessName = b.getString("businessName"),
                ownerName = b.getString("ownerName"),
                phoneNumber = b.getString("phoneNumber"),
                address = b.getString("address"),
                businessType = b.getString("businessType"),
                currencySymbol = b.optString("currencySymbol", "₦"),
                currencyCode = b.optString("currencyCode", "NGN"),
                pinSalt = b.optString("pinSalt", ""),
                pinHash = b.optString("pinHash", ""),
                pinEnabled = b.optBoolean("pinEnabled", false),
                createdAt = b.getLong("createdAt"),
                updatedAt = b.getLong("updatedAt")
            )
        }

        val products = parseArray(root.optJSONArray("products")) { p ->
            ProductEntity(
                id = p.getLong("id"),
                name = p.getString("name"),
                sku = p.getString("sku"),
                category = p.optString("category", "Provisions"),
                purchaseCostKobo = p.getLong("purchaseCostKobo"),
                sellingPriceKobo = p.getLong("sellingPriceKobo"),
                stockQuantity = p.getInt("stockQuantity"),
                lowStockThreshold = p.getInt("lowStockThreshold"),
                isArchived = p.optBoolean("isArchived", false),
                createdAt = p.getLong("createdAt"),
                updatedAt = p.getLong("updatedAt")
            )
        }

        val customers = parseArray(root.optJSONArray("customers")) { c ->
            CustomerEntity(
                id = c.getLong("id"),
                name = c.getString("name"),
                phoneNumber = c.getString("phoneNumber"),
                notes = c.optString("notes", ""),
                outstandingDebtKobo = c.getLong("outstandingDebtKobo"),
                createdAt = c.getLong("createdAt"),
                updatedAt = c.getLong("updatedAt")
            )
        }

        val sales = parseArray(root.optJSONArray("sales")) { s ->
            SaleEntity(
                id = s.getLong("id"),
                receiptNumber = s.getString("receiptNumber"),
                idempotencyKey = s.getString("idempotencyKey"),
                customerId = if (s.isNull("customerId")) null else s.getLong("customerId"),
                customerNameSnapshot = if (s.isNull("customerNameSnapshot")) null else s.getString("customerNameSnapshot"),
                subtotalKobo = s.getLong("subtotalKobo"),
                discountKobo = s.getLong("discountKobo"),
                netTotalKobo = s.getLong("netTotalKobo"),
                totalCogsKobo = s.getLong("totalCogsKobo"),
                cashPaidKobo = s.getLong("cashPaidKobo"),
                transferPaidKobo = s.getLong("transferPaidKobo"),
                creditAmountKobo = s.getLong("creditAmountKobo"),
                paymentMode = s.getString("paymentMode"),
                notes = s.optString("notes", ""),
                soldAt = s.getLong("soldAt")
            )
        }

        val saleItems = parseArray(root.optJSONArray("saleItems")) { si ->
            SaleItemEntity(
                id = si.getLong("id"),
                saleId = si.getLong("saleId"),
                productId = si.getLong("productId"),
                productNameSnapshot = si.getString("productNameSnapshot"),
                productSkuSnapshot = si.getString("productSkuSnapshot"),
                quantity = si.getInt("quantity"),
                unitCostKobo = si.getLong("unitCostKobo"),
                unitSellingPriceKobo = si.getLong("unitSellingPriceKobo"),
                lineTotalKobo = si.getLong("lineTotalKobo"),
                lineCogsKobo = si.getLong("lineCogsKobo")
            )
        }

        val expenses = parseArray(root.optJSONArray("expenses")) { e ->
            ExpenseEntity(
                id = e.getLong("id"),
                idempotencyKey = e.getString("idempotencyKey"),
                category = e.getString("category"),
                amountKobo = e.getLong("amountKobo"),
                description = e.getString("description"),
                paymentMethod = e.getString("paymentMethod"),
                incurredAt = e.getLong("incurredAt"),
                createdAt = e.getLong("createdAt")
            )
        }

        val payments = parseArray(root.optJSONArray("payments")) { pm ->
            PaymentEntity(
                id = pm.getLong("id"),
                idempotencyKey = pm.getString("idempotencyKey"),
                customerId = pm.getLong("customerId"),
                saleId = if (pm.isNull("saleId")) null else pm.getLong("saleId"),
                amountKobo = pm.getLong("amountKobo"),
                paymentMethod = pm.getString("paymentMethod"),
                notes = pm.optString("notes", ""),
                paidAt = pm.getLong("paidAt")
            )
        }

        val movements = parseArray(root.optJSONArray("stockMovements")) { m ->
            StockMovementEntity(
                id = m.getLong("id"),
                productId = m.getLong("productId"),
                productNameSnapshot = m.getString("productNameSnapshot"),
                movementType = m.getString("movementType"),
                quantityDelta = m.getInt("quantityDelta"),
                stockAfter = m.getInt("stockAfter"),
                unitCostKobo = m.getLong("unitCostKobo"),
                totalCostKobo = m.getLong("totalCostKobo"),
                referenceType = if (m.isNull("referenceType")) null else m.getString("referenceType"),
                referenceId = if (m.isNull("referenceId")) null else m.getLong("referenceId"),
                reason = m.getString("reason"),
                createdAt = m.getLong("createdAt")
            )
        }

        database.withTransaction {
            // Clear child tables before parent tables to respect foreign keys
            database.saleDao().deleteAllSaleItems()
            database.stockMovementDao().deleteAll()
            database.customerDao().deleteAllPayments()
            database.saleDao().deleteAllSales()
            database.expenseDao().deleteAll()
            database.productDao().deleteAll()
            database.customerDao().deleteAllCustomers()
            database.businessDao().deleteAll()

            // Restore parents before children
            if (business != null) database.businessDao().upsertBusiness(business)
            if (customers.isNotEmpty()) database.customerDao().insertCustomersSnapshot(customers)
            if (products.isNotEmpty()) database.productDao().insertAll(products)
            if (sales.isNotEmpty()) database.saleDao().insertSalesSnapshot(sales)
            if (saleItems.isNotEmpty()) database.saleDao().insertSaleItemsSnapshot(saleItems)
            if (expenses.isNotEmpty()) database.expenseDao().insertAll(expenses)
            if (payments.isNotEmpty()) database.customerDao().insertPaymentsSnapshot(payments)
            if (movements.isNotEmpty()) database.stockMovementDao().insertAll(movements)
        }
    }

    private inline fun <T> parseArray(array: JSONArray?, mapper: (JSONObject) -> T): List<T> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                add(mapper(array.getJSONObject(i)))
            }
        }
    }
}
