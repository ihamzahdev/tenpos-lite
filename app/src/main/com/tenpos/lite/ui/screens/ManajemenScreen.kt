package com.tenpos.lite.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tenpos.lite.data.CategoryEntity
import com.tenpos.lite.data.CoaAccountEntity
import com.tenpos.lite.data.CustomerEntity
import com.tenpos.lite.data.PrintMethods
import com.tenpos.lite.data.ProductEntity
import com.tenpos.lite.data.ProductUnitEntity
import com.tenpos.lite.data.PromoEntity
import com.tenpos.lite.data.StoreSettingsEntity
import com.tenpos.lite.ui.components.SectionCard
import com.tenpos.lite.ui.components.TenPosHeader
import com.tenpos.lite.ui.theme.BorderHairline
import com.tenpos.lite.ui.theme.CanvasBg
import com.tenpos.lite.ui.theme.CardWhite
import com.tenpos.lite.ui.theme.ForestGreen
import com.tenpos.lite.ui.theme.MintSoft
import com.tenpos.lite.ui.theme.StatusSuccess
import com.tenpos.lite.ui.theme.StatusSuccessBg
import com.tenpos.lite.ui.theme.StatusWarning
import com.tenpos.lite.ui.theme.StatusWarningBg
import com.tenpos.lite.ui.theme.TextPrimary
import com.tenpos.lite.ui.theme.TextSecondary
import com.tenpos.lite.util.BluetoothConnectionState
import com.tenpos.lite.util.DecryptedBackupPreview
import com.tenpos.lite.util.PairedPrinterDevice
import com.tenpos.lite.viewmodel.TenPosCoreData

