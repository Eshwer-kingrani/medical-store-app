package com.eksoftware.medicalstore.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "invoice_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["invoiceId"]), Index(value = ["medicineId"])]
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val invoiceId: Long,
    val medicineId: Long,
    val medicineCode: String,
    val medicineName: String,
    val purchasePricePerBox: Double,
    val purchaseDiscountPercent: Double = 0.0,
    val sellingPricePerBox: Double,
    val pricePerBoxAfterDiscount: Double = 0.0,
    val quantityBoxes: Int,
    val grossAmount: Double,
    val discountPercent: Double,
    val discountAmount: Double,
    val afterDiscountAmount: Double,
    val taxPercent: Double,
    val taxAmount: Double,
    val netAmount: Double,
    val costAmount: Double,
    val profitAmount: Double
)
