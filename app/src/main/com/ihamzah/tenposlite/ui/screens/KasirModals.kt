package com.ihamzah.tenposlite.ui.screens

import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.ihamzah.tenposlite.data.AppliedDiscount
import com.ihamzah.tenposlite.data.CartItem
import com.ihamzah.tenposlite.data.CustomerEntity
import com.ihamzah.tenposlite.data.DiscountTypes
import com.ihamzah.tenposlite.data.PaymentKinds
import com.ihamzah.tenposlite.data.PaymentMethods
import com.ihamzah.tenposlite.data.PrintMethods
import com.ihamzah.tenposlite.data.ProductUnitEntity
import com.ihamzah.tenposlite.data.ProductUnits
import com.ihamzah.tenposlite.data.PromoEntity
import com.ihamzah.tenposlite.data.SaleEntity
import com.ihamzah.tenposlite.data.SalePaymentEntity
import com.ihamzah.tenposlite.data.SalePaymentInput
import com.ihamzah.tenposlite.data.SaleItemEntity
import com.ihamzah.tenposlite.data.SaleStatuses
import com.ihamzah.tenposlite.data.SaleWithItems
import com.ihamzah.tenposlite.data.StoreSettingsEntity
import com.ihamzah.tenposlite.data.UserRoles
import com.ihamzah.tenposlite.ui.components.AmountText
import com.ihamzah.tenposlite.ui.components.SelectableChip
import com.ihamzah.tenposlite.ui.components.ThousandSeparatorVisualTransformation
import com.ihamzah.tenposlite.ui.theme.AccentOrange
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
import com.ihamzah.tenposlite.ui.theme.StatusSuccess
import com.ihamzah.tenposlite.ui.theme.StatusSuccessBg
import com.ihamzah.tenposlite.ui.theme.StatusWarning
import com.ihamzah.tenposlite.ui.theme.StatusWarningBg
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import com.ihamzah.tenposlite.ui.theme.WhatsAppGreen
import com.ihamzah.tenposlite.ui.theme.WhatsAppGreenBg
import com.ihamzah.tenposlite.util.CheckoutQtyInput
import com.ihamzah.tenposlite.util.ContactImportUtil
import com.ihamzah.tenposlite.util.Formatters
import com.ihamzah.tenposlite.util.PrintExportUtil
import com.ihamzah.tenposlite.viewmodel.ReceiptModalState
import java.io.File

@Composable
private fun DashedReceiptDivider(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        drawLine(
            color = Color(0xFF94A3B8),
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
    }
}

/** Label metode yang pendek untuk rincian pembayaran. */
private fun paymentMethodShortLabel(code: String): String = when (code) {
    PaymentMethods.TUNAI -> "Tunai"
    PaymentMethods.QRIS -> "QRIS"
    PaymentMethods.TRANSFER -> "Transfer"
    else -> PaymentMethods.label(code)
}

