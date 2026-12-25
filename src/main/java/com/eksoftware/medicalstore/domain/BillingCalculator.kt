package com.eksoftware.medicalstore.domain

import com.eksoftware.medicalstore.data.entity.InvoiceEntity
import java.math.BigDecimal
import java.math.RoundingMode

data class LineCalculation(
    val basePricePerBox: Double,
    val purchaseDiscountPercent: Double,
    val netCostPerBox: Double,
    val pricePerBoxAfterDiscount: Double,
    val grossAmount: Double,
    val discountPercent: Double,
    val discountAmount: Double,
    val afterDiscountAmount: Double,
    val taxPercent: Double,
    val taxAmount: Double,
    val netAmount: Double,
    val costAmount: Double,
    val profitAmount: Double,
    val profitDiscountPercent: Double,
    val profitMarginPercent: Double,
    val profitMarkupPercent: Double
)

object BillingCalculator {

    fun round2(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return BigDecimal.valueOf(value)
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()
    }

    /**
     * Calculates effective net purchase cost per box after supplier discount.
     * Example: Base Price = 100.00, Buy Discount = 5% -> Net Cost/Box = 95.00
     */
    fun calculateNetCostPerBox(basePricePerBox: Double, purchaseDiscountPercent: Double): Double {
        val safeBase = basePricePerBox.coerceAtLeast(0.0)
        val safeDisc = purchaseDiscountPercent.coerceIn(0.0, 100.0)
        val factor = BigDecimal.valueOf(100.0)
            .subtract(BigDecimal.valueOf(safeDisc))
            .divide(BigDecimal.valueOf(100.0), 6, RoundingMode.HALF_UP)
        return BigDecimal.valueOf(safeBase)
            .multiply(factor)
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()
    }

    /**
     * Discount-based pricing calculation for a medical store:
     * - Item is purchased at `basePricePerBox` with `purchaseDiscountPercent` (e.g. 5% off).
     * - Item is sold at `basePricePerBox` with `sellingDiscountPercent` (e.g. 3% off to customer).
     * - Profit % spread = purchaseDiscountPercent - sellingDiscountPercent (e.g. 5% - 3% = 2%).
     * - Tax (optional; 0 when empty) is applied on the amount AFTER discount.
     */
    fun calculateLineFromDiscounts(
        basePricePerBox: Double,
        purchaseDiscountPercent: Double,
        quantityBoxes: Int,
        sellingDiscountPercent: Double,
        taxPercent: Double
    ): LineCalculation {
        val safeBase = basePricePerBox.coerceAtLeast(0.0)
        val safeQty = quantityBoxes.coerceAtLeast(0)
        val safeBuyDisc = purchaseDiscountPercent.coerceIn(0.0, 100.0)
        val safeSellDisc = sellingDiscountPercent.coerceIn(0.0, 100.0)
        val safeTax = taxPercent.coerceIn(0.0, 100.0)

        val baseBD = BigDecimal.valueOf(safeBase)
        val qtyBD = BigDecimal.valueOf(safeQty.toLong())
        val hundred = BigDecimal.valueOf(100)

        val netCostPerBoxBD = baseBD
            .multiply(hundred.subtract(BigDecimal.valueOf(safeBuyDisc)))
            .divide(hundred, 6, RoundingMode.HALF_UP)

        val sellAfterDiscPerBoxBD = baseBD
            .multiply(hundred.subtract(BigDecimal.valueOf(safeSellDisc)))
            .divide(hundred, 6, RoundingMode.HALF_UP)

        val grossBD = baseBD.multiply(qtyBD)
            .setScale(2, RoundingMode.HALF_UP)

        val discBD = grossBD
            .multiply(BigDecimal.valueOf(safeSellDisc))
            .divide(hundred, 2, RoundingMode.HALF_UP)

        val afterDiscountBD = grossBD.subtract(discBD)
            .setScale(2, RoundingMode.HALF_UP)

        val taxBD = afterDiscountBD
            .multiply(BigDecimal.valueOf(safeTax))
            .divide(hundred, 2, RoundingMode.HALF_UP)

        val netBD = afterDiscountBD.add(taxBD)
            .setScale(2, RoundingMode.HALF_UP)

        val buyDiscAmtBD = grossBD
            .multiply(BigDecimal.valueOf(safeBuyDisc))
            .divide(hundred, 2, RoundingMode.HALF_UP)

        val costBD = grossBD.subtract(buyDiscAmtBD)
            .setScale(2, RoundingMode.HALF_UP)

        val profitBD = afterDiscountBD.subtract(costBD)
            .setScale(2, RoundingMode.HALF_UP)

        val afterDiscount = afterDiscountBD.toDouble()
        val cost = costBD.toDouble()
        val profit = profitBD.toDouble()

        val profitSpreadPct = round2(safeBuyDisc - safeSellDisc)
        val marginPct = if (afterDiscount > 0.0) round2((profit / afterDiscount) * 100.0) else 0.0
        val markupPct = if (cost > 0.0) round2((profit / cost) * 100.0) else 0.0

        return LineCalculation(
            basePricePerBox = round2(safeBase),
            purchaseDiscountPercent = round2(safeBuyDisc),
            netCostPerBox = netCostPerBoxBD.setScale(2, RoundingMode.HALF_UP).toDouble(),
            pricePerBoxAfterDiscount = sellAfterDiscPerBoxBD.setScale(2, RoundingMode.HALF_UP).toDouble(),
            grossAmount = grossBD.toDouble(),
            discountPercent = round2(safeSellDisc),
            discountAmount = discBD.toDouble(),
            afterDiscountAmount = afterDiscount,
            taxPercent = round2(safeTax),
            taxAmount = taxBD.toDouble(),
            netAmount = netBD.toDouble(),
            costAmount = cost,
            profitAmount = profit,
            profitDiscountPercent = profitSpreadPct,
            profitMarginPercent = marginPct,
            profitMarkupPercent = markupPct
        )
    }

