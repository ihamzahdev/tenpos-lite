package com.ihamzah.tenposlite.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ihamzah.tenposlite.data.CashChannels
import com.ihamzah.tenposlite.data.CashEntryEntity
import com.ihamzah.tenposlite.data.CashEntryTypes
import com.ihamzah.tenposlite.data.CoaAccountEntity
import com.ihamzah.tenposlite.data.ExpenseCategoryEntity
import com.ihamzah.tenposlite.data.ExpenseEntity
import com.ihamzah.tenposlite.data.ExpenseItem
import com.ihamzah.tenposlite.data.ExpenseItemCodec
import com.ihamzah.tenposlite.data.SaleEntity
import com.ihamzah.tenposlite.data.SaleWithItems
import com.ihamzah.tenposlite.ui.components.AmountText
import com.ihamzah.tenposlite.ui.components.KpiCard
import com.ihamzah.tenposlite.ui.components.SectionCard
import com.ihamzah.tenposlite.ui.components.SelectableChip
import com.ihamzah.tenposlite.ui.components.TenPosHeader
import com.ihamzah.tenposlite.ui.theme.AccentOrangeSoft
import com.ihamzah.tenposlite.ui.theme.AccentOrangeText
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CanvasBg
import com.ihamzah.tenposlite.ui.theme.CardWhite
import com.ihamzah.tenposlite.ui.theme.ForestGreen
import com.ihamzah.tenposlite.ui.theme.JetBrainsMono
import com.ihamzah.tenposlite.ui.theme.MintSoft
import com.ihamzah.tenposlite.ui.theme.MintText
import com.ihamzah.tenposlite.ui.theme.StatusError
import com.ihamzah.tenposlite.ui.theme.StatusErrorBg
import com.ihamzah.tenposlite.ui.theme.StatusInfo
import com.ihamzah.tenposlite.ui.theme.StatusInfoBg
import com.ihamzah.tenposlite.ui.theme.StatusSuccess
import com.ihamzah.tenposlite.ui.theme.StatusSuccessBg
import com.ihamzah.tenposlite.ui.theme.StatusWarning
import com.ihamzah.tenposlite.ui.theme.StatusWarningBg
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import com.ihamzah.tenposlite.util.Formatters
import com.ihamzah.tenposlite.viewmodel.ScannerUiState
import com.ihamzah.tenposlite.viewmodel.TenPosCoreData
import com.ihamzah.tenposlite.viewmodel.suggestCoaForCategory
import java.util.UUID

