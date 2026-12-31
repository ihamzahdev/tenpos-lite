package com.tenpos.lite.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tenpos.lite.legal.LegalDocuments
import com.tenpos.lite.data.AccountModes
import com.tenpos.lite.data.AppliedDiscount
import com.tenpos.lite.data.BackupHistoryEntity
import com.tenpos.lite.data.CartItem
import com.tenpos.lite.data.CashChannels
import com.tenpos.lite.data.CashEntryEntity
import com.tenpos.lite.data.CashEntryTypes
import com.tenpos.lite.data.CategoryEntity
import com.tenpos.lite.data.CoaAccountEntity
import com.tenpos.lite.data.CoaGroups
import com.tenpos.lite.data.CustomerEntity
import com.tenpos.lite.data.ExpenseCategoryEntity
import com.tenpos.lite.data.ExpenseEntity
import com.tenpos.lite.data.PaymentMethods
import com.tenpos.lite.data.PrintMethods
import com.tenpos.lite.data.ProductEntity
import com.tenpos.lite.data.ProductUnitEntity
import com.tenpos.lite.data.SalePaymentEntity
import com.tenpos.lite.data.SalePaymentInput
import com.tenpos.lite.data.PromoEntity
import com.tenpos.lite.data.SaleEntity
import com.tenpos.lite.data.SaleItemEntity
import com.tenpos.lite.data.SaleStatuses
import com.tenpos.lite.data.SaleWithItems
import com.tenpos.lite.data.StockMovementEntity
import com.tenpos.lite.data.StoreSettingsEntity
import com.tenpos.lite.data.TenPosRepository
import com.tenpos.lite.data.UserRoles
import com.tenpos.lite.util.BackupNeedsPassphraseException
import com.tenpos.lite.util.BluetoothConnectionState
import com.tenpos.lite.util.BluetoothPrinterManager
import com.tenpos.lite.util.CheckoutQtyInput
import com.tenpos.lite.util.ContactImportUtil
import com.tenpos.lite.util.CryptoUtil
import com.tenpos.lite.util.DecryptedBackupPreview
import com.tenpos.lite.util.EscPosUtil
import com.tenpos.lite.util.Formatters
import com.tenpos.lite.util.ImageUtil
import com.tenpos.lite.util.PairedPrinterDevice
import com.tenpos.lite.data.SampleSeed
import com.tenpos.lite.util.ParsedReceiptResult
import com.tenpos.lite.util.PinAttemptLimiter
import com.tenpos.lite.util.PinPolicy
import com.tenpos.lite.util.PrintExportUtil
import com.tenpos.lite.util.ReceiptParser
import com.tenpos.lite.util.StartupDiagnostics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class PeriodFilter(val label: String) {
    TODAY("Hari Ini"),
    LAST_7("7 Hari"),
    LAST_30("30 Hari"),
    CUSTOM("Khusus")
}

data class ChartBarPoint(
    val label: String,
    val sales: Long,
    val expenses: Long
)

data class TopProductStat(
    val name: String,
    val unit: String,
    val qtySold: Double,
    val revenue: Long
)

data class DashboardMetrics(
    val periodLabel: String = "Hari Ini",
    val revenue: Long = 0L,
    val expenses: Long = 0L,
    val cashTunaiBalance: Long = 0L,
    val nonTunaiBalance: Long = 0L,
    val cashDiff: Long = 0L,
    val txCount: Int = 0,
    val estimatedGrossProfit: Long? = null,
    val hasIncompleteCostData: Boolean = false,
    val hasAnySaleItems: Boolean = false,
    val chartBars: List<ChartBarPoint> = emptyList(),
    val topProducts: List<TopProductStat> = emptyList(),
    val periodSales: List<SaleEntity> = emptyList(),
    val periodExpenses: List<ExpenseEntity> = emptyList(),
    val totalDiscount: Long = 0L,
    /** Total sisa piutang DP yang belum lunas (semua waktu). */
    val totalReceivable: Long = 0L,
    val receivableCount: Int = 0
)

data class ScannerUiState(
    val isScanning: Boolean = false,
    val imagePath: String? = null,
    val rawText: String = "",
    val parsedResult: ParsedReceiptResult? = null,
    val ocrNotice: String? = null
)

data class CoaLineItem(
    val code: String,
    val name: String,
    val group: String,
    val amount: Long
)

enum class ProfitLossMode(
    val shortTitle: String,
    val shortSubtitle: String,
    val fullLabel: String,
    val footerNote: String
) {
    CASH_COA(
        shortTitle = "Mode Kas",
        shortSubtitle = "Belanja Bahan",
        fullLabel = "Mode Kas (Belanja Bahan)",
        footerNote = "Biaya bahan dihitung dari belanja yang dicatat; modal produk tidak ikut dikurangkan."
    ),
    PRODUCT_HPP_ACCRUAL(
        shortTitle = "HPP Produk",
        shortSubtitle = "Modal Terjual",
        fullLabel = "Mode HPP Produk (Modal Terjual)",
        footerNote = "Modal dihitung dari HPP produk terjual (qty × HPP); belanja bahan tidak ikut dikurangkan."
    )
}

data class ProfitLossReport(
    val periodLabel: String = "Hari Ini",
    val mode: ProfitLossMode = ProfitLossMode.CASH_COA,
    val grossSales: Long = 0L,
    val totalDiscounts: Long = 0L,
    val otherIncome: Long = 0L,
    val netRevenue: Long = 0L,
    val cogsLines: List<CoaLineItem> = emptyList(),
    val coaCogsTotal: Long = 0L,
    val productCogsTotal: Long = 0L,
    val totalCogs: Long = 0L,
    val productCostReference: Long? = null,
    val hasIncompleteProductCost: Boolean = false,
    val missingHppItemCount: Int = 0,
    val grossProfit: Long = 0L,
    val grossMarginPercent: Double? = null,
    val opexLines: List<CoaLineItem> = emptyList(),
    val totalOpex: Long = 0L,
    val netProfit: Long = 0L,
    val expenseCount: Int = 0,
    val paidSaleCount: Int = 0
)

/**
 * Semua penjualan dalam rentang [startMillis, endMillis] inklusif.
 * DP (PARTIAL) ikut dihitung sebagai penjualan karena barang sudah
 * diserahkan; sisa tagihannya tercatat terpisah sebagai piutang dan
 * kas hanya bertambah sebesar uang yang diterima.
 */
fun paidSalesInRange(
    sales: List<SaleEntity>,
    startMillis: Long,
    endMillis: Long
): List<SaleEntity> =
    sales.filter { it.createdAt in startMillis..endMillis && SaleStatuses.isSale(it.status) }

/** Produk terlaris: qty terjual terbanyak; seri diurutkan nominal lalu nama. */
fun sortTopProducts(stats: List<TopProductStat>): List<TopProductStat> =
    stats.sortedWith(
        compareByDescending<TopProductStat> { it.qtySold }
            .thenByDescending { it.revenue }
            .thenBy { it.name.lowercase() }
    )

fun computeProfitLossReport(
    periodLabel: String,
    mode: ProfitLossMode,
    sales: List<SaleEntity>,
    saleItems: List<SaleItemEntity>,
    expenses: List<ExpenseEntity>,
    cashEntries: List<CashEntryEntity>,
    coaAccounts: List<CoaAccountEntity>,
    startMillis: Long,
    endMillis: Long
): ProfitLossReport {
    val paidSales = paidSalesInRange(sales, startMillis, endMillis)
    val paidIds = paidSales.map { it.id }.toSet()
    val periodSaleItems = saleItems.filter { it.saleId in paidIds }
    val periodExpenses = expenses.filter { it.createdAt in startMillis..endMillis }
    val otherIncome = cashEntries
        .filter {
            it.createdAt in startMillis..endMillis &&
                it.type == CashEntryTypes.PEMASUKAN_LAIN &&
                it.direction == "IN"
        }
        .sumOf { it.amount }

    val grossSales = paidSales.sumOf { it.effectiveSubtotal }
    val totalDiscounts = paidSales.sumOf { it.discountAmount }
    val netRevenue = (grossSales - totalDiscounts + otherIncome).coerceAtLeast(0L)

    // Product HPP from completed sale_items (qty × unitCostSnapshot)
    val missingHppItems = periodSaleItems.count { it.unitCostSnapshot == null || it.unitCostSnapshot <= 0L }
    val hasIncompleteHpp = missingHppItems > 0
    val productCogsTotal = periodSaleItems.sumOf { Math.round((it.unitCostSnapshot ?: 0L) * it.qty) }
    val productCostRef: Long? = if (periodSaleItems.isEmpty() || periodSaleItems.all { it.unitCostSnapshot == null || it.unitCostSnapshot <= 0L }) {
        null
    } else {
        productCogsTotal
    }

    // Map COA accounts by id & code for reliable lookup
    val coaById = coaAccounts.associateBy { it.id }
    val coaByCode = coaAccounts.associateBy { it.code }
    val amountByCode = linkedMapOf<String, Long>()
    val metaByCode = linkedMapOf<String, Pair<String, String>>() // code -> (name, group)

    coaAccounts
        .filter { it.group == CoaGroups.COGS || it.group == CoaGroups.OPEX }
        .sortedBy { it.code }
        .forEach { acc ->
            amountByCode[acc.code] = 0L
            metaByCode[acc.code] = acc.name to acc.group
        }

    fun addToAccount(code: String, fallbackName: String, fallbackGroup: String, amount: Long) {
        if (amount <= 0L) return
        amountByCode[code] = (amountByCode[code] ?: 0L) + amount
        if (code !in metaByCode) {
            metaByCode[code] = fallbackName to fallbackGroup
        }
    }

    periodExpenses.forEach { expense ->
        val items = expense.items
        val defaultCoa = suggestCoaForCategory(expense.categoryNameSnapshot, coaAccounts)
        val defaultCode = defaultCoa?.code ?: "6-199"
        val defaultName = defaultCoa?.name ?: "Beban Lain-lain"
        val defaultGroup = defaultCoa?.group ?: CoaGroups.OPEX

        if (items.isNotEmpty()) {
            var itemsTotal = 0L
            items.forEach { item ->
                itemsTotal += item.subtotal
                val matched = item.coaId?.let { coaById[it] }
                    ?: item.coaCode?.let { coaByCode[it] }
                val code = matched?.code ?: item.coaCode ?: defaultCode
                val name = matched?.name ?: item.coaName ?: defaultName
                val group = matched?.group ?: if (code.startsWith("5-")) CoaGroups.COGS else CoaGroups.OPEX
                addToAccount(code, name, group, item.subtotal)
            }
            val remainder = expense.amount - itemsTotal
            if (remainder > 0L) {
                addToAccount(defaultCode, defaultName, defaultGroup, remainder)
            }
        } else {
            addToAccount(defaultCode, defaultName, defaultGroup, expense.amount)
        }
    }

    val cogsLines = metaByCode.entries
        .filter { it.value.second == CoaGroups.COGS }
        .map { (code, meta) -> CoaLineItem(code, meta.first, meta.second, amountByCode[code] ?: 0L) }
        .sortedBy { it.code }

    val opexLines = metaByCode.entries
        .filter { it.value.second == CoaGroups.OPEX }
        .map { (code, meta) -> CoaLineItem(code, meta.first, meta.second, amountByCode[code] ?: 0L) }
        .sortedBy { it.code }

    val coaCogsTotal = cogsLines.sumOf { it.amount }
    val effectiveTotalCogs = when (mode) {
        ProfitLossMode.CASH_COA -> coaCogsTotal
        ProfitLossMode.PRODUCT_HPP_ACCRUAL -> productCogsTotal
    }
    val grossProfit = netRevenue - effectiveTotalCogs
    val grossMarginPct = if (netRevenue > 0L) (grossProfit.toDouble() / netRevenue.toDouble()) * 100.0 else null
    val totalOpex = opexLines.sumOf { it.amount }
    val netProfit = grossProfit - totalOpex

    return ProfitLossReport(
        periodLabel = periodLabel,
        mode = mode,
        grossSales = grossSales,
        totalDiscounts = totalDiscounts,
        otherIncome = otherIncome,
        netRevenue = netRevenue,
        cogsLines = cogsLines,
        coaCogsTotal = coaCogsTotal,
        productCogsTotal = productCogsTotal,
        totalCogs = effectiveTotalCogs,
        productCostReference = productCostRef,
        hasIncompleteProductCost = hasIncompleteHpp,
        missingHppItemCount = missingHppItems,
        grossProfit = grossProfit,
        grossMarginPercent = grossMarginPct,
        opexLines = opexLines,
        totalOpex = totalOpex,
        netProfit = netProfit,
        expenseCount = periodExpenses.size,
        paidSaleCount = paidSales.size
    )
}

