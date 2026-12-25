package com.eksoftware.medicalstore.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.eksoftware.medicalstore.ui.components.SummaryRow
import com.eksoftware.medicalstore.ui.theme.CardWhite
import com.eksoftware.medicalstore.ui.theme.LossRed
import com.eksoftware.medicalstore.ui.theme.ProfitGreen
import com.eksoftware.medicalstore.ui.theme.SlateDark
import com.eksoftware.medicalstore.ui.theme.SlateMuted
import com.eksoftware.medicalstore.ui.theme.TealDark
import com.eksoftware.medicalstore.ui.theme.TealLight
import com.eksoftware.medicalstore.ui.theme.TealPrimary
import com.eksoftware.medicalstore.ui.theme.TealSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceDetailScreen(
    invoiceWithItems: InvoiceWithItems?,
    onDownloadPdf: (InvoiceWithItems) -> Unit,
    onSharePdf: (InvoiceWithItems) -> Unit,
    onDeleteInvoice: (InvoiceWithItems, restoreStock: Boolean) -> Unit,
    onBack: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var restoreStockChecked by remember { mutableStateOf(true) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = invoiceWithItems?.invoice?.invoiceNumber ?: "Invoice Detail",
                            style = MaterialTheme.typography.titleLarge
                        )
                        invoiceWithItems?.invoice?.let {
                            Text(
                                text = Formatters.dateTime(it.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (invoiceWithItems != null) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete invoice",
                                tint = LossRed
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardWhite)
            )
        }
    ) { padding ->
        if (invoiceWithItems == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Invoice not found", color = SlateMuted)
            }
            return@Scaffold
        }

        val inv = invoiceWithItems.invoice
        val marginPct = if (inv.totalAfterDiscount > 0) {
            BillingCalculator.round2((inv.totalProfitAmount / inv.totalAfterDiscount) * 100.0)
        } else 0.0
        val markupPct = if (inv.totalCostAmount > 0) {
            BillingCalculator.round2((inv.totalProfitAmount / inv.totalCostAmount) * 100.0)
        } else 0.0

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        SummaryRow("Customer", inv.customerName, isBold = false)
                        SummaryRow("Items / Boxes Sold", "${invoiceWithItems.items.size} item(s) / ${inv.totalBoxesSold} box(es)")
                        SummaryRow("Total Purchase Cost", Formatters.money(inv.totalCostAmount))
                    }
                }
            }

            item {
                Text(
                    text = "Sold Medicines",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = SlateDark
                )
            }

            itemsIndexed(invoiceWithItems.items) { idx, item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(
                                text = "#${idx + 1}",
                                backgroundColor = TealLight,
                                contentColor = TealDark
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = item.medicineName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SlateDark
                                )
                                Text(
                                    text = "${item.medicineCode}  •  ${item.quantityBoxes} box(es) × ${Formatters.money(item.sellingPricePerBox)}  (Cost: ${Formatters.money(item.purchasePricePerBox)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted
                                )
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SummaryRow("Gross Amount", Formatters.money(item.grossAmount))
                        SummaryRow("Discount (${Formatters.percent(item.discountPercent)})", "- ${Formatters.money(item.discountAmount)}")
                        SummaryRow("Rate After Disc / Box", Formatters.money(item.pricePerBoxAfterDiscount), TealDark)
                        SummaryRow("After Discount (Full)", Formatters.money(item.afterDiscountAmount))
                        SummaryRow("Tax (${if (item.taxPercent > 0) Formatters.percent(item.taxPercent) else "None"})", "+ ${Formatters.money(item.taxAmount)}")
                        SummaryRow("Net Amount", Formatters.money(item.netAmount), TealDark, isBold = true)
                        val spreadPct = BillingCalculator.round2(item.purchaseDiscountPercent - item.discountPercent)
                        val profitLabel = if (item.purchaseDiscountPercent > 0.0) {
                            "Item Profit (${Formatters.percent(item.purchaseDiscountPercent)} buy − ${Formatters.percent(item.discountPercent)} sell = ${Formatters.percent(spreadPct)})"
                        } else {
                            "Item Profit"
                        }
                        SummaryRow(
                            profitLabel,
                            Formatters.money(item.profitAmount),
                            if (item.profitAmount >= 0) ProfitGreen else LossRed
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = TealSoft)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SummaryRow("Total Gross Price", Formatters.money(inv.totalGrossAmount))
                        SummaryRow("Total Discount", "- ${Formatters.money(inv.totalDiscountAmount)}")
                        SummaryRow("After Discount (Taxable)", Formatters.money(inv.totalAfterDiscount))
                        SummaryRow("Total Tax", "+ ${Formatters.money(inv.totalTaxAmount)}")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SummaryRow("NET PAYABLE", Formatters.money(inv.totalNetAmount), TealDark, isBold = true)
                        SummaryRow(
                            "Total Profit (Amount)",
                            Formatters.money(inv.totalProfitAmount),
                            if (inv.totalProfitAmount >= 0) ProfitGreen else LossRed,
                            isBold = true
                        )
                        SummaryRow(
                            "Profit Margin % / Markup %",
                            "${Formatters.percent(marginPct)} / ${Formatters.percent(markupPct)}",
                            if (inv.totalProfitAmount >= 0) ProfitGreen else LossRed
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onDownloadPdf(invoiceWithItems) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download PDF", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onSharePdf(invoiceWithItems) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share / Open")
                    }
                }
            }

            item {
                StoreBrandingFooter(showOwnerDetails = true)
            }
        }
    }

    if (showDeleteDialog && invoiceWithItems != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Invoice ${invoiceWithItems.invoice.invoiceNumber}?") },
            text = {
                Column {
                    Text("This will permanently remove this invoice from selling history.")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = restoreStockChecked,
                            onCheckedChange = { restoreStockChecked = it }
                        )
                        Text(
                            text = "Restore sold box quantities back into stock",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showDeleteDialog = false
                    onDeleteInvoice(invoiceWithItems, restoreStockChecked)
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}
