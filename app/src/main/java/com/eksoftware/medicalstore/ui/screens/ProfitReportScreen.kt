package com.eksoftware.medicalstore.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eksoftware.medicalstore.data.model.InvoiceWithItems
import com.eksoftware.medicalstore.domain.BillingCalculator
import com.eksoftware.medicalstore.domain.DailyProfitRow
import com.eksoftware.medicalstore.domain.Formatters
import com.eksoftware.medicalstore.ui.components.StatusBadge
import com.eksoftware.medicalstore.ui.components.StoreBrandingFooter
import com.eksoftware.medicalstore.ui.components.SummaryRow
import com.eksoftware.medicalstore.ui.theme.CardWhite
import com.eksoftware.medicalstore.ui.theme.LossRed
import com.eksoftware.medicalstore.ui.theme.LossRedBg
import com.eksoftware.medicalstore.ui.theme.ProfitGreen
import com.eksoftware.medicalstore.ui.theme.ProfitGreenBg
import com.eksoftware.medicalstore.ui.theme.SlateDark
import com.eksoftware.medicalstore.ui.theme.SlateMuted
import com.eksoftware.medicalstore.ui.theme.TealDark
import com.eksoftware.medicalstore.ui.theme.TealPrimary
import com.eksoftware.medicalstore.ui.theme.TealSoft
import java.util.Calendar

private enum class ReportMode(val label: String) {
    DAY("Specific Day"),
    MONTH("Monthly"),
    ALL("All Time")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfitReportScreen(
    invoices: List<InvoiceWithItems>,
    buildDailyBreakdown: (List<InvoiceWithItems>) -> List<DailyProfitRow>,
    onExportPdf: (title: String, periodLabel: String, filteredInvoices: List<InvoiceWithItems>) -> Unit
) {
    val context = LocalContext.current
    val now = remember { Calendar.getInstance() }

    var mode by remember { mutableStateOf(ReportMode.DAY) }

    var selectedYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(now.get(Calendar.DAY_OF_MONTH)) }

