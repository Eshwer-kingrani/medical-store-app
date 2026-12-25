package com.eksoftware.medicalstore.data.model

import androidx.room.Embedded
import androidx.room.Relation
import com.eksoftware.medicalstore.data.entity.InvoiceEntity
import com.eksoftware.medicalstore.data.entity.InvoiceItemEntity

data class InvoiceWithItems(
    @Embedded
    val invoice: InvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val items: List<InvoiceItemEntity>
)
