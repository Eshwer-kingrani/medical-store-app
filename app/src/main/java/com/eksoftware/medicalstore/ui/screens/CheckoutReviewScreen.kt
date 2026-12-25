package com.eksoftware.medicalstore.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.eksoftware.medicalstore.domain.DraftInvoiceItem
import com.eksoftware.medicalstore.domain.Formatters
import com.eksoftware.medicalstore.domain.ProfitSummary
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
fun CheckoutReviewScreen(
    invoiceNumberPreview: String,
    draftItems: List<DraftInvoiceItem>,
    customerName: String,
    summary: ProfitSummary,
    onCustomerNameChange: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddMoreItems: () -> Unit,
    onSubmitInvoice: () -> Unit,
    onBack: () -> Unit
) {
    var isSubmitting by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Final Invoice Review", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Preview: $invoiceNumberPreview  •  ${Formatters.dateTime(System.currentTimeMillis())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealPrimary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardWhite)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = onCustomerNameChange,
                    label = { Text("Customer Name (Optional)") },
                    placeholder = { Text("Walk-in Customer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Medicines (${draftItems.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SlateDark
                    )
                    OutlinedButton(onClick = onAddMoreItems) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Item")
                    }
                }
            }

            itemsIndexed(draftItems, key = { _, item -> item.tempId }) { idx, item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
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
                                        text = "${item.medicineCode}  •  ${item.quantityBoxes} box(es) × ${Formatters.money(item.sellingPricePerBox)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted
                                    )
                                }
                            }
                            IconButton(onClick = { onRemoveItem(item.tempId) }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Remove item",
                                    tint = LossRed
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SummaryRow("Gross Price (Base)", Formatters.money(item.calc.grossAmount))
                        SummaryRow(
                            "Discount (${Formatters.percent(item.discountPercent)})",
                            "- ${Formatters.money(item.calc.discountAmount)}"
                        )
                        SummaryRow(
                            "Rate After Disc / Box",
                            Formatters.money(item.pricePerBoxAfterDiscount),
                            valueColor = TealDark
                        )
                        SummaryRow(
                            "After Discount (Full)",
                            Formatters.money(item.calc.afterDiscountAmount)
                        )
                        SummaryRow(
                            "Tax (${if (item.taxPercent > 0) Formatters.percent(item.taxPercent) else "None"})",
                            "+ ${Formatters.money(item.calc.taxAmount)}"
                        )
                        SummaryRow(
                            "Item Net Amount",
                            Formatters.money(item.calc.netAmount),
                            valueColor = TealDark,
                            isBold = true
                        )
                        SummaryRow(
                            "Profit (${Formatters.percent(item.purchaseDiscountPercent)} buy − ${Formatters.percent(item.discountPercent)} sell = ${Formatters.percent(item.calc.profitDiscountPercent)})",
                            Formatters.money(item.calc.profitAmount),
                            valueColor = if (item.calc.profitAmount >= 0) ProfitGreen else LossRed
                        )
                    }
                }
            }

            // Final Invoice Totals Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = TealSoft)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Invoice Summary",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TealDark
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SummaryRow("Total Boxes", "${summary.totalBoxesSold}")
                        SummaryRow("Total Gross Price", Formatters.money(summary.totalGrossSales))
                        SummaryRow("Total Discount", "- ${Formatters.money(summary.totalDiscountGiven)}")
                        SummaryRow("Total After Discount", Formatters.money(summary.totalAfterDiscount))
                        SummaryRow("Total Tax", "+ ${Formatters.money(summary.totalTaxCollected)}")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SummaryRow(
                            "NET PAYABLE AMOUNT",
                            Formatters.money(summary.totalNetAmount),
                            valueColor = TealDark,
                            isBold = true
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        SummaryRow(
                            "Store Profit (excl. tax)",
                            "${Formatters.money(summary.totalProfitAmount)} (${Formatters.percent(summary.profitMarginPercent)})",
                            valueColor = if (summary.totalProfitAmount >= 0) ProfitGreen else LossRed
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (!isSubmitting && draftItems.isNotEmpty()) {
                            isSubmitting = true
                            onSubmitInvoice()
                        }
                    },
                    enabled = draftItems.isNotEmpty() && !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Submit Invoice & Save Bill",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            item {
                StoreBrandingFooter(showOwnerDetails = true)
            }
        }
    }
}
