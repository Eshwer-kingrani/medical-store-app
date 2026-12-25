package com.eksoftware.medicalstore.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eksoftware.medicalstore.data.model.InvoiceWithItems
import com.eksoftware.medicalstore.domain.BillingCalculator
import com.eksoftware.medicalstore.domain.Formatters
import com.eksoftware.medicalstore.ui.components.StoreBrandingFooter
import com.eksoftware.medicalstore.ui.components.SummaryRow
import com.eksoftware.medicalstore.ui.theme.CardWhite
import com.eksoftware.medicalstore.ui.theme.LossRed
import com.eksoftware.medicalstore.ui.theme.ProfitGreen
import com.eksoftware.medicalstore.ui.theme.ProfitGreenBg
import com.eksoftware.medicalstore.ui.theme.SlateDark
import com.eksoftware.medicalstore.ui.theme.SlateMuted
import com.eksoftware.medicalstore.ui.theme.TealDark
import com.eksoftware.medicalstore.ui.theme.TealPrimary

@Composable
fun InvoiceSuccessScreen(
    invoiceWithItems: InvoiceWithItems?,
    onDownloadPdf: (InvoiceWithItems) -> Unit,
    onSharePdf: (InvoiceWithItems) -> Unit,
    onNewInvoice: () -> Unit,
    onBackHome: () -> Unit
) {
    if (invoiceWithItems == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No submitted invoice found.", color = SlateMuted)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBackHome) { Text("Back to Dashboard") }
            }
        }
        return
    }

    val inv = invoiceWithItems.invoice
    val marginPct = if (inv.totalAfterDiscount > 0) {
        BillingCalculator.round2((inv.totalProfitAmount / inv.totalAfterDiscount) * 100.0)
    } else 0.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(ProfitGreenBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = ProfitGreen,
                    modifier = Modifier.size(46.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Invoice Saved Successfully!",
                style = MaterialTheme.typography.headlineSmall,
                color = SlateDark,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${inv.invoiceNumber} has been added to Selling History and stock has been updated.",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, start = 12.dp, end = 12.dp)
            )
        }

        // Receipt Preview Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = inv.invoiceNumber,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TealDark
                            )
                            Text(
                                text = Formatters.dateTime(inv.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                        }
                        Text(
                            text = inv.customerName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = SlateDark
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    invoiceWithItems.items.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${item.medicineName} (${item.medicineCode})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = SlateDark
                                )
                                Text(
                                    text = "${item.quantityBoxes} box × ${Formatters.money(item.sellingPricePerBox)}  |  Disc: ${Formatters.percent(item.discountPercent)} (After Disc: ${Formatters.money(item.pricePerBoxAfterDiscount)}/box)  |  Tax: ${if (item.taxPercent > 0) Formatters.percent(item.taxPercent) else "None"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted
                                )
                            }
                            Text(
                                text = Formatters.money(item.netAmount),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = SlateDark
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SummaryRow("Total Gross Price", Formatters.money(inv.totalGrossAmount))
                    SummaryRow("Total Discount", "- ${Formatters.money(inv.totalDiscountAmount)}")
                    SummaryRow("After Discount", Formatters.money(inv.totalAfterDiscount))
                    SummaryRow("Total Tax", "+ ${Formatters.money(inv.totalTaxAmount)}")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    SummaryRow("NET AMOUNT", Formatters.money(inv.totalNetAmount), TealDark, isBold = true)
                    SummaryRow(
                        "Profit Earned",
                        "${Formatters.money(inv.totalProfitAmount)} (${Formatters.percent(marginPct)})",
                        if (inv.totalProfitAmount >= 0) ProfitGreen else LossRed
                    )
                    StoreBrandingFooter(showOwnerDetails = true)
                }
            }
        }

        // PDF Actions
        item {
            Button(
                onClick = { onDownloadPdf(invoiceWithItems) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Icon(Icons.Default.Download, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Download PDF Bill",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        item {
            OutlinedButton(
                onClick = { onSharePdf(invoiceWithItems) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share / Open PDF Bill", fontWeight = FontWeight.SemiBold)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onNewInvoice,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Sale")
                }
                Button(
                    onClick = onBackHome,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealDark, contentColor = Color.White)
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Dashboard")
                }
            }
        }
    }
}
