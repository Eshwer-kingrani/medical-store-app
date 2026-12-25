package com.eksoftware.medicalstore.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "invoices",
    indices = [
        Index(value = ["invoiceNumber"], unique = true),
        Index(value = ["createdAt"])
    ]
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val invoiceNumber: String,
    val customerName: String = "Walk-in Customer",
    val totalGrossAmount: Double,
    val totalDiscountAmount: Double,
    val totalAfterDiscount: Double,
    val totalTaxAmount: Double,
    val totalNetAmount: Double,
    val totalCostAmount: Double,
    val totalProfitAmount: Double,
    val totalBoxesSold: Int,
    val createdAt: Long = System.currentTimeMillis()
)
