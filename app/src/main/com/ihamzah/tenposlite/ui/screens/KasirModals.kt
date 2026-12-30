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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.ihamzah.tenposlite.data.PaymentMethods
import com.ihamzah.tenposlite.data.PrintMethods
import com.ihamzah.tenposlite.data.ProductUnits
import com.ihamzah.tenposlite.data.PromoEntity
import com.ihamzah.tenposlite.data.SaleEntity
import com.ihamzah.tenposlite.data.SaleItemEntity
import com.ihamzah.tenposlite.data.SaleStatuses
import com.ihamzah.tenposlite.data.SaleWithItems
import com.ihamzah.tenposlite.data.StoreSettingsEntity
import com.ihamzah.tenposlite.data.UserRoles
import com.ihamzah.tenposlite.ui.components.AmountText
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
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import com.ihamzah.tenposlite.ui.theme.WhatsAppGreen
import com.ihamzah.tenposlite.ui.theme.WhatsAppGreenBg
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

@Composable
fun CheckoutModalDialog(
    cartItems: List<CartItem>,
    settings: StoreSettingsEntity,
    promos: List<PromoEntity>,
    customers: List<CustomerEntity>,
    isCheckingOut: Boolean,
    onDismiss: () -> Unit,
    onUpdateQty: (Long, Double) -> Unit,
    onClearCart: () -> Unit,
    onSaveCustomer: (CustomerEntity, (CustomerEntity) -> Unit) -> Unit,
    onConfirmPayment: (String, Long, String, AppliedDiscount?, String?, String?) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val subtotal = cartItems.sumOf { it.subtotal }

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

    var paymentMethod by remember { mutableStateOf(PaymentMethods.TUNAI) }
    var cashInput by remember(total) { mutableStateOf(total.toString()) }
    var note by remember { mutableStateOf("") }
    var qrisConfirmed by remember { mutableStateOf(false) }
    var transferConfirmed by remember { mutableStateOf(false) }

    val paidAmount = Formatters.parseRupiahInput(cashInput) ?: 0L
    val changeAmount = (paidAmount - total).coerceAtLeast(0L)
    val canSubmit = !isCheckingOut && cartItems.isNotEmpty() && when (paymentMethod) {
        PaymentMethods.TUNAI -> paidAmount >= total
        PaymentMethods.QRIS -> qrisConfirmed
        PaymentMethods.TRANSFER -> transferConfirmed
        else -> false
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
                    Text("Checkout Pembayaran", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    TextButton(onClick = onClearCart, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = StatusError)
                        Spacer(Modifier.width(4.dp))
                        Text("Kosongkan", color = StatusError)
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
                            val allowsDecimal = ProductUnits.allowsDecimal(item.product.unit)
                            var qtyText by remember(item.product.id, item.qty) {
                                mutableStateOf(Formatters.formatQty(item.qty).replace(".", "").replace(",", "."))
                            }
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        onClick = { onUpdateQty(item.product.id, item.qty - 1.0) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = CardWhite,
                                        border = BorderStroke(1.dp, BorderHairline)
                                    ) {
                                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Kurangi", tint = TextPrimary)
                                        }
                                    }
                                    if (allowsDecimal) {
                                        OutlinedTextField(
                                            value = qtyText,
                                            onValueChange = {
                                                qtyText = it
                                                val parsed = Formatters.parseDecimalInput(it)
                                                if (parsed != null && parsed > 0) {
                                                    onUpdateQty(item.product.id, parsed)
                                                }
                                            },
                                            singleLine = true,
                                            suffix = { Text(item.product.unit) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(CardWhite),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${Formatters.formatQty(item.qty)} ${item.product.unit}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { onUpdateQty(item.product.id, item.qty + 1.0) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = CardWhite,
                                        border = BorderStroke(1.dp, BorderHairline)
                                    ) {
                                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Tambah", tint = ForestGreen)
                                        }
                                    }
                                }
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
                            FilterChip(
                                selected = discountTab == "MANUAL",
                                onClick = { discountTab = if (discountTab == "MANUAL") "NONE" else "MANUAL" },
                                label = { Text("Diskon Manual") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("discount_tab_manual")
                            )
                            FilterChip(
                                selected = discountTab == "PROMO",
                                onClick = { discountTab = if (discountTab == "PROMO") "NONE" else "PROMO" },
                                label = { Text("Pilih Promo (${activePromos.size})") },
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
                                        color = if (isSel) AccentOrangeSoft else SurfaceMuted,
                                        border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) AccentOrange else BorderHairline),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                lbl,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSel) AccentOrangeText else TextPrimary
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

                // Payment Methods
                Text("Metode Pembayaran", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(PaymentMethods.TUNAI, "Tunai", Icons.Rounded.Payments),
                        Triple(PaymentMethods.QRIS, "QRIS", Icons.Rounded.QrCode2),
                        Triple(PaymentMethods.TRANSFER, "Transfer", Icons.Rounded.AccountBalance)
                    ).forEach { (code, label, icon) ->
                        val selected = paymentMethod == code
                        Surface(
                            onClick = { paymentMethod = code },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MintSoft else CardWhite,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ForestGreen else BorderHairline),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("pay_method_$code")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) ForestGreen else TextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) MintText else TextPrimary)
                            }
                        }
                    }
                }

                // Payment Method Detail
                when (paymentMethod) {
                    PaymentMethods.TUNAI -> {
                        OutlinedTextField(
                            value = cashInput,
                            onValueChange = { cashInput = it.filter(Char::isDigit).take(12) },
                            label = { Text("Uang Dibayar (Rp)") },
                            prefix = { Text("Rp ", fontWeight = FontWeight.Bold, color = ForestGreen) },
                            visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Bold
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            isError = paidAmount < total,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ForestGreen,
                                unfocusedBorderColor = BorderHairline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cash_paid_input")
                        )
                        // Quick Nominal Pills with crisp thin border
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Pas" to total, "20rb" to 20_000L, "50rb" to 50_000L, "100rb" to 100_000L).forEach { (lbl, amt) ->
                                val isActive = paidAmount == amt
                                Surface(
                                    onClick = { cashInput = amt.toString() },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isActive) AccentOrangeSoft else CardWhite,
                                    border = BorderStroke(
                                        width = if (isActive) 1.5.dp else 1.dp,
                                        color = if (isActive) AccentOrange else BorderHairline
                                    ),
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
                                            color = if (isActive) Color(0xFF9A4E0B) else TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        // Large Prominent Kembalian Display
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (paidAmount >= total) MintSoft else StatusErrorBg,
                            border = BorderStroke(
                                1.dp,
                                if (paidAmount >= total) ForestGreen.copy(alpha = 0.25f) else StatusError.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (paidAmount >= total) "Kembalian" else "Kurang Bayar",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (paidAmount >= total) MintText else StatusError
                                )
                                AmountText(
                                    amount = if (paidAmount >= total) changeAmount else total - paidAmount,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp
                                    ),
                                    color = if (paidAmount >= total) ForestGreen else StatusError
                                )
                            }
                        }
                    }

                    PaymentMethods.QRIS -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceMuted,
                            border = BorderStroke(1.dp, BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val qrFile = settings.qrisImagePath?.let { File(it) }?.takeIf { it.exists() }
                                if (qrFile != null) {
                                    AsyncImage(
                                        model = qrFile,
                                        contentDescription = "QRIS Statis Toko",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(180.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(120.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(64.dp))
                                    }
                                    Text(
                                        "Belum ada gambar QRIS. Unggah di tab Manajemen → Pengaturan Toko.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = qrisConfirmed,
                                onCheckedChange = { qrisConfirmed = it },
                                colors = CheckboxDefaults.colors(checkedColor = ForestGreen),
                                modifier = Modifier.testTag("qris_confirm_checkbox")
                            )
                            Text(
                                "Saya telah menandai pembayaran sebagai diterima",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }

                    PaymentMethods.TRANSFER -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceMuted,
                            border = BorderStroke(1.dp, BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(settings.bankName.ifBlank { "Bank belum diatur" }, style = MaterialTheme.typography.labelLarge, color = ForestGreen)
                                    Text(
                                        settings.bankAccountNumber.ifBlank { "-" },
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text("a.n. ${settings.bankAccountHolder}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                IconButton(
                                    onClick = {
                                        PrintExportUtil.copyToClipboard(context, "Rekening", settings.bankAccountNumber)
                                        onNotify("Nomor rekening disalin.")
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin Rekening", tint = ForestGreen)
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = transferConfirmed,
                                onCheckedChange = { transferConfirmed = it },
                                colors = CheckboxDefaults.colors(checkedColor = ForestGreen),
                                modifier = Modifier.testTag("transfer_confirm_checkbox")
                            )
                            Text(
                                "Dana transfer telah diterima di rekening toko",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }

                // Pelanggan (Opsional)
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
                        Text("Pelanggan (Opsional)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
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
                            onConfirmPayment(
                                paymentMethod,
                                paidAmount,
                                note,
                                appliedDiscount,
                                selectedCustomer?.name,
                                selectedCustomer?.phone
                            )
                        },
                        enabled = canSubmit,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.7f)
                            .height(52.dp)
                            .testTag("complete_transaction_button")
                    ) {
                        if (isCheckingOut) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Selesaikan Transaksi", fontWeight = FontWeight.Bold, maxLines = 1)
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
        if (!state.isCopy && sale.status == SaleStatuses.PAID) {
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
                        else -> "Transaksi Berhasil!"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )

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
                            Text(PaymentMethods.label(sale.paymentMethod), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold), color = TextPrimary)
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
                        if (sale.paymentMethod == PaymentMethods.TUNAI) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Dibayar", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = TextSecondary)
                                Text(Formatters.formatRupiah(sale.paidAmount), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono))
                            }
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
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var pendingVoidSale by remember { mutableStateOf<SaleEntity?>(null) }
    var ownerApprovalTarget by remember { mutableStateOf<SaleEntity?>(null) }
    var voidReason by remember { mutableStateOf("") }
    var quickWaTarget by remember { mutableStateOf<SaleWithItems?>(null) }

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
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isVoid) StatusErrorBg else StatusSuccessBg)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                if (isVoid) "Dibatalkan" else "LUNAS",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isVoid) StatusError else StatusSuccess
                                            )
                                        }
                                    }
                                    Text(
                                        "${Formatters.formatDateTime(sale.createdAt)} • ${PaymentMethods.label(sale.paymentMethod)} • $itemsCount item",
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val saleWithItemsForWa = SaleWithItems(sale, saleItems.filter { it.saleId == sale.id })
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
