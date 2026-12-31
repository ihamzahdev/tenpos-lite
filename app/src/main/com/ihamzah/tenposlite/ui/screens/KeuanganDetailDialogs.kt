package com.ihamzah.tenposlite.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.ihamzah.tenposlite.data.CashChannels
import com.ihamzah.tenposlite.data.CashEntryEntity
import com.ihamzah.tenposlite.data.CashEntryTypes
import com.ihamzah.tenposlite.data.CoaAccountEntity
import com.ihamzah.tenposlite.data.CustomerEntity
import com.ihamzah.tenposlite.data.ExpenseCategoryEntity
import com.ihamzah.tenposlite.data.ExpenseEntity
import com.ihamzah.tenposlite.data.ExpenseItem
import com.ihamzah.tenposlite.data.ExpenseItemCodec
import com.ihamzah.tenposlite.data.PaymentKinds
import com.ihamzah.tenposlite.data.PaymentMethods
import com.ihamzah.tenposlite.data.SaleStatuses
import com.ihamzah.tenposlite.data.SaleWithItems
import com.ihamzah.tenposlite.data.StoreSettingsEntity
import com.ihamzah.tenposlite.ui.components.SelectableChip
import com.ihamzah.tenposlite.ui.theme.AccentOrangeSoft
import com.ihamzah.tenposlite.ui.theme.AccentOrangeText
import com.ihamzah.tenposlite.ui.theme.BorderHairline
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
import com.ihamzah.tenposlite.ui.theme.WhatsAppGreen
import com.ihamzah.tenposlite.util.Formatters
import com.ihamzah.tenposlite.util.PrintExportUtil
import com.ihamzah.tenposlite.viewmodel.suggestCoaForCategory
import java.io.File
import java.util.UUID

