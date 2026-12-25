package com.eksoftware.medicalstore.data.repository

import androidx.room.withTransaction
import com.eksoftware.medicalstore.data.db.AppDatabase
import com.eksoftware.medicalstore.data.entity.InvoiceEntity
import com.eksoftware.medicalstore.data.entity.InvoiceItemEntity
import com.eksoftware.medicalstore.data.entity.MedicineEntity
import com.eksoftware.medicalstore.data.model.InvoiceWithItems
import com.eksoftware.medicalstore.domain.BillingCalculator
import com.eksoftware.medicalstore.domain.DraftInvoiceItem
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.math.RoundingMode

class MedicalStoreRepository(private val db: AppDatabase) {

    private val medicineDao = db.medicineDao()
    private val invoiceDao = db.invoiceDao()

    val medicinesFlow: Flow<List<MedicineEntity>> = medicineDao.observeAll()
    val invoicesFlow: Flow<List<InvoiceWithItems>> = invoiceDao.observeAllWithItems()

    fun observeInvoiceById(invoiceId: Long): Flow<InvoiceWithItems?> =
        invoiceDao.observeInvoiceWithItemsById(invoiceId)

    suspend fun getInvoiceById(invoiceId: Long): InvoiceWithItems? =
        invoiceDao.getInvoiceWithItemsById(invoiceId)

    suspend fun getNextSerialNo(): Int = medicineDao.getMaxSerialNo() + 1

    suspend fun getNextInvoiceNumber(): String =
        BillingCalculator.formatInvoiceNumber(invoiceDao.getMaxInvoiceId() + 1)