@Composable
fun ManajemenScreen(
    data: TenPosCoreData,
    printerState: BluetoothConnectionState,
    isPinEnabled: Boolean,
    isCryptoBusy: Boolean,
    restorePreview: Pair<DecryptedBackupPreview, String>?,
    restoreNeedsPassphrase: Boolean = false,
    onSaveCategory: (String, Long) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    // (produk, isNew, uriGambarTerpilih, hapusGambar)
    onSaveProduct: (ProductEntity, Boolean, Uri?, Boolean) -> Unit,
    onAddProductUnit: (String, Boolean, (String?) -> Unit) -> Unit = { _, _, onDone -> onDone(null) },
    onDeleteProductUnit: (ProductUnitEntity) -> Unit = {},
    onDeleteOrDeactivateProduct: (ProductEntity) -> Unit,
    onToggleProductActive: (ProductEntity) -> Unit,
    onAdjustStock: (Long, Double, String) -> Unit,
    onUpdateSettings: (StoreSettingsEntity) -> Unit,
    onPickQrisImage: (Uri) -> Unit,
    onPickStoreLogo: (Uri) -> Unit,
    onRemoveStoreLogo: () -> Unit,
    onUpdateOwnerPin: (String) -> Boolean,
    onUpdateCashierPin: (String) -> Boolean,
    onRemoveCashierPin: () -> Unit = {},
    onSetRequireLoginOnLaunch: (Boolean) -> Unit,
    onLockSession: () -> Unit,
    onConnectPrinter: (PairedPrinterDevice) -> Unit,
    onDisconnectPrinter: () -> Unit,
    onTestPrint: (StoreSettingsEntity) -> Unit,
    onCreateBackup: (Uri, String) -> Unit,
    onPreviewBackup: (Uri, String?, String) -> Unit,
    onCancelRestorePreview: () -> Unit,
    onConfirmRestore: () -> Unit,
    onPreviewSafetySnapshot: (String?) -> Unit = {},
    onVerifyPinForAction: (String) -> Boolean,
    onSavePromo: (PromoEntity) -> Unit,
    onTogglePromoActive: (PromoEntity) -> Unit,
    onDeletePromo: (PromoEntity) -> Unit,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onImportCustomersFile: (Uri, String?) -> Unit,
    hasSampleData: Boolean = false,
    onDeleteSampleData: () -> Unit = {},
    onSaveCoaAccount: (CoaAccountEntity) -> Unit,
    onToggleCoaActive: (CoaAccountEntity) -> Unit,
    onModalVisibilityChanged: (Boolean) -> Unit = {},
    onSetBugReportsEnabled: (Boolean) -> Unit = {},
    onAcceptCurrentLegalDocuments: () -> Unit = {},
    onNotify: (String) -> Unit
) {
    var showProductsSheet by remember { mutableStateOf(false) }
    var showStockSheet by remember { mutableStateOf(false) }
    var showCustomersSheet by remember { mutableStateOf(false) }
    var showPromosSheet by remember { mutableStateOf(false) }
    var showCoaSheet by remember { mutableStateOf(false) }
    var showPrinterSheet by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }

    LaunchedEffect(
        showProductsSheet, showStockSheet, showCustomersSheet, showPromosSheet,
        showCoaSheet, showPrinterSheet, showBackupSheet, showSettingsSheet, showAboutSheet
    ) {
        onModalVisibilityChanged(
            showProductsSheet || showStockSheet || showCustomersSheet || showPromosSheet ||
                showCoaSheet || showPrinterSheet || showBackupSheet || showSettingsSheet || showAboutSheet
        )
    }

    val activeProductCount = remember(data.products) { data.products.count { it.isActive } }
    val lowStockCount = remember(data.products) { data.products.count { it.isActive && it.trackStock && it.stock <= it.minStock } }
    val activePromoCount = remember(data.promos) { data.promos.count { it.isActive } }
    val activeCoaCount = remember(data.coaAccounts) { data.coaAccounts.count { it.isActive } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
    ) {
        TenPosHeader(
            title = "Manajemen Toko",
            subtitle = data.settings.storeName,
            trailingAction = {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (isPinEnabled) {
                        IconButton(onClick = onLockSession) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Kunci Dashboard", tint = ForestGreen)
                        }
                    }
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("manajemen_header_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan Toko", tint = ForestGreen)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Operational Group
            item {
                Text(
                    "Operasional & Katalog",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                )
                SectionCard(contentPadding = PaddingValues(0.dp)) {
                    ManajemenMenuRow(
                        icon = Icons.Rounded.Inventory2,
                        title = "Kelola Produk & Kategori",
                        subtitle = "$activeProductCount produk aktif • ${data.categories.size} kategori • ${data.productUnits.size} satuan",
                        testTag = "menu_manage_products",
                        onClick = { showProductsSheet = true }
                    )
                    HorizontalDivider(color = BorderHairline)
                    ManajemenMenuRow(
                        icon = Icons.Rounded.Tune,
                        title = "Stok & Koreksi Stok",
                        subtitle = if (lowStockCount > 0) "$lowStockCount produk stok menipis • ${data.stockMovements.size} mutasi"
                        else "Semua stok aman • ${data.stockMovements.size} mutasi",
                        badgeText = if (lowStockCount > 0) "$lowStockCount Menipis" else null,
                        badgeBg = StatusWarningBg,
                        badgeColor = StatusWarning,
                        testTag = "menu_manage_stock",
                        onClick = { showStockSheet = true }
                    )
                    HorizontalDivider(color = BorderHairline)
                    ManajemenMenuRow(
                        icon = Icons.Rounded.People,
                        title = "Pelanggan",
                        subtitle = "${data.customers.size} pelanggan • Impor kontak dari HP atau file",
                        testTag = "menu_manage_customers",
                        onClick = { showCustomersSheet = true }
                    )
                    HorizontalDivider(color = BorderHairline)
                    ManajemenMenuRow(
                        icon = Icons.Rounded.LocalOffer,
                        title = "Diskon & Promo",
                        subtitle = "$activePromoCount promo aktif • ${data.promos.size} total",
                        testTag = "menu_manage_promos",
                        onClick = { showPromosSheet = true }
                    )
                    HorizontalDivider(color = BorderHairline)
                    ManajemenMenuRow(
                        icon = Icons.Rounded.AccountTree,
                        title = "Kategori Keuangan",
                        subtitle = "$activeCoaCount pos aktif • Pendapatan, biaya bahan & operasional",
                        testTag = "menu_manage_coa",
                        onClick = { showCoaSheet = true }
                    )
                }
            }

            // System & Hardware Group
            item {
                Text(
                    "Perangkat & Sistem",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                )
                val printerBadge = when {
                    printerState.isConnected -> "Terhubung"
                    data.settings.printMethod == PrintMethods.BLUETOOTH -> "Belum terhubung"
                    else -> null
                }
                val printerSubtitle = when {
                    printerState.isConnected -> "${printerState.printerName ?: "Bluetooth"} • ${data.settings.paperWidthMm}mm"
                    else -> "${PrintMethods.label(data.settings.printMethod)} • ${data.settings.paperWidthMm}mm"
                }
                SectionCard(contentPadding = PaddingValues(0.dp)) {
                    ManajemenMenuRow(
                        icon = Icons.Rounded.Print,
                        title = "Printer & Struk",
                        subtitle = printerSubtitle,
                        badgeText = printerBadge,
                        badgeBg = if (printerState.isConnected) StatusSuccessBg else StatusWarningBg,
                        badgeColor = if (printerState.isConnected) StatusSuccess else StatusWarning,
                        testTag = "menu_printer_receipt",
                        onClick = { showPrinterSheet = true }
                    )
                    HorizontalDivider(color = BorderHairline)
                    ManajemenMenuRow(
                        icon = Icons.Rounded.Backup,
                        title = "Cadangkan & Pulihkan Data",
                        subtitle = "Simpan ke Drive tanpa kata sandi • ${data.backupHistory.size} riwayat",
                        testTag = "menu_backup_restore",
                        onClick = { showBackupSheet = true }
                    )
                    HorizontalDivider(color = BorderHairline)
                    ManajemenMenuRow(
                        icon = Icons.Rounded.Storefront,
                        title = "Pengaturan Toko",
                        subtitle = if (hasSampleData) {
                            "Profil, logo, QRIS, PIN • data contoh bisa dihapus di sini"
                        } else {
                            "Profil, logo usaha, QRIS, rekening & PIN"
                        },
                        testTag = "menu_store_settings",
                        onClick = { showSettingsSheet = true }
                    )
                    HorizontalDivider(color = BorderHairline)
                    ManajemenMenuRow(
                        icon = Icons.Rounded.Info,
                        title = "Tentang TenPOS Lite",
                        subtitle = "Versi, Syarat Penggunaan, Kebijakan Privasi & dukungan",
                        testTag = "menu_about_tenpos",
                        onClick = { showAboutSheet = true }
                    )
                    HorizontalDivider(color = BorderHairline)
                    ManajemenMenuRow(
                        icon = Icons.Rounded.Lock,
                        title = "Ganti Akun / Kunci",
                        subtitle = "Kembali ke layar pilih akun Kasir / Owner",
                        testTag = "menu_switch_account",
                        onClick = onLockSession
                    )
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    "TenPOS Lite • by Tenta Reka Digital • Versi ${com.tenpos.lite.BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }

    if (showProductsSheet) {
        ManageProductsDialog(
            products = data.products,
            categories = data.categories,
            productUnits = data.productUnits,
            onDismiss = { showProductsSheet = false },
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory,
            onAddProductUnit = onAddProductUnit,
            onDeleteProductUnit = onDeleteProductUnit,
            onSaveProduct = onSaveProduct,
            onDeleteOrDeactivate = onDeleteOrDeactivateProduct,
            onToggleActive = onToggleProductActive,
            onAdjustStock = onAdjustStock
        )
    }

    if (showStockSheet) {
        StockManagementDialog(
            products = data.products,
            stockMovements = data.stockMovements,
            onDismiss = { showStockSheet = false },
            onAdjustStock = onAdjustStock
        )
    }

    if (showCustomersSheet) {
        ManageCustomersDialog(
            customers = data.customers,
            onDismiss = { showCustomersSheet = false },
            onSaveCustomer = onSaveCustomer,
            onDeleteCustomer = onDeleteCustomer,
            onImportFromFile = onImportCustomersFile,
            onNotify = onNotify
        )
    }

    if (showPromosSheet) {
        ManagePromosDialog(
            promos = data.promos,
            onDismiss = { showPromosSheet = false },
            onSavePromo = onSavePromo,
            onToggleActive = onTogglePromoActive,
            onDeletePromo = onDeletePromo
        )
    }

    if (showCoaSheet) {
        ManageCoaDialog(
            accounts = data.coaAccounts,
            onDismiss = { showCoaSheet = false },
            onSaveAccount = onSaveCoaAccount,
            onToggleActive = onToggleCoaActive
        )
    }

    if (showPrinterSheet) {
        PrinterSettingsDialog(
            settings = data.settings,
            printerState = printerState,
            onDismiss = { showPrinterSheet = false },
            onSave = onUpdateSettings,
            onConnectPrinter = onConnectPrinter,
            onDisconnectPrinter = onDisconnectPrinter,
            onTestPrint = onTestPrint,
            onNotify = onNotify
        )
    }

    if (showBackupSheet) {
        BackupRestoreDialog(
            backupHistory = data.backupHistory,
            isCryptoBusy = isCryptoBusy,
            restorePreview = restorePreview,
            restoreNeedsPassphrase = restoreNeedsPassphrase,
            isPinEnabled = isPinEnabled,
            onDismiss = { showBackupSheet = false },
            onCreateBackup = onCreateBackup,
            onPreviewBackup = onPreviewBackup,
            onCancelPreview = onCancelRestorePreview,
            onConfirmRestore = onConfirmRestore,
            onPreviewSafetySnapshot = onPreviewSafetySnapshot,
            onVerifyPin = onVerifyPinForAction
        )
    }

    if (showAboutSheet) {
        AboutTenPosDialog(
            settings = data.settings,
            onDismiss = { showAboutSheet = false },
            onSetBugReportsEnabled = onSetBugReportsEnabled,
            onAcceptCurrentLegalDocuments = onAcceptCurrentLegalDocuments
        )
    }

    if (showSettingsSheet) {
        StoreSettingsDialog(
            settings = data.settings,
            onDismiss = { showSettingsSheet = false },
            onSave = onUpdateSettings,
            onPickQrisImage = onPickQrisImage,
            onPickStoreLogo = onPickStoreLogo,
            onRemoveStoreLogo = onRemoveStoreLogo,
            onUpdateOwnerPin = onUpdateOwnerPin,
            onUpdateCashierPin = onUpdateCashierPin,
            onRemoveCashierPin = onRemoveCashierPin,
            onSetRequireLoginOnLaunch = onSetRequireLoginOnLaunch,
            hasSampleData = hasSampleData,
            onDeleteSampleData = onDeleteSampleData
        )
    }

}

@Composable
private fun ManajemenMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    badgeBg: Color = MintSoft,
    badgeColor: Color = ForestGreen,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = CardWhite,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MintSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor,
                        maxLines = 1
                    )
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
        }
    }
}
