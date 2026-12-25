package com.eksoftware.medicalstore.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "medicines",
    indices = [
        Index(value = ["serialNo"], unique = true),
        Index(value = ["code"], unique = true),
        Index(value = ["name"])
    ]
)
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val serialNo: Int,
    val code: String,
    val name: String,
    val purchasePricePerBox: Double,
    val purchaseDiscountPercent: Double = 0.0,
    val quantityBoxes: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