@Composable
fun SaleDetailModalDialog(
    saleWithItems: SaleWithItems,
    settings: StoreSettingsEntity,
    customers: List<CustomerEntity>,
    onDismiss: () -> Unit,
    onOpenReceipt: (Long) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val sale = saleWithItems.sale
    val items = saleWithItems.items
    val isVoid = sale.status == SaleStatuses.VOID
    val isPartial = sale.status == SaleStatuses.PARTIAL
    var showQuickWaDialog by remember { mutableStateOf(false) }

    val waReceiptText = remember(saleWithItems, settings) {
        PrintExportUtil.formatWhatsAppReceiptText(saleWithItems, settings, isCopy = true)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 22.dp),
            shape = RoundedCornerShape(22.dp),
            color = CardWhite
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Detail Penjualan",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            sale.invoiceNumber,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                            color = ForestGreen
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    isVoid -> StatusErrorBg
                                    isPartial -> StatusWarningBg
                                    else -> StatusSuccessBg
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = SaleStatuses.label(sale.status),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                isVoid -> StatusError
                                isPartial -> StatusWarning
                                else -> StatusSuccess
                            }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceMuted,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DetailInfoRow("Tanggal & Jam", Formatters.formatDateTime(sale.createdAt))
                        DetailInfoRow(
                            "Status",
                            SaleStatuses.label(sale.status),
                            valueColor = when {
                                isVoid -> StatusError
                                isPartial -> StatusWarning
                                else -> StatusSuccess
                            }
                        )
                        DetailInfoRow("Metode Bayar", PaymentMethods.label(sale.paymentMethod))
                        if (!sale.customerName.isNullOrBlank()) {
                            DetailInfoRow("Pelanggan", sale.customerName)
                        }
                        if (!sale.customerPhone.isNullOrBlank()) {
                            DetailInfoRow("No. WA", sale.customerPhone)
                        }
                        if (sale.note.isNotBlank()) {
                            DetailInfoRow("Catatan", sale.note)
                        }
                        if (!sale.voidReason.isNullOrBlank()) {
                            DetailInfoRow("Alasan Pembatalan", sale.voidReason, valueColor = StatusError)
                        }
                        if (isVoid && !sale.voidApprovedBy.isNullOrBlank()) {
                            DetailInfoRow("Disetujui Oleh", sale.voidApprovedBy, valueColor = StatusError)
                        }
                    }
                }

                // Itemized list
                Text(
                    "Daftar Item Terjual (${items.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ForestGreen
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceMuted,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (items.isEmpty()) {
                            Text("Tidak ada rincian item.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        } else {
                            items.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.productNameSnapshot, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            "${Formatters.formatQty(item.qty)} ${item.unitSnapshot} × ${Formatters.formatRupiah(item.unitPriceSnapshot)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = TextSecondary
                                        )
                                    }
                                    Text(
                                        Formatters.formatRupiah(item.subtotal),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = TextPrimary
                                    )
                                }
                                if (idx != items.lastIndex) HorizontalDivider(color = BorderHairline)
                            }
                        }
                    }
                }

                // Totals Breakdown
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MintSoft,
                    border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        DetailInfoRow("Subtotal", Formatters.formatRupiah(sale.effectiveSubtotal), valueColor = MintText)
                        if (sale.discountAmount > 0L) {
                            val dLabel = if (!sale.discountName.isNullOrBlank()) "Diskon (${sale.discountName})" else "Diskon"
                            DetailInfoRow(dLabel, "-${Formatters.formatRupiah(sale.discountAmount)}", valueColor = StatusError)
                        }
                        HorizontalDivider(color = ForestGreen.copy(alpha = 0.15f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("TOTAL", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MintText)
                            Text(
                                Formatters.formatRupiah(sale.totalAmount),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                color = ForestGreen
                            )
                        }
                        val payments = saleWithItems.payments.sortedBy { it.createdAt }
                        val showPaymentBreakdown = payments.isNotEmpty() &&
                            (payments.size > 1 || isPartial ||
                                sale.paymentMethod == PaymentMethods.SPLIT ||
                                sale.paymentMethod == PaymentMethods.DP)
                        if (showPaymentBreakdown) {
                            HorizontalDivider(color = ForestGreen.copy(alpha = 0.15f))
                            Text(
                                "Rincian Pembayaran",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MintText
                            )
                            payments.forEach { payment ->
                                val kindSuffix = if (payment.kind == PaymentKinds.FULL) {
                                    ""
                                } else {
                                    " (${PaymentKinds.label(payment.kind)})"
                                }
                                DetailInfoRow(
                                    "${PaymentMethods.label(payment.method)}$kindSuffix",
                                    Formatters.formatRupiah(payment.amount),
                                    valueColor = MintText
                                )
                            }
                            val sudahDibayar = payments.sumOf { it.amount }
                            DetailInfoRow(
                                "Sudah Dibayar",
                                Formatters.formatRupiah(sudahDibayar),
                                valueColor = MintText
                            )
                        } else {
                            DetailInfoRow(
                                if (isPartial) "Sudah Dibayar" else "Dibayar",
                                Formatters.formatRupiah(sale.paidAmount),
                                valueColor = MintText
                            )
                            if (isPartial && payments.isEmpty()) {
                                Text(
                                    "Rincian metode pembayaran tidak tercatat pada transaksi ini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        if (isPartial) {
                            DetailInfoRow(
                                "Sisa Piutang",
                                Formatters.formatRupiah(sale.remainingAmount),
                                valueColor = StatusWarning
                            )
                        }
                        if (sale.changeAmount > 0L) {
                            DetailInfoRow("Kembalian", Formatters.formatRupiah(sale.changeAmount), valueColor = MintText)
                        }
                    }
                }

                // Quick Actions: View/Print Receipt & Send WA
                val hasPhone = !sale.customerPhone.isNullOrBlank()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenReceipt(sale.id)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("sale_detail_print_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Struk", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            if (hasPhone) {
                                PrintExportUtil.openWhatsAppReceipt(context, sale.customerPhone!!, waReceiptText, onNotify)
                            } else {
                                showQuickWaDialog = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("sale_detail_wa_button")
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kirim WA", maxLines = 1)
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) { Text("Tutup") }
            }
        }
    }

    if (showQuickWaDialog) {
        QuickWhatsAppNumberDialog(
            initialName = sale.customerName.orEmpty(),
            initialPhone = sale.customerPhone.orEmpty(),
            customers = customers,
            onDismiss = { showQuickWaDialog = false },
            onSendWhatsApp = { phone ->
                PrintExportUtil.openWhatsAppReceipt(context, phone, waReceiptText, onNotify)
            }
        )
    }
}

