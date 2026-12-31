package com.ihamzah.tenposlite.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ihamzah.tenposlite.data.UserRoles
import com.ihamzah.tenposlite.ui.components.AdScheduleController
import com.ihamzah.tenposlite.ui.components.InterstitialAdDialog
import com.ihamzah.tenposlite.ui.components.MiniAdBanner
import com.ihamzah.tenposlite.ui.components.TentaLogoMark
import com.ihamzah.tenposlite.ui.components.rememberAdManagerState
import com.ihamzah.tenposlite.ui.components.rememberIsOnline
import com.ihamzah.tenposlite.ui.screens.KasirScreen
import com.ihamzah.tenposlite.ui.screens.KeuanganScreen
import com.ihamzah.tenposlite.ui.screens.LoginPinScreen
import com.ihamzah.tenposlite.ui.screens.ManajemenScreen
import com.ihamzah.tenposlite.ui.screens.OnboardingScreen
import com.ihamzah.tenposlite.ui.screens.RequiredPinChangeScreen
import com.ihamzah.tenposlite.ui.screens.OwnerPinPromptDialog
import com.ihamzah.tenposlite.ui.screens.ReceiptSuccessDialog
import com.ihamzah.tenposlite.ui.screens.RingkasanScreen
import com.ihamzah.tenposlite.ui.screens.StartupDiagnosticScreen
import com.ihamzah.tenposlite.ui.theme.AccentOrange
import com.ihamzah.tenposlite.ui.theme.AccentOrangeSoft
import com.ihamzah.tenposlite.ui.theme.AccentOrangeText
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CanvasBg
import com.ihamzah.tenposlite.ui.theme.CardWhite
import com.ihamzah.tenposlite.ui.theme.ForestGreen
import com.ihamzah.tenposlite.ui.theme.MintSoft
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import com.ihamzah.tenposlite.viewmodel.TenPosViewModel
import kotlinx.coroutines.launch

enum class TenPosTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val ownerOnly: Boolean
) {
    KASIR("Kasir", Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale, "tab_kasir", ownerOnly = false),
    KEUANGAN("Keuangan", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "tab_keuangan", ownerOnly = true),
    RINGKASAN("Ringkasan", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "tab_ringkasan", ownerOnly = true),
    MANAJEMEN("Manajemen", Icons.Rounded.Storefront, Icons.Outlined.Storefront, "tab_manajemen", ownerOnly = true)
}

/**
 * Gerbang awal yang ringan: hanya membaca pengaturan toko + status login.
 * Data kasir lengkap, dashboard, laporan, printer, dan OCR baru dimuat
 * setelah pengguna masuk, supaya HP lama RAM 2 GB tidak terbebani di awal.
 */
@Composable
fun TenPosApp(viewModel: TenPosViewModel) {
    val settings by viewModel.storeSettingsState.collectAsStateWithLifecycle()
    val isAuthReady by viewModel.isAuthReady.collectAsStateWithLifecycle()
    val currentUserRole by viewModel.currentUserRole.collectAsStateWithLifecycle()
    val lastPinError by viewModel.lastPinError.collectAsStateWithLifecycle()
    val startupError by viewModel.startupError.collectAsStateWithLifecycle()

    val currentStartupError = startupError
    if (currentStartupError != null) {
        StartupDiagnosticScreen(
            title = "Aplikasi belum bisa dibuka",
            detail = currentStartupError,
            primaryLabel = "Coba lagi",
            onPrimary = viewModel::retryStartup
        )
        return
    }

    val currentSettings = settings
    if (currentSettings == null || !isAuthReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CanvasBg),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TentaLogoMark(size = 76)
                Text(
                    text = "TenPOS",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = ForestGreen
                )
                CircularProgressIndicator(
                    color = AccentOrange,
                    strokeWidth = 3.dp
                )
            }
        }
        return
    }

    // Onboarding hanya instalasi baru. Settings yang sudah onboarding tetapi
    // belum punya PIN (setelah restore backup polos) masuk gerbang buat PIN,
    // bukan setup nama usaha ulang.
    if (!currentSettings.onboardingCompleted) {
        OnboardingScreen(onComplete = viewModel::completeOnboarding)
        return
    }

    val hasOwnerPin = !currentSettings.ownerPinHash.isNullOrBlank() ||
        !currentSettings.pinHash.isNullOrBlank()
    if (!hasOwnerPin) {
        RequiredPinChangeScreen(
            accountMode = currentSettings.accountMode,
            title = "Buat PIN Baru",
            subtitle = "Data usaha Anda sudah dipulihkan. Buat PIN baru untuk masuk; " +
                "file cadangan memang tidak membawa PIN lama.",
            onComplete = viewModel::completeRequiredPinChange,
            onLogout = null
        )
        return
    }

    val activeRole = currentUserRole
    if (activeRole == null) {
        LoginPinScreen(
            storeName = currentSettings.storeName,
            accountMode = currentSettings.accountMode,
            onLoginOwner = viewModel::loginAsOwner,
            onLoginKasir = viewModel::loginAsKasir,
            pinError = lastPinError
        )
        return
    }

    if (currentSettings.pinChangeRequired) {
        RequiredPinChangeScreen(
            accountMode = currentSettings.accountMode,
            isOwner = activeRole == UserRoles.OWNER,
            onComplete = viewModel::completeRequiredPinChange,
            onLogout = viewModel::logoutOrLockAccount
        )
        return
    }

    TenPosMainShell(viewModel = viewModel, activeRole = activeRole)
}

