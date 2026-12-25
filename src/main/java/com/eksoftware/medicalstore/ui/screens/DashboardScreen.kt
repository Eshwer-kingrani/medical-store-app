package com.eksoftware.medicalstore.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eksoftware.medicalstore.domain.Formatters
import com.eksoftware.medicalstore.ui.components.StoreBrandingFooter
import com.eksoftware.medicalstore.ui.theme.CardWhite
import com.eksoftware.medicalstore.ui.theme.ProfitGreen
import com.eksoftware.medicalstore.ui.theme.ProfitGreenBg
import com.eksoftware.medicalstore.ui.theme.SlateDark
import com.eksoftware.medicalstore.ui.theme.SlateMuted
import com.eksoftware.medicalstore.ui.theme.TealAccent
import com.eksoftware.medicalstore.ui.theme.TealDark
import com.eksoftware.medicalstore.ui.theme.TealLight
import com.eksoftware.medicalstore.ui.theme.TealPrimary
import com.eksoftware.medicalstore.ui.theme.WarningAmber
import com.eksoftware.medicalstore.ui.theme.WarningAmberBg
import com.eksoftware.medicalstore.ui.viewmodel.DashboardStats

@Composable
fun DashboardScreen(
    stats: DashboardStats,
    draftItemCount: Int,
    onSaleInvoiceClick: () -> Unit,
    onInventoryClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onReportsClick: () -> Unit,
    onExportAllPdfClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(listOf(TealDark, TealPrimary, TealAccent))
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MedicalServices,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Medical Store Manager",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Stock, Sale Invoices & Profit Tracker",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Prominent Sale Invoice CTA
                    Button(
                        onClick = onSaleInvoiceClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = TealDark
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (draftItemCount > 0) {
                                "SALE INVOICE ($draftItemCount item${if (draftItemCount > 1) "s" else ""} in cart)"
                            } else {
                                "CREATE SALE INVOICE"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // Today's Overview
        item {
            Text(
                text = "Today's Snapshot",
                style = MaterialTheme.typography.titleMedium,
                color = SlateDark
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    title = "Today's Sales",
                    value = Formatters.money(stats.todaySummary.totalNetAmount),
                    subtitle = "${stats.todaySummary.invoiceCount} invoice(s) • ${stats.todaySummary.totalBoxesSold} box(es)",
                    icon = Icons.Default.ReceiptLong,
                    iconBg = TealLight,
                    iconTint = TealDark,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Today's Profit",
                    value = Formatters.money(stats.todaySummary.totalProfitAmount),
                    subtitle = "Margin: ${Formatters.percent(stats.todaySummary.profitMarginPercent)}",
                    icon = Icons.Default.TrendingUp,
                    iconBg = ProfitGreenBg,
                    iconTint = ProfitGreen,
                    valueColor = ProfitGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // This Month & Inventory
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    title = "Monthly Profit",
                    value = Formatters.money(stats.monthSummary.totalProfitAmount),
                    subtitle = "Margin: ${Formatters.percent(stats.monthSummary.profitMarginPercent)} • ROI: ${Formatters.percent(stats.monthSummary.profitMarkupPercent)}",
                    icon = Icons.Default.Assessment,
                    iconBg = ProfitGreenBg,
                    iconTint = ProfitGreen,
                    valueColor = ProfitGreen,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Saved Stock",
                    value = "${stats.totalMedicines} Meds",
                    subtitle = "${stats.totalBoxesInStock} boxes • ${Formatters.money(stats.totalInventoryValue)}",
                    icon = Icons.Default.Inventory2,
                    iconBg = TealLight,
                    iconTint = TealDark,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Low stock alert banner
        if (stats.lowStockCount > 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onInventoryClick() },
                    colors = CardDefaults.cardColors(containerColor = WarningAmberBg),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = WarningAmber
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stats.lowStockCount} medicine(s) running low on stock",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = WarningAmber
                            )
                            Text(
                                text = "Tap to view inventory and restock boxes (≤ 5 boxes left).",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateDark
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions
        item {
            Text(
                text = "Quick Actions",
                style = MaterialTheme.typography.titleMedium,
                color = SlateDark
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionCard(
                    title = "Manage Stock",
                    subtitle = "Add / Edit purchased boxes",
                    icon = Icons.Default.AddBox,
                    onClick = onInventoryClick,
                    modifier = Modifier.weight(1f)
                )
                QuickActionCard(
                    title = "Sale History",
                    subtitle = "View & download bills",
                    icon = Icons.Default.History,
                    onClick = onHistoryClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionCard(
                    title = "Profit Reports",
                    subtitle = "Daily & monthly profit %",
                    icon = Icons.Default.Assessment,
                    onClick = onReportsClick,
                    modifier = Modifier.weight(1f)
                )
                QuickActionCard(
                    title = "Export All PDF",
                    subtitle = "Full sales history report",
                    icon = Icons.Default.PictureAsPdf,
                    onClick = onExportAllPdfClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            StoreBrandingFooter(showOwnerDetails = true)
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    valueColor: Color = SlateDark,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TealLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TealDark,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = SlateDark
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
        }
    }
}