@Composable
fun ExpenseDetailModalDialog(
    expense: ExpenseEntity,
    expenseCategories: List<ExpenseCategoryEntity>,
    coaAccounts: List<CoaAccountEntity>,
    onDismiss: () -> Unit,
    onUpdateExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onAddCategory: (String) -> Unit
) {
    val parsedItems = remember(expense.itemsJson) { expense.items }
    val defaultCoa = remember(expense.categoryNameSnapshot, coaAccounts) {
        suggestCoaForCategory(expense.categoryNameSnapshot, coaAccounts)
    }
    val receiptFile = remember(expense.receiptImagePath) {
        expense.receiptImagePath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    var showZoomPhoto by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 22.dp),
            shape = RoundedCornerShape(22.dp),
            color = CardWhite
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Detail Pengeluaran", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            expense.merchantName.ifBlank { expense.categoryNameSnapshot },
                            style = MaterialTheme.typography.labelLarge,
                            color = StatusError,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AccentOrangeSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            expense.categoryNameSnapshot,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = AccentOrangeText
                        )
                    }
                }

                // Info summary
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceMuted,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DetailInfoRow("Toko / Vendor", expense.merchantName.ifBlank { "-" })
                        DetailInfoRow("Kategori", expense.categoryNameSnapshot)
                        DetailInfoRow("Sumber Dana", CashChannels.label(expense.channel))
                        DetailInfoRow("Tanggal & Jam", Formatters.formatDateTime(expense.createdAt))
                        if (expense.note.isNotBlank()) {
                            DetailInfoRow("Catatan", expense.note)
                        }
                    }
                }

                // Receipt Photo Preview (tap to zoom)
                if (receiptFile != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceMuted)
                            .clickable { showZoomPhoto = true }
                            .testTag("expense_detail_photo_preview")
                    ) {
                        AsyncImage(
                            model = receiptFile,
                            contentDescription = "Foto Nota Belanja",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Ketuk untuk perbesar", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }

                // Itemized Shopping List (if present)
                if (parsedItems.isNotEmpty()) {
                    Text(
                        "Daftar Item Belanja (${parsedItems.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ForestGreen
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceMuted,
                        border = BorderStroke(1.dp, BorderHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            parsedItems.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            "${Formatters.formatQty(item.qty)} × ${Formatters.formatRupiah(item.unitPrice)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = TextSecondary
                                        )
                                        val coaCode = item.coaCode ?: defaultCoa?.code
                                        val coaName = item.coaName ?: defaultCoa?.name
                                        if (!coaCode.isNullOrBlank()) {
                                            val isCogs = coaCode.startsWith("5-")
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isCogs) AccentOrangeSoft else StatusInfoBg)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    "$coaCode • ${coaName.orEmpty()}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMono,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = if (isCogs) AccentOrangeText else StatusInfo,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        Formatters.formatRupiah(item.subtotal),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = TextPrimary
                                    )
                                }
                                if (idx != parsedItems.lastIndex) HorizontalDivider(color = BorderHairline)
                            }
                        }
                    }
                }

                // Total
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusErrorBg,
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Total Pengeluaran",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = StatusError
                        )
                        Text(
                            Formatters.formatRupiah(expense.amount),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = StatusError
                        )
                    }
                }

                // Actions: Edit & Delete
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("expense_detail_edit_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit")
                    }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("expense_detail_delete_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus", color = StatusError)
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) { Text("Tutup") }
            }
        }
    }

    if (showZoomPhoto && receiptFile != null) {
        ZoomablePhotoDialog(
            file = receiptFile,
            onDismiss = { showZoomPhoto = false }
        )
    }

    if (showEditDialog) {
        ExpenseEditorDialog(
            existing = expense,
            expenseCategories = expenseCategories,
            coaAccounts = coaAccounts,
            onDismiss = { showEditDialog = false },
            onAddCategory = onAddCategory,
            onSave = { updated ->
                onUpdateExpense(updated)
                showEditDialog = false
                onDismiss()
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Pengeluaran?") },
            text = {
                Text(
                    "Catatan pengeluaran ${Formatters.formatRupiah(expense.amount)} dan mutasi kas terkait akan dihapus permanen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteExpense(expense.id)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                    modifier = Modifier.height(48.dp)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }, modifier = Modifier.height(48.dp)) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ExpenseEditorDialog(
    existing: ExpenseEntity,
    expenseCategories: List<ExpenseCategoryEntity>,
    coaAccounts: List<CoaAccountEntity>,
    onDismiss: () -> Unit,
    onAddCategory: (String) -> Unit,
    onSave: (ExpenseEntity) -> Unit
) {
    var amountText by remember { mutableStateOf(existing.amount.toString()) }
    var selectedCat by remember(expenseCategories) {
        mutableStateOf(
            expenseCategories.firstOrNull { it.id == existing.categoryId }
                ?: expenseCategories.firstOrNull { it.name.equals(existing.categoryNameSnapshot, ignoreCase = true) }
                ?: expenseCategories.firstOrNull()
        )
    }
    var channel by remember { mutableStateOf(existing.channel) }
    var merchant by remember { mutableStateOf(existing.merchantName) }
    var note by remember { mutableStateOf(existing.note) }
    var newCatText by remember { mutableStateOf("") }
    val items = remember {
        mutableStateListOf<ExpenseItem>().apply { addAll(existing.items) }
    }

    fun recalcTotal() {
        val sum = items.sumOf { it.subtotal }
        if (sum > 0L) amountText = sum.toString()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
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
                    Text("Edit Pengeluaran", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Tutup") }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Total Pengeluaran (Rp)") },
                    prefix = { Text("Rp") },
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
                Text("Kategori", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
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
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Tambah Kategori") }
                }
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Nama Toko / Vendor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = BorderHairline)
                Text("Rincian Item (${items.size})", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                items.forEachIndexed { idx, item ->
                    ExpenseItemEditableCard(
                        item = item,
                        coaAccounts = coaAccounts,
                        defaultCoa = suggestCoaForCategory(selectedCat?.name.orEmpty(), coaAccounts),
                        onUpdate = { updated ->
                            items[idx] = updated
                            recalcTotal()
                        },
                        onDelete = {
                            items.removeAt(idx)
                            recalcTotal()
                        }
                    )
                }
                OutlinedButton(
                    onClick = {
                        val def = suggestCoaForCategory(selectedCat?.name.orEmpty(), coaAccounts)
                        items.add(
                            ExpenseItem(
                                id = UUID.randomUUID().toString(),
                                name = "",
                                qty = 1.0,
                                unitPrice = 0L,
                                subtotal = 0L,
                                coaId = def?.id,
                                coaCode = def?.code,
                                coaName = def?.name
                            )
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tambah Item")
                }

                val finalAmount = Formatters.parseRupiahInput(amountText) ?: 0L
                val validItems = items.filter { it.name.isNotBlank() && it.subtotal > 0L }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(50.dp)) { Text("Batal") }
                    Button(
                        onClick = {
                            val cat = selectedCat ?: return@Button
                            val fallbackCoa = suggestCoaForCategory(cat.name, coaAccounts)
                            val normalizedItems = validItems.map { item ->
                                if (item.coaCode.isNullOrBlank() && fallbackCoa != null) {
                                    item.copy(
                                        coaId = fallbackCoa.id,
                                        coaCode = fallbackCoa.code,
                                        coaName = fallbackCoa.name
                                    )
                                } else item
                            }
                            onSave(
                                existing.copy(
                                    amount = finalAmount,
                                    categoryId = cat.id,
                                    categoryNameSnapshot = cat.name,
                                    channel = channel,
                                    merchantName = merchant.trim(),
                                    note = note.trim(),
                                    itemsJson = ExpenseItemCodec.encode(normalizedItems)
                                )
                            )
                        },
                        enabled = finalAmount > 0L && selectedCat != null,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier.weight(1.4f).height(50.dp)
                    ) { Text("Simpan Perubahan") }
                }
            }
        }
    }
}

@Composable
fun CashMutationDetailModalDialog(
    entry: CashEntryEntity,
    onDismiss: () -> Unit
) {
    val isIn = entry.direction == "IN"
    val accentColor = when {
        entry.type == CashEntryTypes.MUTASI_TRANSFER -> StatusInfo
        isIn -> StatusSuccess
        else -> StatusError
    }
    val accentBg = when {
        entry.type == CashEntryTypes.MUTASI_TRANSFER -> StatusInfoBg
        isIn -> StatusSuccessBg
        else -> StatusErrorBg
    }
    val icon = when {
        entry.type == CashEntryTypes.MUTASI_TRANSFER -> Icons.Rounded.SwapHoriz
        isIn -> Icons.Rounded.ArrowDownward
        else -> Icons.Rounded.ArrowUpward
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CardWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(accentBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(28.dp))
                }
                Text(
                    CashEntryTypes.label(entry.type),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    (if (isIn) "+" else "-") + Formatters.formatRupiah(entry.amount),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = accentColor
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceMuted,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailInfoRow("Arah Kas", if (isIn) "Uang Masuk" else "Uang Keluar")
                        DetailInfoRow("Kanal Kas", CashChannels.label(entry.channel))
                        when (entry.type) {
                            CashEntryTypes.MUTASI_MODAL_MASUK ->
                                DetailInfoRow("Akun Terkait", "3-101 Modal Awal Pemilik")
                            CashEntryTypes.MUTASI_PRIVE ->
                                DetailInfoRow("Akun Terkait", "3-101 Modal (ambil pribadi)")
                        }
                        DetailInfoRow("Tanggal & Jam", Formatters.formatDateTime(entry.createdAt))
                        if (!entry.referenceId.isNullOrBlank()) {
                            DetailInfoRow("Referensi", entry.referenceId)
                        }
                        HorizontalDivider(color = BorderHairline)
                        Text("Keterangan Lengkap", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(entry.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) { Text("Tutup") }
            }
        }
    }
}

@Composable
private fun ZoomablePhotoDialog(
    file: File,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 4f)
                        if (scale > 1f) {
                            offset = Offset(offset.x + pan.x, offset.y + pan.y)
                        } else {
                            offset = Offset.Zero
                        }
                    }
                }
        ) {
            AsyncImage(
                model = file,
                contentDescription = "Foto Nota Diperbesar",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup Foto", tint = Color.White)
            }
            Text(
                "Cubit layar untuk memperbesar / perkecil",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            )
        }
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    valueColor: Color = TextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor
        )
    }
}