fun suggestCoaForCategory(
    categoryName: String,
    coaAccounts: List<CoaAccountEntity>
): CoaAccountEntity? {
    val activeExpenseAccounts = coaAccounts.filter {
        it.isActive && (it.group == CoaGroups.COGS || it.group == CoaGroups.OPEX)
    }
    val allExpenseAccounts = activeExpenseAccounts.ifEmpty {
        coaAccounts.filter { it.group == CoaGroups.COGS || it.group == CoaGroups.OPEX }
    }
    val lower = categoryName.lowercase(Locale.ROOT)
    val preferredCode = when {
        listOf("bahan", "baku", "persediaan", "stok", "belanja", "sembako", "minuman", "makanan", "dagang").any { it in lower } -> "5-101"
        listOf("kemasan", "plastik", "cup", "box", "packaging", "botol", "sedotan", "kantong").any { it in lower } -> "5-102"
        listOf("gaji", "upah", "karyawan", "bonus", "lembur", "honor").any { it in lower } -> "6-101"
        listOf("listrik", "air", "internet", "wifi", "pulsa", "kuota", "pln", "pdam", "operasional", "utilitas").any { it in lower } -> "6-102"
        listOf("sewa", "kontrak", "lapak", "kios", "ruko", "tempat").any { it in lower } -> "6-103"
        listOf("transport", "bensin", "bbm", "ojek", "ongkir", "parkir", "tol", "kurir").any { it in lower } -> "6-104"
        listOf("perlengkapan", "kebersihan", "sabun", "tisu", "atk", "kertas", "struk").any { it in lower } -> "6-105"
        listOf("promosi", "iklan", "ads", "marketing", "endorse", "spanduk", "banner").any { it in lower } -> "6-106"
        listOf("peralatan", "servis", "service", "perbaikan", "pemeliharaan", "mesin", "alat").any { it in lower } -> "6-107"
        else -> "6-199"
    }
    return allExpenseAccounts.firstOrNull { it.code == preferredCode }
        ?: coaAccounts.firstOrNull { it.code == preferredCode }
        ?: allExpenseAccounts.firstOrNull { it.code == "6-199" }
        ?: coaAccounts.firstOrNull { it.code == "6-199" }
        ?: allExpenseAccounts.firstOrNull()
}

data class TenPosCoreData(
    val categories: List<CategoryEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val sales: List<SaleEntity> = emptyList(),
    val saleItems: List<SaleItemEntity> = emptyList(),
    val stockMovements: List<StockMovementEntity> = emptyList(),
    val expenseCategories: List<ExpenseCategoryEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val cashEntries: List<CashEntryEntity> = emptyList(),
    val settings: StoreSettingsEntity = StoreSettingsEntity(),
    val backupHistory: List<BackupHistoryEntity> = emptyList(),
    val promos: List<PromoEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val coaAccounts: List<CoaAccountEntity> = emptyList(),
    val salePayments: List<SalePaymentEntity> = emptyList(),
    val productUnits: List<ProductUnitEntity> = emptyList()
) {
    fun paymentsForSale(saleId: Long): List<SalePaymentEntity> =
        salePayments.filter { it.saleId == saleId }

    val totalReceivable: Long
        get() = sales.sumOf { it.remainingAmount }

    val receivableSales: List<SaleEntity>
        get() = sales.filter { it.status == SaleStatuses.PARTIAL }
}

data class ReceiptModalState(
    val saleWithItems: SaleWithItems,
    val isCopy: Boolean
)

class TenPosViewModel(private val repo: TenPosRepository) : ViewModel() {

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent = _toastEvent.asSharedFlow()

