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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eksoftware.medicalstore.data.entity.MedicineEntity
import com.eksoftware.medicalstore.domain.BillingCalculator
import com.eksoftware.medicalstore.domain.Formatters
import com.eksoftware.medicalstore.ui.components.StatusBadge
import com.eksoftware.medicalstore.ui.components.StoreBrandingFooter
import com.eksoftware.medicalstore.ui.theme.CardWhite
import com.eksoftware.medicalstore.ui.theme.LossRed
import com.eksoftware.medicalstore.ui.theme.LossRedBg
import com.eksoftware.medicalstore.ui.theme.ProfitGreen
import com.eksoftware.medicalstore.ui.theme.ProfitGreenBg
import com.eksoftware.medicalstore.ui.theme.SlateDark
import com.eksoftware.medicalstore.ui.theme.SlateMuted
import com.eksoftware.medicalstore.ui.theme.TealDark
import com.eksoftware.medicalstore.ui.theme.TealLight
import com.eksoftware.medicalstore.ui.theme.TealPrimary
import com.eksoftware.medicalstore.ui.theme.WarningAmber
import com.eksoftware.medicalstore.ui.theme.WarningAmberBg

@Composable
fun InventoryScreen(
    medicines: List<MedicineEntity>,
    nextSerialNo: Int,
    onAddMedicine: (name: String, priceText: String, buyDiscountText: String, qtyText: String, onDone: (Result<MedicineEntity>) -> Unit) -> Unit,
    onUpdateMedicine: (med: MedicineEntity, name: String, priceText: String, buyDiscountText: String, qtyText: String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onRestockMedicine: (medId: Long, addedBoxesText: String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onDeleteMedicine: (med: MedicineEntity, onDone: (Result<Unit>) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingMedicine by remember { mutableStateOf<MedicineEntity?>(null) }
    var restockingMedicine by remember { mutableStateOf<MedicineEntity?>(null) }
    var deletingMedicine by remember { mutableStateOf<MedicineEntity?>(null) }

    val filtered = remember(medicines, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) medicines
        else medicines.filter {
            it.name.lowercase().contains(q) ||
                it.code.lowercase().contains(q) ||
                it.serialNo.toString() == q
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = TealPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Medicine")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Purchased Stock / Inventory",
                style = MaterialTheme.typography.headlineSmall,
                color = SlateDark
            )
            Text(
                text = "${medicines.size} medicine(s) • ${medicines.sumOf { it.quantityBoxes }} total boxes",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search by name, code, or S.No") },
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

            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = SlateMuted.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (medicines.isEmpty()) "No medicines saved yet" else "No matching medicines",
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateDark
                        )
                        Text(
                            text = if (medicines.isEmpty()) "Tap + to add your purchased medicines (per box)." else "Try a different search term.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filtered, key = { it.id }) { med ->
                        MedicineCard(
                            medicine = med,
                            onEdit = { editingMedicine = med },
                            onRestock = { restockingMedicine = med },
                            onDelete = { deletingMedicine = med }
                        )
                    }
                    item {
                        StoreBrandingFooter(showOwnerDetails = false)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditMedicineDialog(
            title = "Add Purchased Medicine",
            serialNoPreview = nextSerialNo,
            codePreview = BillingCalculator.formatMedicineCode(nextSerialNo),
            initialName = "",
            initialPrice = "",
            initialBuyDiscount = "",
            initialQty = "",
            confirmLabel = "Save Medicine",
            onDismiss = { showAddDialog = false },
            onConfirm = { name, price, buyDiscount, qty ->
                onAddMedicine(name, price, buyDiscount, qty) { res ->
                    res.onSuccess {
                        showAddDialog = false
                        onShowMessage("Saved ${it.name} (${it.code})")
                    }.onFailure {
                        onShowMessage(it.message ?: "Could not save medicine")
                    }
                }
            }
        )
    }

    editingMedicine?.let { med ->
        AddEditMedicineDialog(
            title = "Edit Medicine",
            serialNoPreview = med.serialNo,
            codePreview = med.code,
            initialName = med.name,
            initialPrice = Formatters.decimal(med.purchasePricePerBox),
            initialBuyDiscount = if (med.purchaseDiscountPercent > 0.0) Formatters.decimal(med.purchaseDiscountPercent) else "",
            initialQty = med.quantityBoxes.toString(),
            confirmLabel = "Update",
            onDismiss = { editingMedicine = null },
            onConfirm = { name, price, buyDiscount, qty ->
                onUpdateMedicine(med, name, price, buyDiscount, qty) { res ->
                    res.onSuccess {
                        editingMedicine = null
                        onShowMessage("Updated ${med.code}")
                    }.onFailure {
                        onShowMessage(it.message ?: "Could not update medicine")
                    }
                }
            }
        )
    }

    restockingMedicine?.let { med ->
        var boxesText by remember(med.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { restockingMedicine = null },
            title = { Text("Add Stock Boxes") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${med.name} (${med.code})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Current stock: ${med.quantityBoxes} box(es)",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                    OutlinedTextField(
                        value = boxesText,
                        onValueChange = { if (it.all(Char::isDigit)) boxesText = it },
                        label = { Text("Boxes to Add") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRestockMedicine(med.id, boxesText) { res ->
                        res.onSuccess {
                            restockingMedicine = null
                            onShowMessage("Stock updated for ${med.name}")
                        }.onFailure {
                            onShowMessage(it.message ?: "Invalid box quantity")
                        }
                    }
                }) { Text("Add Boxes") }
            },
            dismissButton = {
                TextButton(onClick = { restockingMedicine = null }) { Text("Cancel") }
            }
        )
    }

    deletingMedicine?.let { med ->
        AlertDialog(
            onDismissRequest = { deletingMedicine = null },
            title = { Text("Delete Medicine?") },
            text = {
                Text("Remove ${med.name} (${med.code}) from your current stock? Past invoices in history will keep their recorded medicine details.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMedicine(med) { res ->
                            res.onSuccess {
                                deletingMedicine = null
                                onShowMessage("Deleted ${med.name}")
                            }.onFailure {
                                onShowMessage(it.message ?: "Could not delete")
                            }
                        }
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingMedicine = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MedicineCard(
    medicine: MedicineEntity,
    onEdit: () -> Unit,
    onRestock: () -> Unit,
    onDelete: () -> Unit
) {
    val (stockBg, stockFg, stockLabel) = when {
        medicine.quantityBoxes <= 0 -> Triple(LossRedBg, LossRed, "Out of Stock (0)")
        medicine.quantityBoxes <= 5 -> Triple(WarningAmberBg, WarningAmber, "Low: ${medicine.quantityBoxes} box(es)")
        else -> Triple(ProfitGreenBg, ProfitGreen, "${medicine.quantityBoxes} box(es)")
    }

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
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(TealLight)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "S.#${medicine.serialNo}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TealDark
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusBadge(
                        text = medicine.code,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = SlateDark
                    )
                }
                StatusBadge(
                    text = stockLabel,
                    backgroundColor = stockBg,
                    contentColor = stockFg
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = medicine.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = SlateDark
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    val netCost = BillingCalculator.calculateNetCostPerBox(
                        medicine.purchasePricePerBox,
                        medicine.purchaseDiscountPercent
                    )
                    Text(
                        text = "Box Price: ${Formatters.money(medicine.purchasePricePerBox)}  •  Buy Disc: ${Formatters.percent(medicine.purchaseDiscountPercent)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted
                    )
                    Text(
                        text = "Net Cost: ${Formatters.money(netCost)} / box",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TealPrimary
                    )
                }

                Row {
                    IconButton(onClick = onRestock) {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = "Add boxes",
                            tint = ProfitGreen
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit medicine",
                            tint = TealPrimary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete medicine",
                            tint = LossRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddEditMedicineDialog(
    title: String,
    serialNoPreview: Int,
    codePreview: String,
    initialName: String,
    initialPrice: String,
    initialBuyDiscount: String,
    initialQty: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, price: String, buyDiscount: String, qty: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var price by remember { mutableStateOf(initialPrice) }
    var buyDiscount by remember { mutableStateOf(initialBuyDiscount) }
    var qty by remember { mutableStateOf(initialQty) }

    val previewNetCost = remember(price, buyDiscount) {
        val p = price.toDoubleOrNull() ?: 0.0
        val d = buyDiscount.toDoubleOrNull() ?: 0.0
        if (p > 0.0) BillingCalculator.calculateNetCostPerBox(p, d) else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = serialNoPreview.toString(),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("S.No (Auto)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = codePreview,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Code (Auto)") },
                        modifier = Modifier.weight(1.3f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Medicine Name *") },
                    placeholder = { Text("e.g. Panadol 500mg") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = price,
                    onValueChange = { input ->
                        if (isValidDecimalInput(input)) price = input
                    },
                    label = { Text("Box Price / MRP *") },
                    placeholder = { Text("e.g. 50.00 or 1024.00") },
                    prefix = { Text("${Formatters.CURRENCY_SYMBOL} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = buyDiscount,
                    onValueChange = { input ->
                        if (isValidDecimalInput(input)) buyDiscount = input
                    },
                    label = { Text("Purchase Discount % (Buy Disc)") },
                    placeholder = { Text("e.g. 5 (leave empty for 0%)") },
                    suffix = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                previewNetCost?.let { netCost ->
                    Text(
                        text = "Your Net Cost / Box after discount: ${Formatters.money(netCost)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TealDark
                    )
                }

                OutlinedTextField(
                    value = qty,
                    onValueChange = { input ->
                        if (input.all(Char::isDigit)) qty = input
                    },
                    label = { Text("Purchased Amount (Boxes) *") },
                    placeholder = { Text("e.g. 10") },
                    suffix = { Text("boxes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name, price, buyDiscount, qty) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

internal fun isValidDecimalInput(input: String): Boolean {
    if (input.isEmpty()) return true
    return Regex("^\\d*(\\.\\d{0,2})?$").matches(input)
}
