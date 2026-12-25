package com.eksoftware.medicalstore.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eksoftware.medicalstore.MedicalStoreApp
import com.eksoftware.medicalstore.data.entity.MedicineEntity
import com.eksoftware.medicalstore.data.model.InvoiceWithItems
import com.eksoftware.medicalstore.domain.BillingCalculator
import com.eksoftware.medicalstore.domain.DailyProfitRow
import com.eksoftware.medicalstore.domain.DraftInvoiceItem
import com.eksoftware.medicalstore.domain.Formatters
import com.eksoftware.medicalstore.domain.ProfitSummary
import com.eksoftware.medicalstore.pdf.GeneratedPdfResult
import com.eksoftware.medicalstore.pdf.PdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.UUID

data class DashboardStats(
    val todaySummary: ProfitSummary = ProfitSummary(),
    val monthSummary: ProfitSummary = ProfitSummary(),
    val totalMedicines: Int = 0,
    val totalBoxesInStock: Int = 0,
    val lowStockCount: Int = 0,
    val totalInventoryValue: Double = 0.0
)

class StoreViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as MedicalStoreApp).repository

    val medicines: StateFlow<List<MedicineEntity>> = repository.medicinesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices: StateFlow<List<InvoiceWithItems>> = repository.invoicesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _draftItems = MutableStateFlow<List<DraftInvoiceItem>>(emptyList())
    val draftItems: StateFlow<List<DraftInvoiceItem>> = _draftItems.asStateFlow()

    private val _draftCustomerName = MutableStateFlow("")
    val draftCustomerName: StateFlow<String> = _draftCustomerName.asStateFlow()

    private val _lastSubmittedInvoice = MutableStateFlow<InvoiceWithItems?>(null)
    val lastSubmittedInvoice: StateFlow<InvoiceWithItems?> = _lastSubmittedInvoice.asStateFlow()

    private val _nextSerialNo = MutableStateFlow(1)
    val nextSerialNo: StateFlow<Int> = _nextSerialNo.asStateFlow()

    private val _nextInvoiceNumber = MutableStateFlow("INV-0001")
    val nextInvoiceNumber: StateFlow<String> = _nextInvoiceNumber.asStateFlow()

    val dashboardStats: StateFlow<DashboardStats> = combine(medicines, invoices) { meds, invs ->
        val startToday = Formatters.startOfToday()
        val endToday = Formatters.endOfToday()
        val now = Calendar.getInstance()
        val startMonth = Formatters.startOfMonth(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
        val endMonth = Formatters.endOfMonth(now.get(Calendar.YEAR), now.get(Calendar.MONTH))

        val todayInvs = invs.map { it.invoice }.filter { it.createdAt in startToday..endToday }
        val monthInvs = invs.map { it.invoice }.filter { it.createdAt in startMonth..endMonth }

        DashboardStats(
            todaySummary = BillingCalculator.calculateProfitSummary(todayInvs),
            monthSummary = BillingCalculator.calculateProfitSummary(monthInvs),
            totalMedicines = meds.size,
            totalBoxesInStock = meds.sumOf { it.quantityBoxes },
            lowStockCount = meds.count { it.quantityBoxes <= 5 },
            totalInventoryValue = BillingCalculator.round2(
                meds.sumOf {
                    BillingCalculator.calculateNetCostPerBox(
                        it.purchasePricePerBox,
                        it.purchaseDiscountPercent
                    ) * it.quantityBoxes
                }
            )
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    init {
        refreshCounters()
    }

    fun refreshCounters() {
        viewModelScope.launch {
            _nextSerialNo.value = repository.getNextSerialNo()
            _nextInvoiceNumber.value = repository.getNextInvoiceNumber()
        }
    }

    fun getDraftQuantityForMedicine(medicineId: Long): Int {
        return _draftItems.value
            .filter { it.medicineId == medicineId }
            .sumOf { it.quantityBoxes }
    }

    fun addMedicine(
        name: String,
        purchasePriceText: String,
        purchaseDiscountText: String,
        quantityText: String,
        onResult: (Result<MedicineEntity>) -> Unit
    ) {
        val price = purchasePriceText.trim().toDoubleOrNull()
        val buyDisc = purchaseDiscountText.trim().let { if (it.isEmpty()) 0.0 else it.toDoubleOrNull() }
        val qty = quantityText.trim().toIntOrNull()
        if (name.trim().isEmpty()) {
            onResult(Result.failure(IllegalArgumentException("Please enter medicine name")))
            return
        }
        if (price == null || price <= 0.0) {
            onResult(Result.failure(IllegalArgumentException("Enter a valid purchased price (e.g. 50.00)")))
            return
        }
        if (buyDisc == null || buyDisc < 0.0 || buyDisc > 100.0) {
            onResult(Result.failure(IllegalArgumentException("Enter a valid buy discount % (0 to 100)")))
            return
        }
        if (qty == null || qty < 0) {
            onResult(Result.failure(IllegalArgumentException("Enter a valid box quantity (0 or more)")))
            return
        }
        viewModelScope.launch {
            val res = repository.addMedicine(name, price, buyDisc, qty)
            refreshCounters()
            onResult(res)
        }
    }

    fun updateMedicine(
        medicine: MedicineEntity,
        name: String,
        purchasePriceText: String,
        purchaseDiscountText: String,
        quantityText: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        val price = purchasePriceText.trim().toDoubleOrNull()
        val buyDisc = purchaseDiscountText.trim().let { if (it.isEmpty()) 0.0 else it.toDoubleOrNull() }
        val qty = quantityText.trim().toIntOrNull()
        if (name.trim().isEmpty()) {
            onResult(Result.failure(IllegalArgumentException("Please enter medicine name")))
            return
        }
        if (price == null || price <= 0.0) {
            onResult(Result.failure(IllegalArgumentException("Enter a valid purchased price")))
            return
        }
        if (buyDisc == null || buyDisc < 0.0 || buyDisc > 100.0) {
            onResult(Result.failure(IllegalArgumentException("Enter a valid buy discount % (0 to 100)")))
            return
        }
        if (qty == null || qty < 0) {
            onResult(Result.failure(IllegalArgumentException("Enter a valid box quantity")))
            return
        }
        viewModelScope.launch {
            onResult(repository.updateMedicine(medicine, name, price, buyDisc, qty))
        }
    }

    fun restockMedicine(medicineId: Long, addedBoxesText: String, onResult: (Result<Unit>) -> Unit) {
        val qty = addedBoxesText.trim().toIntOrNull()
        if (qty == null || qty <= 0) {
            onResult(Result.failure(IllegalArgumentException("Enter boxes greater than 0")))
            return
        }
        viewModelScope.launch {
            onResult(repository.addStockBoxes(medicineId, qty))
        }
    }

    fun deleteMedicine(medicine: MedicineEntity, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteMedicine(medicine)
            refreshCounters()
            onResult(res)
        }
    }

    fun addDraftItem(
        medicine: MedicineEntity,
        quantityBoxes: Int,
        sellingDiscountPercent: Double,
        taxPercent: Double
    ): Result<DraftInvoiceItem> {
        if (quantityBoxes <= 0) {
            return Result.failure(IllegalArgumentException("Quantity must be at least 1 box"))
        }
        val alreadyInCart = getDraftQuantityForMedicine(medicine.id)
        val remainingStock = medicine.quantityBoxes - alreadyInCart
        if (quantityBoxes > remainingStock) {
            return Result.failure(
                IllegalArgumentException(
                    "Only $remainingStock box(es) remaining for ${medicine.name} (in cart: $alreadyInCart)"
                )
            )
        }
        if (sellingDiscountPercent < 0.0 || sellingDiscountPercent > 100.0) {
            return Result.failure(IllegalArgumentException("Selling discount % must be between 0 and 100"))
        }
        if (taxPercent < 0.0 || taxPercent > 100.0) {
            return Result.failure(IllegalArgumentException("Tax % must be between 0 and 100"))
        }

        val calc = BillingCalculator.calculateLineFromDiscounts(
            basePricePerBox = medicine.purchasePricePerBox,
            purchaseDiscountPercent = medicine.purchaseDiscountPercent,
            quantityBoxes = quantityBoxes,
            sellingDiscountPercent = sellingDiscountPercent,
            taxPercent = taxPercent
        )

        val item = DraftInvoiceItem(
            tempId = UUID.randomUUID().toString(),
            medicineId = medicine.id,
            medicineCode = medicine.code,
            medicineName = medicine.name,
            purchasePricePerBox = calc.netCostPerBox,
            purchaseDiscountPercent = calc.purchaseDiscountPercent,
            sellingPricePerBox = calc.basePricePerBox,
            pricePerBoxAfterDiscount = calc.pricePerBoxAfterDiscount,
            quantityBoxes = quantityBoxes,
            discountPercent = calc.discountPercent,
            taxPercent = calc.taxPercent,
            calc = calc
        )

        _draftItems.update { it + item }
        return Result.success(item)
    }

    fun removeDraftItem(tempId: String) {
        _draftItems.update { list -> list.filterNot { it.tempId == tempId } }
    }

    fun clearDraft() {
        _draftItems.value = emptyList()
        _draftCustomerName.value = ""
    }

    fun setDraftCustomerName(name: String) {
        _draftCustomerName.value = name
    }

    fun draftSummary(): ProfitSummary {
        val items = _draftItems.value
        val gross = items.sumOf { it.calc.grossAmount }
        val discount = items.sumOf { it.calc.discountAmount }
        val afterDisc = items.sumOf { it.calc.afterDiscountAmount }
        val tax = items.sumOf { it.calc.taxAmount }
        val net = items.sumOf { it.calc.netAmount }
        val cost = items.sumOf { it.calc.costAmount }
        val profit = items.sumOf { it.calc.profitAmount }
        val boxes = items.sumOf { it.quantityBoxes }
        val marginPct = if (afterDisc > 0) BillingCalculator.round2((profit / afterDisc) * 100.0) else 0.0
        val markupPct = if (cost > 0) BillingCalculator.round2((profit / cost) * 100.0) else 0.0
        return ProfitSummary(
            invoiceCount = if (items.isEmpty()) 0 else 1,
            totalBoxesSold = boxes,
            totalGrossSales = BillingCalculator.round2(gross),
            totalDiscountGiven = BillingCalculator.round2(discount),
            totalAfterDiscount = BillingCalculator.round2(afterDisc),
            totalTaxCollected = BillingCalculator.round2(tax),
            totalNetAmount = BillingCalculator.round2(net),
            totalCostAmount = BillingCalculator.round2(cost),
            totalProfitAmount = BillingCalculator.round2(profit),
            profitMarginPercent = marginPct,
            profitMarkupPercent = markupPct
        )
    }

    fun submitDraftInvoice(onResult: (Result<InvoiceWithItems>) -> Unit) {
        val items = _draftItems.value
        val customer = _draftCustomerName.value
        viewModelScope.launch {
            val result = repository.submitInvoice(items, customer)
            result.onSuccess { saved ->
                _lastSubmittedInvoice.value = saved
                clearDraft()
                refreshCounters()
            }
            onResult(result)
        }
    }

    fun deleteInvoice(
        invoiceWithItems: InvoiceWithItems,
        restoreStock: Boolean,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.deleteInvoice(invoiceWithItems, restoreStock)
            refreshCounters()
            onResult(result)
        }
    }

    fun buildDailyBreakdown(entries: List<InvoiceWithItems>): List<DailyProfitRow> {
        return entries
            .groupBy { Formatters.dayKey(it.invoice.createdAt) }
            .map { (dayKey, group) ->
                val summary = BillingCalculator.calculateProfitSummary(group.map { it.invoice })
                DailyProfitRow(
                    dayKey = dayKey,
                    displayDate = Formatters.dateOnly(group.first().invoice.createdAt),
                    invoiceCount = summary.invoiceCount,
                    boxesSold = summary.totalBoxesSold,
                    netSalesAfterDiscount = summary.totalAfterDiscount,
                    totalNetBill = summary.totalNetAmount,
                    costAmount = summary.totalCostAmount,
                    profitAmount = summary.totalProfitAmount,
                    profitMarginPercent = summary.profitMarginPercent,
                    profitMarkupPercent = summary.profitMarkupPercent
                )
            }
            .sortedByDescending { it.dayKey }
    }

    fun generateInvoicePdf(
        invoiceWithItems: InvoiceWithItems,
        onResult: (Result<GeneratedPdfResult>) -> Unit
    ) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    PdfGenerator.generateInvoicePdf(getApplication(), invoiceWithItems)
                }
            }
            onResult(res)
        }
    }

    fun generateHistoryReportPdf(
        reportTitle: String,
        periodLabel: String,
        entries: List<InvoiceWithItems>,
        onResult: (Result<GeneratedPdfResult>) -> Unit
    ) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val summary = BillingCalculator.calculateProfitSummary(entries.map { it.invoice })
                    PdfGenerator.generateHistoryReportPdf(
                        context = getApplication(),
                        reportTitle = reportTitle,
                        periodLabel = periodLabel,
                        invoices = entries,
                        summary = summary
                    )
                }
            }
            onResult(res)
        }
    }
}
