package com.ihamzah.tenposlite.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.ihamzah.tenposlite.data.CategoryEntity
import com.ihamzah.tenposlite.data.AccountModes
import com.ihamzah.tenposlite.data.ProductEntity
import com.ihamzah.tenposlite.data.ProductUnits
import com.ihamzah.tenposlite.data.StoreSettingsEntity
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CardWhite
import com.ihamzah.tenposlite.ui.theme.ForestGreen
import com.ihamzah.tenposlite.ui.theme.MintSoft
import com.ihamzah.tenposlite.ui.theme.StatusError
import com.ihamzah.tenposlite.ui.theme.StatusErrorBg
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import com.ihamzah.tenposlite.util.Formatters
import java.io.File

@Composable
fun ManageProductsDialog(
    products: List<ProductEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSaveCategory: (String, Long) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onSaveProduct: (ProductEntity, Boolean) -> Unit,
    onDeleteOrDeactivate: (ProductEntity) -> Unit,
    onToggleActive: (ProductEntity) -> Unit,
    onAdjustStock: (Long, Double, String) -> Unit
) {
    var tab by remember { mutableStateOf("PRODUK") } // PRODUK, KATEGORI
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showAddProduct by remember { mutableStateOf(false) }
    var stockAdjustProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var newCategoryName by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 22.dp),
            shape = RoundedCornerShape(20.dp),
            color = CardWhite
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kelola Produk & Kategori", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Tutup") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tab == "PRODUK",
                        onClick = { tab = "PRODUK" },
                        label = { Text("Produk (${products.size})") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    FilterChip(
                        selected = tab == "KATEGORI",
                        onClick = { tab = "KATEGORI" },
                        label = { Text("Kategori (${categories.size})") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))

                if (tab == "PRODUK") {
                    Button(
                        onClick = { showAddProduct = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Produk Baru")
                    }
                    Spacer(Modifier.height(10.dp))
                    if (products.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceMuted,
                            border = BorderStroke(1.dp, BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Belum ada produk. Tambahkan produk pertama Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(products, key = { it.id }) { prod ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (prod.isActive) SurfaceMuted else StatusErrorBg.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, BorderHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                prod.name + if (!prod.isActive) " (Nonaktif)" else "",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (prod.isActive) TextPrimary else TextSecondary
                                            )
                                            Text(
                                                "Jual ${Formatters.formatRupiah(prod.sellPrice)} • HPP ${prod.costPrice?.let { Formatters.formatRupiah(it) } ?: "Kosong"}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = TextSecondary
                                            )
                                            Text(
                                                if (prod.trackStock) "Stok: ${Formatters.formatQty(prod.stock)} ${prod.unit} (Min ${Formatters.formatQty(prod.minStock)})"
                                                else "Stok tidak dilacak • ${prod.unit}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Switch(
                                            checked = prod.isActive,
                                            onCheckedChange = { onToggleActive(prod) },
                                            colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (prod.trackStock) {
                                            OutlinedButton(
                                                onClick = { stockAdjustProduct = prod },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Stok", maxLines = 1)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { editingProduct = prod },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Ubah", maxLines = 1)
                                        }
                                        IconButton(onClick = { onDeleteOrDeactivate(prod) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus / Nonaktifkan", tint = StatusError)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newCategoryName,
                            onValueChange = { newCategoryName = it },
                            label = { Text("Kategori Baru") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newCategoryName.isNotBlank()) {
                                    onSaveCategory(newCategoryName, 0L)
                                    newCategoryName = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text("Tambah")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceMuted,
                                border = BorderStroke(1.dp, BorderHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(cat.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    IconButton(onClick = { onDeleteCategory(cat) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus kategori", tint = StatusError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddProduct) {
        ProductEditorDialog(
            existing = null,
            categories = categories,
            onDismiss = { showAddProduct = false },
            onSave = { onSaveProduct(it, true); showAddProduct = false }
        )
    }

    editingProduct?.let { prod ->
        ProductEditorDialog(
            existing = prod,
            categories = categories,
            onDismiss = { editingProduct = null },
            onSave = { onSaveProduct(it, false); editingProduct = null }
        )
    }

    stockAdjustProduct?.let { prod ->
        StockAdjustDialog(
            product = prod,
            onDismiss = { stockAdjustProduct = null },
            onConfirm = { newStock, reason ->
                onAdjustStock(prod.id, newStock, reason)
                stockAdjustProduct = null
            }
        )
    }
}

@Composable
fun ProductEditorDialog(
    existing: ProductEntity?,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var sku by remember { mutableStateOf(existing?.sku ?: "") }
    var selectedCatId by remember { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id ?: 1L) }
    var sellPriceText by remember { mutableStateOf(existing?.sellPrice?.toString() ?: "") }
    var costPriceText by remember { mutableStateOf(existing?.costPrice?.toString() ?: "") }
    var unit by remember { mutableStateOf(existing?.unit ?: ProductUnits.PCS) }
    var trackStock by remember { mutableStateOf(existing?.trackStock ?: true) }
    var stockText by remember { mutableStateOf(existing?.let { Formatters.formatQty(it.stock).replace(".", "").replace(",", ".") } ?: "0") }
    var minStockText by remember { mutableStateOf(existing?.let { Formatters.formatQty(it.minStock).replace(".", "").replace(",", ".") } ?: "5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Produk" else "Ubah Produk") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Produk *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("SKU (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (categories.isNotEmpty()) {
                    Text("Kategori", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.name) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = sellPriceText,
                    onValueChange = { sellPriceText = it.filter(Char::isDigit) },
                    label = { Text("Harga Jual (Rp) *") },
                    prefix = { Text("Rp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costPriceText,
                    onValueChange = { costPriceText = it.filter(Char::isDigit) },
                    label = { Text("Harga Modal / HPP (opsional)") },
                    prefix = { Text("Rp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Satuan", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ProductUnits.ALL) { u ->
                        FilterChip(
                            selected = unit == u,
                            onClick = { unit = u },
                            label = { Text(u) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Lacak Stok", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = trackStock,
                        onCheckedChange = { trackStock = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen)
                    )
                }
                if (trackStock) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stockText,
                            onValueChange = { stockText = it },
                            label = { Text(if (existing == null) "Stok Awal" else "Stok Saat Ini") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            enabled = existing == null, // edit existing stock only via Koreksi Stok with mandatory reason!
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minStockText,
                            onValueChange = { minStockText = it },
                            label = { Text("Stok Min.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (existing != null) {
                        Text(
                            "Ubah jumlah stok melalui tombol 'Stok' agar alasan koreksi tercatat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            val sell = Formatters.parseRupiahInput(sellPriceText) ?: 0L
            Button(
                onClick = {
                    val cost = if (costPriceText.isBlank()) null else Formatters.parseRupiahInput(costPriceText)
                    val stock = Formatters.parseDecimalInput(stockText) ?: 0.0
                    val minStock = Formatters.parseDecimalInput(minStockText) ?: 5.0
                    onSave(
                        (existing ?: ProductEntity(name = "", categoryId = selectedCatId, sellPrice = 0L)).copy(
                            name = name.trim(),
                            sku = sku.trim(),
                            categoryId = selectedCatId,
                            sellPrice = sell,
                            costPrice = cost,
                            unit = unit,
                            trackStock = trackStock,
                            stock = if (existing == null) stock else existing.stock,
                            minStock = minStock
                        )
                    )
                },
                enabled = name.isNotBlank() && sell > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier.height(48.dp)
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Batal") }
        }
    )
}

@Composable
internal fun StockAdjustDialog(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var newStockText by remember { mutableStateOf(Formatters.formatQty(product.stock).replace(".", "").replace(",", ".")) }
    var reason by remember { mutableStateOf("") }
    val parsedNew = Formatters.parseDecimalInput(newStockText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Koreksi Stok: ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Stok saat ini: ${Formatters.formatQty(product.stock)} ${product.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = newStockText,
                    onValueChange = { newStockText = it },
                    label = { Text("Stok Baru (${product.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Alasan Koreksi (wajib)") },
                    placeholder = { Text("Contoh: Restok supplier, opname, rusak") },
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (parsedNew != null) onConfirm(parsedNew, reason) },
                enabled = parsedNew != null && reason.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier.height(48.dp)
            ) { Text("Simpan Koreksi") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Batal") }
        }
    )
}

@Composable
fun StoreSettingsDialog(
    settings: StoreSettingsEntity,
    onDismiss: () -> Unit,
    onSave: (StoreSettingsEntity) -> Unit,
    onPickQrisImage: (Uri) -> Unit,
    onPickStoreLogo: (Uri) -> Unit,
    onRemoveStoreLogo: () -> Unit,
    onUpdateOwnerPin: (String) -> Boolean,
    onUpdateCashierPin: (String) -> Boolean,
    onRemoveCashierPin: () -> Unit = {},
    onSetRequireLoginOnLaunch: (Boolean) -> Unit
) {
    var storeName by remember(settings) { mutableStateOf(settings.storeName) }
    var storeAddress by remember(settings) { mutableStateOf(settings.storeAddress) }
    var storePhone by remember(settings) { mutableStateOf(settings.storePhone) }
    var receiptFooter by remember(settings) { mutableStateOf(settings.receiptFooter) }
    var showLogoOnReceipt by remember(settings) { mutableStateOf(settings.showLogoOnReceipt) }
    var bankName by remember(settings) { mutableStateOf(settings.bankName) }
    var bankNumber by remember(settings) { mutableStateOf(settings.bankAccountNumber) }
    var bankHolder by remember(settings) { mutableStateOf(settings.bankAccountHolder) }
    var allowNegative by remember(settings) { mutableStateOf(settings.allowNegativeStock) }
    var requireLogin by remember(settings) { mutableStateOf(settings.requirePinLoginOnLaunch) }
    var ownerPinInput by remember { mutableStateOf("") }
    var ownerPinConfirm by remember { mutableStateOf("") }
    var cashierPinInput by remember { mutableStateOf("") }
    var cashierPinConfirm by remember { mutableStateOf("") }
    val isTeam = settings.accountMode == AccountModes.TIM

    val qrisPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickQrisImage(uri)
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickStoreLogo(uri)
    }

    fun currentDraft(): StoreSettingsEntity = settings.copy(
        storeName = storeName.trim().ifBlank { "TenPOS Lite" },
        storeAddress = storeAddress.trim(),
        storePhone = storePhone.trim(),
        receiptFooter = receiptFooter.trim().ifBlank { "Terima kasih sudah berbelanja!" },
        showLogoOnReceipt = showLogoOnReceipt,
        bankName = bankName.trim(),
        bankAccountNumber = bankNumber.trim(),
        bankAccountHolder = bankHolder.trim(),
        allowNegativeStock = allowNegative
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            shape = RoundedCornerShape(22.dp),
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
                    Text("Pengaturan Toko", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Tutup") }
                }

                // 1. Profil Usaha & Logo Usaha
                Text("1. Profil & Logo Usaha", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                val logoFile = settings.storeLogoPath?.let { File(it) }?.takeIf { it.exists() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        if (logoFile != null) {
                            AsyncImage(
                                model = logoFile,
                                contentDescription = "Logo Usaha",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp)
                            )
                        } else {
                            Icon(
                                Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("upload_store_logo_button")
                        ) {
                            Text(if (logoFile != null) "Ganti Logo Usaha" else "Upload Logo Usaha", maxLines = 1)
                        }
                        if (logoFile != null) {
                            TextButton(
                                onClick = onRemoveStoreLogo,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("remove_store_logo_button")
                            ) {
                                Text("Hapus Logo Usaha", color = StatusError)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = storeName, onValueChange = { storeName = it },
                    label = { Text("Nama Usaha") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = storeAddress, onValueChange = { storeAddress = it },
                    label = { Text("Alamat Lengkap") }, singleLine = false, maxLines = 2, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = storePhone, onValueChange = { storePhone = it },
                    label = { Text("No. HP / WhatsApp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = receiptFooter, onValueChange = { receiptFooter = it },
                    label = { Text("Pesan Footer Struk") },
                    placeholder = { Text("Terima kasih sudah berbelanja!") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tampilkan Logo Usaha di Struk", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Jika belum diunggah, struk cukup menampilkan nama usaha.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = showLogoOnReceipt,
                        onCheckedChange = { showLogoOnReceipt = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen),
                        modifier = Modifier.testTag("toggle_show_logo_on_receipt")
                    )
                }

                HorizontalDivider(color = BorderHairline)

                // 2. Pembayaran & Operasional
                Text("2. Pembayaran & Operasional", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val qrFile = settings.qrisImagePath?.let { File(it) }?.takeIf { it.exists() }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrFile != null) {
                            AsyncImage(model = qrFile, contentDescription = "QRIS", contentScale = ContentScale.Crop)
                        } else {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = ForestGreen)
                        }
                    }
                    OutlinedButton(
                        onClick = { qrisPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(if (qrFile != null) "Ganti Gambar QRIS" else "Unggah Gambar QRIS")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bankName, onValueChange = { bankName = it },
                        label = { Text("Bank") }, singleLine = true, modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = bankNumber, onValueChange = { bankNumber = it },
                        label = { Text("No. Rekening") }, singleLine = true, modifier = Modifier.weight(1.4f)
                    )
                }
                OutlinedTextField(
                    value = bankHolder, onValueChange = { bankHolder = it },
                    label = { Text("Atas Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Izinkan Stok Negatif", style = MaterialTheme.typography.bodyMedium)
                        Text("Default nonaktif agar stok tidak minus saat dijual.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(
                        checked = allowNegative,
                        onCheckedChange = { allowNegative = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen)
                    )
                }

                HorizontalDivider(color = BorderHairline)
                Text(if (isTeam) "3. Akun & PIN Lokal (Mode Tim: Owner & Kasir)" else "3. Akun & PIN Lokal (Mode Solo)", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Wajib Login PIN saat buka aplikasi", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (isTeam) "Jika aktif, pengguna memilih akun Kasir/Owner & memasukkan PIN saat aplikasi dibuka." else "Jika aktif, PIN pemilik diminta saat aplikasi dibuka.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = requireLogin,
                        onCheckedChange = {
                            requireLogin = it
                            onSetRequireLoginOnLaunch(it)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen),
                        modifier = Modifier.testTag("toggle_require_pin_login")
                    )
                }

                // Ganti PIN Owner (dengan konfirmasi)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = ownerPinInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) ownerPinInput = it },
                        label = { Text("PIN Owner Baru (4-6 digit)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_owner_pin_input")
                    )
                    OutlinedTextField(
                        value = ownerPinConfirm,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) ownerPinConfirm = it },
                        label = { Text("Ulangi PIN Owner") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        isError = ownerPinConfirm.isNotEmpty() && ownerPinInput != ownerPinConfirm,
                        modifier = Modifier.weight(1f).testTag("settings_owner_pin_confirm")
                    )
                    Button(
                        onClick = {
                            if (onUpdateOwnerPin(ownerPinInput)) {
                                ownerPinInput = ""
                                ownerPinConfirm = ""
                            }
                        },
                        enabled = ownerPinInput.length in 4..6 && ownerPinInput == ownerPinConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier.height(50.dp).testTag("settings_save_owner_pin_button")
                    ) { Text("Simpan") }
                }

                // PIN Kasir: mode solo menambah kasir, mode tim mengganti/menonaktifkan
                Text(
                    if (isTeam) {
                        "Mode tim aktif. Ganti PIN Kasir di bawah, atau nonaktifkan untuk kembali solo."
                    } else {
                        "Mode solo: usaha dijalankan sendiri. Isi PIN Kasir bila nanti ada karyawan."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cashierPinInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) cashierPinInput = it },
                        label = { Text(if (isTeam) "PIN Kasir Baru (4-6 digit)" else "PIN Kasir (4-6 digit)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_cashier_pin_input")
                    )
                    OutlinedTextField(
                        value = cashierPinConfirm,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) cashierPinConfirm = it },
                        label = { Text("Ulangi PIN Kasir") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        isError = cashierPinConfirm.isNotEmpty() && cashierPinInput != cashierPinConfirm,
                        modifier = Modifier.weight(1f).testTag("settings_cashier_pin_confirm")
                    )
                    Button(
                        onClick = {
                            if (onUpdateCashierPin(cashierPinInput)) {
                                cashierPinInput = ""
                                cashierPinConfirm = ""
                            }
                        },
                        enabled = cashierPinInput.length in 4..6 && cashierPinInput == cashierPinConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier.height(50.dp).testTag("settings_save_cashier_pin_button")
                    ) { Text(if (isTeam) "Simpan" else "Tambah") }
                }
                if (isTeam) {
                    OutlinedButton(
                        onClick = onRemoveCashierPin,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_remove_cashier_pin_button")
                    ) {
                        Text("Nonaktifkan PIN Kasir (Kembali Solo)")
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Text(
                        "PIN bebas, boleh mudah diingat. Jangan bagikan PIN Owner ke kasir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                HorizontalDivider(color = BorderHairline)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "TenPOS Lite — Kasir Offline Gratis by TDR",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ForestGreen
                        )
                        Text(
                            "Versi ${com.ihamzah.tenposlite.BuildConfig.VERSION_NAME} • Seluruh data penjualan, pelanggan, logo, dan cadangan tersimpan aman di perangkat Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(50.dp)) { Text("Batal") }
                    Button(
                        onClick = {
                            onSave(currentDraft())
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier.weight(1.4f).height(50.dp)
                    ) { Text("Simpan Pengaturan") }
                }
            }
        }
    }
}