    suspend fun searchMedicines(query: String): List<MedicineEntity> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return emptyList()
        return medicineDao.search(trimmed)
    }

    suspend fun addMedicine(
        name: String,
        purchasePricePerBox: Double,
        purchaseDiscountPercent: Double,
        quantityBoxes: Int
    ): Result<MedicineEntity> = runCatching {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Medicine name is required" }
        require(purchasePricePerBox > 0.0) { "Purchased price must be greater than 0" }
        require(purchaseDiscountPercent in 0.0..100.0) { "Purchase discount % must be between 0 and 100" }
        require(quantityBoxes >= 0) { "Quantity cannot be negative" }

        db.withTransaction {
            val nextSerial = medicineDao.getMaxSerialNo() + 1
            val code = BillingCalculator.formatMedicineCode(nextSerial)
            val now = System.currentTimeMillis()
            val entity = MedicineEntity(
                serialNo = nextSerial,
                code = code,
                name = cleanName,
                purchasePricePerBox = BillingCalculator.round2(purchasePricePerBox),
                purchaseDiscountPercent = BillingCalculator.round2(purchaseDiscountPercent),
                quantityBoxes = quantityBoxes,
                createdAt = now,
                updatedAt = now
            )
            val id = medicineDao.insert(entity)
            entity.copy(id = id)
        }
    }

    suspend fun updateMedicine(
        medicine: MedicineEntity,
        newName: String,
        newPurchasePricePerBox: Double,
        newPurchaseDiscountPercent: Double,
        newQuantityBoxes: Int
    ): Result<Unit> = runCatching {
        val cleanName = newName.trim()
        require(cleanName.isNotEmpty()) { "Medicine name is required" }
        require(newPurchasePricePerBox > 0.0) { "Purchased price must be greater than 0" }
        require(newPurchaseDiscountPercent in 0.0..100.0) { "Purchase discount % must be between 0 and 100" }
        require(newQuantityBoxes >= 0) { "Quantity cannot be negative" }

        medicineDao.update(
            medicine.copy(
                name = cleanName,
                purchasePricePerBox = BillingCalculator.round2(newPurchasePricePerBox),
                purchaseDiscountPercent = BillingCalculator.round2(newPurchaseDiscountPercent),
                quantityBoxes = newQuantityBoxes,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun addStockBoxes(medicineId: Long, additionalBoxes: Int): Result<Unit> = runCatching {
        require(additionalBoxes > 0) { "Enter boxes greater than 0" }
        medicineDao.restoreStock(medicineId, additionalBoxes, System.currentTimeMillis())
    }

    suspend fun deleteMedicine(medicine: MedicineEntity): Result<Unit> = runCatching {
        medicineDao.delete(medicine)
    }

    suspend fun submitInvoice(
        draftItems: List<DraftInvoiceItem>,
        customerName: String
    ): Result<InvoiceWithItems> = runCatching {
        require(draftItems.isNotEmpty()) { "Add at least one medicine item before submitting" }

        val cleanCustomer = customerName.trim().ifEmpty { "Walk-in Customer" }

        db.withTransaction {
            val now = System.currentTimeMillis()

            // Verify & deduct stock atomically per medicine
            val qtyByMedicine = draftItems.groupBy { it.medicineId }
                .mapValues { (_, items) -> items.sumOf { it.quantityBoxes } }

            for ((medId, neededQty) in qtyByMedicine) {
                val med = medicineDao.getById(medId)
                    ?: error("A selected medicine no longer exists in inventory")
                val rowsUpdated = medicineDao.deductStock(medId, neededQty, now)
                if (rowsUpdated == 0) {
                    error("Insufficient stock for ${med.name}. Available: ${med.quantityBoxes} box(es), Required: $neededQty")
                }
            }

            var grossSum = BigDecimal.ZERO
            var discountSum = BigDecimal.ZERO
            var afterDiscountSum = BigDecimal.ZERO
            var taxSum = BigDecimal.ZERO
            var netSum = BigDecimal.ZERO
            var costSum = BigDecimal.ZERO
            var profitSum = BigDecimal.ZERO
            var totalBoxes = 0

            for (item in draftItems) {
                grossSum = grossSum.add(BigDecimal.valueOf(item.calc.grossAmount))
                discountSum = discountSum.add(BigDecimal.valueOf(item.calc.discountAmount))
                afterDiscountSum = afterDiscountSum.add(BigDecimal.valueOf(item.calc.afterDiscountAmount))
                taxSum = taxSum.add(BigDecimal.valueOf(item.calc.taxAmount))
                netSum = netSum.add(BigDecimal.valueOf(item.calc.netAmount))
                costSum = costSum.add(BigDecimal.valueOf(item.calc.costAmount))
                profitSum = profitSum.add(BigDecimal.valueOf(item.calc.profitAmount))
                totalBoxes += item.quantityBoxes
            }

            val nextInvSeq = invoiceDao.getMaxInvoiceId() + 1
            val invoiceNumber = BillingCalculator.formatInvoiceNumber(nextInvSeq)

            val invoice = InvoiceEntity(
                invoiceNumber = invoiceNumber,
                customerName = cleanCustomer,
                totalGrossAmount = grossSum.setScale(2, RoundingMode.HALF_UP).toDouble(),
                totalDiscountAmount = discountSum.setScale(2, RoundingMode.HALF_UP).toDouble(),
                totalAfterDiscount = afterDiscountSum.setScale(2, RoundingMode.HALF_UP).toDouble(),
                totalTaxAmount = taxSum.setScale(2, RoundingMode.HALF_UP).toDouble(),
                totalNetAmount = netSum.setScale(2, RoundingMode.HALF_UP).toDouble(),
                totalCostAmount = costSum.setScale(2, RoundingMode.HALF_UP).toDouble(),
                totalProfitAmount = profitSum.setScale(2, RoundingMode.HALF_UP).toDouble(),
                totalBoxesSold = totalBoxes,
                createdAt = now
            )

            val invoiceId = invoiceDao.insertInvoice(invoice)
            val itemEntities = draftItems.map { draft ->
                InvoiceItemEntity(
                    invoiceId = invoiceId,
                    medicineId = draft.medicineId,
                    medicineCode = draft.medicineCode,
                    medicineName = draft.medicineName,
                    purchasePricePerBox = draft.purchasePricePerBox,
                    purchaseDiscountPercent = draft.purchaseDiscountPercent,
                    sellingPricePerBox = draft.sellingPricePerBox,
                    pricePerBoxAfterDiscount = draft.pricePerBoxAfterDiscount,
                    quantityBoxes = draft.quantityBoxes,
                    grossAmount = draft.calc.grossAmount,
                    discountPercent = draft.calc.discountPercent,
                    discountAmount = draft.calc.discountAmount,
                    afterDiscountAmount = draft.calc.afterDiscountAmount,
                    taxPercent = draft.calc.taxPercent,
                    taxAmount = draft.calc.taxAmount,
                    netAmount = draft.calc.netAmount,
                    costAmount = draft.calc.costAmount,
                    profitAmount = draft.calc.profitAmount
                )
            }

            invoiceDao.insertItems(itemEntities)
            InvoiceWithItems(invoice = invoice.copy(id = invoiceId), items = itemEntities)
        }
    }

    suspend fun deleteInvoice(
        invoiceWithItems: InvoiceWithItems,
        restoreStock: Boolean
    ): Result<Unit> = runCatching {
        db.withTransaction {
            if (restoreStock) {
                val now = System.currentTimeMillis()
                for (item in invoiceWithItems.items) {
                    val exists = medicineDao.getById(item.medicineId) != null
                    if (exists) {
                        medicineDao.restoreStock(item.medicineId, item.quantityBoxes, now)
                    }
                }
            }
            invoiceDao.deleteInvoice(invoiceWithItems.invoice)
        }
    }
}
