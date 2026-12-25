package com.eksoftware.medicalstore.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eksoftware.medicalstore.data.model.InvoiceWithItems
import com.eksoftware.medicalstore.domain.BillingCalculator
import com.eksoftware.medicalstore.domain.Formatters
import com.eksoftware.medicalstore.ui.components.StatusBadge
import com.eksoftware.medicalstore.ui.components.StoreBrandingFooter
import com.eksoftware.medicalstore.ui.theme.CardWhite
import com.eksoftware.medicalstore.ui.theme.LossRed
import com.eksoftware.medicalstore.ui.theme.ProfitGreen
import com.eksoftware.medicalstore.ui.theme.ProfitGreenBg
import com.eksoftware.medicalstore.ui.theme.SlateDark
import com.eksoftware.medicalstore.ui.theme.SlateMuted
import com.eksoftware.medicalstore.ui.theme.TealDark
import com.eksoftware.medicalstore.ui.theme.TealLight
import com.eksoftware.medicalstore.ui.theme.TealPrimary
import java.util.Calendar

private enum class HistoryFilter(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    THIS_MONTH("This Month")
}

@Composable
fun HistoryScreen(
    invoices: List<InvoiceWithItems>,
    onInvoiceClick: (Long) -> Unit,
    onDownloadSinglePdf: (InvoiceWithItems) -> Unit,
    onDownloadHistoryPdf: (periodLabel: String, filtered: List<InvoiceWithItems>) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }

    val filtered = remember(invoices, searchQuery, filter) {
        val now = Calendar.getInstance()
        val byPeriod = when (filter) {
            HistoryFilter.ALL -> invoices
            HistoryFilter.TODAY -> {
                val start = Formatters.startOfToday()
                val end = Formatters.endOfToday()
                invoices.filter { it.invoice.createdAt in start..end }
            }
            HistoryFilter.THIS_MONTH -> {
                val start = Formatters.startOfMonth(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
                val end = Formatters.endOfMonth(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
                invoices.filter { it.invoice.createdAt in start..end }
            }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) byPeriod
        else byPeriod.filter { entry ->
            entry.invoice.invoiceNumber.lowercase().contains(q) ||
                entry.invoice.customerName.lowercase().contains(q) ||
                entry.items.any {
                    it.medicineName.lowercase().contains(q) || it.medicineCode.lowercase().contains(q)
                }
        }
    }

    val periodLabel = remember(filter) {
        val now = Calendar.getInstance()
        when (filter) {
            HistoryFilter.ALL -> "All Time"
            HistoryFilter.TODAY -> Formatters.dateOnly(now.timeInMillis)
            HistoryFilter.THIS_MONTH -> Formatters.monthYear(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
        }
    }

    val summary = remember(filtered) {
        BillingCalculator.calculateProfitSummary(filtered.map { it.invoice })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Selling History",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SlateDark
                )
                Text(
                    text = "${filtered.size} invoice(s) • Net: ${Formatters.money(summary.totalNetAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
            }
            Button(
                onClick = { onDownloadHistoryPdf(periodLabel, filtered) },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("PDF", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search invoice #, customer, or medicine") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HistoryFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { filter = option },
                    label = { Text(option.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = SlateMuted.copy(alpha = 0.5f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No sales history found",
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateDark
                    )
                    Text(
                        text = "Submitted sale invoices will appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.invoice.id }) { entry ->
                    val inv = entry.invoice
                    val marginPct = if (inv.totalAfterDiscount > 0) {
                        BillingCalculator.round2((inv.totalProfitAmount / inv.totalAfterDiscount) * 100.0)
                    } else 0.0

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onInvoiceClick(inv.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusBadge(
                                        text = inv.invoiceNumber,
                                        backgroundColor = TealLight,
                                        contentColor = TealDark
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = inv.customerName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = SlateDark
                                    )
                                }
                                IconButton(
                                    onClick = { onDownloadSinglePdf(entry) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = "Download Bill PDF",
                                        tint = TealPrimary
                                    )
                                }
                            }

                            Text(
                                text = "${Formatters.dateTime(inv.createdAt)}  •  ${entry.items.size} item(s), ${inv.totalBoxesSold} box(es)",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Gross: ${Formatters.money(inv.totalGrossAmount)}  |  Disc: ${Formatters.money(inv.totalDiscountAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted
                                    )
                                    Text(
                                        text = "Net Bill: ${Formatters.money(inv.totalNetAmount)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SlateDark
                                    )
                                }
                                StatusBadge(
                                    text = "Profit: ${Formatters.money(inv.totalProfitAmount)} (${Formatters.percent(marginPct)})",
                                    backgroundColor = ProfitGreenBg,
                                    contentColor = if (inv.totalProfitAmount >= 0) ProfitGreen else LossRed
                                )
                            }
                        }
                    }
                }
                item {
                    StoreBrandingFooter(showOwnerDetails = false)
                }
            }
        }
    }
}
