package com.eksoftware.medicalstore.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.eksoftware.medicalstore.data.model.InvoiceWithItems
import com.eksoftware.medicalstore.domain.BillingCalculator
import com.eksoftware.medicalstore.domain.Formatters
import com.eksoftware.medicalstore.domain.ProfitSummary
import java.io.File
import java.io.FileOutputStream

data class GeneratedPdfResult(
    val fileName: String,
    val shareUri: Uri,
    val savedLocationLabel: String
)

object PdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 width in points
    private const val PAGE_HEIGHT = 842 // A4 height in points
    private const val MARGIN = 28f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2 // 539f

    private const val OWNER_NAME = "Hitesh Kumar"
    private const val OWNER_PHONE = "03337209011"
    private const val SOFTWARE_CREDIT = "software by EK software"

    private val TEAL_DARK = Color.parseColor("#0F766E")
    private val TEAL_LIGHT = Color.parseColor("#CCFBF1")
    private val TEAL_SOFT = Color.parseColor("#F0FDFA")
    private val TEXT_DARK = Color.parseColor("#0F172A")
    private val TEXT_MUTED = Color.parseColor("#475569")
    private val BORDER_COLOR = Color.parseColor("#CBD5E1")
    private val ROW_ALT = Color.parseColor("#F8FAFC")
    private val GREEN_PROFIT = Color.parseColor("#15803D")
    private val RED_LOSS = Color.parseColor("#B91C1C")

    fun generateInvoicePdf(
        context: Context,
        invoiceWithItems: InvoiceWithItems
    ): GeneratedPdfResult {
        val inv = invoiceWithItems.invoice
        val items = invoiceWithItems.items
        val doc = PdfDocument()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6FFFA")
            textSize = 9.5f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_MUTED
            textSize = 8.5f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 8f
        }
        val smallBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val smallPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 7.3f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BORDER_COLOR
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }

        // Column widths summing to CONTENT_WIDTH (539f)
        val colWidths = floatArrayOf(24f, 50f, 114f, 26f, 48f, 52f, 59f, 52f, 56f, 58f)
        val colHeaders = arrayOf("S.No", "Code", "Medicine", "Qty", "Rate", "Gross", "Disc", "Taxable", "Tax", "Net Amt")
        val colRightAlign = booleanArrayOf(false, false, false, true, true, true, true, true, true, true)

        var pageNo = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNo).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas

        fun drawInvoiceHeader(isContinuation: Boolean): Float {
            // Teal Banner
            fillPaint.color = TEAL_DARK
            canvas.drawRoundRect(
                RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 68f),
                6f, 6f, fillPaint
            )
            canvas.drawText("MEDICAL STORE", MARGIN + 14f, MARGIN + 27f, titlePaint)
            canvas.drawText(
                if (isContinuation) "SALE INVOICE (CONTINUED)" else "SALE INVOICE / BILL",
                MARGIN + 14f, MARGIN + 44f, subtitlePaint
            )
            canvas.drawText("Owner: $OWNER_NAME  |  $OWNER_PHONE", MARGIN + 14f, MARGIN + 58f, subtitlePaint)

            // Right side invoice meta inside banner
            val rightX = PAGE_WIDTH - MARGIN - 14f
            val invMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val metaSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E6FFFA")
                textSize = 8.5f
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(inv.invoiceNumber, rightX, MARGIN + 25f, invMetaPaint)
            canvas.drawText(Formatters.dateTime(inv.createdAt), rightX, MARGIN + 41f, metaSubPaint)
            canvas.drawText("Customer: ${inv.customerName}", rightX, MARGIN + 56f, metaSubPaint)

            return MARGIN + 82f
        }

        fun drawTableHeader(startY: Float): Float {
            fillPaint.color = TEAL_LIGHT
            canvas.drawRect(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 22f, fillPaint)
            canvas.drawRect(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 22f, strokePaint)

            var x = MARGIN
            colHeaders.forEachIndexed { idx, title ->
                val w = colWidths[idx]
                smallBoldPaint.textAlign = if (colRightAlign[idx]) Paint.Align.RIGHT else Paint.Align.LEFT
                val drawX = if (colRightAlign[idx]) x + w - 3f else x + 3f
                canvas.drawText(title, drawX, startY + 14f, smallBoldPaint)
                x += w
            }
            smallBoldPaint.textAlign = Paint.Align.LEFT
            return startY + 22f
        }

        fun drawFooter(c: Canvas, includeContactBlock: Boolean, currentPage: Int) {
            val lineY = PAGE_HEIGHT - 68f
            c.drawLine(MARGIN, lineY, PAGE_WIDTH - MARGIN, lineY, strokePaint)

            if (includeContactBlock) {
                val ownerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = TEXT_DARK
                    textSize = 10f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val phonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = TEXT_MUTED
                    textSize = 9.5f
                    textAlign = Paint.Align.CENTER
                }
                c.drawText(OWNER_NAME, PAGE_WIDTH / 2f, lineY + 16f, ownerPaint)
                c.drawText(OWNER_PHONE, PAGE_WIDTH / 2f, lineY + 30f, phonePaint)
            }

            val creditPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = TEAL_DARK
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            c.drawText(SOFTWARE_CREDIT, PAGE_WIDTH / 2f, PAGE_HEIGHT - 22f, creditPaint)

            val pgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = TEXT_MUTED
                textSize = 7.5f
                textAlign = Paint.Align.RIGHT
            }
            c.drawText("Page $currentPage", PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 22f, pgPaint)
        }

        var y = drawInvoiceHeader(isContinuation = false)

        // Small note explaining tax basis
        canvas.drawText("All prices are per box (${Formatters.CURRENCY_SYMBOL}). Tax (if applicable) is calculated on the amount after discount.", MARGIN, y, labelPaint)
        y += 10f

        y = drawTableHeader(y)
        val rowHeight = 24f
        val maxContentY = PAGE_HEIGHT - 92f

        items.forEachIndexed { index, item ->
            if (y + rowHeight > maxContentY) {
                drawFooter(canvas, includeContactBlock = false, currentPage = pageNo)
                doc.finishPage(page)
                pageNo++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNo).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = drawInvoiceHeader(isContinuation = true)
                y = drawTableHeader(y)
            }

            if (index % 2 == 1) {
                fillPaint.color = ROW_ALT
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, fillPaint)
            }
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, strokePaint)

            val discText = if (item.discountPercent > 0.0 || item.discountAmount > 0.0) {
                "${Formatters.percent(item.discountPercent)}"
            } else "-"
            val discAmtSub = if (item.discountAmount > 0.0) Formatters.amountOnly(item.discountAmount) else "0.00"

            val taxText = if (item.taxPercent > 0.0 || item.taxAmount > 0.0) {
                "${Formatters.percent(item.taxPercent)}"
            } else "N/A"
            val taxAmtSub = if (item.taxAmount > 0.0) Formatters.amountOnly(item.taxAmount) else "0.00"

            val nameEllipsized = TextUtils.ellipsize(
                item.medicineName, smallPaint, colWidths[2] - 6f, TextUtils.TruncateAt.END
            ).toString()

            var x = MARGIN
            // 0: S.No
            smallPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("${index + 1}", x + 3f, y + 14.5f, smallPaint)
            x += colWidths[0]
            // 1: Code
            canvas.drawText(item.medicineCode, x + 3f, y + 14.5f, smallPaint)
            x += colWidths[1]
            // 2: Medicine Name
            canvas.drawText(nameEllipsized, x + 3f, y + 14.5f, smallBoldPaint)
            x += colWidths[2]
            // 3: Qty
            smallPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${item.quantityBoxes}", x + colWidths[3] - 3f, y + 14.5f, smallPaint)
            x += colWidths[3]
            // 4: Rate
            canvas.drawText(Formatters.amountOnly(item.sellingPricePerBox), x + colWidths[4] - 3f, y + 14.5f, smallPaint)
            x += colWidths[4]
            // 5: Gross
            canvas.drawText(Formatters.amountOnly(item.grossAmount), x + colWidths[5] - 3f, y + 14.5f, smallPaint)
            x += colWidths[5]
            // 6: Disc (% + amt stacked)
            canvas.drawText(discText, x + colWidths[6] - 3f, y + 10f, smallPaint)
            canvas.drawText(discAmtSub, x + colWidths[6] - 3f, y + 19.5f, smallPaint)
            x += colWidths[6]
            // 7: Taxable (After Discount: full + per-box stacked)
            val perBoxAfterDisc = if (item.pricePerBoxAfterDiscount > 0.0) {
                item.pricePerBoxAfterDiscount
            } else if (item.quantityBoxes > 0) {
                BillingCalculator.round2(item.afterDiscountAmount / item.quantityBoxes)
            } else 0.0
            canvas.drawText(Formatters.amountOnly(item.afterDiscountAmount), x + colWidths[7] - 3f, y + 10f, smallPaint)
            canvas.drawText("@${Formatters.amountOnly(perBoxAfterDisc)}", x + colWidths[7] - 3f, y + 19.5f, smallPaint)
            x += colWidths[7]
            // 8: Tax (% + amt stacked)
            canvas.drawText(taxText, x + colWidths[8] - 3f, y + 10f, smallPaint)
            canvas.drawText(taxAmtSub, x + colWidths[8] - 3f, y + 19.5f, smallPaint)
            x += colWidths[8]
            // 9: Net Amount
            smallBoldPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(Formatters.amountOnly(item.netAmount), x + colWidths[9] - 3f, y + 14.5f, smallBoldPaint)
            smallBoldPaint.textAlign = Paint.Align.LEFT
            smallPaint.textAlign = Paint.Align.LEFT

            y += rowHeight
        }

        // Totals Summary Box
        y += 14f
        val summaryHeight = 132f
        if (y + summaryHeight > PAGE_HEIGHT - 84f) {
            drawFooter(canvas, includeContactBlock = false, currentPage = pageNo)
            doc.finishPage(page)
            pageNo++
            pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNo).create()
            page = doc.startPage(pageInfo)
            canvas = page.canvas
            y = drawInvoiceHeader(isContinuation = true)
        }

        val boxLeft = PAGE_WIDTH - MARGIN - 245f
        val boxRight = PAGE_WIDTH - MARGIN
        fillPaint.color = TEAL_SOFT
        canvas.drawRoundRect(RectF(boxLeft, y, boxRight, y + summaryHeight), 6f, 6f, fillPaint)
        canvas.drawRoundRect(RectF(boxLeft, y, boxRight, y + summaryHeight), 6f, 6f, strokePaint)

        // Left side meta note
        canvas.drawText("Total Items: ${items.size}", MARGIN + 4f, y + 18f, boldPaint)
        canvas.drawText("Total Boxes Sold: ${inv.totalBoxesSold}", MARGIN + 4f, y + 34f, textPaint)
        canvas.drawText("Thank you for your business!", MARGIN + 4f, y + 58f, labelPaint)

        fun drawSummaryRow(label: String, value: String, rowY: Float, isBold: Boolean = false, color: Int = TEXT_DARK) {
            val lPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = if (isBold) TEXT_DARK else TEXT_MUTED
                textSize = if (isBold) 10.5f else 9f
                typeface = if (isBold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
            }
            val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = if (isBold) 11f else 9f
                typeface = if (isBold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(label, boxLeft + 12f, rowY, lPaint)
            canvas.drawText(value, boxRight - 12f, rowY, vPaint)
        }

        drawSummaryRow("Total Gross Price:", Formatters.money(inv.totalGrossAmount), y + 20f)
        drawSummaryRow("Total Discount:", "- ${Formatters.money(inv.totalDiscountAmount)}", y + 38f)
        drawSummaryRow("After Discount (Taxable):", Formatters.money(inv.totalAfterDiscount), y + 56f)
        drawSummaryRow("Total Tax:", "+ ${Formatters.money(inv.totalTaxAmount)}", y + 74f)
        canvas.drawLine(boxLeft + 10f, y + 86f, boxRight - 10f, y + 86f, strokePaint)

        // Highlight bar for Net Payable
        fillPaint.color = TEAL_DARK
        canvas.drawRoundRect(RectF(boxLeft + 6f, y + 93f, boxRight - 6f, y + 122f), 4f, 4f, fillPaint)
        val netLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val netVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("NET AMOUNT:", boxLeft + 14f, y + 111.5f, netLabel)
        canvas.drawText(Formatters.money(inv.totalNetAmount), boxRight - 14f, y + 112f, netVal)

        drawFooter(canvas, includeContactBlock = true, currentPage = pageNo)
        doc.finishPage(page)

        val fileName = "Invoice_${inv.invoiceNumber}_${Formatters.fileStamp()}.pdf"
        val result = savePdfDocument(context, doc, fileName)
        doc.close()
        return result
    }

    fun generateHistoryReportPdf(
        context: Context,
        reportTitle: String,
        periodLabel: String,
        invoices: List<InvoiceWithItems>,
        summary: ProfitSummary
    ): GeneratedPdfResult {
        val doc = PdfDocument()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6FFFA")
            textSize = 9f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEAL_DARK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_MUTED
            textSize = 8f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val itemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 7.4f
        }
        val itemBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 7.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BORDER_COLOR
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }

        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNo).create())
        var canvas = page.canvas

        fun drawHeader(isContinuation: Boolean): Float {
            fillPaint.color = TEAL_DARK
            canvas.drawRoundRect(RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 60f), 6f, 6f, fillPaint)
            canvas.drawText(
                if (isContinuation) "$reportTitle (Continued)" else reportTitle,
                MARGIN + 14f, MARGIN + 25f, titlePaint
            )
            canvas.drawText("Period: $periodLabel  |  Generated: ${Formatters.dateTime(System.currentTimeMillis())}", MARGIN + 14f, MARGIN + 43f, subtitlePaint)
            return MARGIN + 74f
        }

        fun drawFooter(c: Canvas, includeContact: Boolean, pg: Int) {
            val lineY = PAGE_HEIGHT - 68f
            c.drawLine(MARGIN, lineY, PAGE_WIDTH - MARGIN, lineY, strokePaint)
            if (includeContact) {
                val ownerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = TEXT_DARK
                    textSize = 10f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val phonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = TEXT_MUTED
                    textSize = 9.5f
                    textAlign = Paint.Align.CENTER
                }
                c.drawText(OWNER_NAME, PAGE_WIDTH / 2f, lineY + 16f, ownerPaint)
                c.drawText(OWNER_PHONE, PAGE_WIDTH / 2f, lineY + 30f, phonePaint)
            }
            val creditPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = TEAL_DARK
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            c.drawText(SOFTWARE_CREDIT, PAGE_WIDTH / 2f, PAGE_HEIGHT - 22f, creditPaint)
            val pgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = TEXT_MUTED
                textSize = 7.5f
                textAlign = Paint.Align.RIGHT
            }
            c.drawText("Page $pg", PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 22f, pgPaint)
        }

        fun newPage(): Float {
            drawFooter(canvas, includeContact = false, pg = pageNo)
            doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNo).create())
            canvas = page.canvas
            return drawHeader(isContinuation = true)
        }

        var y = drawHeader(isContinuation = false)

        // Summary KPI Block
        canvas.drawText("PROFIT & SALES SUMMARY", MARGIN, y, sectionPaint)
        y += 8f
        val boxHeight = 96f
        fillPaint.color = TEAL_SOFT
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + boxHeight), 6f, 6f, fillPaint)
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + boxHeight), 6f, 6f, strokePaint)

        val colW = CONTENT_WIDTH / 3f
        fun drawKpi(col: Int, row: Int, label: String, value: String, valueColor: Int = TEXT_DARK) {
            val kx = MARGIN + col * colW + 12f
            val ky = y + 20f + row * 30f
            canvas.drawText(label, kx, ky, labelPaint)
            val vp = Paint(valuePaint).apply { color = valueColor }
            canvas.drawText(value, kx, ky + 13f, vp)
        }

        val profitColor = if (summary.totalProfitAmount >= 0) GREEN_PROFIT else RED_LOSS

        drawKpi(0, 0, "Invoices / Boxes Sold", "${summary.invoiceCount} inv / ${summary.totalBoxesSold} boxes")
        drawKpi(1, 0, "Total Gross Sales", Formatters.money(summary.totalGrossSales))
        drawKpi(2, 0, "Total Discount Given", Formatters.money(summary.totalDiscountGiven))

        drawKpi(0, 1, "After Discount (Net Sales)", Formatters.money(summary.totalAfterDiscount))
        drawKpi(1, 1, "Total Tax Collected", Formatters.money(summary.totalTaxCollected))
        drawKpi(2, 1, "Total Net Bill Amount", Formatters.money(summary.totalNetAmount))

        drawKpi(0, 2, "Total Purchase Cost (COGS)", Formatters.money(summary.totalCostAmount))
        drawKpi(1, 2, "Total Profit (Amount)", Formatters.money(summary.totalProfitAmount), profitColor)
        drawKpi(
            2, 2,
            "Profit % (Margin / Markup)",
            "${Formatters.percent(summary.profitMarginPercent)} / ${Formatters.percent(summary.profitMarkupPercent)}",
            profitColor
        )

        y += boxHeight + 18f
        canvas.drawText("SELLING HISTORY DETAILS (${invoices.size} Invoices)", MARGIN, y, sectionPaint)
        y += 10f

        val maxContentY = PAGE_HEIGHT - 84f

        if (invoices.isEmpty()) {
            canvas.drawText("No sales recorded for this selected period.", MARGIN, y + 16f, labelPaint)
        } else {
            invoices.forEach { entry ->
                val inv = entry.invoice
                val neededHeight = 32f + (entry.items.size * 15f) + 12f
                if (y + minOf(neededHeight, 90f) > maxContentY) {
                    y = newPage()
                }

                // Invoice header strip
                fillPaint.color = TEAL_LIGHT
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, fillPaint)
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, strokePaint)

                itemBoldPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(
                    "${inv.invoiceNumber}  |  ${Formatters.dateTime(inv.createdAt)}  |  ${inv.customerName}",
                    MARGIN + 6f, y + 13f, itemBoldPaint
                )

                val invMargin = if (inv.totalAfterDiscount > 0) {
                    BillingCalculator.round2((inv.totalProfitAmount / inv.totalAfterDiscount) * 100.0)
                } else 0.0

                itemBoldPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(
                    "Net: ${Formatters.money(inv.totalNetAmount)}  |  Profit: ${Formatters.money(inv.totalProfitAmount)} (${Formatters.percent(invMargin)})",
                    PAGE_WIDTH - MARGIN - 6f, y + 13f, itemBoldPaint
                )
                itemBoldPaint.textAlign = Paint.Align.LEFT
                y += 20f

                // Medicine lines
                entry.items.forEachIndexed { idx, item ->
                    if (y + 15f > maxContentY) {
                        y = newPage()
                    }
                    if (idx % 2 == 1) {
                        fillPaint.color = ROW_ALT
                        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 15f, fillPaint)
                    }
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 15f, strokePaint)

                    val nameStr = TextUtils.ellipsize(
                        "${item.medicineCode} ${item.medicineName}",
                        itemPaint, 165f, TextUtils.TruncateAt.END
                    ).toString()
                    itemPaint.textAlign = Paint.Align.LEFT
                    canvas.drawText(nameStr, MARGIN + 6f, y + 10.5f, itemPaint)
                    canvas.drawText(
                        "${item.quantityBoxes} x ${Formatters.amountOnly(item.sellingPricePerBox)}",
                        MARGIN + 176f, y + 10.5f, itemPaint
                    )
                    canvas.drawText(
                        "Gross:${Formatters.amountOnly(item.grossAmount)}",
                        MARGIN + 245f, y + 10.5f, itemPaint
                    )
                    canvas.drawText(
                        "Disc:${Formatters.percent(item.discountPercent)}(${Formatters.amountOnly(item.discountAmount)})",
                        MARGIN + 318f, y + 10.5f, itemPaint
                    )
                    canvas.drawText(
                        "Tax:${Formatters.percent(item.taxPercent)}(${Formatters.amountOnly(item.taxAmount)})",
                        MARGIN + 402f, y + 10.5f, itemPaint
                    )
                    itemPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(
                        "Net:${Formatters.amountOnly(item.netAmount)}",
                        PAGE_WIDTH - MARGIN - 6f, y + 10.5f, itemPaint
                    )
                    itemPaint.textAlign = Paint.Align.LEFT
                    y += 15f
                }

                // Invoice subtotal line
                fillPaint.color = Color.WHITE
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 14f, fillPaint)
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 14f, strokePaint)
                itemPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(
                    "Gross: ${Formatters.money(inv.totalGrossAmount)}  |  Disc: ${Formatters.money(inv.totalDiscountAmount)}  |  After Disc: ${Formatters.money(inv.totalAfterDiscount)}  |  Tax: ${Formatters.money(inv.totalTaxAmount)}  |  Cost: ${Formatters.money(inv.totalCostAmount)}",
                    MARGIN + 6f, y + 10f, itemPaint
                )
                y += 22f
            }
        }

        drawFooter(canvas, includeContact = true, pg = pageNo)
        doc.finishPage(page)

        val safeName = periodLabel.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val fileName = "SalesReport_${safeName}_${Formatters.fileStamp()}.pdf"
        val result = savePdfDocument(context, doc, fileName)
        doc.close()
        return result
    }

    private fun savePdfDocument(
        context: Context,
        document: PdfDocument,
        fileName: String
    ): GeneratedPdfResult {
        // 1. Save shareable cache copy for FileProvider (always works on every API level)
        val cacheDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val cacheFile = File(cacheDir, fileName)
        FileOutputStream(cacheFile).use { out ->
            document.writeTo(out)
        }
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )

        // 2. Also export a user-visible copy into Downloads/MedicalStore
        var savedLabel = "App Storage (${cacheFile.name})"
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MedicalStore")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        cacheFile.inputStream().use { input -> input.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    savedLabel = "Downloads/MedicalStore/$fileName"
                }
            } else {
                val downloadsDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "MedicalStore"
                ).apply { mkdirs() }
                val destFile = File(downloadsDir, fileName)
                cacheFile.copyTo(destFile, overwrite = true)
                savedLabel = "Downloads/MedicalStore/$fileName"
            }
        }.onFailure {
            // Fallback: app-specific external Documents directory
            val appDocs = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            if (appDocs != null) {
                val dest = File(appDocs, fileName)
                cacheFile.copyTo(dest, overwrite = true)
                savedLabel = "Android/data/${context.packageName}/files/Documents/$fileName"
            }
        }

        return GeneratedPdfResult(
            fileName = fileName,
            shareUri = shareUri,
            savedLocationLabel = savedLabel
        )
    }

    fun openPdfIntent(uri: Uri): Intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    fun sharePdfIntent(uri: Uri, title: String): Intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
