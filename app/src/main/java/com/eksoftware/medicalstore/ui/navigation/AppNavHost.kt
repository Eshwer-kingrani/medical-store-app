package com.eksoftware.medicalstore.ui.navigation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.eksoftware.medicalstore.pdf.GeneratedPdfResult
import com.eksoftware.medicalstore.pdf.PdfGenerator
import com.eksoftware.medicalstore.ui.screens.CheckoutReviewScreen
import com.eksoftware.medicalstore.ui.screens.DashboardScreen
import com.eksoftware.medicalstore.ui.screens.HistoryScreen
import com.eksoftware.medicalstore.ui.screens.InventoryScreen
import com.eksoftware.medicalstore.ui.screens.InvoiceDetailScreen
import com.eksoftware.medicalstore.ui.screens.InvoiceSuccessScreen
import com.eksoftware.medicalstore.ui.screens.ProfitReportScreen
import com.eksoftware.medicalstore.ui.screens.SaleInvoiceScreen
import com.eksoftware.medicalstore.ui.viewmodel.StoreViewModel
import kotlinx.coroutines.launch

object Routes {
    const val DASHBOARD = "dashboard"
    const val INVENTORY = "inventory"
    const val HISTORY = "history"
    const val REPORTS = "reports"
    const val SALE_INVOICE = "sale_invoice"
    const val CHECKOUT_REVIEW = "checkout_review"
    const val INVOICE_SUCCESS = "invoice_success"
    const val INVOICE_DETAIL = "invoice_detail/{invoiceId}"

    fun invoiceDetail(invoiceId: Long) = "invoice_detail/$invoiceId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab(Routes.DASHBOARD, "Home", Icons.Default.Home),
    BottomNavTab(Routes.INVENTORY, "Stock", Icons.Default.Inventory2),
    BottomNavTab(Routes.HISTORY, "History", Icons.Default.History),
    BottomNavTab(Routes.REPORTS, "Reports", Icons.Default.Assessment)
)