@Composable
private fun TenPosMainShell(viewModel: TenPosViewModel, activeRole: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val coreData by viewModel.coreData.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val isCheckingOut by viewModel.isCheckingOut.collectAsStateWithLifecycle()
    val receiptModal by viewModel.receiptModal.collectAsStateWithLifecycle()
    val dashboardMetrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val profitLossReport by viewModel.profitLossReport.collectAsStateWithLifecycle()
    val profitLossMode by viewModel.profitLossMode.collectAsStateWithLifecycle()
    val periodFilter by viewModel.periodFilter.collectAsStateWithLifecycle()
    val isPinUnlocked by viewModel.isPinUnlocked.collectAsStateWithLifecycle()
    val scannerState by viewModel.scannerState.collectAsStateWithLifecycle()
    val isCryptoBusy by viewModel.isCryptoBusy.collectAsStateWithLifecycle()
    val restorePreview by viewModel.restorePreview.collectAsStateWithLifecycle()
    val restoreNeedsPassphrase by viewModel.restoreNeedsPassphrase.collectAsStateWithLifecycle()
    val printerState by viewModel.printerState.collectAsStateWithLifecycle()
    val dayTicker by viewModel.dayTicker.collectAsStateWithLifecycle()

    val isPinEnabled = coreData.settings.requirePinLoginOnLaunch ||
        !coreData.settings.ownerPinHash.isNullOrBlank() ||
        !coreData.settings.pinHash.isNullOrBlank()

    var activeTab by remember { mutableStateOf(TenPosTab.KASIR) }
    var pendingUnlockTab by remember { mutableStateOf<TenPosTab?>(null) }

    // Modal visibility trackers to prevent interstitial ads interrupting cashier flows
    var kasirModalOpen by remember { mutableStateOf(false) }
    var keuanganModalOpen by remember { mutableStateOf(false) }
    var manajemenModalOpen by remember { mutableStateOf(false) }

    // Offline-safe AdMob manager (Mini Banner 36dp + periodic Interstitial 4–7 min)
    val isOnline = rememberIsOnline()
    val adState = rememberAdManagerState()
    var adNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val isMiniBannerSuppressed = adState.isMiniBannerSuppressed(adNowMs)
    val isAdBlocked = receiptModal != null ||
        pendingUnlockTab != null ||
        kasirModalOpen ||
        keuanganModalOpen ||
        manajemenModalOpen

    AdScheduleController(
        adState = adState,
        isOnline = isOnline,
        isAdBlocked = isAdBlocked,
        onTickNow = { adNowMs = it }
    )

    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // If session switches to Kasir or locks out, reset tab back to Kasir safely
    LaunchedEffect(activeRole) {
        if (activeRole == UserRoles.KASIR && activeTab.ownerOnly) {
            activeTab = TenPosTab.KASIR
        }
    }

    if (activeTab != TenPosTab.KASIR) {
        BackHandler {
            activeTab = TenPosTab.KASIR
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg),
        containerColor = CanvasBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Box(
                modifier = Modifier
                    .background(CardWhite)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                HorizontalDivider(color = BorderHairline)
                NavigationBar(
                    containerColor = CardWhite,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets(0, 0, 0, 0)
                ) {
                    TenPosTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val isLockedForKasir = activeRole == UserRoles.KASIR && tab.ownerOnly
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (isLockedForKasir) {
                                    pendingUnlockTab = tab
                                } else {
                                    activeTab = tab
                                }
                            },
                            icon = {
                                Box {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                    if (isLockedForKasir) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 6.dp, y = (-4).dp)
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(AccentOrangeSoft),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Terkunci untuk Kasir",
                                                tint = AccentOrangeText,
                                                modifier = Modifier.size(9.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ForestGreen,
                                selectedTextColor = ForestGreen,
                                indicatorColor = MintSoft,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Sticky 36.dp Mini Ad Banner (nonaktif secara default: enabled=false / mode='none')
            MiniAdBanner(
                isOnline = isOnline,
                isSuppressed = isMiniBannerSuppressed,
                config = adState.config,
                onDismiss = {
                    val now = System.currentTimeMillis()
                    adState.dismissMiniBanner(now)
                    adNowMs = now
                },
                modifier = Modifier.zIndex(99f)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
            ) {
                when (activeTab) {
                    TenPosTab.KASIR -> KasirScreen(
                        data = coreData,
                        cart = cart,
                        isCheckingOut = isCheckingOut,
                        currentRole = activeRole,
                        onAddToCart = viewModel::addToCart,
                        onUpdateCartQty = viewModel::updateCartQty,
                        onClearCart = viewModel::clearCart,
                        onCheckout = viewModel::checkout,
                        onSettleSale = viewModel::settleSale,
                        onSaveCustomer = viewModel::saveCustomer,
                        onReprintSale = viewModel::openReprintReceipt,
                        onVoidSale = { id, reason -> viewModel.voidSale(id, reason, approvedBy = "Owner") },
                        onVoidSaleWithOwnerPin = viewModel::voidSaleWithOwnerPin,
                        onSwitchAccount = viewModel::logoutOrLockAccount,
                        onModalVisibilityChanged = { kasirModalOpen = it },
                        dayTickerMillis = dayTicker,
                        onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                    )

                    TenPosTab.KEUANGAN -> KeuanganScreen(
                        data = coreData,
                        scannerState = scannerState,
                        onScanImageUri = { uri -> viewModel.processReceiptImage(context, uri) },
                        onRotateReceiptImage = { viewModel.rotateReceiptImageAndRescan(context) },
                        onParseManualText = viewModel::parseManualReceiptText,
                        onClearScanner = viewModel::clearScannerState,
                        onRecordExpense = viewModel::recordExpense,
                        onUpdateExpense = { exp -> viewModel.updateExpense(exp) },
                        onDeleteExpense = { id -> viewModel.deleteExpense(id) },
                        onAddExpenseCategory = viewModel::addExpenseCategory,
                        onRecordOtherIncome = viewModel::recordOtherIncome,
                        onRecordCapitalIn = viewModel::recordCapitalIn,
                        onRecordOwnerDraw = viewModel::recordOwnerDraw,
                        onRecordTransfer = viewModel::recordTransfer,
                        onReprintSale = viewModel::openReprintReceipt,
                        onModalVisibilityChanged = { keuanganModalOpen = it },
                        onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                    )

                    TenPosTab.RINGKASAN -> RingkasanScreen(
                        data = coreData,
                        metrics = dashboardMetrics,
                        profitLossReport = profitLossReport,
                        profitLossMode = profitLossMode,
                        periodFilter = periodFilter,
                        isPinEnabled = isPinEnabled,
                        isPinUnlocked = activeRole == UserRoles.OWNER || isPinUnlocked,
                        onSetPeriod = viewModel::setPeriodFilter,
                        onSetProfitLossMode = viewModel::setProfitLossMode,
                        onSetCustomRange = viewModel::setCustomRange,
                        onVerifyPinAndUnlock = viewModel::verifyPinAndUnlock,
                        onLockSession = viewModel::logoutOrLockAccount,
                        onUpdateCashDiff = viewModel::updateCashDiff,
                        onExportCsv = { uri -> viewModel.writeReportCsvToUri(context, uri) },
                        onExportProfitLossCsv = { uri -> viewModel.writeProfitLossCsvToUri(context, uri) }
                    )

                    TenPosTab.MANAJEMEN -> ManajemenScreen(
                        data = coreData,
                        printerState = printerState,
                        isPinEnabled = isPinEnabled,
                        isCryptoBusy = isCryptoBusy,
                        restorePreview = restorePreview,
                        restoreNeedsPassphrase = restoreNeedsPassphrase,
                        onSaveCategory = viewModel::saveCategory,
                        onDeleteCategory = viewModel::deleteCategory,
                        onSaveProduct = { product, isNew, imageUri, removeImage ->
                            viewModel.saveProduct(
                                product = product,
                                isNew = isNew,
                                imageUri = imageUri,
                                removeImage = removeImage,
                                context = context
                            )
                        },
                        onAddProductUnit = viewModel::addProductUnit,
                        onDeleteProductUnit = viewModel::deleteProductUnit,
                        onDeleteOrDeactivateProduct = viewModel::deleteOrDeactivateProduct,
                        onToggleProductActive = viewModel::toggleProductActive,
                        onAdjustStock = viewModel::adjustStock,
                        onUpdateSettings = viewModel::updateSettings,
                        onPickQrisImage = { uri -> viewModel.saveQrisImage(context, uri) },
                        onPickStoreLogo = { uri -> viewModel.saveStoreLogo(context, uri) },
                        onRemoveStoreLogo = viewModel::removeStoreLogo,
                        onUpdateOwnerPin = viewModel::updateOwnerPin,
                        onUpdateCashierPin = viewModel::updateCashierPin,
                        onRemoveCashierPin = viewModel::removeCashierPin,
                        onSetRequireLoginOnLaunch = viewModel::setRequirePinLoginOnLaunch,
                        onLockSession = viewModel::logoutOrLockAccount,
                        onConnectPrinter = { dev -> viewModel.connectPrinter(context, dev) },
                        onDisconnectPrinter = viewModel::disconnectPrinter,
                        onTestPrint = { draft -> viewModel.printTestReceiptSmart(context, draft) },
                        onCreateBackup = { uri, name -> viewModel.writePlainBackupToUri(context, uri, name) },
                        onPreviewBackup = { uri, pass, name -> viewModel.previewBackup(context, uri, pass, name) },
                        onCancelRestorePreview = viewModel::cancelRestorePreview,
                        onConfirmRestore = { viewModel.confirmRestore(context) },
                        onPreviewSafetySnapshot = { pass -> viewModel.previewSafetySnapshot(context, pass) },
                        onVerifyPinForAction = viewModel::verifyOwnerPin,
                        onSavePromo = viewModel::savePromo,
                        onTogglePromoActive = viewModel::togglePromoActive,
                        onDeletePromo = viewModel::deletePromo,
                        onSaveCustomer = { c -> viewModel.saveCustomer(c) },
                        onDeleteCustomer = viewModel::deleteCustomer,
                        onImportCustomersFile = { uri, name -> viewModel.importCustomersFromFile(context, uri, name) },
                        hasSampleData = viewModel.hasSampleData(),
                        onDeleteSampleData = viewModel::deleteSampleData,
                        onSaveCoaAccount = viewModel::saveCoaAccount,
                        onToggleCoaActive = viewModel::toggleCoaActive,
                        onModalVisibilityChanged = { manajemenModalOpen = it },
                        onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                    )
                }
            }
        }
    }

    // Unlock prompt when Kasir taps restricted tabs (Keuangan, Ringkasan, Manajemen)
    pendingUnlockTab?.let { targetTab ->
        OwnerPinPromptDialog(
            targetFeatureLabel = targetTab.label,
            onDismiss = { pendingUnlockTab = null },
            onVerifyOwnerPin = viewModel::elevateToOwner,
            onUnlocked = {
                pendingUnlockTab = null
                activeTab = targetTab
            }
        )
    }

    // Receipt Success Dialog (separate Dialog window, never covered by MiniAdBanner)
    receiptModal?.let { state ->
        ReceiptSuccessDialog(
            state = state,
            settings = coreData.settings,
            customers = coreData.customers,
            onPrintReceipt = { swi, isCopy -> viewModel.printReceiptSmart(context, swi, isCopy) },
            onDismiss = viewModel::dismissReceiptModal,
            onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
        )
    }

    // Periodic Fullscreen Interstitial Ad (nonaktif secara default: enabled=false / mode='none')
    if (adState.isAdsActive && adState.showInterstitial && isOnline && !isAdBlocked) {
        InterstitialAdDialog(
            config = adState.config,
            onDismiss = adState::dismissInterstitial
        )
    }
}