/** Badge status transaksi: Lunas / DP-Belum Lunas (sisa) / Dibatalkan. */
@Composable
private fun SaleStatusBadge(sale: SaleEntity, modifier: Modifier = Modifier) {
    val (bg, fg, label) = when (sale.status) {
        SaleStatuses.VOID -> Triple(StatusErrorBg, StatusError, "Dibatalkan")
        SaleStatuses.PARTIAL -> Triple(
            StatusWarningBg,
            StatusWarning,
            "DP • Belum Lunas • Sisa ${Formatters.formatRupiah(sale.remainingAmount)}"
        )
        else -> Triple(StatusSuccessBg, StatusSuccess, "Lunas")
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Pilihan satu metode bayar; yang terpilih hijau penuh, teks putih + centang. */
@Composable
private fun PaymentMethodRow(
    selectedMethod: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            Triple(PaymentMethods.TUNAI, "Tunai", Icons.Rounded.Payments),
            Triple(PaymentMethods.QRIS, "QRIS", Icons.Rounded.QrCode2),
            Triple(PaymentMethods.TRANSFER, "Transfer", Icons.Rounded.AccountBalance)
        ).forEach { (code, label, icon) ->
            val selected = selectedMethod == code
            Surface(
                onClick = { onSelect(code) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) ForestGreen else CardWhite,
                border = BorderStroke(
                    if (selected) 2.dp else 1.dp,
                    if (selected) ForestGreen else BorderHairline
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("pay_method_$code")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (selected) Color.White else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (selected) Color.White else TextPrimary,
                        maxLines = 1
                    )
                    if (selected) {
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Terpilih",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Field nominal Rupiah dengan pemisah ribuan. */
@Composable
private fun MoneyInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit).take(12)) },
        label = { Text(label) },
        prefix = { Text("Rp ", fontWeight = FontWeight.Bold, color = ForestGreen) },
        visualTransformation = remember { ThousandSeparatorVisualTransformation() },
        textStyle = MaterialTheme.typography.titleLarge.copy(
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.Bold
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        isError = isError,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ForestGreen,
            unfocusedBorderColor = BorderHairline
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Uang tunai yang diserahkan untuk porsi tunai sebesar [dueAmount],
 * lengkap dengan pill nominal cepat dan tampilan kembalian/kurang.
 */
@Composable
private fun CashTenderedSection(
    label: String,
    cashInput: String,
    onCashInputChange: (String) -> Unit,
    dueAmount: Long,
    inputTestTag: String? = null
) {
    val tendered = Formatters.parseRupiahInput(cashInput) ?: 0L
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MoneyInputField(
            label = label,
            value = cashInput,
            onValueChange = onCashInputChange,
            isError = tendered < dueAmount,
            modifier = if (inputTestTag != null) Modifier.testTag(inputTestTag) else Modifier
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Pas" to dueAmount, "20rb" to 20_000L, "50rb" to 50_000L, "100rb" to 100_000L)
                .forEach { (lbl, amt) ->
                    val isActive = tendered == amt && amt > 0L
                    Surface(
                        onClick = { onCashInputChange(amt.toString()) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isActive) ForestGreen else CardWhite,
                        border = BorderStroke(1.dp, if (isActive) ForestGreen else BorderHairline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isActive) Color.White else TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (tendered >= dueAmount) MintSoft else StatusErrorBg,
            border = BorderStroke(
                1.dp,
                if (tendered >= dueAmount) ForestGreen.copy(alpha = 0.25f) else StatusError.copy(alpha = 0.3f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (tendered >= dueAmount) "Kembalian" else "Kurang Bayar",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (tendered >= dueAmount) MintText else StatusError
                )
                AmountText(
                    amount = if (tendered >= dueAmount) tendered - dueAmount else dueAmount - tendered,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    ),
                    color = if (tendered >= dueAmount) ForestGreen else StatusError
                )
            }
        }
    }
}

/**
 * Baris rincian pembayaran per metode. Bila baris pembayaran kosong
 * (transaksi lama), tampilkan metode tunggal dari ringkasan penjualan.
 */
@Composable
private fun PaymentBreakdownRows(
    sale: SaleEntity,
    payments: List<SalePaymentEntity>,
    mono: Boolean = false
) {
    val labelStyle = if (mono) {
        MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono)
    } else {
        MaterialTheme.typography.bodySmall
    }
    if (payments.isNotEmpty()) {
        payments.forEach { payment ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (payment.kind == PaymentKinds.FULL) {
                        paymentMethodShortLabel(payment.method)
                    } else {
                        "${paymentMethodShortLabel(payment.method)} (${PaymentKinds.label(payment.kind)})"
                    },
                    style = labelStyle,
                    color = TextSecondary
                )
                Text(
                    Formatters.formatRupiah(payment.amount),
                    style = labelStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
            }
        }
    } else if (sale.paymentMethod in PaymentMethods.ALL) {
        val applied = if (sale.paymentMethod == PaymentMethods.TUNAI) {
            (sale.paidAmount - sale.changeAmount).coerceAtLeast(0L)
        } else {
            sale.paidAmount
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(paymentMethodShortLabel(sale.paymentMethod), style = labelStyle, color = TextSecondary)
            Text(
                Formatters.formatRupiah(applied),
                style = labelStyle.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
        }
    }
}

/**
 * Editor qty checkout: angka di antara tombol - dan + bisa diketuk dan
 * diketik langsung (mis. pesanan 500 pcs) dengan keyboard angka.
 *
 * Qty valid langsung diterapkan agar subtotal/total/diskon/split/DP dan
 * badge keranjang ikut berubah. Qty kosong/nol/melebihi stok tidak mengubah
 * keranjang diam-diam: pesan tampil di bawah field, pembayaran terblokir
 * lewat [onValidityChanged], dan item hanya terhapus lewat konfirmasi.
 */
@Composable
private fun CheckoutQtyEditor(
    item: CartItem,
    allowsDecimal: Boolean,
    allowNegativeStock: Boolean,
    onUpdateQty: (Long, Double) -> Boolean,
    onValidityChanged: (Boolean) -> Unit
) {
    val product = item.product
    val focusManager = LocalFocusManager.current
    var field by remember(product.id) {
        mutableStateOf(
            TextFieldValue(CheckoutQtyInput.formatForInput(item.qty, allowsDecimal))
        )
    }
    // Qty terakhir yang berasal dari ketikan field ini. Perubahan qty dari
    // tombol +/- berbeda dari nilai ini, jadi field disinkronkan ulang;
    // ketikan sendiri tidak menimpa teks/kursor yang sedang diedit.
    var lastAppliedQty by remember(product.id) { mutableStateOf(item.qty) }
    var errorMessage by remember(product.id) { mutableStateOf<String?>(null) }
    var zeroPending by remember(product.id) { mutableStateOf(false) }
    var showRemoveConfirm by remember(product.id) { mutableStateOf(false) }

    LaunchedEffect(item.qty) {
        if (kotlin.math.abs(item.qty - lastAppliedQty) > 1e-9) {
            lastAppliedQty = item.qty
            field = TextFieldValue(CheckoutQtyInput.formatForInput(item.qty, allowsDecimal))
            errorMessage = null
            zeroPending = false
            onValidityChanged(true)
        }
    }
    // Item terhapus dari keranjang tidak boleh terus memblokir pembayaran.
    androidx.compose.runtime.DisposableEffect(product.id) {
        onDispose { onValidityChanged(true) }
    }

    fun revertToCartQty() {
        field = TextFieldValue(CheckoutQtyInput.formatForInput(item.qty, allowsDecimal))
        errorMessage = null
        zeroPending = false
        onValidityChanged(true)
        focusManager.clearFocus()
    }

    fun onTextChange(newValue: TextFieldValue) {
        val sanitized = CheckoutQtyInput.sanitize(newValue.text, allowsDecimal)
        field = if (sanitized == newValue.text) {
            newValue
        } else {
            TextFieldValue(sanitized, TextRange(sanitized.length))
        }
        if (sanitized.endsWith(",")) {
            // Sedang mengetik desimal, mis. "0," menuju "0,5".
            errorMessage = "Lengkapi angka di belakang koma."
            zeroPending = false
            onValidityChanged(false)
            return
        }
        when (val result = CheckoutQtyInput.parse(
            input = sanitized,
            allowsDecimal = allowsDecimal,
            unit = product.unit,
            trackStock = product.trackStock,
            allowNegativeStock = allowNegativeStock,
            stock = product.stock,
            sellPrice = product.sellPrice
        )) {
            CheckoutQtyInput.Result.Empty -> {
                errorMessage = "Qty belum diisi. Isi angka, atau kembalikan ke qty sebelumnya."
                zeroPending = false
                onValidityChanged(false)
            }
            CheckoutQtyInput.Result.Zero -> {
                errorMessage = null
                zeroPending = true
                onValidityChanged(false)
            }
            is CheckoutQtyInput.Result.Valid -> {
                if (onUpdateQty(product.id, result.qty)) {
                    errorMessage = null
                    zeroPending = false
                    onValidityChanged(true)
                    lastAppliedQty = result.qty
                } else {
                    // Stok berubah sejak item masuk keranjang: jangan
                    // tampilkan qty ketikan seolah sudah diterapkan.
                    errorMessage = if (product.trackStock && !allowNegativeStock) {
                        "Qty tidak bisa diterapkan. Stok ${product.name} " +
                            "tersisa ${Formatters.formatQty(product.stock)} ${product.unit}."
                    } else {
                        "Qty tidak bisa diterapkan. Periksa kembali angkanya."
                    }
                    zeroPending = false
                    onValidityChanged(false)
                }
            }
            is CheckoutQtyInput.Result.ExceedsStock -> {
                errorMessage = result.message
                zeroPending = false
                onValidityChanged(false)
            }
            is CheckoutQtyInput.Result.Invalid -> {
                errorMessage = result.message
                zeroPending = false
                onValidityChanged(false)
            }
        }
    }

    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = {
                    if (item.qty - 1.0 <= 0.0) {
                        showRemoveConfirm = true
                    } else {
                        onUpdateQty(product.id, item.qty - 1.0)
                    }
                },
                shape = RoundedCornerShape(10.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, BorderHairline)
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Remove,
                        contentDescription = "Kurangi qty ${product.name}",
                        tint = TextPrimary
                    )
                }
            }
            OutlinedTextField(
                value = field,
                onValueChange = ::onTextChange,
                singleLine = true,
                isError = errorMessage != null || zeroPending,
                suffix = { Text(product.unit) },
                placeholder = { Text("Qty") },
                textStyle = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (allowsDecimal) KeyboardType.Decimal else KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (errorMessage == null && !zeroPending) {
                            focusManager.clearFocus()
                        }
                    }
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .onFocusChanged { state ->
                        if (state.isFocused && field.text.isNotEmpty()) {
                            // Pilih semua agar 1 mudah diganti 500.
                            field = field.copy(selection = TextRange(0, field.text.length))
                        }
                    }
                    .semantics {
                        contentDescription =
                            "Jumlah ${product.name} dalam ${product.unit}. Ketuk untuk mengubah qty."
                    }
                    .testTag("checkout_qty_${product.id}")
            )
            Surface(
                onClick = { onUpdateQty(product.id, item.qty + 1.0) },
                shape = RoundedCornerShape(10.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, BorderHairline)
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Tambah qty ${product.name}",
                        tint = ForestGreen
                    )
                }
            }
        }
        if (errorMessage != null || zeroPending) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = errorMessage
                        ?: "Qty 0. Item belum dihapus; ubah angka atau hapus item.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusError,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { revertToCartQty() }) {
                    Text("Kembalikan")
                }
                if (zeroPending) {
                    TextButton(onClick = { showRemoveConfirm = true }) {
                        Text("Hapus item", color = StatusError, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showRemoveConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            title = { Text("Hapus item?") },
            text = { Text("${product.name} akan dihapus dari keranjang.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveConfirm = false
                        onValidityChanged(true)
                        onUpdateQty(product.id, 0.0)
                    }
                ) {
                    Text("Hapus item", color = StatusError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun CheckoutModalDialog(
    cartItems: List<CartItem>,
    productUnits: List<ProductUnitEntity> = emptyList(),
    settings: StoreSettingsEntity,
    promos: List<PromoEntity>,
    customers: List<CustomerEntity>,
    isCheckingOut: Boolean,
    onDismiss: () -> Unit,
    onUpdateQty: (Long, Double) -> Boolean,
    onClearCart: () -> Unit,
    onSaveCustomer: (CustomerEntity, (CustomerEntity) -> Unit) -> Unit,
    onConfirmPayment: (List<SalePaymentInput>, Long, Boolean, String, AppliedDiscount?, String?, String?) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val subtotal = cartItems.sumOf { it.subtotal }
    // Qty yang sedang diedit tetapi belum valid (kosong/nol/melebihi stok)
    // memblokir pembayaran agar kasir tidak menagih qty lama tanpa sadar.
    val qtyValidity = remember { mutableStateMapOf<Long, Boolean>() }
    val allQtyValid = cartItems.all { qtyValidity[it.product.id] != false }

    // Discount state
    var discountTab by remember { mutableStateOf("NONE") } // NONE, MANUAL, PROMO
    var manualType by remember { mutableStateOf(DiscountTypes.FIXED) }
    var manualValueText by remember { mutableStateOf("") }
    var selectedPromo by remember { mutableStateOf<PromoEntity?>(null) }

    val activePromos = remember(promos) { promos.filter { it.isActive } }
    val manualValue = manualValueText.toLongOrNull() ?: 0L
    val appliedDiscount: AppliedDiscount? = remember(discountTab, manualType, manualValue, selectedPromo, subtotal) {
        when (discountTab) {
            "MANUAL" -> {
                val amt = ContactImportUtil.calculateDiscountAmount(subtotal, manualType, manualValue)
                if (amt > 0L) {
                    val name = if (manualType == DiscountTypes.PERCENT) "Diskon ${manualValue.coerceIn(0, 100)}%" else "Diskon Manual"
                    AppliedDiscount(name, manualType, manualValue, amt)
                } else null
            }
            "PROMO" -> {
                val p = selectedPromo
                if (p != null && subtotal >= p.minPurchase) {
                    val amt = ContactImportUtil.calculateDiscountAmount(subtotal, p.discountType, p.discountValue)
                    if (amt > 0L) AppliedDiscount(p.name, p.discountType, p.discountValue, amt, minPurchase = p.minPurchase) else null
                } else null
            }
            else -> null
        }
    }
    val discountAmount = appliedDiscount?.amount ?: 0L
    val total = (subtotal - discountAmount).coerceAtLeast(0L)

    // Customer state
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var manualCustomerName by remember { mutableStateOf("") }
    var manualCustomerPhone by remember { mutableStateOf("") }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showCustomerEditor by remember { mutableStateOf(false) }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                val picked = ContactImportUtil.extractPickedPhoneContact(context, uri)
                if (picked != null) {
                    onSaveCustomer(CustomerEntity(name = picked.first, phone = picked.second)) { saved ->
                        selectedCustomer = saved
                    }
                } else {
                    onNotify("Nomor tidak terbaca. Silakan tambah manual.")
                    showCustomerEditor = true
                }
            }
        }
    }

    fun launchDeviceContactPicker() {
        try {
            val pickIntent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            contactPickerLauncher.launch(pickIntent)
        } catch (_: Exception) {
            onNotify("Pemilih kontak tidak tersedia di perangkat ini. Gunakan tambah manual.")
            showCustomerEditor = true
        }
    }

    // Cara bayar: LUNAS (satu metode), SPLIT (beberapa metode), DP (sebagian).
    var payMode by remember { mutableStateOf("LUNAS") }
    var paymentMethod by remember { mutableStateOf(PaymentMethods.TUNAI) }
    var cashInput by remember(total) { mutableStateOf(total.toString()) }
    var splitTunaiText by remember { mutableStateOf("") }
    var splitQrisText by remember { mutableStateOf("") }
    var splitTransferText by remember { mutableStateOf("") }
    var splitCashInput by remember { mutableStateOf("") }
    var dpAmountText by remember { mutableStateOf("") }
    var dpCashInput by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val paidAmount = Formatters.parseRupiahInput(cashInput) ?: 0L

    val splitAmounts = listOf(
        PaymentMethods.TUNAI to (Formatters.parseRupiahInput(splitTunaiText) ?: 0L),
        PaymentMethods.QRIS to (Formatters.parseRupiahInput(splitQrisText) ?: 0L),
        PaymentMethods.TRANSFER to (Formatters.parseRupiahInput(splitTransferText) ?: 0L)
    )
    val splitPayments = splitAmounts
        .filter { it.second > 0L }
        .map { SalePaymentInput(it.first, it.second) }
    val splitTotal = splitPayments.sumOf { it.amount }
    val splitCashApplied = splitAmounts.first().second
    val splitCashTendered = Formatters.parseRupiahInput(splitCashInput) ?: 0L

    val dpAmount = Formatters.parseRupiahInput(dpAmountText) ?: 0L
    val dpRemaining = (total - dpAmount).coerceAtLeast(0L)
    val dpCashTendered = Formatters.parseRupiahInput(dpCashInput) ?: 0L

    // Nama manual hanya dipakai untuk DP; Lunas/Split memakai pelanggan terpilih.
    val effectiveCustomerName = selectedCustomer?.name
        ?: if (payMode == "DP") manualCustomerName.trim().ifBlank { null } else null
    val effectiveCustomerPhone = selectedCustomer?.phone
        ?: if (payMode == "DP") manualCustomerPhone.trim().ifBlank { null } else null

    // QRIS/Transfer hanya pilihan metode: tanpa gambar QRIS, nomor rekening,
    // dan checklist penerimaan, supaya transaksi cepat selesai.
    val canSubmit = !isCheckingOut && cartItems.isNotEmpty() && allQtyValid && total > 0L && when (payMode) {
        "SPLIT" -> splitTotal == total &&
            (splitCashApplied == 0L || splitCashTendered >= splitCashApplied)
        "DP" -> dpAmount >= 1L && dpAmount < total &&
            !effectiveCustomerName.isNullOrBlank() &&
            (paymentMethod != PaymentMethods.TUNAI || dpCashTendered >= dpAmount)
        else -> paymentMethod != PaymentMethods.TUNAI || paidAmount >= total
    }

    Dialog(
        onDismissRequest = { if (!isCheckingOut) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            shape = RoundedCornerShape(22.dp),
            color = CardWhite,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Checkout Pembayaran",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onClearCart,
                        colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                            containerColor = StatusErrorBg,
                            contentColor = StatusError
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = StatusError)
                        Spacer(Modifier.width(4.dp))
                        Text("Kosongkan", color = StatusError, fontWeight = FontWeight.Bold)
                    }
                }

                // Cart Items
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceMuted,
                    border = BorderStroke(1.dp, BorderHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        cartItems.forEach { item ->
                            // Satuan custom membawa flag desimalnya sendiri;
                            // satuan bawaan lama memakai aturan ProductUnits.
                            val allowsDecimal = productUnits
                                .firstOrNull { it.name == item.product.unit }?.allowsDecimal
                                ?: ProductUnits.allowsDecimal(item.product.unit)
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.product.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            "${Formatters.formatRupiah(item.product.sellPrice)} / ${item.product.unit}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = TextSecondary
                                        )
                                    }
                                    AmountText(
                                        amount = item.subtotal,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ForestGreen
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                CheckoutQtyEditor(
                                    item = item,
                                    allowsDecimal = allowsDecimal,
                                    allowNegativeStock = settings.allowNegativeStock,
                                    onUpdateQty = onUpdateQty,
                                    onValidityChanged = { valid ->
                                        qtyValidity[item.product.id] = valid
                                    }
                                )
                            }
                            if (item != cartItems.last()) HorizontalDivider(color = BorderHairline)
                        }
                    }
                }

                // Diskon Section (Manual & Promo)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, if (discountAmount > 0L) AccentOrange.copy(alpha = 0.6f) else BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(18.dp))
                                Text("Diskon (Opsional)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                            if (discountTab != "NONE") {
                                TextButton(
                                    onClick = {
                                        discountTab = "NONE"
                                        manualValueText = ""
                                        selectedPromo = null
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Hapus", color = StatusError, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectableChip(
                                label = "Diskon Manual",
                                selected = discountTab == "MANUAL",
                                onClick = { discountTab = if (discountTab == "MANUAL") "NONE" else "MANUAL" },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("discount_tab_manual")
                            )
                            SelectableChip(
                                label = "Pilih Promo (${activePromos.size})",
                                selected = discountTab == "PROMO",
                                onClick = { discountTab = if (discountTab == "PROMO") "NONE" else "PROMO" },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("discount_tab_promo")
                            )
                        }

                        if (discountTab == "MANUAL") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(DiscountTypes.PERCENT to "%", DiscountTypes.FIXED to "Rp").forEach { (code, lbl) ->
                                    val isSel = manualType == code
                                    Surface(
                                        onClick = { manualType = code; manualValueText = "" },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) ForestGreen else SurfaceMuted,
                                        border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) ForestGreen else BorderHairline),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                lbl,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSel) Color.White else TextPrimary
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = manualValueText,
                                    onValueChange = { manualValueText = it.filter(Char::isDigit).take(10) },
                                    label = { Text(if (manualType == DiscountTypes.PERCENT) "Persen (1-100%)" else "Nominal (Rp)") },
                                    prefix = if (manualType == DiscountTypes.FIXED) ({ Text("Rp ") }) else null,
                                    suffix = if (manualType == DiscountTypes.PERCENT) ({ Text("%") }) else null,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("manual_discount_input")
                                )
                            }
                        } else if (discountTab == "PROMO") {
                            if (activePromos.isEmpty()) {
                                Text(
                                    "Belum ada promo aktif. Tambahkan di tab Manajemen → Diskon & Promo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    activePromos.forEach { promo ->
                                        val meetsMin = subtotal >= promo.minPurchase
                                        val isSelected = selectedPromo?.id == promo.id && meetsMin
                                        val previewAmt = ContactImportUtil.calculateDiscountAmount(subtotal, promo.discountType, promo.discountValue)
                                        Surface(
                                            onClick = {
                                                if (meetsMin) {
                                                    selectedPromo = if (selectedPromo?.id == promo.id) null else promo
                                                } else {
                                                    onNotify("Minimum belanja untuk ${promo.name}: ${Formatters.formatRupiah(promo.minPurchase)}")
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = when {
                                                isSelected -> AccentOrangeSoft
                                                meetsMin -> SurfaceMuted
                                                else -> SurfaceMuted.copy(alpha = 0.5f)
                                            },
                                            border = BorderStroke(
                                                if (isSelected) 1.5.dp else 1.dp,
                                                if (isSelected) AccentOrange else BorderHairline
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        promo.name + if (promo.code.isNotBlank()) " (${promo.code})" else "",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = if (meetsMin) TextPrimary else TextSecondary
                                                    )
                                                    Text(
                                                        if (meetsMin) {
                                                            "Hemat ${Formatters.formatRupiah(previewAmt)}"
                                                        } else {
                                                            "Min. belanja ${Formatters.formatRupiah(promo.minPurchase)}"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (meetsMin) AccentOrangeText else StatusError
                                                    )
                                                }
                                                if (isSelected) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = "Promo terpilih",
                                                        tint = AccentOrangeText,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                }
                                                val badge = if (promo.discountType == DiscountTypes.PERCENT) "${promo.discountValue}%" else Formatters.formatRupiah(promo.discountValue)
                                                Text(
                                                    "-$badge",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (meetsMin) AccentOrangeText else TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Rincian Subtotal / Diskon / Total Tagihan Akhir
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MintSoft,
                    border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (discountAmount > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = MintText)
                                AmountText(
                                    amount = subtotal,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MintText
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Diskon (${appliedDiscount?.name.orEmpty()})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StatusError,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "-${Formatters.formatRupiah(discountAmount)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = StatusError
                                )
                            }
                            HorizontalDivider(color = ForestGreen.copy(alpha = 0.15f), modifier = Modifier.padding(vertical = 2.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (discountAmount > 0L) "Total Tagihan Akhir" else "Total Tagihan",
                                style = MaterialTheme.typography.titleMedium,
                                color = MintText
                            )
                            AmountText(
                                amount = total,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = ForestGreen
                            )
                        }
                    }
                }

                // Cara Bayar: Lunas / Split / DP
                Text("Cara Bayar", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                if (total <= 0L) {
                    Text(
                        "Total tagihan Rp0. Periksa harga produk atau diskon sebelum melanjutkan.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = StatusError
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("LUNAS" to "Lunas", "SPLIT" to "Split", "DP" to "DP").forEach { (mode, label) ->
                        SelectableChip(
                            label = label,
                            selected = payMode == mode,
                            onClick = { payMode = mode },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pay_mode_${mode.lowercase()}")
                        )
                    }
                }

                when (payMode) {
                    "SPLIT" -> {
                        Text(
                            "Isi nominal tiap metode. Jumlahnya harus sama dengan total tagihan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        MoneyInputField(
                            label = "Tunai (Rp)",
                            value = splitTunaiText,
                            onValueChange = { splitTunaiText = it },
                            modifier = Modifier.testTag("split_tunai_input")
                        )
                        MoneyInputField(
                            label = "QRIS (Rp)",
                            value = splitQrisText,
                            onValueChange = { splitQrisText = it },
                            modifier = Modifier.testTag("split_qris_input")
                        )
                        MoneyInputField(
                            label = "Transfer (Rp)",
                            value = splitTransferText,
                            onValueChange = { splitTransferText = it },
                            modifier = Modifier.testTag("split_transfer_input")
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                splitTotal == total -> MintSoft
                                splitTotal > total -> StatusErrorBg
                                else -> StatusWarningBg
                            },
                            border = BorderStroke(1.dp, BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Terisi", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Text(
                                        "${Formatters.formatRupiah(splitTotal)} dari ${Formatters.formatRupiah(total)}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = TextPrimary
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        when {
                                            splitTotal == total -> "Sudah pas"
                                            splitTotal > total -> "Lebih"
                                            else -> "Sisa"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = when {
                                            splitTotal == total -> MintText
                                            splitTotal > total -> StatusError
                                            else -> StatusWarning
                                        }
                                    )
                                    AmountText(
                                        amount = kotlin.math.abs(total - splitTotal),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = when {
                                            splitTotal == total -> ForestGreen
                                            splitTotal > total -> StatusError
                                            else -> StatusWarning
                                        }
                                    )
                                }
                            }
                        }
                        if (splitCashApplied > 0L) {
                            CashTenderedSection(
                                label = "Uang Tunai Diserahkan (Rp)",
                                cashInput = splitCashInput,
                                onCashInputChange = { splitCashInput = it },
                                dueAmount = splitCashApplied,
                                inputTestTag = "split_cash_tendered_input"
                            )
                        }
                    }
                    "DP" -> {
                        Text("Metode DP", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        PaymentMethodRow(
                            selectedMethod = paymentMethod,
                            onSelect = { paymentMethod = it }
                        )
                        MoneyInputField(
                            label = "Nominal DP (Rp)",
                            value = dpAmountText,
                            onValueChange = { dpAmountText = it },
                            isError = dpAmount >= total && total > 0L,
                            modifier = Modifier.testTag("dp_amount_input")
                        )
                        when {
                            dpAmount <= 0L -> Text(
                                "Isi nominal DP. Sisanya tercatat sebagai piutang pelanggan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            dpAmount >= total -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "DP harus lebih kecil dari total tagihan. Untuk bayar penuh gunakan Lunas.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = StatusError
                                )
                                TextButton(
                                    onClick = { payMode = "LUNAS" },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Pindah ke Lunas", color = ForestGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                            else -> Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StatusWarningBg,
                                border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Sisa Piutang",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = StatusWarning
                                    )
                                    AmountText(
                                        amount = dpRemaining,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = StatusWarning
                                    )
                                }
                            }
                        }
                        if (paymentMethod == PaymentMethods.TUNAI && dpAmount >= 1L && dpAmount < total) {
                            CashTenderedSection(
                                label = "Uang Tunai Diserahkan (Rp)",
                                cashInput = dpCashInput,
                                onCashInputChange = { dpCashInput = it },
                                dueAmount = dpAmount,
                                inputTestTag = "dp_cash_tendered_input"
                            )
                        }
                    }
                    else -> {
                        Text("Metode Pembayaran", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        PaymentMethodRow(
                            selectedMethod = paymentMethod,
                            onSelect = { paymentMethod = it }
                        )
                        if (paymentMethod == PaymentMethods.TUNAI) {
                            CashTenderedSection(
                                label = "Uang Dibayar (Rp)",
                                cashInput = cashInput,
                                onCashInputChange = { cashInput = it },
                                dueAmount = total,
                                inputTestTag = "cash_paid_input"
                            )
                        }
                        // QRIS/Transfer: tanpa detail, langsung bisa selesai.
                    }
                }

                // Pelanggan: opsional untuk Lunas/Split, wajib nama untuk DP
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceMuted,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            if (payMode == "DP") "Pelanggan (Wajib untuk DP)" else "Pelanggan (Opsional)",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        val selCust = selectedCustomer
                        if (selCust != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = WhatsAppGreenBg,
                                border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(18.dp))
                                        Column {
                                            Text(selCust.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Text(
                                                ContactImportUtil.formatWaDisplay(selCust.phone),
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                                color = WhatsAppGreen
                                            )
                                        }
                                    }
                                    IconButton(onClick = { selectedCustomer = null }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Hapus pelanggan", tint = TextSecondary)
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showCustomerPicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pick_customer_list_button")
                                ) {
                                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Daftar", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { launchDeviceContactPicker() },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pick_customer_contacts_button")
                                ) {
                                    Icon(Icons.Rounded.Contacts, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Kontak HP", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { showCustomerEditor = true },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("add_customer_manual_button")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Manual", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                if (payMode == "DP" && selectedCustomer == null) {
                    OutlinedTextField(
                        value = manualCustomerName,
                        onValueChange = { manualCustomerName = it },
                        label = { Text("Nama pelanggan (wajib)") },
                        placeholder = { Text("Atau pilih dari daftar/kontak di atas") },
                        singleLine = true,
                        isError = manualCustomerName.isBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dp_customer_name_input")
                    )
                    OutlinedTextField(
                        value = manualCustomerPhone,
                        onValueChange = { manualCustomerPhone = it },
                        label = { Text("No. HP pelanggan (opsional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan transaksi (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isCheckingOut,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val payments = when (payMode) {
                                "SPLIT" -> splitPayments
                                "DP" -> listOf(SalePaymentInput(paymentMethod, dpAmount))
                                else -> listOf(SalePaymentInput(paymentMethod, total))
                            }
                            val cashTendered = when (payMode) {
                                "SPLIT" -> if (splitCashApplied > 0L) splitCashTendered else 0L
                                "DP" -> if (paymentMethod == PaymentMethods.TUNAI) dpCashTendered else 0L
                                else -> if (paymentMethod == PaymentMethods.TUNAI) paidAmount else 0L
                            }
                            onConfirmPayment(
                                payments,
                                cashTendered,
                                payMode == "DP",
                                note,
                                appliedDiscount,
                                effectiveCustomerName,
                                effectiveCustomerPhone
                            )
                        },
                        enabled = canSubmit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen,
                            contentColor = Color.White,
                            disabledContainerColor = SurfaceMuted,
                            disabledContentColor = TextSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.7f)
                            .height(52.dp)
                            .testTag("complete_transaction_button")
                    ) {
                        if (isCheckingOut) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                when (payMode) {
                                    "DP" -> "Simpan DP"
                                    "SPLIT" -> "Selesaikan Split"
                                    else -> "Selesaikan Transaksi"
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    if (showCustomerPicker) {
        CustomerPickerDialog(
            customers = customers,
            onDismiss = { showCustomerPicker = false },
            onSelect = { selectedCustomer = it },
            onClearSelection = { selectedCustomer = null },
            onPickFromDeviceContacts = { launchDeviceContactPicker() },
            onAddManual = { showCustomerEditor = true }
        )
    }

    if (showCustomerEditor) {
        CustomerEditorDialog(
            existing = null,
            onDismiss = { showCustomerEditor = false },
            onSave = { cust ->
                onSaveCustomer(cust) { saved ->
                    selectedCustomer = saved
                }
                showCustomerEditor = false
            }
        )
    }
}

@Composable
fun ReceiptSuccessDialog(
    state: ReceiptModalState,
    settings: StoreSettingsEntity,
    customers: List<CustomerEntity>,
    onPrintReceipt: (SaleWithItems, Boolean) -> Unit,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val sale = state.saleWithItems.sale
    val items = state.saleWithItems.items
    val receiptText = remember(state, settings) {
        PrintExportUtil.formatReceiptText(state.saleWithItems, settings, state.isCopy)
    }
    val waReceiptText = remember(state, settings) {
        PrintExportUtil.formatWhatsAppReceiptText(state.saleWithItems, settings, state.isCopy)
    }
    val customLogoFile = remember(settings.storeLogoPath) {
        settings.storeLogoPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    var showQuickWaDialog by remember { mutableStateOf(false) }

    // Trigger Auto-Print and/or Auto-WA once when enabled for new completed sales
    LaunchedEffect(state.saleWithItems.sale.invoiceNumber, state.isCopy) {
        if (!state.isCopy && SaleStatuses.isSale(sale.status)) {
            if (settings.autoPrintReceipt) {
                onPrintReceipt(state.saleWithItems, false)
            }
            if (settings.autoOpenWhatsAppAfterSale && !sale.customerPhone.isNullOrBlank()) {
                PrintExportUtil.openWhatsAppReceipt(context, sale.customerPhone, waReceiptText, onNotify)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CardWhite,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "Transaksi Berhasil",
                    tint = if (sale.status == SaleStatuses.VOID) StatusError else StatusSuccess,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = when {
                        sale.status == SaleStatuses.VOID -> "Struk Transaksi Dibatalkan"
                        state.isCopy -> "Salinan Struk"
                        sale.status == SaleStatuses.PARTIAL -> "DP Berhasil Dicatat!"
                        else -> "Transaksi Berhasil!"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )

                SaleStatusBadge(sale = sale)

                // Realistic Thermal Paper Receipt Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFFFEFA),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (settings.showLogoOnReceipt && customLogoFile != null) {
                            AsyncImage(
                                model = customLogoFile,
                                contentDescription = "Logo Usaha",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.height(2.dp))
                        }
                        if (state.isCopy) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AccentOrangeSoft)
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "SALINAN",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = JetBrainsMono
                                    ),
                                    color = Color(0xFF9A4E0B)
                                )
                            }
                        }
                        Text(
                            settings.storeName.uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Center,
                            color = TextPrimary
                        )
                        if (settings.storeAddress.isNotBlank()) {
                            Text(
                                settings.storeAddress,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                textAlign = TextAlign.Center,
                                color = TextSecondary
                            )
                        }
                        if (settings.storePhone.isNotBlank()) {
                            Text(
                                "HP: ${settings.storePhone}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                textAlign = TextAlign.Center,
                                color = TextSecondary
                            )
                        }

                        DashedReceiptDivider(Modifier.padding(vertical = 6.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("No", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = TextSecondary)
                            Text(sale.invoiceNumber, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold), color = TextPrimary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tgl", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = TextSecondary)
                            Text(Formatters.formatDateTime(sale.createdAt), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = TextPrimary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Bayar", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = TextSecondary)
                            Text(
                                if (sale.paymentMethod in PaymentMethods.ALL) {
                                    paymentMethodShortLabel(sale.paymentMethod)
                                } else {
                                    PaymentMethods.label(sale.paymentMethod)
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                        }
                        if (!sale.customerName.isNullOrBlank()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Plg", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = TextSecondary)
                                Text(sale.customerName, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold), color = TextPrimary)
                            }
                        }

                        DashedReceiptDivider(Modifier.padding(vertical = 6.dp))

                        items.forEach { item ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    item.productNameSnapshot,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = TextPrimary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${Formatters.formatQty(item.qty)} ${item.unitSnapshot} x ${Formatters.formatRupiah(item.unitPriceSnapshot, false)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                        color = TextSecondary
                                    )
                                    Text(
                                        Formatters.formatRupiah(item.subtotal),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = TextPrimary
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                        }

                        DashedReceiptDivider(Modifier.padding(vertical = 6.dp))

                        if (sale.discountAmount > 0L) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Subtotal", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = TextSecondary)
                                Text(Formatters.formatRupiah(sale.effectiveSubtotal), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    if (!sale.discountName.isNullOrBlank()) "Diskon (${sale.discountName})" else "Diskon",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    color = StatusError,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "-${Formatters.formatRupiah(sale.discountAmount)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                    color = StatusError
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("TOTAL", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
                            Text(
                                Formatters.formatRupiah(sale.totalAmount),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                color = ForestGreen
                            )
                        }
                        PaymentBreakdownRows(
                            sale = sale,
                            payments = state.saleWithItems.payments,
                            mono = true
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sudah Dibayar", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = TextSecondary)
                            Text(
                                Formatters.formatRupiah(
                                    if (state.saleWithItems.payments.isNotEmpty()) {
                                        state.saleWithItems.payments.sumOf { it.amount }
                                    } else if (sale.paymentMethod == PaymentMethods.TUNAI) {
                                        (sale.paidAmount - sale.changeAmount).coerceAtLeast(0L)
                                    } else {
                                        sale.paidAmount
                                    }
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                        }
                        if (sale.remainingAmount > 0L) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "Sisa Piutang",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                    color = StatusWarning
                                )
                                Text(
                                    Formatters.formatRupiah(sale.remainingAmount),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                    color = StatusWarning
                                )
                            }
                        }
                        if (sale.changeAmount > 0L) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Kembali", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = TextSecondary)
                                Text(Formatters.formatRupiah(sale.changeAmount), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
                            }
                        }

                        DashedReceiptDivider(Modifier.padding(vertical = 6.dp))

                        if (settings.receiptFooter.isNotBlank()) {
                            Text(
                                settings.receiptFooter,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                textAlign = TextAlign.Center,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "TenPOS Lite",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontSize = 10.sp
                            ),
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Primary WhatsApp Action Button
                val hasCustPhone = !sale.customerPhone.isNullOrBlank()
                Button(
                    onClick = {
                        if (hasCustPhone) {
                            PrintExportUtil.openWhatsAppReceipt(context, sale.customerPhone!!, waReceiptText, onNotify)
                        } else {
                            showQuickWaDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("send_whatsapp_receipt_button")
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (hasCustPhone && !sale.customerName.isNullOrBlank()) {
                            "Kirim ke WA (${sale.customerName})"
                        } else if (hasCustPhone) {
                            "Kirim ke WA (${ContactImportUtil.formatWaDisplay(sale.customerPhone!!)})"
                        } else {
                            "Kirim WA"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Balanced 2-row action buttons
                val printLabel = when (settings.printMethod) {
                    PrintMethods.BLUETOOTH -> "Cetak Struk BT (${settings.paperWidthMm}mm)"
                    PrintMethods.RAWBT -> "Cetak via RawBT (${settings.paperWidthMm}mm)"
                    else -> "Cetak Struk (${settings.paperWidthMm}mm)"
                }
                Button(
                    onClick = { onPrintReceipt(state.saleWithItems, state.isCopy) },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("print_receipt_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(printLabel, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (settings.printMethod != PrintMethods.SYSTEM_PRINT) {
                    OutlinedButton(
                        onClick = { PrintExportUtil.printThermalReceipt(context, state.saleWithItems, settings, state.isCopy) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("fallback_system_print_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cetak via Sistem HP / PDF", maxLines = 1)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { PrintExportUtil.shareReceiptText(context, receiptText, sale.invoiceNumber) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_receipt_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Bagikan", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            PrintExportUtil.copyToClipboard(context, "Struk ${sale.invoiceNumber}", receiptText)
                            onNotify("Teks struk disalin ke clipboard.")
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Salin Teks", maxLines = 1)
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Selesai", color = ForestGreen, fontWeight = FontWeight.Bold)
                }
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
fun SalesHistoryModalDialog(
    sales: List<SaleEntity>,
    saleItems: List<SaleItemEntity>,
    settings: StoreSettingsEntity,
    customers: List<CustomerEntity>,
    currentRole: String,
    onDismiss: () -> Unit,
    onReprint: (Long) -> Unit,
    onVoid: (Long, String) -> Unit,
    onVoidWithOwnerPin: (Long, String, String) -> Boolean,
    onNotify: (String) -> Unit,
    salePayments: List<SalePaymentEntity> = emptyList(),
    isSettling: Boolean = false,
    onSettleSale: (Long, List<SalePaymentInput>, Long, () -> Unit) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    var pendingVoidSale by remember { mutableStateOf<SaleEntity?>(null) }
    var ownerApprovalTarget by remember { mutableStateOf<SaleEntity?>(null) }
    var voidReason by remember { mutableStateOf("") }
    var quickWaTarget by remember { mutableStateOf<SaleWithItems?>(null) }
    var settleTarget by remember { mutableStateOf<SaleEntity?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 28.dp),
            shape = RoundedCornerShape(20.dp),
            color = CardWhite
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Riwayat Penjualan", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text("Tutup")
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (sales.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Belum ada transaksi penjualan.", color = TextSecondary)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 500.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(sales, key = { it.id }) { sale ->
                            val itemsCount = saleItems.count { it.saleId == sale.id }
                            val isVoid = sale.status == SaleStatuses.VOID
                            val isPartial = sale.status == SaleStatuses.PARTIAL
                            val paymentsForSale = salePayments.filter { it.saleId == sale.id }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isVoid) StatusErrorBg.copy(alpha = 0.35f) else SurfaceMuted,
                                border = BorderStroke(1.dp, if (isVoid) StatusError.copy(alpha = 0.3f) else BorderHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            sale.invoiceNumber,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                            color = TextPrimary
                                        )
                                        SaleStatusBadge(sale = sale)
                                    }
                                    Text(
                                        "${Formatters.formatDateTime(sale.createdAt)} • " +
                                            (if (paymentsForSale.isNotEmpty()) {
                                                paymentsForSale.map { paymentMethodShortLabel(it.method) }
                                                    .distinct().joinToString(" + ")
                                            } else if (sale.paymentMethod in PaymentMethods.ALL) {
                                                paymentMethodShortLabel(sale.paymentMethod)
                                            } else {
                                                PaymentMethods.label(sale.paymentMethod)
                                            }) +
                                            " • $itemsCount item",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    if (!sale.customerName.isNullOrBlank() || sale.discountAmount > 0L) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (!sale.customerName.isNullOrBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(WhatsAppGreenBg)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        sale.customerName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = WhatsAppGreen
                                                    )
                                                }
                                            }
                                            if (sale.discountAmount > 0L) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(AccentOrangeSoft)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        "Diskon -${Formatters.formatRupiah(sale.discountAmount)}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = AccentOrangeText
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (!sale.voidReason.isNullOrBlank()) {
                                        Text("Alasan Pembatalan: ${sale.voidReason}", style = MaterialTheme.typography.bodySmall, color = StatusError)
                                    }
                                    if (isVoid && !sale.voidApprovedBy.isNullOrBlank()) {
                                        Text(
                                            "Disetujui oleh: ${sale.voidApprovedBy}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = StatusError
                                        )
                                    }
                                    AmountText(
                                        amount = sale.totalAmount,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isVoid) StatusError else ForestGreen
                                    )
                                    if (paymentsForSale.isNotEmpty() || isPartial) {
                                        PaymentBreakdownRows(sale = sale, payments = paymentsForSale)
                                    }
                                    if (isPartial) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "Sudah dibayar ${Formatters.formatRupiah(sale.paidAmount)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                            Text(
                                                "Sisa ${Formatters.formatRupiah(sale.remainingAmount)}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = StatusWarning
                                            )
                                        }
                                        Button(
                                            onClick = { settleTarget = sale },
                                            enabled = !isSettling,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ForestGreen,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("history_settle_button_${sale.id}")
                                        ) {
                                            Text(
                                                "Lunasi Sisa ${Formatters.formatRupiah(sale.remainingAmount)}",
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val saleWithItemsForWa = SaleWithItems(sale, saleItems.filter { it.saleId == sale.id }, paymentsForSale)
                                        val hasPhone = !sale.customerPhone.isNullOrBlank()
                                        Button(
                                            onClick = {
                                                if (hasPhone) {
                                                    val waText = PrintExportUtil.formatWhatsAppReceiptText(saleWithItemsForWa, settings, isCopy = true)
                                                    PrintExportUtil.openWhatsAppReceipt(context, sale.customerPhone!!, waText, onNotify)
                                                } else {
                                                    quickWaTarget = saleWithItemsForWa
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = WhatsAppGreen,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                if (hasPhone && !sale.customerName.isNullOrBlank()) "WA ${sale.customerName}" else "Kirim WA",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onReprint(sale.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Salinan", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                        }
                                        if (!isVoid) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (currentRole == UserRoles.OWNER) {
                                                        voidReason = ""
                                                        pendingVoidSale = sale
                                                    } else {
                                                        ownerApprovalTarget = sale
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp),
                                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                                                modifier = Modifier
                                                    .weight(0.75f)
                                                    .height(48.dp)
                                                    .testTag("history_void_button_${sale.id}")
                                            ) {
                                                Icon(Icons.Rounded.Undo, contentDescription = null, tint = StatusError, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text("Batal", color = StatusError, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    settleTarget?.let { target ->
        SettleSaleDialog(
            sale = target,
            isSettling = isSettling,
            onDismiss = { settleTarget = null },
            onConfirm = { payments, cashTendered ->
                onSettleSale(target.id, payments, cashTendered) {
                    settleTarget = null
                    onDismiss()
                }
            }
        )
    }

    quickWaTarget?.let { target ->
        QuickWhatsAppNumberDialog(
            initialName = target.sale.customerName.orEmpty(),
            initialPhone = target.sale.customerPhone.orEmpty(),
            customers = customers,
            onDismiss = { quickWaTarget = null },
            onSendWhatsApp = { phone ->
                val waText = PrintExportUtil.formatWhatsAppReceiptText(target, settings, isCopy = true)
                PrintExportUtil.openWhatsAppReceipt(context, phone, waText, onNotify)
            }
        )
    }

    ownerApprovalTarget?.let { target ->
        OwnerVoidApprovalDialog(
            invoiceNumber = target.invoiceNumber,
            onDismiss = { ownerApprovalTarget = null },
            onConfirmVoidWithPin = { ownerPin, reason ->
                onVoidWithOwnerPin(target.id, ownerPin, reason)
            }
        )
    }

    pendingVoidSale?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingVoidSale = null },
            title = { Text("Batalkan ${target.invoiceNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Transaksi akan dibatalkan, stok dikembalikan otomatis, dan arus kas dikoreksi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = voidReason,
                        onValueChange = { voidReason = it },
                        label = { Text("Alasan Pembatalan (wajib)") },
                        placeholder = { Text("Contoh: Salah input item") },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVoid(target.id, voidReason)
                        pendingVoidSale = null
                    },
                    enabled = voidReason.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Batalkan Transaksi")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingVoidSale = null }, modifier = Modifier.height(48.dp)) {
                    Text("Batal")
                }
            }
        )
    }
}

/**
 * Dialog pelunasan sisa DP: satu metode atau split sederhana.
 * Total nominal harus sama persis dengan sisa piutang.
 */
@Composable
private fun SettleSaleDialog(
    sale: SaleEntity,
    isSettling: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<SalePaymentInput>, Long) -> Unit
) {
    val remaining = sale.remainingAmount
    var settleMode by remember(sale.id) { mutableStateOf("SINGLE") }
    var method by remember(sale.id) { mutableStateOf(PaymentMethods.TUNAI) }
    var cashInput by remember(sale.id) { mutableStateOf(remaining.toString()) }
    var splitTunaiText by remember(sale.id) { mutableStateOf("") }
    var splitQrisText by remember(sale.id) { mutableStateOf("") }
    var splitTransferText by remember(sale.id) { mutableStateOf("") }
    var splitCashInput by remember(sale.id) { mutableStateOf("") }

    val cashTendered = Formatters.parseRupiahInput(cashInput) ?: 0L
    val splitAmounts = listOf(
        PaymentMethods.TUNAI to (Formatters.parseRupiahInput(splitTunaiText) ?: 0L),
        PaymentMethods.QRIS to (Formatters.parseRupiahInput(splitQrisText) ?: 0L),
        PaymentMethods.TRANSFER to (Formatters.parseRupiahInput(splitTransferText) ?: 0L)
    )
    val splitPayments = splitAmounts
        .filter { it.second > 0L }
        .map { SalePaymentInput(it.first, it.second) }
    val splitTotal = splitPayments.sumOf { it.amount }
    val splitCashApplied = splitAmounts.first().second
    val splitCashTendered = Formatters.parseRupiahInput(splitCashInput) ?: 0L

    val canSubmit = !isSettling && remaining > 0L && when (settleMode) {
        "SPLIT" -> splitTotal == remaining &&
            (splitCashApplied == 0L || splitCashTendered >= splitCashApplied)
        else -> method != PaymentMethods.TUNAI || cashTendered >= remaining
    }

    Dialog(
        onDismissRequest = { if (!isSettling) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            shape = RoundedCornerShape(22.dp),
            color = CardWhite,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Lunasi Sisa DP",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    "${sale.invoiceNumber}" +
                        (if (!sale.customerName.isNullOrBlank()) " • ${sale.customerName}" else "") +
                        " • Sudah dibayar ${Formatters.formatRupiah(sale.paidAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusWarningBg,
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Sisa Piutang",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = StatusWarning
                        )
                        AmountText(
                            amount = remaining,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = StatusWarning
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectableChip(
                        label = "Satu Metode",
                        selected = settleMode == "SINGLE",
                        onClick = { settleMode = "SINGLE" },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settle_mode_single")
                    )
                    SelectableChip(
                        label = "Split",
                        selected = settleMode == "SPLIT",
                        onClick = { settleMode = "SPLIT" },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settle_mode_split")
                    )
                }

                if (settleMode == "SPLIT") {
                    Text(
                        "Isi nominal tiap metode. Jumlahnya harus sama dengan sisa piutang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    MoneyInputField(
                        label = "Tunai (Rp)",
                        value = splitTunaiText,
                        onValueChange = { splitTunaiText = it },
                        modifier = Modifier.testTag("settle_split_tunai_input")
                    )
                    MoneyInputField(
                        label = "QRIS (Rp)",
                        value = splitQrisText,
                        onValueChange = { splitQrisText = it },
                        modifier = Modifier.testTag("settle_split_qris_input")
                    )
                    MoneyInputField(
                        label = "Transfer (Rp)",
                        value = splitTransferText,
                        onValueChange = { splitTransferText = it },
                        modifier = Modifier.testTag("settle_split_transfer_input")
                    )
                    Text(
                        when {
                            splitTotal == remaining -> "Terisi ${Formatters.formatRupiah(splitTotal)} • Sudah pas"
                            splitTotal > remaining ->
                                "Terisi ${Formatters.formatRupiah(splitTotal)} • Lebih ${Formatters.formatRupiah(splitTotal - remaining)}"
                            else ->
                                "Terisi ${Formatters.formatRupiah(splitTotal)} • Sisa ${Formatters.formatRupiah(remaining - splitTotal)}"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = when {
                            splitTotal == remaining -> ForestGreen
                            splitTotal > remaining -> StatusError
                            else -> StatusWarning
                        }
                    )
                    if (splitCashApplied > 0L) {
                        CashTenderedSection(
                            label = "Uang Tunai Diserahkan (Rp)",
                            cashInput = splitCashInput,
                            onCashInputChange = { splitCashInput = it },
                            dueAmount = splitCashApplied,
                            inputTestTag = "settle_split_cash_tendered_input"
                        )
                    }
                } else {
                    PaymentMethodRow(
                        selectedMethod = method,
                        onSelect = { method = it }
                    )
                    if (method == PaymentMethods.TUNAI) {
                        CashTenderedSection(
                            label = "Uang Tunai Diserahkan (Rp)",
                            cashInput = cashInput,
                            onCashInputChange = { cashInput = it },
                            dueAmount = remaining,
                            inputTestTag = "settle_cash_tendered_input"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSettling,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            if (settleMode == "SPLIT") {
                                onConfirm(
                                    splitPayments,
                                    if (splitCashApplied > 0L) splitCashTendered else 0L
                                )
                            } else {
                                onConfirm(
                                    listOf(SalePaymentInput(method, remaining)),
                                    if (method == PaymentMethods.TUNAI) cashTendered else 0L
                                )
                            }
                        },
                        enabled = canSubmit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen,
                            contentColor = Color.White,
                            disabledContainerColor = SurfaceMuted,
                            disabledContentColor = TextSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.7f)
                            .height(52.dp)
                            .testTag("settle_confirm_button")
                    ) {
                        if (isSettling) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Lunasi Sekarang", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