@Composable
fun AppNavHost(viewModel: StoreViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val medicines by viewModel.medicines.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val draftItems by viewModel.draftItems.collectAsStateWithLifecycle()
    val draftCustomerName by viewModel.draftCustomerName.collectAsStateWithLifecycle()
    val lastSubmitted by viewModel.lastSubmittedInvoice.collectAsStateWithLifecycle()
    val nextSerialNo by viewModel.nextSerialNo.collectAsStateWithLifecycle()
    val nextInvoiceNumber by viewModel.nextInvoiceNumber.collectAsStateWithLifecycle()
    val dashboardStats by viewModel.dashboardStats.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    fun showPdfSavedSnackbar(result: GeneratedPdfResult) {
        scope.launch {
            val action = snackbarHostState.showSnackbar(
                message = "Saved PDF: ${result.savedLocationLabel}",
                actionLabel = "Open",
                duration = SnackbarDuration.Long
            )
            if (action == SnackbarResult.ActionPerformed) {
                openPdfSafely(context, result) { showMessage(it) }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    stats = dashboardStats,
                    draftItemCount = draftItems.size,
                    onSaleInvoiceClick = { navController.navigate(Routes.SALE_INVOICE) },
                    onInventoryClick = {
                        navController.navigate(Routes.INVENTORY) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onHistoryClick = {
                        navController.navigate(Routes.HISTORY) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onReportsClick = {
                        navController.navigate(Routes.REPORTS) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onExportAllPdfClick = {
                        viewModel.generateHistoryReportPdf(
                            reportTitle = "Complete Sales History & Profit Report",
                            periodLabel = "All Time",
                            entries = invoices
                        ) { res ->
                            res.onSuccess { showPdfSavedSnackbar(it) }
                                .onFailure { showMessage("PDF failed: ${it.message}") }
                        }
                    }
                )
            }

            composable(Routes.INVENTORY) {
                InventoryScreen(
                    medicines = medicines,
                    nextSerialNo = nextSerialNo,
                    onAddMedicine = viewModel::addMedicine,
                    onUpdateMedicine = viewModel::updateMedicine,
                    onRestockMedicine = viewModel::restockMedicine,
                    onDeleteMedicine = viewModel::deleteMedicine,
                    onShowMessage = ::showMessage
                )
            }

            composable(Routes.SALE_INVOICE) {
                SaleInvoiceScreen(
                    medicines = medicines,
                    draftItems = draftItems,
                    nextInvoiceNumber = nextInvoiceNumber,
                    getCartQtyForMedicine = viewModel::getDraftQuantityForMedicine,
                    onAddDraftItem = viewModel::addDraftItem,
                    onGoToCheckout = { navController.navigate(Routes.CHECKOUT_REVIEW) },
                    onBack = { navController.popBackStack() },
                    onShowMessage = ::showMessage
                )
            }

            composable(Routes.CHECKOUT_REVIEW) {
                val summary = viewModel.draftSummary()
                CheckoutReviewScreen(
                    invoiceNumberPreview = nextInvoiceNumber,
                    draftItems = draftItems,
                    customerName = draftCustomerName,
                    summary = summary,
                    onCustomerNameChange = viewModel::setDraftCustomerName,
                    onRemoveItem = viewModel::removeDraftItem,
                    onAddMoreItems = { navController.popBackStack() },
                    onSubmitInvoice = {
                        viewModel.submitDraftInvoice { res ->
                            res.onSuccess {
                                navController.navigate(Routes.INVOICE_SUCCESS) {
                                    popUpTo(Routes.DASHBOARD) { inclusive = false }
                                }
                            }.onFailure {
                                showMessage(it.message ?: "Failed to save invoice")
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.INVOICE_SUCCESS) {
                InvoiceSuccessScreen(
                    invoiceWithItems = lastSubmitted,
                    onDownloadPdf = { inv ->
                        viewModel.generateInvoicePdf(inv) { res ->
                            res.onSuccess { showPdfSavedSnackbar(it) }
                                .onFailure { showMessage("PDF failed: ${it.message}") }
                        }
                    },
                    onSharePdf = { inv ->
                        viewModel.generateInvoicePdf(inv) { res ->
                            res.onSuccess { pdf ->
                                sharePdfSafely(context, pdf, "Invoice ${inv.invoice.invoiceNumber}") {
                                    showMessage(it)
                                }
                            }.onFailure {
                                showMessage("PDF failed: ${it.message}")
                            }
                        }
                    },
                    onNewInvoice = {
                        navController.navigate(Routes.SALE_INVOICE) {
                            popUpTo(Routes.DASHBOARD) { inclusive = false }
                        }
                    },
                    onBackHome = {
                        navController.popBackStack(Routes.DASHBOARD, inclusive = false)
                    }
                )
            }

            composable(Routes.HISTORY) {
                HistoryScreen(
                    invoices = invoices,
                    onInvoiceClick = { id -> navController.navigate(Routes.invoiceDetail(id)) },
                    onDownloadSinglePdf = { inv ->
                        viewModel.generateInvoicePdf(inv) { res ->
                            res.onSuccess { showPdfSavedSnackbar(it) }
                                .onFailure { showMessage("PDF failed: ${it.message}") }
                        }
                    },
                    onDownloadHistoryPdf = { periodLabel, filtered ->
                        viewModel.generateHistoryReportPdf(
                            reportTitle = "Sales History & Profit Report",
                            periodLabel = periodLabel,
                            entries = filtered
                        ) { res ->
                            res.onSuccess { showPdfSavedSnackbar(it) }
                                .onFailure { showMessage("PDF failed: ${it.message}") }
                        }
                    }
                )
            }

            composable(
                route = Routes.INVOICE_DETAIL,
                arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
            ) { entry ->
                val invoiceId = entry.arguments?.getLong("invoiceId") ?: -1L
                val found = invoices.firstOrNull { it.invoice.id == invoiceId }
                InvoiceDetailScreen(
                    invoiceWithItems = found,
                    onDownloadPdf = { inv ->
                        viewModel.generateInvoicePdf(inv) { res ->
                            res.onSuccess { showPdfSavedSnackbar(it) }
                                .onFailure { showMessage("PDF failed: ${it.message}") }
                        }
                    },
                    onSharePdf = { inv ->
                        viewModel.generateInvoicePdf(inv) { res ->
                            res.onSuccess { pdf ->
                                sharePdfSafely(context, pdf, "Invoice ${inv.invoice.invoiceNumber}") {
                                    showMessage(it)
                                }
                            }.onFailure {
                                showMessage("PDF failed: ${it.message}")
                            }
                        }
                    },
                    onDeleteInvoice = { inv, restoreStock ->
                        viewModel.deleteInvoice(inv, restoreStock) { res ->
                            res.onSuccess {
                                showMessage("Deleted ${inv.invoice.invoiceNumber}")
                                navController.popBackStack()
                            }.onFailure {
                                showMessage(it.message ?: "Could not delete invoice")
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.REPORTS) {
                ProfitReportScreen(
                    invoices = invoices,
                    buildDailyBreakdown = viewModel::buildDailyBreakdown,
                    onExportPdf = { title, periodLabel, filtered ->
                        viewModel.generateHistoryReportPdf(
                            reportTitle = title,
                            periodLabel = periodLabel,
                            entries = filtered
                        ) { res ->
                            res.onSuccess { showPdfSavedSnackbar(it) }
                                .onFailure { showMessage("PDF failed: ${it.message}") }
                        }
                    }
                )
            }
        }
    }
}

private fun openPdfSafely(
    context: Context,
    result: GeneratedPdfResult,
    onError: (String) -> Unit
) {
    try {
        context.startActivity(PdfGenerator.openPdfIntent(result.shareUri))
    } catch (_: ActivityNotFoundException) {
        onError("No PDF viewer installed. Use Share instead.")
    } catch (e: Exception) {
        onError("Could not open PDF: ${e.message}")
    }
}

private fun sharePdfSafely(
    context: Context,
    result: GeneratedPdfResult,
    subject: String,
    onError: (String) -> Unit
) {
    try {
        val intent = Intent.createChooser(
            PdfGenerator.sharePdfIntent(result.shareUri, subject),
            "Open or Share PDF"
        )
        context.startActivity(intent)
    } catch (e: Exception) {
        onError("Could not share PDF: ${e.message}")
    }
}
