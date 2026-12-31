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
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Tune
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
import com.ihamzah.tenposlite.data.ProductUnitEntity
import com.ihamzah.tenposlite.data.ProductUnits
import com.ihamzah.tenposlite.data.StoreSettingsEntity
import com.ihamzah.tenposlite.ui.components.ProductImageThumb
import com.ihamzah.tenposlite.ui.components.SelectableChip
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
    productUnits: List<ProductUnitEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSaveCategory: (String, Long) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onAddProductUnit: (String, Boolean, (String?) -> Unit) -> Unit = { _, _, onDone -> onDone(null) },
    onDeleteProductUnit: (ProductUnitEntity) -> Unit = {},
    // (produk, isNew, uriGambarTerpilih, hapusGambar)
    onSaveProduct: (ProductEntity, Boolean, Uri?, Boolean) -> Unit,
    onDeleteOrDeactivate: (ProductEntity) -> Unit,
    onToggleActive: (ProductEntity) -> Unit,
    onAdjustStock: (Long, Double, String) -> Unit
) {
    var tab by remember { mutableStateOf("PRODUK") } // PRODUK, KATEGORI, SATUAN
    var showAddUnit by remember { mutableStateOf(false) }
    var unitToDelete by remember { mutableStateOf<ProductUnitEntity?>(null) }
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
                    SelectableChip(
                        label = "Produk",
                        selected = tab == "PRODUK",
                        onClick = { tab = "PRODUK" },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    SelectableChip(
                        label = "Kategori",
                        selected = tab == "KATEGORI",
                        onClick = { tab = "KATEGORI" },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    SelectableChip(
                        label = "Satuan",
                        selected = tab == "SATUAN",
                        onClick = { tab = "SATUAN" },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("manage_units_tab")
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
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ProductImageThumb(
                                            imageKey = prod.imageKey,
                                            productName = prod.name,
                                            modifier = Modifier.size(52.dp)
                                        )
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
                                            colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen, checkedThumbColor = Color.White, uncheckedTrackColor = SurfaceMuted, uncheckedThumbColor = TextSecondary, uncheckedBorderColor = BorderHairline)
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
                } else if (tab == "KATEGORI") {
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
                } else {
                    // Tab Satuan: bawaan tidak bisa dihapus, custom bisa dihapus
                    // (ViewModel menolak bila satuan masih dipakai produk).
                    Text(
                        "Satuan bawaan tidak bisa dihapus. Satuan yang boleh desimal " +
                            "bisa diisi pecahan, contoh stok 0,5.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { showAddUnit = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_unit_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Satuan")
                    }
                    Spacer(Modifier.height(10.dp))
                    val unitsToShow = productUnits.ifEmpty {
                        ProductUnits.ALL.map {
                            ProductUnitEntity(
                                name = it,
                                allowsDecimal = ProductUnits.allowsDecimal(it),
                                isDefault = true
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(unitsToShow, key = { it.name }) { unitItem ->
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(unitItem.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            (if (unitItem.isDefault) "Satuan bawaan" else "Satuan custom") +
                                                if (unitItem.allowsDecimal) " • boleh desimal (mis. 0,5)" else " • bilangan bulat saja",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    if (!unitItem.isDefault) {
                                        IconButton(onClick = { unitToDelete = unitItem }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus satuan ${unitItem.name}", tint = StatusError)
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

    if (showAddProduct) {
        ProductEditorDialog(
            existing = null,
            categories = categories,
            productUnits = productUnits,
            onAddProductUnit = onAddProductUnit,
            onDismiss = { showAddProduct = false },
            onSave = { onSaveProduct(it, true, null, false); showAddProduct = false },
            onSaveWithImage = { prod, imageUri, removeImage ->
                onSaveProduct(prod, true, imageUri, removeImage)
                showAddProduct = false
            }
        )
    }

    editingProduct?.let { prod ->
        ProductEditorDialog(
            existing = prod,
            categories = categories,
            productUnits = productUnits,
            onAddProductUnit = onAddProductUnit,
            onDismiss = { editingProduct = null },
            onSave = { onSaveProduct(it, false, null, false); editingProduct = null },
            onSaveWithImage = { edited, imageUri, removeImage ->
                onSaveProduct(edited, false, imageUri, removeImage)
                editingProduct = null
            }
        )
    }

    if (showAddUnit) {
        AddProductUnitDialog(
            onDismiss = { showAddUnit = false },
            onConfirm = { unitName, allowsDecimal ->
                showAddUnit = false
                onAddProductUnit(unitName, allowsDecimal) { }
            }
        )
    }

    unitToDelete?.let { unitItem ->
        AlertDialog(
            onDismissRequest = { unitToDelete = null },
            title = { Text("Hapus satuan '${unitItem.name}'?") },
            text = {
                Text(
                    "Satuan custom ini akan dihapus. Bila masih dipakai produk, " +
                        "penghapusan ditolak dan satuan tetap ada."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        unitToDelete = null
                        onDeleteProductUnit(unitItem)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                    modifier = Modifier.height(48.dp)
                ) { Text("Hapus Satuan") }
            },
            dismissButton = {
                TextButton(onClick = { unitToDelete = null }, modifier = Modifier.height(48.dp)) { Text("Batal") }
            }
        )
    }

    stockAdjustProduct?.let { prod ->
        StockAdjustDialog(
            product = prod,
            allowsDecimal = productUnits.firstOrNull { it.name == prod.unit }?.allowsDecimal
                ?: ProductUnits.allowsDecimal(prod.unit),
            onDismiss = { stockAdjustProduct = null },
            onConfirm = { newStock, reason ->
                onAdjustStock(prod.id, newStock, reason)
                stockAdjustProduct = null
            }
        )
    }
}

/** Saring isian jumlah: desimal hanya bila satuan mengizinkan. */
private fun sanitizeQtyInput(input: String, allowsDecimal: Boolean): String {
    val cleaned = input.filter { it.isDigit() || it == ',' || it == '.' }
    if (!allowsDecimal) return cleaned.filter { it.isDigit() }
    val separatorIndex = cleaned.indexOfFirst { it == ',' || it == '.' }
    if (separatorIndex < 0) return cleaned
    val whole = cleaned.substring(0, separatorIndex)
    val fraction = cleaned.substring(separatorIndex + 1).filter { it.isDigit() }
    return "$whole,$fraction"
}

private fun stripDecimalPart(text: String): String =
    text.substringBefore(',').substringBefore('.').ifBlank { "0" }

/**
 * Dialog kecil tambah satuan custom: nama + boleh desimal atau tidak.
 * Dipakai dari form produk dan tab Satuan di Kelola Produk & Kategori.
 */
@Composable
fun AddProductUnitDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, allowsDecimal: Boolean) -> Unit
) {
    var unitName by remember { mutableStateOf("") }
    var allowsDecimal by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Satuan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = unitName,
                    onValueChange = { unitName = it },
                    label = { Text("Nama satuan (mis. dus, pack, gram)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_unit_name_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Boleh desimal", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (allowsDecimal) "Jumlah bisa pecahan, contoh 0,5."
                            else "Jumlah bilangan bulat saja, contoh 1, 2, 3.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = allowsDecimal,
                        onCheckedChange = { allowsDecimal = it },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = ForestGreen,
                            checkedThumbColor = Color.White,
                            uncheckedTrackColor = SurfaceMuted,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedBorderColor = BorderHairline
                        ),
                        modifier = Modifier.testTag("add_unit_decimal_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(unitName.trim(), allowsDecimal) },
                enabled = unitName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier.height(48.dp).testTag("add_unit_confirm")
            ) { Text("Tambah") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Batal") }
        }
    )
}

/**
 * Form tambah/ubah produk. [onSave] dipertahankan untuk pemanggil lama
 * (tambah cepat dari Kasir); bila [onSaveWithImage] diisi, pilihan gambar
 * (Uri galeri + flag hapus) diteruskan ke pemanggil untuk disimpan
 * ViewModel ke penyimpanan internal. Bagian gambar dan tombol satuan baru
 * hanya tampil bila callback-nya tersedia agar tidak ada pilihan yang
 * hilang diam-diam.
 */
@Composable
fun ProductEditorDialog(
    existing: ProductEntity?,
    categories: List<CategoryEntity>,
    productUnits: List<ProductUnitEntity> = emptyList(),
    onAddProductUnit: ((String, Boolean, (String?) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit,
    onSaveWithImage: ((ProductEntity, Uri?, Boolean) -> Unit)? = null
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
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var removeImage by remember { mutableStateOf(false) }
    var showAddUnit by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pickedImageUri = uri
            removeImage = false
        }
    }

    // Satuan dari data (coreData.productUnits); fallback bawaan lama bila
    // pemanggil belum meneruskannya. Satuan produk lama yang tidak ada di
    // daftar tetap ditampilkan agar pilihan saat ini tidak hilang.
    val effectiveUnits = remember(productUnits, existing?.unit) {
        val base = productUnits.ifEmpty {
            ProductUnits.ALL.map {
                ProductUnitEntity(
                    name = it,
                    allowsDecimal = ProductUnits.allowsDecimal(it),
                    isDefault = true
                )
            }
        }
        val current = existing?.unit
        if (!current.isNullOrBlank() && base.none { it.name == current }) {
            base + ProductUnitEntity(
                name = current,
                allowsDecimal = ProductUnits.allowsDecimal(current),
                isDefault = false
            )
        } else {
            base
        }
    }
    val selectedAllowsDecimal = effectiveUnits.firstOrNull { it.name == unit }?.allowsDecimal
        ?: ProductUnits.allowsDecimal(unit)

    fun selectUnit(unitName: String, allowsDecimal: Boolean) {
        unit = unitName
        if (!allowsDecimal) {
            stockText = stripDecimalPart(stockText)
            minStockText = stripDecimalPart(minStockText)
        }
    }

    val existingImageKey = existing?.imageKey.orEmpty()
    val hasExistingImage = existingImageKey.isNotBlank() && !removeImage

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Produk" else "Ubah Produk") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onSaveWithImage != null) {
                    Text("Gambar Produk (opsional)", style = MaterialTheme.typography.labelLarge)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceMuted),
                            contentAlignment = Alignment.Center
                        ) {
                            val picked = pickedImageUri
                            if (picked != null) {
                                AsyncImage(
                                    model = picked,
                                    contentDescription = "Gambar produk terpilih",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(88.dp)
                                )
                            } else if (hasExistingImage) {
                                ProductImageThumb(
                                    imageKey = existingImageKey,
                                    productName = name.ifBlank { existing?.name ?: "Produk" },
                                    modifier = Modifier.size(88.dp)
                                )
                            } else {
                                ProductImageThumb(
                                    imageKey = "",
                                    productName = name.ifBlank { "Produk" },
                                    modifier = Modifier.size(88.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { imagePicker.launch("image/*") },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pick_product_image_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (pickedImageUri != null || hasExistingImage) "Ganti Gambar" else "Pilih Gambar",
                                    maxLines = 1
                                )
                            }
                            if (pickedImageUri != null || hasExistingImage) {
                                TextButton(
                                    onClick = {
                                        if (pickedImageUri != null) {
                                            pickedImageUri = null
                                        } else {
                                            removeImage = true
                                        }
                                    },
                                    modifier = Modifier.height(48.dp).testTag("remove_product_image_button")
                                ) {
                                    Text("Hapus Gambar", color = StatusError)
                                }
                            }
                            if (removeImage && pickedImageUri == null) {
                                Text(
                                    "Gambar akan dihapus saat produk disimpan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                TextButton(
                                    onClick = { removeImage = false },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Urungkan Hapus Gambar")
                                }
                            }
                        }
                    }
                }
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
                            SelectableChip(
                                label = cat.name,
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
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
                    items(effectiveUnits, key = { it.name }) { unitItem ->
                        SelectableChip(
                            label = if (unitItem.allowsDecimal) "${unitItem.name} (desimal)" else unitItem.name,
                            selected = unit == unitItem.name,
                            onClick = { selectUnit(unitItem.name, unitItem.allowsDecimal) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Text(
                    if (selectedAllowsDecimal) {
                        "Satuan '$unit' boleh desimal, contoh stok 0,5."
                    } else {
                        "Satuan '$unit' bilangan bulat saja."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (onAddProductUnit != null) {
                    OutlinedButton(
                        onClick = { showAddUnit = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("add_unit_from_product_form")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Satuan Baru")
                    }
                }
                Text("Lacak Stok", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectableChip(
                        label = "Lacak stok",
                        selected = trackStock,
                        onClick = { trackStock = true },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    SelectableChip(
                        label = "Tidak dilacak",
                        selected = !trackStock,
                        onClick = { trackStock = false },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
                if (trackStock) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stockText,
                            onValueChange = { stockText = sanitizeQtyInput(it, selectedAllowsDecimal) },
                            label = { Text(if (existing == null) "Stok Awal" else "Stok Saat Ini") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (selectedAllowsDecimal) KeyboardType.Decimal else KeyboardType.Number
                            ),
                            singleLine = true,
                            enabled = existing == null, // edit existing stock only via Koreksi Stok with mandatory reason!
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minStockText,
                            onValueChange = { minStockText = sanitizeQtyInput(it, selectedAllowsDecimal) },
                            label = { Text("Stok Min.") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (selectedAllowsDecimal) KeyboardType.Decimal else KeyboardType.Number
                            ),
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
                    var stock = Formatters.parseDecimalInput(stockText) ?: 0.0
                    var minStock = Formatters.parseDecimalInput(minStockText) ?: 5.0
                    if (!selectedAllowsDecimal) {
                        stock = stock.toLong().toDouble()
                        minStock = minStock.toLong().toDouble()
                    }
                    val product = (existing ?: ProductEntity(name = "", categoryId = selectedCatId, sellPrice = 0L)).copy(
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
                    if (onSaveWithImage != null) {
                        onSaveWithImage(product, pickedImageUri, removeImage)
                    } else {
                        onSave(product)
                    }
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

    if (showAddUnit && onAddProductUnit != null) {
        AddProductUnitDialog(
            onDismiss = { showAddUnit = false },
            onConfirm = { unitName, decimalFlag ->
                showAddUnit = false
                onAddProductUnit(unitName, decimalFlag) { addedName ->
                    if (addedName != null) selectUnit(addedName, decimalFlag)
                }
            }
        )
    }
}

@Composable
internal fun StockAdjustDialog(
    product: ProductEntity,
    // Null = pemanggil lama, pakai aturan satuan bawaan.
    allowsDecimal: Boolean? = null,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    val decimalAllowed = allowsDecimal ?: ProductUnits.allowsDecimal(product.unit)
    var newStockText by remember {
        mutableStateOf(
            Formatters.formatQty(product.stock).replace(".", "").replace(",", ".")
                .let { if (decimalAllowed) it else stripDecimalPart(it) }
        )
    }
    var reason by remember { mutableStateOf("") }
    val parsedNew = Formatters.parseDecimalInput(newStockText)
        ?.let { if (decimalAllowed) it else it.toLong().toDouble() }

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
                    onValueChange = { newStockText = sanitizeQtyInput(it, decimalAllowed) },
                    label = { Text("Stok Baru (${product.unit})") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (decimalAllowed) KeyboardType.Decimal else KeyboardType.Number
                    ),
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
    onSetRequireLoginOnLaunch: (Boolean) -> Unit,
    // Jalur hapus data contoh untuk pengguna lama; tombolnya hanya tampil
    // bila data contoh memang masih ada. Muat data contoh hanya di onboarding.
    hasSampleData: Boolean = false,
    onDeleteSampleData: () -> Unit = {}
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
    var showDeleteSampleConfirm by remember { mutableStateOf(false) }
    var sampleDataDeleted by remember { mutableStateOf(false) }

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
                        colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen, checkedThumbColor = Color.White, uncheckedTrackColor = SurfaceMuted, uncheckedThumbColor = TextSecondary, uncheckedBorderColor = BorderHairline),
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
                        colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen, checkedThumbColor = Color.White, uncheckedTrackColor = SurfaceMuted, uncheckedThumbColor = TextSecondary, uncheckedBorderColor = BorderHairline)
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
                        colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen, checkedThumbColor = Color.White, uncheckedTrackColor = SurfaceMuted, uncheckedThumbColor = TextSecondary, uncheckedBorderColor = BorderHairline),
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

                if (hasSampleData && !sampleDataDeleted) {
                    HorizontalDivider(color = BorderHairline)
                    Text("4. Data Contoh", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                    Text(
                        "Produk contoh berlabel [Contoh] masih ada di toko ini. " +
                            "Hapus sekaligus di sini; data usaha Anda sendiri tidak berubah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedButton(
                        onClick = { showDeleteSampleConfirm = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_sample_data_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus Data Contoh", color = StatusError)
                    }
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

    if (showDeleteSampleConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteSampleConfirm = false },
            title = { Text("Hapus data contoh?") },
            text = {
                Text(
                    "Semua produk berlabel [Contoh] akan dihapus sekaligus. " +
                        "Produk contoh yang sudah pernah terjual akan dinonaktifkan agar riwayat tetap utuh. " +
                        "Data usaha Anda sendiri tidak berubah."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteSampleConfirm = false
                        sampleDataDeleted = true
                        onDeleteSampleData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                    modifier = Modifier.height(48.dp)
                ) { Text("Hapus Data Contoh") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteSampleConfirm = false },
                    modifier = Modifier.height(48.dp)
                ) { Text("Batal") }
            }
        )
    }
}