    var reportYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var reportMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH)) }

    val filteredInvoices = remember(invoices, mode, selectedYear, selectedMonth, selectedDay, reportYear, reportMonth) {
        when (mode) {
            ReportMode.DAY -> {
                val start = Formatters.startOfDay(selectedYear, selectedMonth, selectedDay)
                val end = Formatters.endOfDay(selectedYear, selectedMonth, selectedDay)
                invoices.filter { it.invoice.createdAt in start..end }
            }
            ReportMode.MONTH -> {
                val start = Formatters.startOfMonth(reportYear, reportMonth)
                val end = Formatters.endOfMonth(reportYear, reportMonth)
                invoices.filter { it.invoice.createdAt in start..end }
            }
            ReportMode.ALL -> invoices
        }
    }

    val periodLabel = remember(mode, selectedYear, selectedMonth, selectedDay, reportYear, reportMonth) {
        when (mode) {
            ReportMode.DAY -> Formatters.dateOnly(Formatters.startOfDay(selectedYear, selectedMonth, selectedDay))
            ReportMode.MONTH -> Formatters.monthYear(reportYear, reportMonth)
            ReportMode.ALL -> "All Time"
        }
    }

    val summary = remember(filteredInvoices) {
        BillingCalculator.calculateProfitSummary(filteredInvoices.map { it.invoice })
    }

    val dailyRows = remember(filteredInvoices, mode) {
        if (mode == ReportMode.MONTH || mode == ReportMode.ALL) {
            buildDailyBreakdown(filteredInvoices)
        } else emptyList()
    }

    val profitIsPositive = summary.totalProfitAmount >= 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Profit & Sales Reports",
                style = MaterialTheme.typography.headlineSmall,
                color = SlateDark
            )
            Text(
                text = "Detailed profit in amount (${Formatters.CURRENCY_SYMBOL}) & percentage (%) for any day or month",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted
            )
        }

        // Mode Switcher
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ReportMode.entries.forEachIndexed { idx, entry ->
                    SegmentedButton(
                        selected = mode == entry,
                        onClick = { mode = entry },
                        shape = SegmentedButtonDefaults.itemShape(idx, ReportMode.entries.size),
                        label = { Text(entry.label) }
                    )
                }
            }
        }

        // Period Picker Controls
        when (mode) {
            ReportMode.DAY -> {
                item {
                    OutlinedButton(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    selectedYear = y
                                    selectedMonth = m
                                    selectedDay = d
                                },
                                selectedYear,
                                selectedMonth,
                                selectedDay
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Selected Day: $periodLabel  (Tap to Change)",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            ReportMode.MONTH -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                if (reportMonth == 0) {
                                    reportMonth = 11
                                    reportYear--
                                } else {
                                    reportMonth--
                                }
                            }) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month")
                            }
                            Text(
                                text = periodLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TealDark
                            )
                            IconButton(onClick = {
                                if (reportMonth == 11) {
                                    reportMonth = 0
                                    reportYear++
                                } else {
                                    reportMonth++
                                }
                            }) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Next Month")
                            }
                        }
                    }
                }
            }
            ReportMode.ALL -> Unit
        }

        // Profit Highlight Hero Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (profitIsPositive) ProfitGreenBg else LossRedBg
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "NET PROFIT ($periodLabel)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (profitIsPositive) ProfitGreen else LossRed
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = Formatters.money(summary.totalProfitAmount),
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (profitIsPositive) ProfitGreen else LossRed
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.7f))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("Profit Margin %", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                Text(
                                    text = Formatters.percent(summary.profitMarginPercent),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (profitIsPositive) ProfitGreen else LossRed
                                )
                                Text("Profit ÷ Net Sales", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.7f))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("Markup / ROI %", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                Text(
                                    text = Formatters.percent(summary.profitMarkupPercent),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (profitIsPositive) ProfitGreen else LossRed
                                )
                                Text("Profit ÷ Cost", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            }
                        }
                    }
                }
            }
        }

        // Complete Breakdown Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Complete Financial Breakdown",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TealDark
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SummaryRow("Total Invoices", "${summary.invoiceCount}")
                    SummaryRow("Total Boxes Sold", "${summary.totalBoxesSold}")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    SummaryRow("Total Gross Sales", Formatters.money(summary.totalGrossSales))
                    SummaryRow("Total Discount Given", "- ${Formatters.money(summary.totalDiscountGiven)}")
                    SummaryRow("After Discount (Net Sales)", Formatters.money(summary.totalAfterDiscount), isBold = true)
                    SummaryRow("Total Tax Collected", "+ ${Formatters.money(summary.totalTaxCollected)}")
                    SummaryRow("Total Bill Amount (Net)", Formatters.money(summary.totalNetAmount), TealDark, isBold = true)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    SummaryRow("Total Purchase Cost (COGS)", Formatters.money(summary.totalCostAmount))
                    SummaryRow(
                        "Net Profit (Amount)",
                        Formatters.money(summary.totalProfitAmount),
                        if (profitIsPositive) ProfitGreen else LossRed,
                        isBold = true
                    )
                }
            }
        }

        // Export PDF Button
        item {
            Button(
                onClick = {
                    val title = when (mode) {
                        ReportMode.DAY -> "Daily Profit & Sales Report"
                        ReportMode.MONTH -> "Monthly Profit & Sales Report"
                        ReportMode.ALL -> "Complete Sales History & Profit Report"
                    }
                    onExportPdf(title, periodLabel, filteredInvoices)
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Download $periodLabel PDF Report",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Daily Breakdown inside Monthly / All Time
        if (dailyRows.isNotEmpty()) {
            item {
                Text(
                    text = "Daily Breakdown (${dailyRows.size} active day${if (dailyRows.size > 1) "s" else ""})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = SlateDark
                )
            }
            items(dailyRows, key = { it.dayKey }) { row ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = row.displayDate,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = SlateDark
                            )
                            StatusBadge(
                                text = "Profit: ${Formatters.money(row.profitAmount)}",
                                backgroundColor = if (row.profitAmount >= 0) ProfitGreenBg else LossRedBg,
                                contentColor = if (row.profitAmount >= 0) ProfitGreen else LossRed
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${row.invoiceCount} inv • ${row.boxesSold} box(es) • Net Bill: ${Formatters.money(row.totalNetBill)} • Cost: ${Formatters.money(row.costAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                        Text(
                            text = "Margin: ${Formatters.percent(row.profitMarginPercent)}  |  Markup: ${Formatters.percent(row.profitMarkupPercent)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TealDark
                        )
                    }
                }
            }
        } else if (filteredInvoices.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = TealSoft)
                ) {
                    Text(
                        text = "No sales were recorded for $periodLabel.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        item {
            StoreBrandingFooter(showOwnerDetails = true)
        }
    }
}