@Composable
fun KeuanganScreen(
    data: TenPosCoreData,
    scannerState: ScannerUiState,
    onScanImageUri: (Uri) -> Unit,
    onRotateReceiptImage: () -> Unit = {},
    onParseManualText: (String) -> Unit,
    onClearScanner: () -> Unit,
    onRecordExpense: (Long, Long, String, String, String, String, String?, String?, String?, () -> Unit) -> Unit,
    onUpdateExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onAddExpenseCategory: (String) -> Unit,
    onRecordOtherIncome: (Long, String, String) -> Unit,
    onRecordCapitalIn: (Long, String, String) -> Unit,
    onRecordOwnerDraw: (Long, String, String) -> Unit,
    onRecordTransfer: (String, Long, String) -> Unit,
    onReprintSale: (Long) -> Unit,
    onModalVisibilityChanged: (Boolean) -> Unit = {},
    onNotify: (String) -> Unit
) {
    var channelFilter by remember { mutableStateOf<String?>(null) }
    var showScannerModal by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showIncomeDialog by remember { mutableStateOf(false) }
    var showMutationDialog by remember { mutableStateOf(false) }
    var selectedCashEntry by remember { mutableStateOf<CashEntryEntity?>(null) }
    var selectedReceivableSale by remember { mutableStateOf<SaleEntity?>(null) }

    LaunchedEffect(showScannerModal, showExpenseDialog, showIncomeDialog, showMutationDialog, selectedCashEntry, selectedReceivableSale) {
        onModalVisibilityChanged(
            showScannerModal || showExpenseDialog || showIncomeDialog || showMutationDialog ||
                selectedCashEntry != null || selectedReceivableSale != null
        )
    }

    val cashTunaiBalance by remember(data.cashEntries) {
        derivedStateOf {
            data.cashEntries.filter { it.channel == CashChannels.TUNAI }
                .sumOf { if (it.direction == "IN") it.amount else -it.amount }
        }
    }
    val nonTunaiBalance by remember(data.cashEntries) {
        derivedStateOf {
            data.cashEntries.filter { it.channel == CashChannels.NON_TUNAI }
                .sumOf { if (it.direction == "IN") it.amount else -it.amount }
        }
    }
    val filteredEntries by remember(data.cashEntries, channelFilter) {
        derivedStateOf {
            if (channelFilter == null) data.cashEntries
            else data.cashEntries.filter { it.channel == channelFilter }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
    ) {
        TenPosHeader(
            title = "Keuangan",
            subtitle = "Arus kas & scan nota otomatis"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Dual Balances: Kas Tunai vs QRIS/Transfer
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Saldo Kas Tunai",
                        value = Formatters.formatRupiah(cashTunaiBalance),
                        icon = Icons.Rounded.Payments,
                        badgeText = "Laci Kasir",
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "QRIS / Transfer",
                        value = Formatters.formatRupiah(nonTunaiBalance),
                        icon = Icons.Rounded.AccountBalance,
                        iconTint = StatusInfo,
                        badgeText = "Rekening / E-Wallet",
                        badgeBg = StatusInfoBg,
                        badgeColor = StatusInfo,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Piutang Usaha (akun 1-101): sisa DP yang belum lunas
            item {
                val receivableSales = data.receivableSales
                val piutangAccount = data.coaAccounts.firstOrNull { it.code == "1-101" }
                val hutangAccount = data.coaAccounts.firstOrNull { it.code == "2-101" }
                val modalAccount = data.coaAccounts.firstOrNull { it.code == "3-101" }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (data.totalReceivable > 0L) StatusWarningBg else CardWhite,
                    border = BorderStroke(
                        1.dp,
                        if (data.totalReceivable > 0L) StatusWarning.copy(alpha = 0.45f) else BorderHairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receivable_summary_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Piutang Usaha (1-101)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                Text(
                                    if (receivableSales.isEmpty()) {
                                        "Tidak ada DP yang belum lunas."
                                    } else {
                                        "${receivableSales.size} transaksi DP belum lunas"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                Formatters.formatRupiah(data.totalReceivable),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (data.totalReceivable > 0L) StatusWarning else TextPrimary
                            )
                        }
                        receivableSales.take(5).forEach { sale ->
                            Surface(
                                onClick = { selectedReceivableSale = sale },
                                shape = RoundedCornerShape(10.dp),
                                color = CardWhite,
                                border = BorderStroke(1.dp, BorderHairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("receivable_row_${sale.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            sale.customerName?.takeIf { it.isNotBlank() } ?: "Tanpa nama pelanggan",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            sale.invoiceNumber,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "Sisa",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            Formatters.formatRupiah(sale.remainingAmount),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = StatusWarning
                                        )
                                    }
                                }
                            }
                        }
                        if (receivableSales.size > 5) {
                            Text(
                                "+${receivableSales.size - 5} transaksi DP lainnya belum lunas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        val neracaAccounts = listOfNotNull(piutangAccount, hutangAccount, modalAccount)
                        if (neracaAccounts.isNotEmpty()) {
                            Text(
                                "Akun neraca: " + neracaAccounts.joinToString(" • ") { "${it.code} ${it.name}" },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Smart Receipt Scanner Hero CTA
            item {
                Surface(
                    onClick = { showScannerModal = true },
                    shape = RoundedCornerShape(16.dp),
                    color = ForestGreen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_receipt_scanner_button")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.DocumentScanner,
                                contentDescription = "Scan Nota",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Scan Nota Otomatis",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                "Foto nota belanja & deteksi item otomatis di perangkat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintSoft
                            )
                        }
                    }
                }
            }

            // 3 Quick Record Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        label = "Pengeluaran",
                        icon = Icons.Rounded.ArrowUpward,
                        tint = StatusError,
                        bg = StatusErrorBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_expense_button"),
                        onClick = { showExpenseDialog = true }
                    )
                    QuickActionTile(
                        label = "Pemasukan",
                        icon = Icons.Rounded.ArrowDownward,
                        tint = StatusSuccess,
                        bg = StatusSuccessBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_income_button"),
                        onClick = { showIncomeDialog = true }
                    )
                    QuickActionTile(
                        label = "Mutasi Kas",
                        icon = Icons.Rounded.SwapHoriz,
                        tint = StatusInfo,
                        bg = StatusInfoBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_mutation_button"),
                        onClick = { showMutationDialog = true }
                    )
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Riwayat Arus Kas", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "${filteredEntries.size} catatan",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null to "Semua", CashChannels.TUNAI to "Kas Tunai", CashChannels.NON_TUNAI to "QRIS / Transfer").forEach { (code, label) ->
                        val selected = channelFilter == code
                        item {
                            SelectableChip(
                                label = label,
                                selected = selected,
                                onClick = { channelFilter = code },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item {
                    SectionCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Receipt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(32.dp))
                            Text("Belum ada mutasi kas", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                "Penjualan dari Kasir dan catatan pengeluaran akan muncul di sini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(filteredEntries, key = { it.id }) { entry ->
                    CashEntryRow(entry = entry, onClick = { selectedCashEntry = entry })
                }
            }
        }
    }

    selectedCashEntry?.let { entry ->
        val ref = entry.referenceId.orEmpty()
        val matchedSale = if (
            (entry.type == CashEntryTypes.PENJUALAN || entry.type == CashEntryTypes.VOID_PEMBALIK) &&
            ref.isNotBlank()
        ) {
            data.sales.firstOrNull { it.invoiceNumber == ref }
        } else null

        val matchedExpense = if (
            entry.type == CashEntryTypes.PENGELUARAN && ref.startsWith("EXP-")
        ) {
            val expId = ref.removePrefix("EXP-").toLongOrNull()
            if (expId != null) data.expenses.firstOrNull { it.id == expId } else null
        } else null

        when {
            matchedSale != null -> {
                val saleWithItems = SaleWithItems(
                    sale = matchedSale,
                    items = data.saleItems.filter { it.saleId == matchedSale.id },
                    payments = data.paymentsForSale(matchedSale.id)
                )
                SaleDetailModalDialog(
                    saleWithItems = saleWithItems,
                    settings = data.settings,
                    customers = data.customers,
                    onDismiss = { selectedCashEntry = null },
                    onOpenReceipt = onReprintSale,
                    onNotify = onNotify
                )
            }
            matchedExpense != null -> {
                ExpenseDetailModalDialog(
                    expense = matchedExpense,
                    expenseCategories = data.expenseCategories,
                    coaAccounts = data.coaAccounts,
                    onDismiss = { selectedCashEntry = null },
                    onUpdateExpense = onUpdateExpense,
                    onDeleteExpense = onDeleteExpense,
                    onAddCategory = onAddExpenseCategory
                )
            }
            else -> {
                CashMutationDetailModalDialog(
                    entry = entry,
                    onDismiss = { selectedCashEntry = null }
                )
            }
        }
    }

    selectedReceivableSale?.let { sale ->
        SaleDetailModalDialog(
            saleWithItems = SaleWithItems(
                sale = sale,
                items = data.saleItems.filter { it.saleId == sale.id },
                payments = data.paymentsForSale(sale.id)
            ),
            settings = data.settings,
            customers = data.customers,
            onDismiss = { selectedReceivableSale = null },
            onOpenReceipt = onReprintSale,
            onNotify = onNotify
        )
    }

    if (showScannerModal) {
        ReceiptScannerModal(
            scannerState = scannerState,
            expenseCategories = data.expenseCategories,
            coaAccounts = data.coaAccounts,
            onDismiss = {
                onClearScanner()
                showScannerModal = false
            },
            onImageSelected = onScanImageUri,
            onRotateImage = onRotateReceiptImage,
            onParseManualText = onParseManualText,
            onAddExpenseCategory = onAddExpenseCategory,
            onSaveExpense = { amt, catId, catName, channel, merchant, note, imgPath, rawText, itemsJson ->
                onRecordExpense(amt, catId, catName, channel, merchant, note, imgPath, rawText, itemsJson) {
                    showScannerModal = false
                }
            }
        )
    }

    if (showExpenseDialog) {
        ManualExpenseDialog(
            expenseCategories = data.expenseCategories,
            coaAccounts = data.coaAccounts,
            onDismiss = { showExpenseDialog = false },
            onAddCategory = onAddExpenseCategory,
            onSave = { amt, catId, catName, channel, merchant, note, itemsJson ->
                onRecordExpense(amt, catId, catName, channel, merchant, note, null, null, itemsJson) {
                    showExpenseDialog = false
                }
            }
        )
    }

    if (showIncomeDialog) {
        SimpleCashFormDialog(
            title = "Catat Pemasukan Lain",
            hint = "Contoh: Bonus supplier, titip jual",
            confirmText = "Simpan Pemasukan",
            onDismiss = { showIncomeDialog = false },
            onSave = { amt, channel, desc ->
                onRecordOtherIncome(amt, channel, desc)
                showIncomeDialog = false
            }
        )
    }

    if (showMutationDialog) {
        CashMutationDialog(
            coaAccounts = data.coaAccounts,
            onDismiss = { showMutationDialog = false },
            onCapitalIn = { amt, ch, desc -> onRecordCapitalIn(amt, ch, desc); showMutationDialog = false },
            onOwnerDraw = { amt, ch, desc -> onRecordOwnerDraw(amt, ch, desc); showMutationDialog = false },
            onTransfer = { fromCh, amt, note -> onRecordTransfer(fromCh, amt, note); showMutationDialog = false }
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderHairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun CashEntryRow(
    entry: CashEntryEntity,
    onClick: () -> Unit
) {
    val isIn = entry.direction == "IN"
    val color = if (isIn) StatusSuccess else StatusError
    val bg = if (isIn) StatusSuccessBg else StatusErrorBg
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cash_entry_row_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isIn) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = if (isIn) "Masuk" else "Keluar",
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.description,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${CashEntryTypes.label(entry.type)} • ${CashChannels.label(entry.channel)} • ${Formatters.formatDateTime(entry.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (isIn) "+" else "-") + Formatters.formatRupiah(entry.amount),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = color,
                    maxLines = 1
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Lihat Detail",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ManualExpenseDialog(
    expenseCategories: List<ExpenseCategoryEntity>,
    coaAccounts: List<CoaAccountEntity>,
    onDismiss: () -> Unit,
    onAddCategory: (String) -> Unit,
    onSave: (Long, Long, String, String, String, String, String?) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var selectedCat by remember(expenseCategories) { mutableStateOf(expenseCategories.firstOrNull()) }
    var selectedDefaultCoa by remember { mutableStateOf<CoaAccountEntity?>(null) }
    var showDefaultCoaPicker by remember { mutableStateOf(false) }
    var channel by remember { mutableStateOf(CashChannels.TUNAI) }
    var merchant by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var newCatText by remember { mutableStateOf("") }
    val manualItems = remember { mutableStateListOf<ExpenseItem>() }

    val effectiveDefaultCoa = selectedDefaultCoa ?: suggestCoaForCategory(selectedCat?.name.orEmpty(), coaAccounts)

    fun recalcTotalFromItems() {
        val sum = manualItems.sumOf { it.subtotal }
        if (sum > 0L) amountText = sum.toString()
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            shape = RoundedCornerShape(20.dp),
            color = CardWhite
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Catat Pengeluaran", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Tutup") }
                }

                Text("Nominal Total", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Nominal Total (Rp)") },
                    prefix = { Text("Rp") },
                    supportingText = {
                        val parsed = Formatters.parseRupiahInput(amountText) ?: 0L
                        if (parsed > 0L) {
                            Text(
                                Formatters.formatRupiah(parsed),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = ForestGreen
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Sumber Dana", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(CashChannels.TUNAI to "Kas Tunai", CashChannels.NON_TUNAI to "QRIS/Transfer").forEach { (code, lbl) ->
                        SelectableChip(
                            label = lbl,
                            selected = channel == code,
                            onClick = { channel = code },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
                Text("Kategori Pengeluaran", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(expenseCategories, key = { it.id }) { cat ->
                        SelectableChip(
                            label = cat.name,
                            selected = selectedCat?.id == cat.id,
                            onClick = { selectedCat = cat },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                if (coaAccounts.isNotEmpty()) {
                    val isCogs = effectiveDefaultCoa?.code?.startsWith("5-") == true
                    Text("Pos Biaya Utama", style = MaterialTheme.typography.labelLarge)
                    Surface(
                        onClick = { showDefaultCoaPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCogs) AccentOrangeSoft else StatusInfoBg,
                        border = BorderStroke(
                            1.dp,
                            if (isCogs) AccentOrangeText.copy(alpha = 0.28f) else StatusInfo.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("manual_expense_default_coa_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Label,
                                contentDescription = "Pilih Pos Biaya Utama",
                                tint = if (isCogs) AccentOrangeText else StatusInfo,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = effectiveDefaultCoa?.let { "${it.code} • ${it.name}" } ?: "Pilih Pos Biaya",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = if (effectiveDefaultCoa != null) JetBrainsMono else MaterialTheme.typography.labelMedium.fontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isCogs) AccentOrangeText else StatusInfo,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text("Ubah", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ForestGreen)
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newCatText,
                        onValueChange = { newCatText = it },
                        placeholder = { Text("Kategori baru...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            if (newCatText.isNotBlank()) {
                                onAddCategory(newCatText)
                                newCatText = ""
                            }
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah Kategori")
                    }
                }
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Nama Toko / Vendor (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                androidx.compose.material3.HorizontalDivider(color = BorderHairline)
                Text(
                    "Rincian Item & Pos Biaya (Opsional • ${manualItems.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen
                )
                manualItems.forEachIndexed { idx, item ->
                    ExpenseItemEditableCard(
                        item = item,
                        coaAccounts = coaAccounts,
                        defaultCoa = effectiveDefaultCoa,
                        onUpdate = { updated ->
                            manualItems[idx] = updated
                            recalcTotalFromItems()
                        },
                        onDelete = {
                            manualItems.removeAt(idx)
                            recalcTotalFromItems()
                        }
                    )
                }
                OutlinedButton(
                    onClick = {
                        manualItems.add(
                            ExpenseItem(
                                id = UUID.randomUUID().toString(),
                                name = "",
                                qty = 1.0,
                                unitPrice = 0L,
                                subtotal = 0L,
                                coaId = effectiveDefaultCoa?.id,
                                coaCode = effectiveDefaultCoa?.code,
                                coaName = effectiveDefaultCoa?.name
                            )
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("manual_expense_add_item_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tambah Item Belanja")
                }

                val amt = Formatters.parseRupiahInput(amountText) ?: 0L
                val validItems = manualItems.filter { it.name.isNotBlank() && it.subtotal > 0L }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val cat = selectedCat ?: return@Button
                            val encodedItems = if (validItems.isNotEmpty()) {
                                ExpenseItemCodec.encode(
                                    validItems.map { item ->
                                        if (item.coaCode.isNullOrBlank() && effectiveDefaultCoa != null) {
                                            item.copy(
                                                coaId = effectiveDefaultCoa.id,
                                                coaCode = effectiveDefaultCoa.code,
                                                coaName = effectiveDefaultCoa.name
                                            )
                                        } else item
                                    }
                                )
                            } else if (effectiveDefaultCoa != null) {
                                // Preserve chosen default COA on single-line manual expenses for accurate P&L
                                val itemName = merchant.trim().ifBlank { note.trim() }.ifBlank { cat.name }
                                ExpenseItemCodec.encode(
                                    listOf(
                                        ExpenseItem(
                                            id = UUID.randomUUID().toString(),
                                            name = itemName,
                                            qty = 1.0,
                                            unitPrice = amt,
                                            subtotal = amt,
                                            coaId = effectiveDefaultCoa.id,
                                            coaCode = effectiveDefaultCoa.code,
                                            coaName = effectiveDefaultCoa.name
                                        )
                                    )
                                )
                            } else null
                            onSave(amt, cat.id, cat.name, channel, merchant, note, encodedItems)
                        },
                        enabled = amt > 0L && selectedCat != null,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier.weight(1.4f).height(48.dp)
                    ) {
                        Text("Simpan")
                    }
                }
            }
        }
    }

    if (showDefaultCoaPicker) {
        CoaPickerDialog(
            coaAccounts = coaAccounts,
            selectedCoaId = effectiveDefaultCoa?.id,
            selectedCoaCode = effectiveDefaultCoa?.code,
            onDismiss = { showDefaultCoaPicker = false },
            onSelect = { selectedDefaultCoa = it }
        )
    }
}

@Composable
private fun SimpleCashFormDialog(
    title: String,
    hint: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onSave: (Long, String, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf(CashChannels.TUNAI) }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Nominal", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Nominal (Rp)") },
                    prefix = { Text("Rp") },
                    supportingText = {
                        val parsed = Formatters.parseRupiahInput(amountText) ?: 0L
                        if (parsed > 0L) {
                            Text(
                                Formatters.formatRupiah(parsed),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = ForestGreen
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Kanal Kas", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(CashChannels.TUNAI to "Kas Tunai", CashChannels.NON_TUNAI to "QRIS/Transfer").forEach { (code, lbl) ->
                        SelectableChip(
                            label = lbl,
                            selected = channel == code,
                            onClick = { channel = code },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Keterangan") },
                    placeholder = { Text(hint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amt = Formatters.parseRupiahInput(amountText) ?: 0L
            Button(
                onClick = { onSave(amt, channel, desc) },
                enabled = amt > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier.height(48.dp)
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Batal") }
        }
    )
}

@Composable
private fun CashMutationDialog(
    coaAccounts: List<CoaAccountEntity> = emptyList(),
    onDismiss: () -> Unit,
    onCapitalIn: (Long, String, String) -> Unit,
    onOwnerDraw: (Long, String, String) -> Unit,
    onTransfer: (String, Long, String) -> Unit
) {
    var mode by remember { mutableStateOf("MODAL") } // MODAL, PRIVE, TRANSFER
    var amountText by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf(CashChannels.TUNAI) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mutasi Kas") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Jenis Mutasi", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "MODAL" to "Modal Masuk",
                        "PRIVE" to "Ambil Pribadi",
                        "TRANSFER" to "Transfer Kas"
                    ).forEach { (k, lbl) ->
                        SelectableChip(
                            label = lbl,
                            selected = mode == k,
                            onClick = { mode = k },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
                val modalAccount = coaAccounts.firstOrNull { it.code == "3-101" }
                val modalAccountLabel = modalAccount?.let { "${it.code} ${it.name}" } ?: "3-101 Modal Awal Pemilik"
                Text(
                    when (mode) {
                        "MODAL" -> "Uang pemilik masuk ke kas usaha. Tercatat ke akun modal $modalAccountLabel, bukan pendapatan."
                        "PRIVE" -> "Uang kas diambil untuk keperluan pribadi pemilik. Mengurangi akun modal $modalAccountLabel, bukan biaya usaha."
                        else -> "Pindahkan uang antara kas tunai dan QRIS/transfer. Total kas tidak berubah."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text("Nominal", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Nominal (Rp)") },
                    prefix = { Text("Rp") },
                    supportingText = {
                        val parsed = Formatters.parseRupiahInput(amountText) ?: 0L
                        if (parsed > 0L) {
                            Text(
                                Formatters.formatRupiah(parsed),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = ForestGreen
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    if (mode == "TRANSFER") "Pindahkan Dari" else "Kanal Kas",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(CashChannels.TUNAI to "Kas Tunai", CashChannels.NON_TUNAI to "QRIS/Transfer").forEach { (code, lbl) ->
                        SelectableChip(
                            label = lbl,
                            selected = channel == code,
                            onClick = { channel = code },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
                if (mode == "TRANSFER") {
                    val dest = if (channel == CashChannels.TUNAI) "QRIS / Transfer" else "Kas Tunai"
                    Text(
                        "Tujuan: $dest",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ForestGreen
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amt = Formatters.parseRupiahInput(amountText) ?: 0L
            Button(
                onClick = {
                    when (mode) {
                        "MODAL" -> onCapitalIn(amt, channel, note)
                        "PRIVE" -> onOwnerDraw(amt, channel, note)
                        "TRANSFER" -> onTransfer(channel, amt, note)
                    }
                },
                enabled = amt > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Simpan Mutasi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Batal") }
        }
    )
}
