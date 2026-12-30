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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.ihamzah.tenposlite.data.CashChannels
import com.ihamzah.tenposlite.data.CoaAccountEntity
import com.ihamzah.tenposlite.data.CoaGroups
import com.ihamzah.tenposlite.data.ExpenseCategoryEntity
import com.ihamzah.tenposlite.data.ExpenseItem
import com.ihamzah.tenposlite.data.ExpenseItemCodec
import com.ihamzah.tenposlite.ui.theme.AccentOrangeSoft
import com.ihamzah.tenposlite.ui.theme.AccentOrangeText
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CardWhite
import com.ihamzah.tenposlite.ui.theme.ForestGreen
import com.ihamzah.tenposlite.ui.theme.JetBrainsMono
import com.ihamzah.tenposlite.ui.theme.MintSoft
import com.ihamzah.tenposlite.ui.theme.MintText
import com.ihamzah.tenposlite.ui.theme.StatusError
import com.ihamzah.tenposlite.ui.theme.StatusInfo
import com.ihamzah.tenposlite.ui.theme.StatusInfoBg
import com.ihamzah.tenposlite.ui.theme.StatusWarning
import com.ihamzah.tenposlite.ui.theme.StatusWarningBg
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import com.ihamzah.tenposlite.util.Formatters
import com.ihamzah.tenposlite.util.ImageUtil
import com.ihamzah.tenposlite.viewmodel.ScannerUiState
import com.ihamzah.tenposlite.viewmodel.suggestCoaForCategory
import java.io.File
import java.util.UUID