    // Pengaturan toko saja untuk gerbang onboarding/login. Layar awal tidak
    // perlu menarik semua tabel, dashboard, dan laporan sebelum pengguna
    // masuk; itu penting di HP lama RAM 2 GB.
    val storeSettingsState: StateFlow<StoreSettingsEntity?> = repo.storeSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val coreData: StateFlow<TenPosCoreData> = combine(
        combine(repo.categories, repo.products, repo.sales, repo.saleItems, repo.stockMovements) { c, p, s, si, sm ->
            listOf(c, p, s, si, sm)
        },
        combine(repo.expenseCategories, repo.expenses, repo.cashEntries, repo.storeSettings, repo.backupHistory) { ec, e, ce, st, bh ->
            listOf(ec, e, ce, st, bh)
        },
        combine(
            repo.promos, repo.customers, repo.coaAccounts, repo.salePayments, repo.productUnits
        ) { pr, cu, coa, pay, units ->
            listOf(pr, cu, coa, pay, units)
        }
    ) { first, second, third ->
        @Suppress("UNCHECKED_CAST")
        TenPosCoreData(
            categories = first[0] as List<CategoryEntity>,
            products = first[1] as List<ProductEntity>,
            sales = first[2] as List<SaleEntity>,
            saleItems = first[3] as List<SaleItemEntity>,
            stockMovements = first[4] as List<StockMovementEntity>,
            expenseCategories = second[0] as List<ExpenseCategoryEntity>,
            expenses = second[1] as List<ExpenseEntity>,
            cashEntries = second[2] as List<CashEntryEntity>,
            settings = (second[3] as StoreSettingsEntity?) ?: StoreSettingsEntity(),
            backupHistory = second[4] as List<BackupHistoryEntity>,
            promos = third[0] as List<PromoEntity>,
            customers = third[1] as List<CustomerEntity>,
            coaAccounts = third[2] as List<CoaAccountEntity>,
            salePayments = third[3] as List<SalePaymentEntity>,
            productUnits = third[4] as List<ProductUnitEntity>
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TenPosCoreData())

    // --- Cart & Checkout ---
    private val _cart = MutableStateFlow<Map<Long, CartItem>>(emptyMap())
    val cart: StateFlow<Map<Long, CartItem>> = _cart.asStateFlow()

    private val _isCheckingOut = MutableStateFlow(false)
    val isCheckingOut: StateFlow<Boolean> = _isCheckingOut.asStateFlow()

    private val _receiptModal = MutableStateFlow<ReceiptModalState?>(null)
    val receiptModal: StateFlow<ReceiptModalState?> = _receiptModal.asStateFlow()

    // --- Period Filter for Dashboard ---
    private val _periodFilter = MutableStateFlow(PeriodFilter.TODAY)
    val periodFilter: StateFlow<PeriodFilter> = _periodFilter.asStateFlow()

    private val _customRange = MutableStateFlow(Formatters.startOfDaysAgo(6) to System.currentTimeMillis())
    val customRange: StateFlow<Pair<Long, Long>> = _customRange.asStateFlow()

    private val _profitLossMode = MutableStateFlow(ProfitLossMode.CASH_COA)
    val profitLossMode: StateFlow<ProfitLossMode> = _profitLossMode.asStateFlow()

    // --- Local Account & Role Session State (Owner / Kasir) ---
    private val _currentUserRole = MutableStateFlow<String?>(null)
    val currentUserRole: StateFlow<String?> = _currentUserRole.asStateFlow()

    private val _isAuthReady = MutableStateFlow(false)
    val isAuthReady: StateFlow<Boolean> = _isAuthReady.asStateFlow()

    // Pembatas percobaan PIN per titik verifikasi (login, tab Owner, void, aksi Owner).
    private val pinLimiters = mutableMapOf<String, PinAttemptLimiter>()
    private val _lastPinError = MutableStateFlow<String?>(null)
    val lastPinError: StateFlow<String?> = _lastPinError.asStateFlow()
    private var backgroundedAtMillis: Long = 0L

    // --- PIN Lock State (kept aligned with Owner session) ---
    private val _isPinUnlocked = MutableStateFlow(false)
    val isPinUnlocked: StateFlow<Boolean> = _isPinUnlocked.asStateFlow()

    // --- Smart Receipt Scanner State ---
    private val _scannerState = MutableStateFlow(ScannerUiState())
    val scannerState: StateFlow<ScannerUiState> = _scannerState.asStateFlow()

    // --- Backup / Restore State ---
    private val _isCryptoBusy = MutableStateFlow(false)
    val isCryptoBusy: StateFlow<Boolean> = _isCryptoBusy.asStateFlow()

    private val _restorePreview = MutableStateFlow<Pair<DecryptedBackupPreview, String>?>(null)
    val restorePreview: StateFlow<Pair<DecryptedBackupPreview, String>?> = _restorePreview.asStateFlow()

    // --- Bluetooth Thermal Printer State ---
    val printerState: StateFlow<BluetoothConnectionState> = BluetoothPrinterManager.connectionState

    // Settings terkini dari database untuk gerbang auth. JANGAN membaca
    // settings dari coreData di layar onboarding/login: coreData baru
    // di-subscribe di shell utama, jadi sebelum masuk nilainya entity
    // default kosong dan menulisnya kembali akan menghapus PIN/onboarding.
    private val _currentSettings = MutableStateFlow<StoreSettingsEntity?>(null)
    val currentSettings: StateFlow<StoreSettingsEntity?> = _currentSettings.asStateFlow()

    private fun settingsNow(): StoreSettingsEntity? =
        _currentSettings.value ?: storeSettingsState.value

    // Penanda hari berjalan agar "Hari Ini" bergeser tepat setelah tengah
    // malam walau aplikasi dibiarkan terbuka, bukan menunggu transaksi baru.
    private val _dayTicker = MutableStateFlow(System.currentTimeMillis())
    val dayTicker: StateFlow<Long> = _dayTicker.asStateFlow()

    private val _restoreNeedsPassphrase = MutableStateFlow(false)
    val restoreNeedsPassphrase: StateFlow<Boolean> = _restoreNeedsPassphrase.asStateFlow()

    private val _startupError = MutableStateFlow<String?>(null)
    val startupError: StateFlow<String?> = _startupError.asStateFlow()
    private var startupJob: Job? = null

    init {
        startStartup()
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _dayTicker.value = now
                val nextMidnight = Formatters.dayBounds(now).second
                delay((nextMidnight - now).coerceAtLeast(1_000L) + 1_000L)
            }
        }
    }

    fun retryStartup() {
        startStartup()
    }

    private fun startStartup() {
        startupJob?.cancel()
        _startupError.value = null
        _isAuthReady.value = false
        startupJob = viewModelScope.launch {
            try {
                StartupDiagnostics.checkpoint("seed_start")
                repo.ensureSeeded()
                StartupDiagnostics.checkpoint("seed_done")
                var initialized = false
                repo.storeSettings
                    .catch { throwable ->
                        if (throwable is CancellationException) throw throwable
                        StartupDiagnostics.checkpoint("settings_failed")
                        _startupError.value = StartupDiagnostics.recordStartupError(throwable)
                    }
                    .collect { settings ->
                        if (settings != null) {
                            _currentSettings.value = settings
                        }
                        if (!initialized && settings != null) {
                            initialized = true
                            StartupDiagnostics.checkpoint("settings_loaded")
                            // Onboarding hanya untuk instalasi baru. Settings
                            // tanpa PIN (mis. setelah restore backup polos)
                            // masuk gerbang buat PIN, bukan setup ulang.
                            val needsOnboarding = !settings.onboardingCompleted
                            if (needsOnboarding) {
                                _currentUserRole.value = null
                                _isPinUnlocked.value = false
                                StartupDiagnostics.checkpoint("onboarding_ready")
                            } else if (!settings.requirePinLoginOnLaunch) {
                                _currentUserRole.value = UserRoles.OWNER
                                _isPinUnlocked.value = true
                                StartupDiagnostics.checkpoint("main_ready")
                            } else {
                                _currentUserRole.value = null
                                _isPinUnlocked.value = false
                                StartupDiagnostics.checkpoint("login_ready")
                            }
                            _isAuthReady.value = true
                        }
                    }
            } catch (throwable: CancellationException) {
                throw throwable
            } catch (throwable: Throwable) {
                StartupDiagnostics.checkpoint("seed_failed")
                _startupError.value = StartupDiagnostics.recordStartupError(throwable)
            }
        }
    }

    private fun emitToast(msg: String) {
        viewModelScope.launch { _toastEvent.emit(msg) }
    }

    private fun resolvePeriodBounds(
        filter: PeriodFilter,
        custom: Pair<Long, Long>,
        nowMillis: Long = System.currentTimeMillis()
    ): Triple<Long, Long, String> = when (filter) {
        PeriodFilter.TODAY -> {
            val (s, e) = Formatters.dayBounds(nowMillis)
            Triple(s, e - 1, "Hari Ini • ${Formatters.formatDateShort(nowMillis)}")
        }
        PeriodFilter.LAST_7 -> {
            Triple(Formatters.startOfDaysAgo(6, nowMillis), Formatters.endOfDay(nowMillis), "7 Hari Terakhir")
        }
        PeriodFilter.LAST_30 -> {
            Triple(Formatters.startOfDaysAgo(29, nowMillis), Formatters.endOfDay(nowMillis), "30 Hari Terakhir")
        }
        PeriodFilter.CUSTOM -> {
            val s = Formatters.dayBounds(custom.first).first
            val e = Formatters.endOfDay(custom.second)
            Triple(s, e, "${Formatters.formatDateShort(s)} - ${Formatters.formatDateShort(e)}")
        }
    }

    // --- Computed Totals & Metrics ---
    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        coreData, _periodFilter, _customRange, _dayTicker
    ) { data, filter, custom, nowMillis ->
        val (start, end, label) = resolvePeriodBounds(filter, custom, nowMillis)

        val periodSales = data.sales.filter { it.createdAt in start..end }
        val paidSales = paidSalesInRange(data.sales, start, end)
        val paidIds = paidSales.map { it.id }.toSet()
        val periodItems = data.saleItems.filter { it.saleId in paidIds }
        val periodExpenses = data.expenses.filter { it.createdAt in start..end }

        val revenue = paidSales.sumOf { it.totalAmount }
        val totalDiscount = paidSales.sumOf { it.discountAmount }
        val expensesTotal = periodExpenses.sumOf { it.amount }

        var cashIn = 0L
        var cashOut = 0L
        var nonCashIn = 0L
        var nonCashOut = 0L
        data.cashEntries.forEach { ce ->
            if (ce.channel == CashChannels.TUNAI) {
                if (ce.direction == "IN") cashIn += ce.amount else cashOut += ce.amount
            } else {
                if (ce.direction == "IN") nonCashIn += ce.amount else nonCashOut += ce.amount
            }
        }

        val hasAnyItems = periodItems.isNotEmpty()
        val incompleteCost = periodItems.any { it.unitCostSnapshot == null }
        val estimatedProfit: Long? = when {
            !hasAnyItems -> 0L
            periodItems.all { it.unitCostSnapshot == null } -> null
            else -> periodItems.sumOf { item ->
                val cost = item.unitCostSnapshot ?: 0L
                Math.round((item.unitPriceSnapshot - cost) * item.qty)
            } - totalDiscount
        }

        // Top 5 products
        val topProducts = periodItems
            .groupBy { it.productNameSnapshot }
            .map { (name, items) ->
                TopProductStat(
                    name = name,
                    unit = items.firstOrNull()?.unitSnapshot ?: "pcs",
                    qtySold = items.sumOf { it.qty },
                    revenue = items.sumOf { it.subtotal }
                )
            }
            .let { sortTopProducts(it) }
            .take(5)

        // Bar chart buckets (up to 7 days)
        val dayFmt = SimpleDateFormat("dd/MM", Locale.US)
        val cal = Calendar.getInstance()
        val dayCount = when (filter) {
            PeriodFilter.TODAY -> 1
            PeriodFilter.LAST_7 -> 7
            PeriodFilter.LAST_30 -> 7 // group into recent 7 slots
            PeriodFilter.CUSTOM -> 7
        }
        val bars = mutableListOf<ChartBarPoint>()
        if (filter == PeriodFilter.TODAY) {
            bars.add(ChartBarPoint("Hari Ini", revenue, expensesTotal))
        } else if (filter == PeriodFilter.LAST_7) {
            for (i in 6 downTo 0) {
                val dayStart = Formatters.startOfDaysAgo(i)
                val dayEnd = Formatters.endOfDay(dayStart)
                val ds = paidSales.filter { it.createdAt in dayStart..dayEnd }.sumOf { it.totalAmount }
                val de = periodExpenses.filter { it.createdAt in dayStart..dayEnd }.sumOf { it.amount }
                bars.add(ChartBarPoint(dayFmt.format(Date(dayStart)), ds, de))
            }
        } else {
            val span = ((end - start).coerceAtLeast(1L)) / dayCount
            for (i in 0 until dayCount) {
                val bs = start + span * i
                val be = if (i == dayCount - 1) end else bs + span - 1
                cal.timeInMillis = bs
                val ds = paidSales.filter { it.createdAt in bs..be }.sumOf { it.totalAmount }
                val de = periodExpenses.filter { it.createdAt in bs..be }.sumOf { it.amount }
                bars.add(ChartBarPoint(dayFmt.format(Date(bs)), ds, de))
            }
        }

        DashboardMetrics(
            periodLabel = label,
            revenue = revenue,
            expenses = expensesTotal,
            cashTunaiBalance = cashIn - cashOut,
            nonTunaiBalance = nonCashIn - nonCashOut,
            cashDiff = data.settings.cashReconciledDiff,
            txCount = paidSales.size,
            estimatedGrossProfit = estimatedProfit,
            hasIncompleteCostData = incompleteCost,
            hasAnySaleItems = hasAnyItems,
            chartBars = bars,
            topProducts = topProducts,
            periodSales = periodSales,
            periodExpenses = periodExpenses,
            totalDiscount = totalDiscount,
            totalReceivable = data.totalReceivable,
            receivableCount = data.receivableSales.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    val profitLossReport: StateFlow<ProfitLossReport> = combine(
        coreData, _periodFilter, _customRange, _profitLossMode, _dayTicker
    ) { data, filter, custom, mode, nowMillis ->
        val (start, end, label) = resolvePeriodBounds(filter, custom, nowMillis)
        computeProfitLossReport(
            periodLabel = label,
            mode = mode,
            sales = data.sales,
            saleItems = data.saleItems,
            expenses = data.expenses,
            cashEntries = data.cashEntries,
            coaAccounts = data.coaAccounts,
            startMillis = start,
            endMillis = end
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfitLossReport())

    fun setProfitLossMode(mode: ProfitLossMode) {
        _profitLossMode.value = mode
    }

    fun setPeriodFilter(filter: PeriodFilter) {
        _periodFilter.value = filter
    }

    fun setCustomRange(startMillis: Long, endMillis: Long) {
        _customRange.value = if (startMillis <= endMillis) startMillis to endMillis else endMillis to startMillis
        _periodFilter.value = PeriodFilter.CUSTOM
    }

    // --- Cart Actions ---
    fun addToCart(product: ProductEntity) {
        val current = _cart.value.toMutableMap()
        val existing = current[product.id]
        val nextQty = (existing?.qty ?: 0.0) + 1.0
        if (nextQty > CheckoutQtyInput.MAX_QTY) {
            emitToast("Qty ${product.name} sudah maksimal ${Formatters.formatQty(CheckoutQtyInput.MAX_QTY)} ${product.unit}.")
            return
        }
        val allowNeg = coreData.value.settings.allowNegativeStock
        if (product.trackStock && !allowNeg && nextQty > product.stock + 1e-6) {
            emitToast("Stok ${product.name} tidak mencukupi (sisa ${Formatters.formatQty(product.stock)} ${product.unit}).")
            return
        }
        current[product.id] = CartItem(product = product, qty = Math.round(nextQty * 1000.0) / 1000.0)
        _cart.value = current
    }

    /**
     * Ubah qty keranjang. Mengembalikan true bila qty diterapkan; false bila
     * ditolak (melebihi stok/batas qty) agar UI tidak menampilkan angka
     * ketikan seolah sudah masuk keranjang.
     */
    fun updateCartQty(productId: Long, newQty: Double): Boolean {
        val current = _cart.value.toMutableMap()
        val item = current[productId] ?: return false
        val freshProduct = coreData.value.products.firstOrNull { it.id == productId } ?: item.product
        if (newQty <= 0.0) {
            current.remove(productId)
            _cart.value = current
            return true
        }
        val rounded = Math.round(newQty * 1000.0) / 1000.0
        if (!rounded.isFinite() || rounded > CheckoutQtyInput.MAX_QTY ||
            (freshProduct.sellPrice > 0L &&
                rounded > CheckoutQtyInput.MAX_LINE_SUBTOTAL.toDouble() / freshProduct.sellPrice.toDouble())
        ) {
            emitToast("Qty ${freshProduct.name} terlalu besar. Maksimal ${Formatters.formatQty(CheckoutQtyInput.MAX_QTY)} ${freshProduct.unit} per item.")
            return false
        }
        val allowNeg = coreData.value.settings.allowNegativeStock
        if (freshProduct.trackStock && !allowNeg && rounded > freshProduct.stock + 1e-6) {
            emitToast("Stok ${freshProduct.name} tersisa ${Formatters.formatQty(freshProduct.stock)} ${freshProduct.unit}.")
            return false
        }
        current[productId] = CartItem(product = freshProduct, qty = rounded)
        _cart.value = current
        return true
    }

    fun clearCart() {
        _cart.value = emptyMap()
    }

    // --- Checkout & Receipts ---
    fun checkout(
        payments: List<SalePaymentInput>,
        cashTendered: Long,
        isDp: Boolean,
        note: String,
        appliedDiscount: AppliedDiscount? = null,
        customerName: String? = null,
        customerPhone: String? = null,
        onSuccess: () -> Unit
    ) {
        if (_isCheckingOut.value) return
        val items = _cart.value.values.toList()
        if (items.isEmpty()) {
            emitToast("Keranjang masih kosong.")
            return
        }
        val subtotal = items.sumOf { it.subtotal }
        val discountAmt = appliedDiscount?.let {
            ContactImportUtil.calculateDiscountAmount(subtotal, it.type, it.value)
        } ?: 0L
        val finalTotal = (subtotal - discountAmt).coerceAtLeast(0L)
        try {
            com.tenpos.lite.data.CheckoutValidator.validatePayments(
                payments, cashTendered, finalTotal, isDp
            )
        } catch (e: IllegalArgumentException) {
            emitToast(e.message ?: "Pembayaran tidak valid.")
            return
        }
        if (isDp && customerName.isNullOrBlank()) {
            emitToast("Nama pelanggan wajib diisi untuk DP agar sisa tagihan tercatat.")
            return
        }
        _isCheckingOut.value = true
        viewModelScope.launch {
            try {
                val saleWithItems = repo.completeSale(
                    cartItems = items,
                    payments = payments,
                    cashTendered = cashTendered,
                    isDp = isDp,
                    note = note,
                    appliedDiscount = appliedDiscount?.copy(
                        amount = discountAmt,
                        value = if (appliedDiscount.type == com.tenpos.lite.data.DiscountTypes.FIXED) {
                            appliedDiscount.value.coerceAtMost(subtotal)
                        } else {
                            appliedDiscount.value
                        }
                    ),
                    customerName = customerName,
                    customerPhone = customerPhone
                )
                _cart.value = emptyMap()
                _receiptModal.value = ReceiptModalState(saleWithItems, isCopy = false)
                onSuccess()
            } catch (e: Exception) {
                emitToast(e.message ?: "Gagal menyelesaikan transaksi.")
            } finally {
                _isCheckingOut.value = false
            }
        }
    }

    /** Lunasi sisa DP dari riwayat/detail transaksi. */
    fun settleSale(
        saleId: Long,
        payments: List<SalePaymentInput>,
        cashTendered: Long,
        onSuccess: () -> Unit = {}
    ) {
        if (_isCheckingOut.value) return
        _isCheckingOut.value = true
        viewModelScope.launch {
            try {
                val settled = repo.settleSale(saleId, payments, cashTendered)
                _receiptModal.value = ReceiptModalState(settled, isCopy = true)
                emitToast("Sisa DP ${settled.sale.invoiceNumber} berhasil dilunasi.")
                onSuccess()
            } catch (e: Exception) {
                emitToast(e.message ?: "Gagal melunasi sisa DP.")
            } finally {
                _isCheckingOut.value = false
            }
        }
    }

    fun openReprintReceipt(saleId: Long) {
        viewModelScope.launch {
            val detail = repo.getSaleWithItems(saleId)
            if (detail != null) {
                _receiptModal.value = ReceiptModalState(detail, isCopy = true)
            }
        }
    }

    fun dismissReceiptModal() {
        _receiptModal.value = null
    }

    fun voidSale(saleId: Long, reason: String, approvedBy: String = "Owner") {
        if (reason.trim().isEmpty()) {
            emitToast("Alasan pembatalan wajib diisi.")
            return
        }
        viewModelScope.launch {
            try {
                repo.voidSale(saleId, reason, approvedBy = approvedBy)
                emitToast("Transaksi berhasil dibatalkan ($approvedBy) dan stok dikembalikan.")
            } catch (e: Exception) {
                emitToast(e.message ?: "Gagal membatalkan transaksi.")
            }
        }
    }

    fun voidSaleWithOwnerPin(saleId: Long, ownerPin: String, reason: String): Boolean {
        val (hash, salt) = ownerHashSalt()
        if (!verifyWithLimiter("owner", ownerPin, hash, salt)) {
            return false
        }
        if (reason.trim().isEmpty()) {
            emitToast("Alasan pembatalan wajib diisi.")
            return false
        }
        voidSale(saleId, reason, approvedBy = "Owner")
        return true
    }

    // --- Products & Categories ---
    fun saveCategory(name: String, existingId: Long = 0L) {
        if (name.trim().isEmpty()) {
            emitToast("Nama kategori wajib diisi.")
            return
        }
        viewModelScope.launch {
            repo.saveCategory(name, existingId)
            emitToast("Kategori disimpan.")
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            val deleted = repo.deleteCategory(category)
            if (deleted) emitToast("Kategori dihapus.")
            else emitToast("Kategori masih dipakai produk, tidak bisa dihapus.")
        }
    }

    fun saveProduct(product: ProductEntity, isNew: Boolean, onDone: () -> Unit = {}) {
        saveProduct(product, isNew, imageUri = null, removeImage = false, context = null, onDone = onDone)
    }

    /**
     * Simpan produk beserta gambar pilihan pengguna. Gambar disalin terkompresi
     * ke penyimpanan internal (maks 512px, JPEG kualitas 75, target
     * <=150 KB per gambar) agar tetap tampil offline, hemat ruang, dan ikut
     * backup; file lama yang diganti/dihapus dibersihkan.
     */
    fun saveProduct(
        product: ProductEntity,
        isNew: Boolean,
        imageUri: Uri?,
        removeImage: Boolean,
        context: Context?,
        onDone: () -> Unit = {}
    ) {
        if (product.name.trim().isEmpty()) {
            emitToast("Nama produk wajib diisi.")
            return
        }
        if (product.sellPrice <= 0L) {
            emitToast("Harga jual harus lebih dari Rp0.")
            return
        }
        viewModelScope.launch {
            try {
                val previous = coreData.value.products.firstOrNull { it.id == product.id }
                var imageKey = product.imageKey
                if (removeImage) {
                    imageKey = ""
                }
                if (imageUri != null && context != null) {
                    val savedPath = withContext(Dispatchers.IO) {
                        ImageUtil.compressAndSaveImage(
                            context = context.applicationContext,
                            sourceUri = imageUri,
                            subFolder = "product_images",
                            maxDimension = 512,
                            quality = 75,
                            maxBytes = 150_000
                        )
                    }
                    imageKey = savedPath
                        ?: throw IllegalStateException("Gambar produk tidak bisa dibaca. Coba gambar lain.")
                }
                repo.saveProduct(product.copy(imageKey = imageKey), isNew)
                val oldPath = previous?.imageKey.orEmpty()
                if (oldPath.startsWith("/") && oldPath != imageKey) {
                    withContext(Dispatchers.IO) {
                        runCatching { java.io.File(oldPath).delete() }
                    }
                }
                emitToast(if (isNew) "Produk ditambahkan." else "Produk diperbarui.")
                onDone()
            } catch (e: Exception) {
                emitToast(e.message ?: "Gagal menyimpan produk.")
            }
        }
    }

    // --- Satuan produk ---
    fun addProductUnit(name: String, allowsDecimal: Boolean, onDone: (String?) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val unit = repo.addProductUnit(name, allowsDecimal)
                emitToast("Satuan '${unit.name}' ditambahkan.")
                onDone(unit.name)
            } catch (e: Exception) {
                emitToast(e.message ?: "Gagal menambah satuan.")
                onDone(null)
            }
        }
    }

    fun deleteProductUnit(unit: ProductUnitEntity) {
        viewModelScope.launch {
            try {
                repo.deleteProductUnit(unit)
                emitToast("Satuan '${unit.name}' dihapus.")
            } catch (e: Exception) {
                emitToast(e.message ?: "Gagal menghapus satuan.")
            }
        }
    }

    fun deleteOrDeactivateProduct(product: ProductEntity) {
        viewModelScope.launch {
            val deleted = repo.deleteOrDeactivateProduct(product)
            if (deleted && product.imageKey.startsWith("/")) {
                withContext(Dispatchers.IO) {
                    runCatching { java.io.File(product.imageKey).delete() }
                }
            }
            if (deleted) {
                emitToast("Produk dihapus permanen.")
            } else {
                emitToast("Produk pernah terjual, jadi dinonaktifkan (tidak dihapus permanen).")
            }
        }
    }

    fun toggleProductActive(product: ProductEntity) {
        viewModelScope.launch {
            repo.toggleProductActive(product)
            emitToast(if (product.isActive) "${product.name} dinonaktifkan." else "${product.name} diaktifkan kembali.")
        }
    }

    fun adjustStock(productId: Long, newStock: Double, reason: String) {
        if (reason.trim().isEmpty()) {
            emitToast("Alasan koreksi stok wajib diisi.")
            return
        }
        viewModelScope.launch {
            try {
                repo.adjustStock(productId, newStock, reason)
                emitToast("Stok berhasil dikoreksi dan tercatat.")
            } catch (e: Exception) {
                emitToast(e.message ?: "Gagal koreksi stok.")
            }
        }
    }

    // --- Finance & Smart Receipt Scanner ---
    fun addExpenseCategory(name: String) {
        if (name.trim().isEmpty()) return
        viewModelScope.launch {
            repo.saveExpenseCategory(name)
            emitToast("Kategori pengeluaran ditambahkan.")
        }
    }

    fun recordExpense(
        amount: Long,
        categoryId: Long,
        categoryName: String,
        channel: String,
        merchantName: String,
        note: String,
        receiptImagePath: String? = null,
        rawOcrText: String? = null,
        itemsJson: String? = null,
        onDone: () -> Unit = {}
    ) {
        if (amount <= 0L) {
            emitToast("Nominal pengeluaran harus lebih dari Rp0.")
            return
        }
        viewModelScope.launch {
            repo.recordExpense(amount, categoryId, categoryName, channel, merchantName, note, receiptImagePath, rawOcrText, itemsJson)
            clearScannerState()
            emitToast("Pengeluaran dicatat.")
            onDone()
        }
    }

    fun updateExpense(expense: ExpenseEntity, onDone: () -> Unit = {}) {
        if (expense.amount <= 0L) {
            emitToast("Nominal pengeluaran harus lebih dari Rp0.")
            return
        }
        viewModelScope.launch {
            repo.updateExpense(expense)
            emitToast("Pengeluaran berhasil diperbarui.")
            onDone()
        }
    }

    fun deleteExpense(expenseId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteExpense(expenseId)
            emitToast("Pengeluaran berhasil dihapus.")
            onDone()
        }
    }

    fun recordOtherIncome(amount: Long, channel: String, description: String) {
        if (amount <= 0L) {
            emitToast("Nominal harus lebih dari Rp0.")
            return
        }
        viewModelScope.launch {
            repo.recordOtherIncome(amount, channel, description)
            emitToast("Pemasukan lain dicatat.")
        }
    }

    fun recordCapitalIn(amount: Long, channel: String, description: String) {
        if (amount <= 0L) return
        viewModelScope.launch {
            repo.recordCapitalIn(amount, channel, description)
            emitToast("Modal masuk dicatat.")
        }
    }

    fun recordOwnerDraw(amount: Long, channel: String, description: String) {
        if (amount <= 0L) return
        viewModelScope.launch {
            repo.recordOwnerDraw(amount, channel, description)
            emitToast("Pengambilan pribadi dicatat.")
        }
    }

    fun recordTransfer(fromChannel: String, amount: Long, note: String) {
        if (amount <= 0L) return
        viewModelScope.launch {
            repo.recordTransferBetweenChannels(fromChannel, amount, note)
            emitToast("Transfer antar kas dicatat.")
        }
    }

    fun processReceiptImage(context: Context, imageUri: Uri) {
        viewModelScope.launch {
            _scannerState.value = ScannerUiState(isScanning = true, ocrNotice = "Menegakkan orientasi foto & membaca teks nota secara offline...")
            val compressedPath = ImageUtil.compressAndSaveImage(context, imageUri, "receipts", maxDimension = 1280, quality = 78)
            val ocrResult = if (compressedPath != null) {
                ReceiptParser.recognizeTextFromFile(compressedPath)
            } else {
                ReceiptParser.recognizeTextOnDevice(context, imageUri)
            }
            _scannerState.value = buildScannerStateFromOcr(compressedPath, ocrResult)
        }
    }

    fun rotateReceiptImageAndRescan(context: Context) {
        val currentPath = _scannerState.value.imagePath ?: return
        viewModelScope.launch {
            _scannerState.value = _scannerState.value.copy(
                isScanning = true,
                ocrNotice = "Memutar foto 90° & membaca ulang nota..."
            )
            val rotatedPath = ImageUtil.rotateSavedImage90(context, currentPath)
            if (rotatedPath == null) {
                _scannerState.value = _scannerState.value.copy(
                    isScanning = false,
                    ocrNotice = "Gagal memutar foto nota. Silakan coba lagi."
                )
                return@launch
            }
            val ocrResult = ReceiptParser.recognizeTextFromFile(rotatedPath)
            _scannerState.value = buildScannerStateFromOcr(rotatedPath, ocrResult)
        }
    }

    private fun buildScannerStateFromOcr(
        imagePath: String?,
        ocrResult: Result<String>
    ): ScannerUiState {
        return ocrResult.fold(
            onSuccess = { text ->
                if (text.isBlank()) {
                    ScannerUiState(
                        isScanning = false,
                        imagePath = imagePath,
                        rawText = "",
                        parsedResult = null,
                        ocrNotice = "Teks tidak terbaca otomatis. Anda dapat memutar foto 90°, menempel teks nota, atau mengisi nominal manual."
                    )
                } else {
                    val parsed = ReceiptParser.parseReceiptText(text)
                    val notice = when {
                        parsed.items.isNotEmpty() ->
                            "Terdeteksi ${parsed.items.size} item belanja & ${parsed.candidates.size} kandidat total. Periksa dan sesuaikan di bawah."
                        parsed.candidates.size > 1 ->
                            "Ditemukan ${parsed.candidates.size} kandidat nominal. Belum ada item terdeteksi — Anda dapat memutar foto 90° atau tambah item manual."
                        parsed.primaryAmount != null ->
                            "Nominal terdeteksi otomatis. Belum ada rincian item — Anda dapat menambah item manual."
                        else ->
                            "Teks terbaca, tetapi total nominal belum pasti. Mohon isi manual atau tambah item."
                    }
                    ScannerUiState(
                        isScanning = false,
                        imagePath = imagePath,
                        rawText = text,
                        parsedResult = parsed,
                        ocrNotice = notice
                    )
                }
            },
            onFailure = {
                ScannerUiState(
                    isScanning = false,
                    imagePath = imagePath,
                    rawText = "",
                    parsedResult = null,
                    ocrNotice = "Pembacaan otomatis tidak tersedia di perangkat ini. Foto nota tetap tersimpan — silakan tempel teks nota atau isi nominal manual."
                )
            }
        )
    }

    fun parseManualReceiptText(text: String) {
        val parsed = ReceiptParser.parseReceiptText(text)
        val notice = when {
            parsed.items.isNotEmpty() ->
                "Terdeteksi ${parsed.items.size} item belanja dari teks nota."
            parsed.candidates.isNotEmpty() ->
                "Ditemukan ${parsed.candidates.size} kandidat nominal dari teks (belum ada baris item)."
            else ->
                "Tidak ada item atau nominal terdeteksi dari teks tersebut."
        }
        _scannerState.value = _scannerState.value.copy(
            rawText = text,
            parsedResult = parsed,
            ocrNotice = notice
        )
    }

    fun clearScannerState() {
        _scannerState.value = ScannerUiState()
    }

    // --- Store Settings & PIN ---
    fun updateSettings(settings: StoreSettingsEntity) {
        viewModelScope.launch {
            val current = repo.getStoreSettings() ?: settingsNow() ?: settings
            repo.updateStoreSettings(
                settings.copy(
                    pinHash = current.pinHash,
                    pinSalt = current.pinSalt,
                    ownerPinHash = current.ownerPinHash,
                    ownerPinSalt = current.ownerPinSalt,
                    cashierPinHash = current.cashierPinHash,
                    cashierPinSalt = current.cashierPinSalt,
                    onboardingCompleted = current.onboardingCompleted,
                    pinChangeRequired = current.pinChangeRequired,
                    ownerPinFailedAttempts = current.ownerPinFailedAttempts,
                    ownerPinLockedUntilMs = current.ownerPinLockedUntilMs,
                    cashierPinFailedAttempts = current.cashierPinFailedAttempts,
                    cashierPinLockedUntilMs = current.cashierPinLockedUntilMs,
                    accountMode = current.accountMode,
                    termsVersion = current.termsVersion,
                    privacyVersion = current.privacyVersion,
                    legalConsentAcceptedAtMs = current.legalConsentAcceptedAtMs,
                    bugReportsEnabled = current.bugReportsEnabled
                )
            )
            emitToast("Pengaturan toko disimpan.")
        }
    }

    fun saveQrisImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = ImageUtil.compressAndSaveImage(context, uri, "qris", maxDimension = 900, quality = 85)
            if (savedPath != null) {
                repo.getStoreSettings()?.let { repo.updateStoreSettings(it.copy(qrisImagePath = savedPath)) }
                emitToast("Gambar QRIS statis diperbarui.")
            } else {
                emitToast("Gagal menyimpan gambar QRIS.")
            }
        }
    }

    fun saveStoreLogo(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = ImageUtil.compressAndSaveImage(context, uri, "store_logo", maxDimension = 512, quality = 85)
            if (savedPath != null) {
                repo.getStoreSettings()?.let {
                    repo.updateStoreSettings(
                        it.copy(storeLogoPath = savedPath, showLogoOnReceipt = true)
                    )
                }
                emitToast("Logo usaha berhasil disimpan.")
            } else {
                emitToast("Gagal menyimpan logo usaha.")
            }
        }
    }

    fun removeStoreLogo() {
        viewModelScope.launch {
            val oldPath = settingsNow()?.storeLogoPath
            repo.getStoreSettings()?.let {
                repo.updateStoreSettings(it.copy(storeLogoPath = null))
            }
            if (!oldPath.isNullOrBlank()) {
                withContext(Dispatchers.IO) {
                    try {
                        java.io.File(oldPath).delete()
                    } catch (_: Exception) {
                    }
                }
            }
            emitToast("Logo usaha dihapus.")
        }
    }

    // --- Bluetooth ESC/POS & Smart Printing ---
    fun connectPrinter(context: Context, device: PairedPrinterDevice) {
        viewModelScope.launch {
            val result = BluetoothPrinterManager.connect(context, device)
            result.onSuccess {
                repo.getStoreSettings()?.let {
                    repo.updateStoreSettings(
                        it.copy(
                            printMethod = PrintMethods.BLUETOOTH,
                            lastPrinterName = device.name,
                            lastPrinterAddress = device.address
                        )
                    )
                }
                emitToast("Terhubung ke printer ${device.name}.")
            }.onFailure { err ->
                emitToast(err.message ?: "Gagal menghubungkan ke printer ${device.name}.")
            }
        }
    }

    fun disconnectPrinter() {
        BluetoothPrinterManager.disconnect()
        emitToast("Koneksi printer Bluetooth diputuskan.")
    }

    fun printReceiptSmart(
        context: Context,
        saleWithItems: SaleWithItems,
        isCopy: Boolean,
        settingsOverride: StoreSettingsEntity? = null
    ) {
        val settings = settingsOverride ?: settingsNow() ?: coreData.value.settings
        when (settings.printMethod) {
            PrintMethods.BLUETOOTH -> {
                viewModelScope.launch {
                    val escPos = withContext(Dispatchers.Default) {
                        EscPosUtil.buildReceiptBuffer(saleWithItems, settings, isCopy)
                    }
                    val res = BluetoothPrinterManager.sendEscPosChunked(
                        context = context,
                        escPosBytes = escPos,
                        fallbackAddress = settings.lastPrinterAddress,
                        fallbackName = settings.lastPrinterName
                    )
                    res.onSuccess {
                        emitToast("Struk dikirim ke ${BluetoothPrinterManager.connectionState.value.printerName ?: "printer Bluetooth"}.")
                    }.onFailure { err ->
                        emitToast("Transaksi tetap tersimpan. Gagal cetak Bluetooth: ${err.message ?: "printer tidak terhubung"}. Gunakan 'Cetak Sistem' di bawah.")
                    }
                }
            }

            PrintMethods.RAWBT -> {
                val escPos = EscPosUtil.buildReceiptBuffer(saleWithItems, settings, isCopy)
                BluetoothPrinterManager.printViaRawBt(context, escPos) { msg ->
                    emitToast(msg)
                }
            }

            else -> {
                PrintExportUtil.printThermalReceipt(context, saleWithItems, settings, isCopy)
            }
        }
    }

    fun printTestReceiptSmart(context: Context, settingsOverride: StoreSettingsEntity? = null) {
        val settings = settingsOverride ?: settingsNow() ?: coreData.value.settings
        when (settings.printMethod) {
            PrintMethods.BLUETOOTH -> {
                viewModelScope.launch {
                    val escPos = withContext(Dispatchers.Default) {
                        EscPosUtil.buildTestReceiptBuffer(settings)
                    }
                    val res = BluetoothPrinterManager.sendEscPosChunked(
                        context = context,
                        escPosBytes = escPos,
                        fallbackAddress = settings.lastPrinterAddress,
                        fallbackName = settings.lastPrinterName
                    )
                    res.onSuccess {
                        emitToast("Tes cetak terkirim ke printer Bluetooth.")
                    }.onFailure { err ->
                        emitToast("Gagal tes cetak Bluetooth: ${err.message ?: "belum terhubung"}.")
                    }
                }
            }

            PrintMethods.RAWBT -> {
                val escPos = EscPosUtil.buildTestReceiptBuffer(settings)
                BluetoothPrinterManager.printViaRawBt(context, escPos) { msg ->
                    emitToast(msg)
                }
            }

            else -> {
                PrintExportUtil.printTestReceipt(context, settings)
            }
        }
    }

    fun updateCashDiff(diff: Long) {
        viewModelScope.launch {
            repo.getStoreSettings()?.let { repo.updateStoreSettings(it.copy(cashReconciledDiff = diff)) }
            emitToast("Selisih kas diperbarui.")
        }
    }

    // --- Promos CRUD ---
    fun savePromo(promo: PromoEntity) {
        if (promo.name.trim().isEmpty()) {
            emitToast("Nama promo wajib diisi.")
            return
        }
        if (promo.discountValue <= 0L) {
            emitToast("Nilai diskon harus lebih dari 0.")
            return
        }
        viewModelScope.launch {
            repo.savePromo(
                promo.copy(
                    name = promo.name.trim(),
                    code = promo.code.trim().uppercase()
                )
            )
            emitToast(if (promo.id == 0L) "Promo ditambahkan." else "Promo diperbarui.")
        }
    }

    fun togglePromoActive(promo: PromoEntity) {
        viewModelScope.launch {
            repo.togglePromoActive(promo)
            emitToast(if (promo.isActive) "Promo '${promo.name}' dinonaktifkan." else "Promo '${promo.name}' diaktifkan.")
        }
    }

    fun deletePromo(promo: PromoEntity) {
        viewModelScope.launch {
            repo.deletePromo(promo)
            emitToast("Promo '${promo.name}' dihapus.")
        }
    }

    // --- Chart of Accounts (COA) CRUD ---
    fun saveCoaAccount(account: CoaAccountEntity) {
        val cleanCode = account.code.trim().uppercase(Locale.ROOT)
        val cleanName = account.name.trim()
        if (cleanCode.isEmpty()) {
            emitToast("Kode pos biaya wajib diisi.")
            return
        }
        if (cleanName.isEmpty()) {
            emitToast("Nama pos biaya wajib diisi.")
            return
        }
        val duplicate = coreData.value.coaAccounts.any {
            it.id != account.id && it.code.equals(cleanCode, ignoreCase = true)
        }
        if (duplicate) {
            emitToast("Kode pos '$cleanCode' sudah digunakan.")
            return
        }
        viewModelScope.launch {
            repo.saveCoaAccount(account.copy(code = cleanCode, name = cleanName))
            emitToast(if (account.id == 0L) "Pos biaya '$cleanCode' ditambahkan." else "Pos biaya '$cleanCode' diperbarui.")
        }
    }

    fun toggleCoaActive(account: CoaAccountEntity) {
        viewModelScope.launch {
            repo.toggleCoaActive(account)
            emitToast(
                if (account.isActive) "Akun '${account.code}' dinonaktifkan."
                else "Akun '${account.code}' diaktifkan kembali."
            )
        }
    }

    // --- Customers CRUD & Import ---
    fun saveCustomer(customer: CustomerEntity, onSaved: (CustomerEntity) -> Unit = {}) {
        val normalized = ContactImportUtil.normalizeWaPhone(customer.phone)
        if (customer.name.trim().isEmpty()) {
            emitToast("Nama pelanggan wajib diisi.")
            return
        }
        if (normalized.length < 8) {
            emitToast("Nomor WA tidak valid.")
            return
        }
        viewModelScope.launch {
            val saved = repo.saveCustomer(customer.copy(name = customer.name.trim(), phone = normalized))
            emitToast(if (customer.id == 0L) "Pelanggan '${saved.name}' disimpan." else "Data pelanggan diperbarui.")
            onSaved(saved)
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repo.deleteCustomer(customer)
            emitToast("Pelanggan '${customer.name}' dihapus.")
        }
    }

    fun importCustomersFromFile(context: Context, uri: Uri, displayName: String?) {
        viewModelScope.launch {
            try {
                val parsed = withContext(Dispatchers.IO) {
                    ContactImportUtil.parseContactsFile(context, uri, displayName)
                }
                if (parsed.isEmpty()) {
                    emitToast("Tidak ada kontak valid ditemukan di file tersebut.")
                    return@launch
                }
                val (added, skipped) = repo.importCustomersBulk(parsed)
                val msg = if (skipped > 0) {
                    "$added kontak berhasil diimpor ($skipped dilewati/duplikat)."
                } else {
                    "$added kontak berhasil diimpor."
                }
                emitToast(msg)
            } catch (e: Exception) {
                emitToast("Gagal membaca file kontak: ${e.message}")
            }
        }
    }

    private fun limiterFor(scope: String): PinAttemptLimiter =
        pinLimiters.getOrPut(scope) {
            PinAttemptLimiter().also { limiter ->
                val settings = settingsNow()
                if (settings != null) {
                    if (scope == "kasir") {
                        limiter.restore(settings.cashierPinFailedAttempts, settings.cashierPinLockedUntilMs)
                    } else {
                        limiter.restore(settings.ownerPinFailedAttempts, settings.ownerPinLockedUntilMs)
                    }
                }
            }
        }

    private fun persistLimiter(scope: String, limiter: PinAttemptLimiter) {
        // Update terarah per kolom lockout. Menulis ulang seluruh baris dari
        // snapshot bisa menghapus PIN/onboarding bila snapshot-nya basi.
        val attempts = limiter.failedAttempts()
        val lockedUntil = limiter.lockedUntilMillis()
        viewModelScope.launch {
            if (scope == "kasir") {
                repo.updateCashierPinLockout(attempts, lockedUntil)
            } else {
                repo.updateOwnerPinLockout(attempts, lockedUntil)
            }
        }
    }

    private fun verifyWithLimiter(scope: String, pin: String, hash: String?, salt: String?): Boolean {
        val limiter = limiterFor(scope)
        val remaining = limiter.remainingLockMillis()
        if (remaining > 0L) {
            val seconds = (remaining + 999L) / 1000L
            val message = "Terlalu banyak PIN salah. Coba lagi dalam $seconds detik."
            _lastPinError.value = message
            emitToast(message)
            return false
        }
        val ok = CryptoUtil.verifyPinStrict(pin, hash, salt)
        if (ok) {
            limiter.recordSuccess()
            persistLimiter(scope, limiter)
            _lastPinError.value = null
            upgradePinHashIfNeeded(pin, hash, salt)
        } else {
            val lockMillis = limiter.recordFailure()
            persistLimiter(scope, limiter)
            _lastPinError.value = if (lockMillis > 0L) {
                "Terlalu banyak PIN salah. Coba lagi dalam ${lockMillis / 1000L} detik."
            } else {
                "PIN salah. Sisa percobaan: ${limiter.failuresLeft()}."
            }
        }
        return ok
    }

    /** Hash format lama di-upgrade ke PBKDF2 setelah PIN terbukti benar. */
    private fun upgradePinHashIfNeeded(pin: String, hash: String?, salt: String?) {
        if (!CryptoUtil.pinHashNeedsUpgrade(hash) || salt.isNullOrBlank()) return
        viewModelScope.launch {
            val settings = repo.getStoreSettings() ?: return@launch
            val newSalt = CryptoUtil.generateSaltHex()
            val newHash = CryptoUtil.hashPin(pin, newSalt)
            val updated = when {
                hash == settings.ownerPinHash || hash == settings.pinHash -> settings.copy(
                    ownerPinHash = newHash,
                    ownerPinSalt = newSalt,
                    pinHash = newHash,
                    pinSalt = newSalt
                )
                hash == settings.cashierPinHash -> settings.copy(
                    cashierPinHash = newHash,
                    cashierPinSalt = newSalt
                )
                else -> return@launch
            }
            repo.updateStoreSettings(updated)
        }
    }

    private fun ownerHashSalt(): Pair<String?, String?> {
        val s = settingsNow() ?: StoreSettingsEntity()
        return (s.ownerPinHash?.takeIf { it.isNotBlank() } ?: s.pinHash) to
            (s.ownerPinSalt?.takeIf { it.isNotBlank() } ?: s.pinSalt)
    }

    fun verifyOwnerPin(pin: String): Boolean {
        val (hash, salt) = ownerHashSalt()
        return verifyWithLimiter("owner", pin, hash, salt)
    }

    fun verifyCashierPin(pin: String): Boolean {
        val s = settingsNow() ?: StoreSettingsEntity()
        return verifyWithLimiter("kasir", pin, s.cashierPinHash, s.cashierPinSalt)
    }

    fun loginAsOwner(pin: String): Boolean {
        val (hash, salt) = ownerHashSalt()
        val ok = verifyWithLimiter("owner", pin, hash, salt)
        if (ok) {
            _currentUserRole.value = UserRoles.OWNER
            _isPinUnlocked.value = true
            emitToast("Masuk sebagai Owner.")
        }
        return ok
    }

    fun loginAsKasir(pin: String): Boolean {
        val ok = verifyCashierPin(pin)
        if (ok) {
            _currentUserRole.value = UserRoles.KASIR
            _isPinUnlocked.value = false
            emitToast("Masuk sebagai Kasir.")
        }
        return ok
    }

    fun elevateToOwner(pin: String): Boolean {
        val (hash, salt) = ownerHashSalt()
        val ok = verifyWithLimiter("owner", pin, hash, salt)
        if (ok) {
            _currentUserRole.value = UserRoles.OWNER
            _isPinUnlocked.value = true
            emitToast("Akses Owner dibuka.")
        }
        return ok
    }

    fun logoutOrLockAccount() {
        _currentUserRole.value = null
        _isPinUnlocked.value = false
        _cart.value = emptyMap()
    }

    fun updateOwnerPin(newPin: String): Boolean {
        PinPolicy.validateNewPin(newPin, "PIN Owner")?.let {
            emitToast(it)
            return false
        }
        val s = settingsNow()
        if (s != null && CryptoUtil.verifyPinStrict(newPin, s.cashierPinHash, s.cashierPinSalt)) {
            emitToast("PIN Owner tidak boleh sama dengan PIN Kasir.")
            return false
        }
        viewModelScope.launch {
            val current = repo.getStoreSettings() ?: return@launch
            val salt = CryptoUtil.generateSaltHex()
            val hash = CryptoUtil.hashPin(newPin, salt)
            repo.updateStoreSettings(
                current.copy(
                    ownerPinHash = hash,
                    ownerPinSalt = salt,
                    pinHash = hash,
                    pinSalt = salt
                )
            )
            _isPinUnlocked.value = true
            emitToast("PIN Owner berhasil diperbarui.")
        }
        return true
    }

    /** Buat/ganti PIN Kasir; sekaligus beralih ke mode tim. */
    fun updateCashierPin(newPin: String): Boolean {
        PinPolicy.validateNewPin(newPin, "PIN Kasir")?.let {
            emitToast(it)
            return false
        }
        val (ownerHash, ownerSalt) = ownerHashSalt()
        if (CryptoUtil.verifyPinStrict(newPin, ownerHash, ownerSalt)) {
            emitToast("PIN Kasir tidak boleh sama dengan PIN Owner.")
            return false
        }
        viewModelScope.launch {
            val current = repo.getStoreSettings() ?: return@launch
            val salt = CryptoUtil.generateSaltHex()
            val hash = CryptoUtil.hashPin(newPin, salt)
            repo.updateStoreSettings(
                current.copy(
                    cashierPinHash = hash,
                    cashierPinSalt = salt,
                    accountMode = AccountModes.TIM
                )
            )
            emitToast("PIN Kasir berhasil diperbarui. Mode tim aktif.")
        }
        return true
    }

    /** Nonaktifkan PIN Kasir dan kembali ke mode solo (1 orang). */
    fun removeCashierPin() {
        viewModelScope.launch {
            val current = repo.getStoreSettings() ?: return@launch
            repo.updateStoreSettings(
                current.copy(
                    cashierPinHash = null,
                    cashierPinSalt = null,
                    cashierPinFailedAttempts = 0,
                    cashierPinLockedUntilMs = 0L,
                    accountMode = AccountModes.SOLO
                )
            )
            emitToast("PIN Kasir dinonaktifkan. Mode solo aktif.")
        }
    }

    fun setRequirePinLoginOnLaunch(enabled: Boolean) {
        viewModelScope.launch {
            repo.getStoreSettings()?.let {
                repo.updateStoreSettings(it.copy(requirePinLoginOnLaunch = enabled))
            }
            emitToast(
                if (enabled) "Login PIN saat buka aplikasi diaktifkan."
                else "Login PIN saat buka aplikasi dinonaktifkan."
            )
        }
    }

    fun isPinEnabled(): Boolean {
        val s = settingsNow() ?: coreData.value.settings
        return s.requirePinLoginOnLaunch ||
            !s.ownerPinHash.isNullOrBlank() ||
            !s.pinHash.isNullOrBlank()
    }

    fun setPin(newPin: String) {
        updateOwnerPin(newPin)
    }

    fun removePin() {
        viewModelScope.launch {
            repo.getStoreSettings()?.let {
                repo.updateStoreSettings(it.copy(requirePinLoginOnLaunch = false))
            }
            _isPinUnlocked.value = true
            emitToast("Login PIN otomatis dinonaktifkan.")
        }
    }

    fun verifyPinAndUnlock(pin: String): Boolean = elevateToOwner(pin)

    fun verifyPinForAction(pin: String): Boolean = verifyOwnerPin(pin)

    fun lockSession() {
        logoutOrLockAccount()
    }

    // --- Onboarding & ganti PIN wajib ---
    /**
     * [cashierPin] null/kosong = mode solo (dijalankan 1 orang, kasir tidak
     * wajib dibuat). Terisi = mode tim Owner + Kasir.
     */
    fun completeOnboarding(
        storeName: String,
        storeAddress: String,
        storePhone: String,
        ownerPin: String,
        cashierPin: String?,
        useSampleData: Boolean
    ): Boolean {
        if (storeName.trim().isEmpty()) {
            emitToast("Nama usaha wajib diisi.")
            return false
        }
        val cashier = cashierPin?.takeIf { it.isNotBlank() }
        val pinError = if (cashier == null) {
            PinPolicy.validateNewPin(ownerPin, "PIN Owner")
        } else {
            PinPolicy.validatePinPair(ownerPin, cashier)
        }
        pinError?.let {
            emitToast(it)
            return false
        }
        viewModelScope.launch {
            try {
                val base = repo.getStoreSettings() ?: StoreSettingsEntity()
                val ownerSalt = CryptoUtil.generateSaltHex()
                val ownerHash = CryptoUtil.hashPin(ownerPin, ownerSalt)
                val cashierSalt = cashier?.let { CryptoUtil.generateSaltHex() }
                val cashierHash = cashier?.let { CryptoUtil.hashPin(it, cashierSalt!!) }
                repo.updateStoreSettings(
                    base.copy(
                        storeName = storeName.trim(),
                        storeAddress = storeAddress.trim(),
                        storePhone = storePhone.trim(),
                        bankName = "",
                        bankAccountNumber = "",
                        bankAccountHolder = "",
                        qrisImagePath = null,
                        ownerPinHash = ownerHash,
                        ownerPinSalt = ownerSalt,
                        pinHash = ownerHash,
                        pinSalt = ownerSalt,
                        cashierPinHash = cashierHash,
                        cashierPinSalt = cashierSalt,
                        accountMode = if (cashier == null) AccountModes.SOLO else AccountModes.TIM,
                        requirePinLoginOnLaunch = true,
                        onboardingCompleted = true,
                        pinChangeRequired = false,
                        termsVersion = LegalDocuments.TERMS_VERSION,
                        privacyVersion = LegalDocuments.PRIVACY_VERSION,
                        legalConsentAcceptedAtMs = System.currentTimeMillis(),
                        bugReportsEnabled = true
                    )
                )
                if (useSampleData) {
                    runCatching { repo.loadSampleData() }
                }
                _currentUserRole.value = UserRoles.OWNER
                _isPinUnlocked.value = true
                emitToast("Selamat datang di TenPOS Lite.")
            } catch (e: Exception) {
                emitToast(e.message ?: "Gagal menyimpan pengaturan awal.")
            }
        }
        return true
    }

    /**
     * Buat/ganti PIN wajib: instalasi lama setelah upgrade, atau setelah
     * restore backup polos yang memang tidak membawa PIN.
     * [cashierPin] null/kosong = mode solo. Settings lain (nama usaha,
     * bank, QRIS, printer) dipertahankan dari database.
     */
    fun completeRequiredPinChange(ownerPin: String, cashierPin: String?): Boolean {
        val cashier = cashierPin?.takeIf { it.isNotBlank() }
        val pinError = if (cashier == null) {
            PinPolicy.validateNewPin(ownerPin, "PIN Owner")
        } else {
            PinPolicy.validatePinPair(ownerPin, cashier)
        }
        pinError?.let {
            emitToast(it)
            return false
        }
        viewModelScope.launch {
            try {
                val base = repo.getStoreSettings() ?: StoreSettingsEntity()
                val ownerSalt = CryptoUtil.generateSaltHex()
                val ownerHash = CryptoUtil.hashPin(ownerPin, ownerSalt)
                val cashierSalt = cashier?.let { CryptoUtil.generateSaltHex() }
                val cashierHash = cashier?.let { CryptoUtil.hashPin(it, cashierSalt!!) }
                repo.updateStoreSettings(
                    base.copy(
                        ownerPinHash = ownerHash,
                        ownerPinSalt = ownerSalt,
                        pinHash = ownerHash,
                        pinSalt = ownerSalt,
                        cashierPinHash = cashierHash,
                        cashierPinSalt = cashierSalt,
                        accountMode = if (cashier == null) AccountModes.SOLO else AccountModes.TIM,
                        onboardingCompleted = true,
                        pinChangeRequired = false
                    )
                )
                _currentUserRole.value = UserRoles.OWNER
                _isPinUnlocked.value = true
                emitToast("PIN berhasil dibuat. Selamat bekerja.")
            } catch (e: Exception) {
                emitToast(e.message ?: "Gagal membuat PIN.")
            }
        }
        return true
    }


    fun setBugReportsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = repo.getStoreSettings() ?: return@launch
            val now = System.currentTimeMillis()
            repo.updateStoreSettings(
                current.copy(
                    bugReportsEnabled = enabled,
                    // Menyalakan dari halaman Tentang pada instalasi lama
                    // sekaligus mencatat persetujuan dokumen versi saat ini.
                    termsVersion = if (enabled) LegalDocuments.TERMS_VERSION else current.termsVersion,
                    privacyVersion = if (enabled) LegalDocuments.PRIVACY_VERSION else current.privacyVersion,
                    legalConsentAcceptedAtMs = if (enabled && current.legalConsentAcceptedAtMs == 0L) {
                        now
                    } else {
                        current.legalConsentAcceptedAtMs
                    }
                )
            )
            emitToast(
                if (enabled) "Laporan bug anonim diaktifkan."
                else "Pengiriman laporan bug berikutnya dimatikan."
            )
        }
    }

    fun acceptCurrentLegalDocuments() {
        viewModelScope.launch {
            val current = repo.getStoreSettings() ?: return@launch
            repo.updateStoreSettings(
                current.copy(
                    termsVersion = LegalDocuments.TERMS_VERSION,
                    privacyVersion = LegalDocuments.PRIVACY_VERSION,
                    legalConsentAcceptedAtMs = System.currentTimeMillis(),
                    bugReportsEnabled = true
                )
            )
            emitToast("Syarat Penggunaan dan Kebijakan Privasi disetujui.")
        }
    }

    fun hasSampleData(): Boolean {
        val data = coreData.value
        return data.products.any { SampleSeed.isSampleProduct(it, data.stockMovements) }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            try {
                val count = repo.loadSampleData()
                emitToast("$count produk contoh dimuat. Produk contoh berlabel [Contoh].")
            } catch (e: Exception) {
                emitToast(e.message ?: "Gagal memuat data contoh.")
            }
        }
    }

    fun deleteSampleData() {
        viewModelScope.launch {
            try {
                val count = repo.deleteSampleData()
                emitToast(
                    if (count > 0) "$count produk contoh dihapus/dinonaktifkan."
                    else "Tidak ada data contoh."
                )
            } catch (e: Exception) {
                emitToast(e.message ?: "Gagal menghapus data contoh.")
            }
        }
    }

    // --- Kunci sesi setelah background ---
    fun onAppBackgrounded() {
        backgroundedAtMillis = System.currentTimeMillis()
    }

    fun onAppForegrounded() {
        _dayTicker.value = System.currentTimeMillis()
        val backgroundedAt = backgroundedAtMillis
        backgroundedAtMillis = 0L
        if (backgroundedAt == 0L) return
        val settings = settingsNow() ?: coreData.value.settings
        val awayMillis = System.currentTimeMillis() - backgroundedAt
        if (
            settings.onboardingCompleted &&
            settings.requirePinLoginOnLaunch &&
            _currentUserRole.value != null &&
            awayMillis >= SESSION_LOCK_AFTER_BACKGROUND_MILLIS
        ) {
            logoutOrLockAccount()
            emitToast("Sesi dikunci karena aplikasi lama di latar belakang. Masuk lagi dengan PIN.")
        }
    }

    // --- Export CSV ---
    fun writeReportCsvToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val m = dashboardMetrics.value
                val bytes = withContext(Dispatchers.IO) {
                    PrintExportUtil.generateReportCsvUtf8(
                        periodLabel = m.periodLabel,
                        sales = m.periodSales,
                        expenses = m.periodExpenses,
                        totalRevenue = m.revenue,
                        totalExpenses = m.expenses,
                        estimatedProfit = m.estimatedGrossProfit,
                        incompleteCost = m.hasIncompleteCostData,
                        salePayments = coreData.value.salePayments
                    )
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                }
                emitToast("Laporan CSV berhasil diekspor.")
            } catch (e: Exception) {
                emitToast("Gagal ekspor CSV: ${e.message}")
            }
        }
    }

    fun writeProfitLossCsvToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val report = profitLossReport.value
                val bytes = withContext(Dispatchers.IO) {
                    PrintExportUtil.generateProfitLossCsvUtf8(report)
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                }
                emitToast("Laporan Laba Rugi CSV berhasil diekspor.")
            } catch (e: Exception) {
                emitToast("Gagal ekspor CSV Laba Rugi: ${e.message}")
            }
        }
    }

    // --- Backup & Restore (JSON polos baru, .posbackup lama tetap dibaca) ---

    /**
     * Kumpulkan gambar (logo, QRIS, foto nota, foto produk lokal) untuk ikut
     * di dalam file backup. Gambar yang hilang atau terlalu besar
     * dilewati dan dihitung agar pengguna diberi tahu.
     */
    private suspend fun snapshotWithEmbeddedImages(): Pair<com.tenpos.lite.data.BackupPayloadData, Int> {
        val snapshot = repo.getSnapshot()
        val paths = linkedSetOf<String>()
        snapshot.storeSettings.storeLogoPath?.takeIf { it.isNotBlank() }?.let { paths.add(it) }
        snapshot.storeSettings.qrisImagePath?.takeIf { it.isNotBlank() }?.let { paths.add(it) }
        snapshot.expenses.mapNotNull { it.receiptImagePath?.takeIf { path -> path.isNotBlank() } }
            .forEach { paths.add(it) }
        snapshot.products.map { it.imageKey }
            .filter { it.startsWith("/") }
            .forEach { paths.add(it) }

        var skipped = 0
        var totalBytes = 0L
        val embedded = mutableMapOf<String, String>()
        withContext(Dispatchers.IO) {
            for (path in paths) {
                val file = java.io.File(path)
                if (!file.isFile || file.length() == 0L || file.length() > MAX_EMBEDDED_IMAGE_BYTES ||
                    totalBytes + file.length() > MAX_EMBEDDED_IMAGES_TOTAL_BYTES
                ) {
                    skipped += 1
                    continue
                }
                runCatching {
                    val bytes = file.readBytes()
                    embedded[path] = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    totalBytes += bytes.size
                }.onFailure { skipped += 1 }
            }
        }
        return snapshot.copy(embeddedImages = embedded) to skipped
    }

    /** Backup baru tanpa kata sandi: JSON polos ke file pilihan pengguna (Drive). */
    fun writePlainBackupToUri(context: Context, uri: Uri, fileName: String) {
        viewModelScope.launch {
            _isCryptoBusy.value = true
            try {
                val (snapshot, skippedImages) = snapshotWithEmbeddedImages()
                val (bytes, checksumShort) = withContext(Dispatchers.Default) {
                    CryptoUtil.encodePlainBackup(snapshot)
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        ?: throw IllegalStateException("File tujuan tidak bisa ditulis.")
                }
                repo.logBackupHistory(fileName, "BACKUP", snapshot.totalRecordCount(), checksumShort)
                emitToast(
                    if (skippedImages > 0) {
                        "Cadangan disimpan ($fileName). $skippedImages gambar tidak ikut karena hilang/terlalu besar."
                    } else {
                        "File cadangan berhasil disimpan ($fileName), termasuk gambar logo/QRIS/foto nota."
                    }
                )
            } catch (e: Exception) {
                emitToast("Gagal mencadangkan data: ${e.message}")
            } finally {
                _isCryptoBusy.value = false
            }
        }
    }

    private suspend fun readBackupBytes(context: Context, uri: Uri): ByteArray =
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(chunk)
                    if (read < 0) break
                    buffer.write(chunk, 0, read)
                    if (buffer.size() > CryptoUtil.MAX_BACKUP_FILE_BYTES) {
                        throw IllegalStateException(
                            "File cadangan terlalu besar (maksimal ${CryptoUtil.MAX_BACKUP_FILE_BYTES / (1024 * 1024)} MB)."
                        )
                    }
                }
                buffer.toByteArray()
            } ?: throw IllegalStateException("File tidak bisa dibaca.")
        }

    /**
     * Pratinjau restore. Backup polos langsung terbuka; backup lama
     * terenkripsi meminta kata sandi lewat [restoreNeedsPassphrase].
     */
    fun previewBackup(context: Context, uri: Uri, passphrase: String?, displayName: String) {
        viewModelScope.launch {
            _isCryptoBusy.value = true
            try {
                val bytes = readBackupBytes(context, uri)
                val preview = withContext(Dispatchers.Default) {
                    CryptoUtil.decodeBackup(bytes, passphrase)
                }
                _restoreNeedsPassphrase.value = false
                _restorePreview.value = preview to displayName
            } catch (e: BackupNeedsPassphraseException) {
                _restorePreview.value = null
                _restoreNeedsPassphrase.value = true
                emitToast(e.message ?: "File cadangan lama ini terenkripsi.")
            } catch (e: IllegalStateException) {
                _restorePreview.value = null
                emitToast(e.message ?: "File cadangan tidak bisa dibaca. Data lama aman.")
            } catch (e: IllegalArgumentException) {
                _restorePreview.value = null
                emitToast(e.message ?: "Isi file cadangan tidak valid. Data lama aman.")
            } catch (_: Exception) {
                _restorePreview.value = null
                emitToast("Gagal memulihkan: kata sandi salah atau file cadangan rusak. Data lama aman.")
            } finally {
                _isCryptoBusy.value = false
            }
        }
    }

    fun cancelRestorePreview() {
        _restorePreview.value = null
        _restoreNeedsPassphrase.value = false
    }

    /** Buka snapshot pengaman terakhir yang dibuat sebelum pemulihan sebelumnya. */
    fun previewSafetySnapshot(context: Context, passphrase: String?) {
        viewModelScope.launch {
            _isCryptoBusy.value = true
            try {
                val safetyFile = withContext(Dispatchers.IO) {
                    context.filesDir.listFiles { file ->
                        file.isFile && file.name.startsWith("backup-pengaman-") &&
                            (file.name.endsWith(".json") || file.name.endsWith(".posbackup"))
                    }?.maxByOrNull { it.lastModified() }
                } ?: throw IllegalStateException("Belum ada snapshot pengaman di perangkat ini.")
                val bytes = withContext(Dispatchers.IO) { safetyFile.readBytes() }
                val preview = withContext(Dispatchers.Default) {
                    CryptoUtil.decodeBackup(bytes, passphrase)
                }
                _restoreNeedsPassphrase.value = false
                _restorePreview.value = preview to safetyFile.name
            } catch (e: BackupNeedsPassphraseException) {
                _restorePreview.value = null
                _restoreNeedsPassphrase.value = true
                emitToast(e.message ?: "Snapshot pengaman lama ini terenkripsi.")
            } catch (e: IllegalStateException) {
                _restorePreview.value = null
                emitToast(e.message ?: "Snapshot pengaman tidak bisa dibaca. Data lama aman.")
            } catch (e: IllegalArgumentException) {
                _restorePreview.value = null
                emitToast(e.message ?: "Isi snapshot pengaman tidak valid. Data lama aman.")
            } catch (_: Exception) {
                _restorePreview.value = null
                emitToast("Gagal membuka snapshot pengaman: kata sandi salah atau file rusak. Data lama aman.")
            } finally {
                _isCryptoBusy.value = false
            }
        }
    }

    /**
     * Pulihkan data setelah pratinjau dan PIN Owner saat ini.
     * Sebelum data ditimpa, data saat ini disimpan sebagai snapshot pengaman
     * JSON polos tanpa PIN di penyimpanan privat aplikasi. Setelah berhasil,
     * sesi dikunci: backup lama login dengan PIN dari file, backup polos
     * wajib membuat PIN baru.
     */
    fun confirmRestore(context: Context) {
        val pending = _restorePreview.value ?: return
        viewModelScope.launch {
            _isCryptoBusy.value = true
            try {
                // 1) Snapshot pengaman data saat ini. Gagal = restore dibatalkan.
                val (currentSnapshot, _) = snapshotWithEmbeddedImages()
                val (safetyBytes, _) = withContext(Dispatchers.Default) {
                    CryptoUtil.encodePlainBackup(currentSnapshot)
                }
                val safetyName = "backup-pengaman-" +
                    SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()) + ".json"
                withContext(Dispatchers.IO) {
                    java.io.File(context.filesDir, safetyName).writeBytes(safetyBytes)
                }

                // 2) Tulis gambar ter-embed ke penyimpanan aplikasi dan petakan
                //    path lama ke path baru. Path gambar yang tidak terbawa
                //    dikosongkan agar tidak menunjuk file yang tidak ada.
                val restored = withContext(Dispatchers.IO) {
                    val data = pending.first.data
                    val imageDir = java.io.File(context.filesDir, "restored-images").apply { mkdirs() }
                    val pathMap = mutableMapOf<String, String>()
                    for ((oldPath, base64) in data.embeddedImages) {
                        runCatching {
                            val bytes = android.util.Base64.decode(base64, android.util.Base64.NO_WRAP)
                            val ext = oldPath.substringAfterLast('.', "jpg").lowercase(Locale.US)
                                .takeIf { it in setOf("jpg", "jpeg", "png", "webp") } ?: "jpg"
                            val fileName = CryptoUtil.sha256Hex(oldPath).take(16) + "." + ext
                            val outFile = java.io.File(imageDir, fileName)
                            outFile.writeBytes(bytes)
                            pathMap[oldPath] = outFile.absolutePath
                        }
                    }
                    fun remap(path: String?): String? =
                        path?.takeIf { it.isNotBlank() }?.let { pathMap[it] }
                    data.copy(
                        storeSettings = data.storeSettings.copy(
                            storeLogoPath = remap(data.storeSettings.storeLogoPath),
                            qrisImagePath = remap(data.storeSettings.qrisImagePath),
                            onboardingCompleted = true
                        ),
                        expenses = data.expenses.map {
                            it.copy(receiptImagePath = remap(it.receiptImagePath))
                        },
                        products = data.products.map {
                            if (it.imageKey.startsWith("/")) {
                                it.copy(imageKey = pathMap[it.imageKey] ?: "")
                            } else {
                                it
                            }
                        },
                        embeddedImages = emptyMap()
                    )
                }

                // 3) Timpa data, lalu kunci sesi.
                repo.restoreSnapshot(restored, pending.second, pending.first.checksumShort)
                _restorePreview.value = null
                _restoreNeedsPassphrase.value = false
                _cart.value = emptyMap()
                logoutOrLockAccount()
                emitToast(
                    if (pending.first.requiresNewPin) {
                        "Data berhasil dipulihkan. Buat PIN baru untuk masuk. " +
                            "Data sebelum pemulihan tersimpan sebagai $safetyName di penyimpanan aplikasi."
                    } else {
                        "Data berhasil dipulihkan. Masuk lagi dengan PIN dari file cadangan. " +
                            "Data sebelum pemulihan tersimpan sebagai $safetyName di penyimpanan aplikasi."
                    }
                )
            } catch (e: Exception) {
                emitToast("Gagal memulihkan data: ${e.message}. Data lama tidak ditimpa.")
            } finally {
                _isCryptoBusy.value = false
            }
        }
    }

    companion object {
        /** Sesi dikunci bila aplikasi di latar belakang 2 menit atau lebih. */
        const val SESSION_LOCK_AFTER_BACKGROUND_MILLIS = 2 * 60 * 1000L
        private const val MAX_EMBEDDED_IMAGE_BYTES = 3L * 1024 * 1024
        private const val MAX_EMBEDDED_IMAGES_TOTAL_BYTES = 24L * 1024 * 1024
    }

    class Factory(private val repo: TenPosRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TenPosViewModel(repo) as T
        }
    }
}