    /**
     * Kept for general line calculation compatibility (explicit cost vs selling price).
     */
    fun calculateLine(
        purchasePricePerBox: Double,
        sellingPricePerBox: Double,
        quantityBoxes: Int,
        discountPercent: Double,
        taxPercent: Double
    ): LineCalculation {
        val safeQty = quantityBoxes.coerceAtLeast(0)
        val safeDisc = discountPercent.coerceIn(0.0, 100.0)
        val safeTax = taxPercent.coerceIn(0.0, 100.0)
        val hundred = BigDecimal.valueOf(100)

        val sellBD = BigDecimal.valueOf(sellingPricePerBox.coerceAtLeast(0.0))
        val grossBD = sellBD
            .multiply(BigDecimal.valueOf(safeQty.toLong()))
            .setScale(2, RoundingMode.HALF_UP)

        val discBD = grossBD
            .multiply(BigDecimal.valueOf(safeDisc))
            .divide(hundred, 2, RoundingMode.HALF_UP)

        val afterDiscountBD = grossBD.subtract(discBD)
            .setScale(2, RoundingMode.HALF_UP)

        val taxBD = afterDiscountBD
            .multiply(BigDecimal.valueOf(safeTax))
            .divide(hundred, 2, RoundingMode.HALF_UP)

        val netBD = afterDiscountBD.add(taxBD)
            .setScale(2, RoundingMode.HALF_UP)

        val costBD = BigDecimal.valueOf(purchasePricePerBox.coerceAtLeast(0.0))
            .multiply(BigDecimal.valueOf(safeQty.toLong()))
            .setScale(2, RoundingMode.HALF_UP)

        val profitBD = afterDiscountBD.subtract(costBD)
            .setScale(2, RoundingMode.HALF_UP)

        val perBoxAfterDisc = sellBD
            .multiply(hundred.subtract(BigDecimal.valueOf(safeDisc)))
            .divide(hundred, 2, RoundingMode.HALF_UP)
            .toDouble()

        val gross = grossBD.toDouble()
        val afterDiscount = afterDiscountBD.toDouble()
        val cost = costBD.toDouble()
        val profit = profitBD.toDouble()

        val marginPct = if (afterDiscount > 0.0) round2((profit / afterDiscount) * 100.0) else 0.0
        val markupPct = if (cost > 0.0) round2((profit / cost) * 100.0) else 0.0
        val grossProfitPct = if (gross > 0.0) round2((profit / gross) * 100.0) else 0.0

        return LineCalculation(
            basePricePerBox = round2(sellingPricePerBox.coerceAtLeast(0.0)),
            purchaseDiscountPercent = 0.0,
            netCostPerBox = round2(purchasePricePerBox.coerceAtLeast(0.0)),
            pricePerBoxAfterDiscount = perBoxAfterDisc,
            grossAmount = gross,
            discountPercent = round2(safeDisc),
            discountAmount = discBD.toDouble(),
            afterDiscountAmount = afterDiscount,
            taxPercent = round2(safeTax),
            taxAmount = taxBD.toDouble(),
            netAmount = netBD.toDouble(),
            costAmount = cost,
            profitAmount = profit,
            profitDiscountPercent = grossProfitPct,
            profitMarginPercent = marginPct,
            profitMarkupPercent = markupPct
        )
    }