@Composable
fun ReceiptScannerModal(
    scannerState: ScannerUiState,
    expenseCategories: List<ExpenseCategoryEntity>,
    coaAccounts: List<CoaAccountEntity>,
    onDismiss: () -> Unit,
    onImageSelected: (Uri) -> Unit,
    onRotateImage: () -> Unit = {},
    onParseManualText: (String) -> Unit,
    onAddExpenseCategory: (String) -> Unit,
    onSaveExpense: (Long, Long, String, String, String, String, String?, String?, String?) -> Unit
) {
    val context = LocalContext.current
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            tempCameraUri?.let { onImageSelected(it) }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onImageSelected(uri)
        }
    }

    var amountInput by remember { mutableStateOf("") }
    var detectedReceiptTotal by remember { mutableStateOf<Long?>(null) }
    var merchantInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var rawTextInput by remember { mutableStateOf("") }
    var selectedChannel by remember { mutableStateOf(CashChannels.TUNAI) }
    var selectedCat by remember(expenseCategories) { mutableStateOf(expenseCategories.firstOrNull()) }
    var newCatName by remember { mutableStateOf("") }
    val scannedItems = remember { mutableStateListOf<ExpenseItem>() }

    fun defaultScannerCoa(categoryHint: String = ""): com.ihamzah.tenposlite.data.CoaAccountEntity? {
        return coaAccounts.firstOrNull { it.code == "5-101" && it.isActive }
            ?: coaAccounts.firstOrNull { it.code == "5-101" }
            ?: suggestCoaForCategory(categoryHint, coaAccounts)
    }

    fun recalcTotalFromItems() {
        val sum = scannedItems.sumOf { it.subtotal }
        amountInput = when {
            sum > 0L -> sum.toString()
            scannedItems.isEmpty() && detectedReceiptTotal != null -> detectedReceiptTotal.toString()
            else -> ""
        }
    }

    // Sync OCR parsed results into editable review fields
    LaunchedEffect(scannerState.parsedResult, scannerState.rawText, scannerState.imagePath) {
        if (!scannerState.isScanning && scannerState.imagePath != null && (scannerState.rawText.isNotBlank() || scannerState.parsedResult == null)) {
            rawTextInput = scannerState.rawText
        } else if (scannerState.rawText.isNotBlank() && rawTextInput != scannerState.rawText) {
            rawTextInput = scannerState.rawText
        }
        scannerState.parsedResult?.let { parsed ->
            val notaTotal = parsed.totalNota ?: parsed.primaryAmount
            detectedReceiptTotal = notaTotal
            val defaultCoa = defaultScannerCoa(parsed.suggestedCategoryName ?: selectedCat?.name.orEmpty())
            scannedItems.clear()
            scannedItems.addAll(
                parsed.items.map { item ->
                    if (item.coaCode.isNullOrBlank() && defaultCoa != null) {
                        item.copy(coaId = defaultCoa.id, coaCode = defaultCoa.code, coaName = defaultCoa.name)
                    } else item
                }
            )
            if (parsed.items.isNotEmpty()) {
                val sum = parsed.items.sumOf { it.subtotal }
                amountInput = if (sum > 0L) sum.toString() else (notaTotal?.toString() ?: "")
            } else {
                notaTotal?.let { amountInput = it.toString() }
            }
            if (parsed.merchantName.isNotBlank()) merchantInput = parsed.merchantName
            parsed.suggestedCategoryName?.let { suggested ->
                expenseCategories.firstOrNull { it.name.equals(suggested, ignoreCase = true) }?.let {
                    selectedCat = it
                }
            }
        }
    }

    val itemsSubtotalSum = scannedItems.sumOf { it.subtotal }
    val hasDiffWithReceipt = scannedItems.isNotEmpty() &&
        detectedReceiptTotal != null &&
        detectedReceiptTotal!! > 0L &&
        itemsSubtotalSum != detectedReceiptTotal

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Scan Nota Otomatis", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Deteksi item & total belanja langsung dari foto nota", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text("Tutup")
                    }
                }

                // Image Picker & Camera Triggers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val (uri, _) = ImageUtil.createTempCameraUri(context)
                            tempCameraUri = uri
                            cameraLauncher.launch(uri)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("scanner_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Foto Nota", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("scanner_gallery_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pilih Galeri", maxLines = 1)
                    }
                }

                // Scanning Progress or Notice
                if (scannerState.isScanning) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MintSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ForestGreen, strokeWidth = 2.dp)
                            Text(scannerState.ocrNotice ?: "Membaca nota...", style = MaterialTheme.typography.bodySmall, color = MintText)
                        }
                    }
                } else if (!scannerState.ocrNotice.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceMuted,
                        border = BorderStroke(1.dp, BorderHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            scannerState.ocrNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Receipt Photo Preview (EXIF auto-rotated + manual 90° rotate button)
                scannerState.imagePath?.let { path ->
                    val file = File(path)
                    if (file.exists()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceMuted,
                                border = BorderStroke(1.dp, BorderHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AsyncImage(
                                    model = file,
                                    contentDescription = "Preview Foto Nota",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .padding(4.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Foto miring? Putar agar hasil baca lebih akurat.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = onRotateImage,
                                    enabled = !scannerState.isScanning,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("scanner_rotate_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Rotate90DegreesCw,
                                        contentDescription = "Putar Foto 90 Derajat",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Putar 90°", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Editable OCR / Manual Text Box + Re-parse
                OutlinedTextField(
                    value = rawTextInput,
                    onValueChange = { rawTextInput = it },
                    label = { Text("Teks Nota (bisa ditempel manual)") },
                    placeholder = {
                        Text("Contoh:\nTOKO SEMBAKO JAYA\nGula Pasir 2x 15000 30000\nMinyak Goreng 34.000\nTOTAL 64.000")
                    },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onParseManualText(rawTextInput) },
                    enabled = rawTextInput.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scanner_parse_text_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Deteksi Item & Nominal dari Teks")
                }

                // Editable Line Items Section
                HorizontalDivider(color = BorderHairline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Rincian Item Belanja (${scannedItems.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ForestGreen
                        )
                        Text(
                            if (scannedItems.isEmpty()) "Belum ada item terdeteksi. Tambah manual jika perlu."
                            else "Edit nama, qty, atau harga — total otomatis dihitung ulang.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                scannedItems.forEach { item ->
                    key(item.id) {
                        ExpenseItemEditableCard(
                            item = item,
                            coaAccounts = coaAccounts,
                            defaultCoa = defaultScannerCoa(selectedCat?.name.orEmpty()),
                            onUpdate = { updated ->
                                val idx = scannedItems.indexOfFirst { it.id == item.id }
                                if (idx >= 0) {
                                    scannedItems[idx] = updated
                                    recalcTotalFromItems()
                                }
                            },
                            onDelete = {
                                scannedItems.removeAll { it.id == item.id }
                                recalcTotalFromItems()
                            }
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val def = defaultScannerCoa(selectedCat?.name.orEmpty())
                        scannedItems.add(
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scanner_add_item_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tambah Item Manual")
                }

                // Difference Indicator vs Printed Receipt Total
                if (hasDiffWithReceipt) {
                    val diff = itemsSubtotalSum - (detectedReceiptTotal ?: 0L)
                    val diffPrefix = if (diff > 0L) "+" else ""
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusWarningBg,
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_total_diff_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                                Text(
                                    "Total item (${Formatters.formatRupiah(itemsSubtotalSum)}) berbeda $diffPrefix${Formatters.formatRupiah(diff)} dari total nota (${Formatters.formatRupiah(detectedReceiptTotal!!)}).",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = TextPrimary
                                )
                            }
                            Text(
                                "Bisa disebabkan pajak/biaya kantong plastik, diskon, atau ada item yang terlewat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            TextButton(
                                onClick = { amountInput = detectedReceiptTotal.toString() },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Gunakan Total Nota (${Formatters.formatRupiah(detectedReceiptTotal!!)})", color = ForestGreen)
                            }
                        }
                    }
                }

                // Multiple Candidate Selection Chips (fallback or override)
                val candidates = scannerState.parsedResult?.candidates.orEmpty()
                if (candidates.isNotEmpty()) {
                    Text(
                        "Kandidat Total di Nota:",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(candidates, key = { it.amount }) { cand ->
                            val isChosen = amountInput == cand.amount.toString()
                            FilterChip(
                                selected = isChosen,
                                onClick = {
                                    detectedReceiptTotal = cand.amount
                                    amountInput = cand.amount.toString()
                                },
                                label = {
                                    Text("${Formatters.formatRupiah(cand.amount)} (${cand.label})")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForestGreen,
                                    selectedLabelColor = Color.White,
                                    containerColor = MintSoft
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = BorderHairline)

                // Mandatory Review Form
                Text(
                    "Periksa & Koreksi Sebelum Menyimpan:",
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter(Char::isDigit) },
                    label = { Text("Total Pengeluaran (Rp) *") },
                    prefix = { Text("Rp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_amount_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(CashChannels.TUNAI to "Kas Tunai", CashChannels.NON_TUNAI to "QRIS/Transfer").forEach { (code, lbl) ->
                        FilterChip(
                            selected = selectedChannel == code,
                            onClick = { selectedChannel = code },
                            label = { Text(lbl) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
                Text("Kategori", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(expenseCategories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCat?.id == cat.id,
                            onClick = { selectedCat = cat },
                            label = { Text(cat.name) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newCatName,
                        onValueChange = { newCatName = it },
                        placeholder = { Text("Tambah kategori...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            if (newCatName.isNotBlank()) {
                                onAddExpenseCategory(newCatName)
                                newCatName = ""
                            }
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah Kategori")
                    }
                }
                OutlinedTextField(
                    value = merchantInput,
                    onValueChange = { merchantInput = it },
                    label = { Text("Nama Toko / Vendor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val finalAmount = Formatters.parseRupiahInput(amountInput) ?: 0L
                val validItems = scannedItems.filter { it.name.isNotBlank() && it.subtotal > 0L }
                Button(
                    onClick = {
                        val cat = selectedCat ?: return@Button
                        val fallbackCoa = defaultScannerCoa(cat.name)
                        val normalizedItems = validItems.map { item ->
                            if (item.coaCode.isNullOrBlank() && fallbackCoa != null) {
                                item.copy(
                                    coaId = fallbackCoa.id,
                                    coaCode = fallbackCoa.code,
                                    coaName = fallbackCoa.name
                                )
                            } else item
                        }
                        onSaveExpense(
                            finalAmount,
                            cat.id,
                            cat.name,
                            selectedChannel,
                            merchantInput,
                            noteInput,
                            scannerState.imagePath,
                            rawTextInput.ifBlank { null },
                            ExpenseItemCodec.encode(normalizedItems)
                        )
                    },
                    enabled = finalAmount > 0L && selectedCat != null,
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("scanner_save_expense_button")
                ) {
                    Text(
                        if (validItems.isNotEmpty()) "Simpan (${validItems.size} item • ${Formatters.formatRupiah(finalAmount)})"
                        else "Simpan Pengeluaran",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ExpenseItemEditableCard(
    item: ExpenseItem,
    coaAccounts: List<CoaAccountEntity> = emptyList(),
    defaultCoa: CoaAccountEntity? = null,
    onUpdate: (ExpenseItem) -> Unit,
    onDelete: () -> Unit
) {
    var nameText by remember(item.id) { mutableStateOf(item.name) }
    var qtyText by remember(item.id) {
        mutableStateOf(
            if (item.qty % 1.0 == 0.0) item.qty.toInt().toString()
            else item.qty.toString()
        )
    }
    var priceText by remember(item.id) {
        mutableStateOf(if (item.unitPrice > 0L) item.unitPrice.toString() else "")
    }
    var showCoaPicker by remember { mutableStateOf(false) }

    val effectiveCoaCode = item.coaCode ?: defaultCoa?.code
    val effectiveCoaName = item.coaName ?: defaultCoa?.name
    val effectiveCoaId = item.coaId ?: defaultCoa?.id
    val isCogs = effectiveCoaCode?.startsWith("5-") == true

    fun emitUpdated(newName: String = nameText, newQtyStr: String = qtyText, newPriceStr: String = priceText) {
        val qty = newQtyStr.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val price = newPriceStr.filter(Char::isDigit).toLongOrNull() ?: 0L
        val sub = Math.round(qty * price)
        onUpdate(item.copy(name = newName, qty = qty, unitPrice = price, subtotal = sub))
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceMuted,
        border = BorderStroke(1.dp, BorderHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = {
                        nameText = it
                        emitUpdated(newName = it)
                    },
                    label = { Text("Nama Item") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus Item",
                        tint = StatusError
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = {
                        qtyText = it
                        emitUpdated(newQtyStr = it)
                    },
                    label = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f)
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        val digits = it.filter(Char::isDigit)
                        priceText = digits
                        emitUpdated(newPriceStr = digits)
                    },
                    label = { Text("Harga Satuan") },
                    prefix = { Text("Rp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1.25f)
                )
            }
            if (coaAccounts.isNotEmpty()) {
                Surface(
                    onClick = { showCoaPicker = true },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCogs) AccentOrangeSoft else StatusInfoBg,
                    border = BorderStroke(
                        1.dp,
                        if (isCogs) AccentOrangeText.copy(alpha = 0.28f) else StatusInfo.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("item_coa_chip_${item.id.take(8)}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Label,
                            contentDescription = "Pilih Pos Biaya",
                            tint = if (isCogs) AccentOrangeText else StatusInfo,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (!effectiveCoaCode.isNullOrBlank()) "$effectiveCoaCode • ${effectiveCoaName.orEmpty()}"
                            else "Pilih Pos Biaya",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = if (!effectiveCoaCode.isNullOrBlank()) JetBrainsMono else MaterialTheme.typography.labelMedium.fontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (isCogs) AccentOrangeText else StatusInfo,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Ubah",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ForestGreen
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Subtotal Item", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(
                    Formatters.formatRupiah(item.subtotal),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = ForestGreen
                )
            }
        }
    }

    if (showCoaPicker) {
        CoaPickerDialog(
            coaAccounts = coaAccounts,
            selectedCoaId = effectiveCoaId,
            selectedCoaCode = effectiveCoaCode,
            onDismiss = { showCoaPicker = false },
            onSelect = { selected ->
                onUpdate(
                    item.copy(
                        coaId = selected.id,
                        coaCode = selected.code,
                        coaName = selected.name
                    )
                )
            }
        )
    }
}
