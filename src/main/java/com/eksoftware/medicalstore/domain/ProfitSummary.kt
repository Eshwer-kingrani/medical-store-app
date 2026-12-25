package com.eksoftware.medicalstore.domain

data class ProfitSummary(
    val invoiceCount: Int = 0,
    val totalBoxesSold: Int = 0,
    val totalGrossSales: Double = 0.0,
    val totalDiscountGiven: Double = 0.0,
    val totalAfterDiscount: Double = 0.0,
    val totalTaxCollected: Double = 0.0,
    val totalNetAmount: Double = 0.0,
    val totalCostAmount: Double = 0.0,
    val totalProfitAmount: Double = 0.0,
    val profitMarginPercent: Double = 0.0,
    val profitMarkupPercent: Double = 0.0
)

data class DailyProfitRow(
    val dayKey: String,
    val displayDate: String,
    val invoiceCount: Int,
    val boxesSold: Int,
    val netSalesAfterDiscount: Double,
    val totalNetBill: Double,
    val costAmount: Double,
    val profitAmount: Double,
    val profitMarginPercent: Double,
    val profitMarkupPercent: Double
)
