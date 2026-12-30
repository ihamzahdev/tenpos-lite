package com.ihamzah.tenposlite.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ihamzah.tenposlite.data.PrintMethods
import com.ihamzah.tenposlite.data.ProductEntity
import com.ihamzah.tenposlite.data.StockMovementEntity
import com.ihamzah.tenposlite.data.StockMovementTypes
import com.ihamzah.tenposlite.data.StoreSettingsEntity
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
import com.ihamzah.tenposlite.util.BluetoothConnectionState
import com.ihamzah.tenposlite.util.BluetoothPrinterManager
import com.ihamzah.tenposlite.util.Formatters
import com.ihamzah.tenposlite.util.PairedPrinterDevice

@Composable
fun PrinterSettingsDialog(
    settings: StoreSettingsEntity,
    printerState: BluetoothConnectionState,
    onDismiss: () -> Unit,
    onSave: (StoreSettingsEntity) -> Unit,
    onConnectPrinter: (PairedPrinterDevice) -> Unit,
    onDisconnectPrinter: () -> Unit,
    onTestPrint: (StoreSettingsEntity) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var printMethod by remember(settings) { mutableStateOf(settings.printMethod) }
    var paperWidth by remember(settings) { mutableStateOf(settings.paperWidthMm) }
    var autoPrintReceipt by remember(settings) { mutableStateOf(settings.autoPrintReceipt) }
    var autoOpenWa by remember(settings) { mutableStateOf(settings.autoOpenWhatsAppAfterSale) }

    var showDevicePicker by remember { mutableStateOf(false) }
    var pairedDevices by remember { mutableStateOf<List<PairedPrinterDevice>>(emptyList()) }

    fun loadPairedDevicesAndShowPicker() {
        BluetoothPrinterManager.listPairedDevices(context)
            .onSuccess { devices ->
                pairedDevices = devices
                showDevicePicker = true
            }
            .onFailure { err ->
                onNotify(err.message ?: "Gagal membaca perangkat Bluetooth.")
            }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.values.all { it }
        if (allGranted || BluetoothPrinterManager.hasBluetoothPermission(context)) {
            loadPairedDevicesAndShowPicker()
        } else {
            onNotify("Izin Bluetooth ditolak. Aktifkan di Pengaturan Aplikasi untuk mencari printer.")
        }
    }

    fun requestPairedDevices() {
        if (BluetoothPrinterManager.hasBluetoothPermission(context)) {
            loadPairedDevicesAndShowPicker()
        } else {
            val perms = BluetoothPrinterManager.requiredPermissions()
            if (perms.isNotEmpty()) {
                btPermissionLauncher.launch(perms)
            } else {
                loadPairedDevicesAndShowPicker()
            }
        }
    }

    fun currentDraft(): StoreSettingsEntity = settings.copy(
        printMethod = printMethod,
        paperWidthMm = paperWidth,
        autoPrintReceipt = autoPrintReceipt,
        autoOpenWhatsAppAfterSale = autoOpenWa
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Printer & Struk", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Tutup") }
                }

                // Connection Status Badge
                val statusBg = when {
                    printerState.isConnected -> StatusSuccessBg
                    printerState.isConnecting -> StatusWarningBg
                    else -> SurfaceMuted
                }
                val statusFg = when {
                    printerState.isConnected -> StatusSuccess
                    printerState.isConnecting -> StatusWarning
                    else -> TextSecondary
                }
                val statusLabel = when {
                    printerState.isConnected -> "Terhubung: ${printerState.printerName ?: "Printer Bluetooth"}"
                    printerState.isConnecting -> "Menghubungkan ke ${printerState.printerName ?: "printer"}..."
                    else -> "Belum terhubung"
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = statusBg,
                    border = BorderStroke(1.dp, statusFg.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("printer_connection_status_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (printerState.isConnecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = StatusWarning,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (printerState.isConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.BluetoothDisabled,
                                contentDescription = null,
                                tint = statusFg,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusFg
                            )
                            val sub = when {
                                printerState.isConnected && !printerState.printerAddress.isNullOrBlank() -> printerState.printerAddress
                                !settings.lastPrinterName.isNullOrBlank() -> "Terakhir: ${settings.lastPrinterName}"
                                else -> "Belum ada printer terhubung."
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                color = statusFg.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Print Method Selection
                Text("Metode Cetak Struk", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                PrintMethodOptionCard(
                    title = "Printer Bluetooth",
                    subtitle = "Hubungkan langsung ke printer thermal yang sudah dipasangkan di HP Anda.",
                    icon = Icons.Rounded.Bluetooth,
                    selected = printMethod == PrintMethods.BLUETOOTH,
                    testTag = "print_method_bluetooth",
                    onClick = { printMethod = PrintMethods.BLUETOOTH }
                )
                PrintMethodOptionCard(
                    title = "Cetak via Sistem HP / PDF",
                    subtitle = "Gunakan layanan cetak bawaan HP atau simpan struk ke PDF.",
                    icon = Icons.Rounded.Print,
                    selected = printMethod == PrintMethods.SYSTEM_PRINT,
                    testTag = "print_method_system",
                    onClick = { printMethod = PrintMethods.SYSTEM_PRINT }
                )
                PrintMethodOptionCard(
                    title = "Aplikasi RawBT",
                    subtitle = "Gunakan aplikasi RawBT jika printer sulit terhubung langsung.",
                    icon = Icons.Rounded.Share,
                    selected = printMethod == PrintMethods.RAWBT,
                    testTag = "print_method_rawbt",
                    onClick = { printMethod = PrintMethods.RAWBT }
                )

                if (printMethod == PrintMethods.BLUETOOTH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { requestPairedDevices() },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("search_connect_printer_button")
                        ) {
                            Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cari & Hubungkan Printer", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (printerState.isConnected) {
                            OutlinedButton(
                                onClick = onDisconnectPrinter,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(0.7f)
                                    .height(48.dp)
                                    .testTag("disconnect_printer_button")
                            ) {
                                Icon(Icons.Rounded.LinkOff, contentDescription = null, tint = StatusError, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Putuskan", color = StatusError, maxLines = 1)
                            }
                        }
                    }

                    if (!printerState.isConnected && !settings.lastPrinterAddress.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                if (BluetoothPrinterManager.hasBluetoothPermission(context)) {
                                    onConnectPrinter(
                                        PairedPrinterDevice(
                                            settings.lastPrinterName ?: "Printer Bluetooth",
                                            settings.lastPrinterAddress
                                        )
                                    )
                                } else {
                                    requestPairedDevices()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Hubungkan Ulang: ${settings.lastPrinterName ?: settings.lastPrinterAddress}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Compatibility Info Banner
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusInfoBg,
                        border = BorderStroke(1.dp, StatusInfo.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = StatusInfo, modifier = Modifier.size(18.dp))
                            Text(
                                "Pastikan printer sudah dipasangkan di Pengaturan Bluetooth HP Anda sebelum menghubungkan. Jika seri printer tidak terbaca, gunakan metode RawBT atau Cetak via Sistem HP.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                HorizontalDivider(color = BorderHairline)

                // Paper Width
                Text("Ukuran Kertas Thermal", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(58 to "58 mm (32 kar)", 80 to "80 mm (48 kar)").forEach { (mm, lbl) ->
                        FilterChip(
                            selected = paperWidth == mm,
                            onClick = { paperWidth = mm },
                            label = { Text(lbl, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("paper_width_${mm}mm")
                        )
                    }
                }

                HorizontalDivider(color = BorderHairline)

                // Auto Toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Print Struk", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "Otomatis mencetak struk saat transaksi selesai sesuai metode di atas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = autoPrintReceipt,
                        onCheckedChange = { autoPrintReceipt = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen),
                        modifier = Modifier.testTag("toggle_auto_print")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Otomatis Tawarkan / Buka WA", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "Otomatis buka WhatsApp berisi struk jika pelanggan memiliki nomor HP.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = autoOpenWa,
                        onCheckedChange = { autoOpenWa = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen),
                        modifier = Modifier.testTag("toggle_auto_wa_receipt")
                    )
                }

                // Test Print Button
                OutlinedButton(
                    onClick = { onTestPrint(currentDraft()) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("test_print_receipt_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tes Cetak Struk (${paperWidth}mm)")
                }

                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) { Text("Batal") }
                    Button(
                        onClick = {
                            onSave(currentDraft())
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("save_printer_settings_button")
                    ) { Text("Simpan") }
                }
            }
        }
    }

    if (showDevicePicker) {
        AlertDialog(
            onDismissRequest = { showDevicePicker = false },
            title = { Text("Pilih Printer Bluetooth") },
            text = {
                if (pairedDevices.isEmpty()) {
                    Text(
                        "Belum ada perangkat Bluetooth yang dipasangkan. Buka Pengaturan Bluetooth HP Anda, pasangkan printer thermal (biasanya PIN: 0000 atau 1234), lalu coba lagi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(pairedDevices, key = { it.address }) { dev ->
                            val isCurrent = printerState.isConnected && printerState.printerAddress == dev.address
                            Surface(
                                onClick = {
                                    onConnectPrinter(dev)
                                    showDevicePicker = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCurrent) MintSoft else SurfaceMuted,
                                border = BorderStroke(1.dp, if (isCurrent) ForestGreen else BorderHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Bluetooth,
                                        contentDescription = null,
                                        tint = if (isCurrent) ForestGreen else TextSecondary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dev.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            dev.address,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                            color = TextSecondary
                                        )
                                    }
                                    if (isCurrent) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ForestGreen)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showDevicePicker = false },
                    modifier = Modifier.height(48.dp)
                ) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun PrintMethodOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MintSoft else SurfaceMuted,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) ForestGreen else BorderHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) ForestGreen else CardWhite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) MintText else TextPrimary
                )
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun StockManagementDialog(
    products: List<ProductEntity>,
    stockMovements: List<StockMovementEntity>,
    onDismiss: () -> Unit,
    onAdjustStock: (Long, Double, String) -> Unit
) {
    var activeFilter by remember { mutableStateOf("SEMUA") } // SEMUA, MENIPIS, MUTASI
    var adjustTarget by remember { mutableStateOf<ProductEntity?>(null) }

    val trackedProducts = remember(products) { products.filter { it.trackStock && it.isActive } }
    val lowStockProducts = remember(trackedProducts) { trackedProducts.filter { it.stock <= it.minStock } }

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
                    Text("Stok & Koreksi Stok", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Tutup") }
                }

                // Summary strip
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MintSoft,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Produk Dilacak", style = MaterialTheme.typography.labelSmall, color = MintText)
                            Text(
                                "${trackedProducts.size}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = ForestGreen
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (lowStockProducts.isNotEmpty()) StatusWarningBg else SurfaceMuted,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "Stok Menipis",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (lowStockProducts.isNotEmpty()) StatusWarning else TextSecondary
                            )
                            Text(
                                "${lowStockProducts.size}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (lowStockProducts.isNotEmpty()) StatusWarning else TextPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = activeFilter == "SEMUA",
                        onClick = { activeFilter = "SEMUA" },
                        label = { Text("Semua", maxLines = 1) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    FilterChip(
                        selected = activeFilter == "MENIPIS",
                        onClick = { activeFilter = "MENIPIS" },
                        label = { Text("Menipis (${lowStockProducts.size})", maxLines = 1) },
                        modifier = Modifier.weight(1.1f).height(48.dp)
                    )
                    FilterChip(
                        selected = activeFilter == "MUTASI",
                        onClick = { activeFilter = "MUTASI" },
                        label = { Text("Mutasi", maxLines = 1) },
                        modifier = Modifier.weight(0.9f).height(48.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (activeFilter == "MUTASI") {
                    if (stockMovements.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Belum ada riwayat mutasi stok.", color = TextSecondary)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(stockMovements, key = { it.id }) { m ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceMuted,
                                    border = BorderStroke(1.dp, BorderHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${m.productNameSnapshot} • ${StockMovementTypes.label(m.type)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${m.reason} (${Formatters.formatDateTime(m.createdAt)})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 2
                                            )
                                        }
                                        val prefix = if (m.delta > 0) "+" else ""
                                        Text(
                                            "$prefix${Formatters.formatQty(m.delta)}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (m.delta >= 0) StatusSuccess else StatusError
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val list = if (activeFilter == "MENIPIS") lowStockProducts else trackedProducts
                    if (list.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (activeFilter == "MENIPIS") "Semua stok aman di atas batas minimum."
                                else "Belum ada produk dengan pelacakan stok aktif.",
                                color = TextSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(list, key = { it.id }) { prod ->
                                val isLow = prod.stock <= prod.minStock
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isLow) StatusWarningBg.copy(alpha = 0.4f) else SurfaceMuted,
                                    border = BorderStroke(1.dp, if (isLow) StatusWarning.copy(alpha = 0.4f) else BorderHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (isLow) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(StatusWarningBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.WarningAmber,
                                                    contentDescription = "Stok Menipis",
                                                    tint = StatusWarning,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(prod.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Text(
                                                "Sisa: ${Formatters.formatQty(prod.stock)} ${prod.unit} (Min ${Formatters.formatQty(prod.minStock)})",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = if (isLow) StatusWarning else TextSecondary
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { adjustTarget = prod },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Koreksi")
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

    adjustTarget?.let { prod ->
        StockAdjustDialog(
            product = prod,
            onDismiss = { adjustTarget = null },
            onConfirm = { newStock, reason ->
                onAdjustStock(prod.id, newStock, reason)
                adjustTarget = null
            }
        )
    }
}
