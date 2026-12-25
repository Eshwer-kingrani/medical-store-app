package com.eksoftware.medicalstore.domain

data class DraftInvoiceItem(
    val tempId: String,
    val medicineId: Long,
    val medicineCode: String,
    val medicineName: String,
    val purchasePricePerBox: Double,
    val purchaseDiscountPercent: Double,
    val sellingPricePerBox: Double,
    val pricePerBoxAfterDiscount: Double,
    val quantityBoxes: Int,
    val discountPercent: Double,
    val taxPercent: Double,
    val calc: LineCalculation
)
