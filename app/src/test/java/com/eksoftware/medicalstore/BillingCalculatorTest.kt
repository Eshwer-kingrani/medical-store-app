package com.eksoftware.medicalstore

import com.eksoftware.medicalstore.data.entity.InvoiceEntity
import com.eksoftware.medicalstore.domain.BillingCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class BillingCalculatorTest {

    @Test
    fun discountSpreadMatchesBuyMinusSellExample() {
        // Base price 100.00/box, buy discount 5% -> cost 95.00/box
        // Selling discount 3% -> customer pays 97.00/box, full 970.00 for 10 boxes
        // Profit = 970.00 - 950.00 = 20.00 (exact 2% spread: 5% - 3% = 2%)
        val calc = BillingCalculator.calculateLineFromDiscounts(
            basePricePerBox = 100.00,
            purchaseDiscountPercent = 5.0,
            quantityBoxes = 10,
            sellingDiscountPercent = 3.0,
            taxPercent = 0.0
        )

        assertEquals(95.00, calc.netCostPerBox, 0.001)
        assertEquals(97.00, calc.pricePerBoxAfterDiscount, 0.001)
        assertEquals(1000.00, calc.grossAmount, 0.001)
        assertEquals(30.00, calc.discountAmount, 0.001)
        assertEquals(970.00, calc.afterDiscountAmount, 0.001)
        assertEquals(0.00, calc.taxAmount, 0.001)
        assertEquals(970.00, calc.netAmount, 0.001)
        assertEquals(950.00, calc.costAmount, 0.001)
        assertEquals(20.00, calc.profitAmount, 0.001)
        assertEquals(2.00, calc.profitDiscountPercent, 0.001)
    }

    @Test
    fun taxIsAppliedAfterDiscountNotOnGross() {
        // Purchased at 50.00/box, Selling at 100.00/box, Qty 10
        // Gross = 1000.00
        // Discount 10% = 100.00
        // After discount = 900.00
        // Tax 5% on 900.00 = 45.00 (NOT 50.00!)
        // Net = 945.00
        // Cost = 500.00
        // Profit = 900.00 - 500.00 = 400.00
        // Margin % = 400 / 900 * 100 = 44.44%
        // Markup % = 400 / 500 * 100 = 80.00%
        val calc = BillingCalculator.calculateLine(
            purchasePricePerBox = 50.00,
            sellingPricePerBox = 100.00,
            quantityBoxes = 10,
            discountPercent = 10.0,
            taxPercent = 5.0
        )

        assertEquals(1000.00, calc.grossAmount, 0.001)
        assertEquals(100.00, calc.discountAmount, 0.001)
        assertEquals(900.00, calc.afterDiscountAmount, 0.001)
        assertEquals(45.00, calc.taxAmount, 0.001)
        assertEquals(945.00, calc.netAmount, 0.001)
        assertEquals(500.00, calc.costAmount, 0.001)
        assertEquals(400.00, calc.profitAmount, 0.001)
        assertEquals(44.44, calc.profitMarginPercent, 0.001)
        assertEquals(80.00, calc.profitMarkupPercent, 0.001)
    }

    @Test
    fun emptyTaxDefaultsToZero() {
        val calc = BillingCalculator.calculateLine(
            purchasePricePerBox = 1024.00,
            sellingPricePerBox = 1200.00,
            quantityBoxes = 2,
            discountPercent = 5.0,
            taxPercent = 0.0
        )

        assertEquals(2400.00, calc.grossAmount, 0.001)
        assertEquals(120.00, calc.discountAmount, 0.001)
        assertEquals(2280.00, calc.afterDiscountAmount, 0.001)
        assertEquals(0.00, calc.taxAmount, 0.001)
        assertEquals(2280.00, calc.netAmount, 0.001)
        assertEquals(2048.00, calc.costAmount, 0.001)
        assertEquals(232.00, calc.profitAmount, 0.001)
    }

    @Test
    fun formatsMedicineAndInvoiceCodesAutomatically() {
        assertEquals("MED-0001", BillingCalculator.formatMedicineCode(1))
        assertEquals("MED-0042", BillingCalculator.formatMedicineCode(42))
        assertEquals("INV-0001", BillingCalculator.formatInvoiceNumber(1))
        assertEquals("INV-0123", BillingCalculator.formatInvoiceNumber(123))
    }

    @Test
    fun aggregatesMultiInvoiceProfitSummaryCorrectly() {
        val invoices = listOf(
            InvoiceEntity(
                id = 1,
                invoiceNumber = "INV-0001",
                totalGrossAmount = 1000.00,
                totalDiscountAmount = 100.00,
                totalAfterDiscount = 900.00,
                totalTaxAmount = 45.00,
                totalNetAmount = 945.00,
                totalCostAmount = 600.00,
                totalProfitAmount = 300.00,
                totalBoxesSold = 5
            ),
            InvoiceEntity(
                id = 2,
                invoiceNumber = "INV-0002",
                totalGrossAmount = 500.00,
                totalDiscountAmount = 0.00,
                totalAfterDiscount = 500.00,
                totalTaxAmount = 0.00,
                totalNetAmount = 500.00,
                totalCostAmount = 400.00,
                totalProfitAmount = 100.00,
                totalBoxesSold = 2
            )
        )

        val summary = BillingCalculator.calculateProfitSummary(invoices)
        assertEquals(2, summary.invoiceCount)
        assertEquals(7, summary.totalBoxesSold)
        assertEquals(1500.00, summary.totalGrossSales, 0.001)
        assertEquals(100.00, summary.totalDiscountGiven, 0.001)
        assertEquals(1400.00, summary.totalAfterDiscount, 0.001)
        assertEquals(45.00, summary.totalTaxCollected, 0.001)
        assertEquals(1445.00, summary.totalNetAmount, 0.001)
        assertEquals(1000.00, summary.totalCostAmount, 0.001)
        assertEquals(400.00, summary.totalProfitAmount, 0.001)
        // Margin = 400 / 1400 = 28.57%
        assertEquals(28.57, summary.profitMarginPercent, 0.001)
        // Markup = 400 / 1000 = 40.00%
        assertEquals(40.00, summary.profitMarkupPercent, 0.001)
    }
}
