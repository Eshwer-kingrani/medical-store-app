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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ShoppingCartCheckout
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eksoftware.medicalstore.data.entity.MedicineEntity
import com.eksoftware.medicalstore.domain.BillingCalculator
import com.eksoftware.medicalstore.domain.DraftInvoiceItem
import com.eksoftware.medicalstore.domain.Formatters
import com.eksoftware.medicalstore.ui.components.StatusBadge
import com.eksoftware.medicalstore.ui.components.StoreBrandingFooter
import com.eksoftware.medicalstore.ui.components.SummaryRow
import com.eksoftware.medicalstore.ui.theme.CardWhite
import com.eksoftware.medicalstore.ui.theme.LossRed
import com.eksoftware.medicalstore.ui.theme.ProfitGreen
import com.eksoftware.medicalstore.ui.theme.ProfitGreenBg
import com.eksoftware.medicalstore.ui.theme.SlateDark
import com.eksoftware.medicalstore.ui.theme.SlateMuted
import com.eksoftware.medicalstore.ui.theme.TealDark
import com.eksoftware.medicalstore.ui.theme.TealLight
import com.eksoftware.medicalstore.ui.theme.TealPrimary
import com.eksoftware.medicalstore.ui.theme.TealSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaleInvoiceScreen(
    medicines: List<MedicineEntity>,
    draftItems: List<DraftInvoiceItem>,
    nextInvoiceNumber: String,
    getCartQtyForMedicine: (Long) -> Int,
    onAddDraftItem: (
        medicine: MedicineEntity,
        quantity: Int,
        sellingDiscountPercent: Double,
        taxPercent: Double
    ) -> Result<DraftInvoiceItem>,
    onGoToCheckout: () -> Unit,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var nameQuery by remember { mutableStateOf("") }
    var selectedMedicine by remember { mutableStateOf<MedicineEntity?>(null) }
    var quantityText by remember { mutableStateOf("1") }
    var sellingDiscountText by remember { mutableStateOf("") }
    var taxPercentText by remember { mutableStateOf("") }

    // Suggestions appear ONLY when user types 2 or more letters
    val suggestions = remember(nameQuery, medicines, selectedMedicine) {
        val q = nameQuery.trim()
        if (q.length < 2) emptyList()
        else if (selectedMedicine != null && selectedMedicine!!.name.equals(q, ignoreCase = true)) emptyList()
        else medicines.filter {
            it.name.contains(q, ignoreCase = true) || it.code.contains(q, ignoreCase = true)
        }.take(8)
    }

    val liveCalc = remember(selectedMedicine, quantityText, sellingDiscountText, taxPercentText) {
        val med = selectedMedicine
        val qty = quantityText.toIntOrNull() ?: 0
        val sellDisc = sellingDiscountText.toDoubleOrNull() ?: 0.0
        val tax = taxPercentText.toDoubleOrNull() ?: 0.0
        if (med != null && qty > 0) {
            BillingCalculator.calculateLineFromDiscounts(
                basePricePerBox = med.purchasePricePerBox,
                purchaseDiscountPercent = med.purchaseDiscountPercent,
                quantityBoxes = qty,
                sellingDiscountPercent = sellDisc,
                taxPercent = tax
            )
        } else null
    }

    fun clearForm() {
        nameQuery = ""
        selectedMedicine = null
        quantityText = "1"
        sellingDiscountText = ""
        taxPercentText = ""
    }

    fun tryAddCurrentItem(clearAfter: Boolean): Boolean {
        val med = selectedMedicine
        if (med == null) {
            onShowMessage("Please type at least 2 letters and select a medicine from suggestions")
            return false
        }
        val qty = quantityText.trim().toIntOrNull()
        if (qty == null || qty <= 0) {
            onShowMessage("Enter a valid quantity (at least 1 box)")
            return false
        }
        val sellDisc = sellingDiscountText.trim().let { if (it.isEmpty()) 0.0 else it.toDoubleOrNull() }
        if (sellDisc == null || sellDisc < 0.0 || sellDisc > 100.0) {
            onShowMessage("Selling discount % must be between 0 and 100")
            return false
        }
        val tax = taxPercentText.trim().let { if (it.isEmpty()) 0.0 else it.toDoubleOrNull() }
        if (tax == null || tax < 0.0 || tax > 100.0) {
            onShowMessage("Tax % must be empty or between 0 and 100")
            return false
        }

        val res = onAddDraftItem(med, qty, sellDisc, tax)
        return res.fold(
            onSuccess = {
                if (clearAfter) clearForm()
                onShowMessage("Added ${med.name} ($qty box${if (qty > 1) "es" else ""}) to invoice")
                true
            },
            onFailure = {
                onShowMessage(it.message ?: "Could not add item")
                false
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Create Sale Invoice", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Next Bill: $nextInvoiceNumber",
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
            // Current cart badge if items already added
            if (draftItems.isNotEmpty()) {
                item {
                    val cartNet = draftItems.sumOf { it.calc.netAmount }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onGoToCheckout() },
                        colors = CardDefaults.cardColors(containerColor = TealLight),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${draftItems.size} item(s) added to invoice",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TealDark
                                )
                                Text(
                                    text = "Tap to review & checkout",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TealDark.copy(alpha = 0.85f)
                                )
                            }
                            Text(
                                text = Formatters.money(cartNet),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TealDark
                            )
                        }
                    }
                }
            }

            // Item Entry Form Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Add Medicine to Bill",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = SlateDark
                        )

                        // Autocomplete Medicine Name Field (shows suggestions after 2 letters)
                        Column {
                            OutlinedTextField(
                                value = nameQuery,
                                onValueChange = { input ->
                                    nameQuery = input
                                    if (selectedMedicine != null && !selectedMedicine!!.name.equals(input, ignoreCase = true)) {
                                        selectedMedicine = null
                                    }
                                },
                                label = { Text("Medicine Name * (type 2+ letters)") },
                                placeholder = { Text("Start typing medicine name...") },
                                trailingIcon = {
                                    if (nameQuery.isNotEmpty()) {
                                        IconButton(onClick = { clearForm() }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (nameQuery.trim().length == 1 && selectedMedicine == null) {
                                Text(
                                    text = "Type at least 2 letters to see suggestions...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted,
                                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                )
                            }

                            if (suggestions.isNotEmpty()) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = TealSoft),
                                    shape = RoundedCornerShape(10.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                                ) {
                                    Column {
                                        suggestions.forEachIndexed { idx, med ->
                                            val inCart = getCartQtyForMedicine(med.id)
                                            val remaining = (med.quantityBoxes - inCart).coerceAtLeast(0)
                                            val netCost = BillingCalculator.calculateNetCostPerBox(
                                                med.purchasePricePerBox,
                                                med.purchaseDiscountPercent
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        selectedMedicine = med
                                                        nameQuery = med.name
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = med.name,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = SlateDark
                                                    )
                                                    StatusBadge(
                                                        text = "$remaining left",
                                                        backgroundColor = if (remaining > 0) TealLight else Color(0xFFFEE2E2),
                                                        contentColor = if (remaining > 0) TealDark else LossRed
                                                    )
                                                }
                                                Text(
                                                    text = "${med.code}  •  Box: ${Formatters.money(med.purchasePricePerBox)}  •  Buy Disc: ${Formatters.percent(med.purchaseDiscountPercent)} (Cost: ${Formatters.money(netCost)})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SlateMuted
                                                )
                                            }
                                            if (idx < suggestions.lastIndex) {
                                                HorizontalDivider()
                                            }
                                        }
                                    }
                                }
                            } else if (nameQuery.trim().length >= 2 && selectedMedicine == null) {
                                Text(
                                    text = "No saved medicine matches \"${nameQuery.trim()}\". Add it in Stock first.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LossRed,
                                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                )
                            }
                        }

                        // Selected medicine info banner
                        selectedMedicine?.let { med ->
                            val inCart = getCartQtyForMedicine(med.id)
                            val avail = (med.quantityBoxes - inCart).coerceAtLeast(0)
                            val netCost = BillingCalculator.calculateNetCostPerBox(
                                med.purchasePricePerBox,
                                med.purchaseDiscountPercent
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(TealSoft, RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Selected: ${med.code} (S.#${med.serialNo})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TealDark
                                        )
                                        Text(
                                            text = "Base Box Price: ${Formatters.money(med.purchasePricePerBox)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateDark
                                        )
                                        Text(
                                            text = "Buy Discount: ${Formatters.percent(med.purchaseDiscountPercent)}  →  Your Cost: ${Formatters.money(netCost)}/box",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = TealDark
                                        )
                                    }
                                    Text(
                                        text = "Avail: $avail",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (avail > 0) ProfitGreen else LossRed
                                    )
                                }
                            }
                        }

                        // Selling Discount % & Quantity (Boxes) — NO Selling Price input needed!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = sellingDiscountText,
                                onValueChange = { if (isValidDecimalInput(it)) sellingDiscountText = it },
                                label = { Text("Selling Discount % *") },
                                placeholder = { Text("e.g. 3") },
                                suffix = { Text("%") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1.25f)
                            )
                            OutlinedTextField(
                                value = quantityText,
                                onValueChange = { if (it.all(Char::isDigit)) quantityText = it },
                                label = { Text("Qty (Boxes) *") },
                                placeholder = { Text("1") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(0.95f)
                            )
                        }

                        // Optional Tax %
                        OutlinedTextField(
                            value = taxPercentText,
                            onValueChange = { if (isValidDecimalInput(it)) taxPercentText = it },
                            label = { Text("Tax % (Optional)") },
                            placeholder = { Text("Leave empty if no tax") },
                            suffix = { Text("%") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Note: Enter only the discount % given to the customer. Price per box & full amount after discount are calculated automatically. Tax (optional) applies after discount.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                    }
                }
            }

            // Live calculation preview
            liveCalc?.let { calc ->
                item {
                    val isProfit = calc.profitAmount >= 0
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = TealSoft)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Live Calculation Preview",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TealDark
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            // Highlight per-box and full after-discount customer price
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CardWhite, RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "After Discount / Box",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SlateMuted
                                        )
                                        Text(
                                            text = Formatters.money(calc.pricePerBoxAfterDiscount),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TealDark
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Full Amount (After Disc)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SlateMuted
                                        )
                                        Text(
                                            text = Formatters.money(calc.afterDiscountAmount),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TealDark
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            SummaryRow("Base Gross Price", Formatters.money(calc.grossAmount))
                            SummaryRow("Customer Discount (${Formatters.percent(calc.discountPercent)})", "- ${Formatters.money(calc.discountAmount)}")
                            SummaryRow("After Discount (Taxable)", Formatters.money(calc.afterDiscountAmount))
                            SummaryRow(
                                "Tax (${if (calc.taxPercent > 0) Formatters.percent(calc.taxPercent) else "None"})",
                                "+ ${Formatters.money(calc.taxAmount)}"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            SummaryRow("Net Customer Bill", Formatters.money(calc.netAmount), TealDark, isBold = true)

                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isProfit) ProfitGreenBg else Color(0xFFFEE2E2),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(10.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Your Profit (${Formatters.percent(calc.purchaseDiscountPercent)} buy − ${Formatters.percent(calc.discountPercent)} sell)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isProfit) ProfitGreen else LossRed
                                        )
                                        Text(
                                            text = Formatters.percent(calc.profitDiscountPercent),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isProfit) ProfitGreen else LossRed
                                        )
                                    }
                                    Text(
                                        text = "Profit Amount: ${Formatters.money(calc.profitAmount)}  (Cost: ${Formatters.money(calc.costAmount)} → Sale: ${Formatters.money(calc.afterDiscountAmount)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isProfit) ProfitGreen else LossRed
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action Buttons: Add Another Item & Checkout
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { tryAddCurrentItem(clearAfter = true) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Another", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            val hasFormData = selectedMedicine != null
                            if (hasFormData) {
                                if (tryAddCurrentItem(clearAfter = true)) {
                                    onGoToCheckout()
                                }
                            } else if (draftItems.isNotEmpty()) {
                                onGoToCheckout()
                            } else {
                                onShowMessage("Select a medicine and add it before checkout")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Checkout", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                StoreBrandingFooter(showOwnerDetails = false)
            }
        }
    }
}
