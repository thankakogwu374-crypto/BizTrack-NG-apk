package com.example.data.local.entity

enum class ExpenseCategory(val displayName: String) {
    RENT("Rent"),
    ELECTRICITY("Electricity"),
    TRANSPORTATION("Transportation"),
    SALARIES("Salaries"),
    OTHER("Other Expenses");

    companion object {
        fun fromString(value: String): ExpenseCategory =
            entries.firstOrNull { it.name == value } ?: OTHER
    }
}

enum class PaymentMethod(val displayName: String) {
    CASH("Cash"),
    TRANSFER("Bank Transfer");

    companion object {
        fun fromString(value: String): PaymentMethod =
            entries.firstOrNull { it.name == value } ?: CASH
    }
}

enum class SalePaymentMode(val displayName: String) {
    CASH("Cash"),
    TRANSFER("Transfer"),
    CREDIT("Credit (Debt)"),
    SPLIT("Split Payment");

    companion object {
        fun fromString(value: String): SalePaymentMode =
            entries.firstOrNull { it.name == value } ?: CASH
    }
}

enum class StockMovementType(val displayName: String, val isAddition: Boolean) {
    INITIAL_STOCK("Initial Stock", true),
    RESTOCK_PURCHASE("Stock Purchase", true),
    SALE_DEDUCTION("Sale Deduction", false),
    DAMAGED("Damaged Goods", false),
    MANUAL_ADD("Manual Addition", true),
    MANUAL_DEDUCT("Manual Deduction", false);

    companion object {
        fun fromString(value: String): StockMovementType =
            entries.firstOrNull { it.name == value } ?: MANUAL_ADD
    }
}

object BusinessTypes {
    val defaults = listOf(
        "Provision Store",
        "Mini-Mart",
        "Supermarket",
        "Beverage & Drinks Depot",
        "Cosmetics & Toiletries",
        "General Retail"
    )
}