    fun calculateProfitSummary(invoices: List<InvoiceEntity>): ProfitSummary {
        var gross = BigDecimal.ZERO
        var discount = BigDecimal.ZERO
        var afterDiscount = BigDecimal.ZERO
        var tax = BigDecimal.ZERO
        var net = BigDecimal.ZERO
        var cost = BigDecimal.ZERO
        var profit = BigDecimal.ZERO
        var boxes = 0

        for (inv in invoices) {
            gross = gross.add(BigDecimal.valueOf(inv.totalGrossAmount))
            discount = discount.add(BigDecimal.valueOf(inv.totalDiscountAmount))
            afterDiscount = afterDiscount.add(BigDecimal.valueOf(inv.totalAfterDiscount))
            tax = tax.add(BigDecimal.valueOf(inv.totalTaxAmount))
            net = net.add(BigDecimal.valueOf(inv.totalNetAmount))
            cost = cost.add(BigDecimal.valueOf(inv.totalCostAmount))
            profit = profit.add(BigDecimal.valueOf(inv.totalProfitAmount))
            boxes += inv.totalBoxesSold
        }

        val afterDiscountDouble = afterDiscount.setScale(2, RoundingMode.HALF_UP).toDouble()
        val costDouble = cost.setScale(2, RoundingMode.HALF_UP).toDouble()
        val profitDouble = profit.setScale(2, RoundingMode.HALF_UP).toDouble()

        val marginPct = if (afterDiscountDouble > 0.0) round2((profitDouble / afterDiscountDouble) * 100.0) else 0.0
        val markupPct = if (costDouble > 0.0) round2((profitDouble / costDouble) * 100.0) else 0.0

        return ProfitSummary(
            invoiceCount = invoices.size,
            totalBoxesSold = boxes,
            totalGrossSales = gross.setScale(2, RoundingMode.HALF_UP).toDouble(),
            totalDiscountGiven = discount.setScale(2, RoundingMode.HALF_UP).toDouble(),
            totalAfterDiscount = afterDiscountDouble,
            totalTaxCollected = tax.setScale(2, RoundingMode.HALF_UP).toDouble(),
            totalNetAmount = net.setScale(2, RoundingMode.HALF_UP).toDouble(),
            totalCostAmount = costDouble,
            totalProfitAmount = profitDouble,
            profitMarginPercent = marginPct,
            profitMarkupPercent = markupPct
        )
    }

    fun formatMedicineCode(serialNo: Int): String = "MED-%04d".format(serialNo)

    fun formatInvoiceNumber(sequenceNo: Long): String = "INV-%04d".format(sequenceNo)
}
