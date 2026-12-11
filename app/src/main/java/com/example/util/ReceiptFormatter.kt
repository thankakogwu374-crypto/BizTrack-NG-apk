package com.example.util

import com.example.data.local.dao.SaleWithItems
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.SalePaymentMode

object ReceiptFormatter {

    fun formatReceiptText(
        saleWithItems: SaleWithItems,
        business: BusinessEntity?,
        currencySymbol: String = business?.currencySymbol ?: "₦"
    ): String {
        val sale = saleWithItems.sale
        val sb = StringBuilder()
        sb.appendLine("=================================")
        sb.appendLine(business?.businessName?.uppercase() ?: "BIZTRACK NG STORE")
        business?.address?.takeIf { it.isNotBlank() }?.let { sb.appendLine(it) }
        business?.phoneNumber?.takeIf { it.isNotBlank() }?.let { sb.appendLine("Tel: $it") }
        sb.appendLine("=================================")
        sb.appendLine("Receipt: ${sale.receiptNumber}")
        sb.appendLine("Date:    ${DateUtils.formatDateTime(sale.soldAt)}")
        sale.customerNameSnapshot?.let { sb.appendLine("Customer: $it") }
        sb.appendLine("---------------------------------")
        saleWithItems.items.forEach { item ->
            sb.appendLine("${item.productNameSnapshot} (${item.quantity} x ${CurrencyFormatter.formatKobo(item.unitSellingPriceKobo, currencySymbol)})")
            sb.appendLine("   Line Total: ${CurrencyFormatter.formatKobo(item.lineTotalKobo, currencySymbol)}")
        }
        sb.appendLine("---------------------------------")
        sb.appendLine("Subtotal:  ${CurrencyFormatter.formatKobo(sale.subtotalKobo, currencySymbol)}")
        if (sale.discountKobo > 0L) {
            sb.appendLine("Discount: -${CurrencyFormatter.formatKobo(sale.discountKobo, currencySymbol)}")
        }
        sb.appendLine("NET TOTAL: ${CurrencyFormatter.formatKobo(sale.netTotalKobo, currencySymbol)}")
        sb.appendLine("Mode:      ${SalePaymentMode.fromString(sale.paymentMode).displayName}")
        if (sale.cashPaidKobo > 0L) {
            sb.appendLine("Cash Paid: ${CurrencyFormatter.formatKobo(sale.cashPaidKobo, currencySymbol)}")
        }
        if (sale.transferPaidKobo > 0L) {
            sb.appendLine("Transfer:  ${CurrencyFormatter.formatKobo(sale.transferPaidKobo, currencySymbol)}")
        }
        if (sale.creditAmountKobo > 0L) {
            sb.appendLine("On Credit: ${CurrencyFormatter.formatKobo(sale.creditAmountKobo, currencySymbol)}")
        }
        sb.appendLine("=================================")
        sb.appendLine("Thank you for your patronage!")
        sb.appendLine("Powered by BizTrack NG")
        return sb.toString()
    }
}
