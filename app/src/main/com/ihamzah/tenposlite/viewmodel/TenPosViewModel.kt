package com.ihamzah.tenposlite.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ihamzah.tenposlite.data.AppliedDiscount
import com.ihamzah.tenposlite.data.BackupHistoryEntity
import com.ihamzah.tenposlite.data.CartItem
import com.ihamzah.tenposlite.data.CashChannels
import com.ihamzah.tenposlite.data.CashEntryEntity
import com.ihamzah.tenposlite.data.CashEntryTypes
import com.ihamzah.tenposlite.data.CategoryEntity
import com.ihamzah.tenposlite.data.CoaAccountEntity
import com.ihamzah.tenposlite.data.CoaGroups
import com.ihamzah.tenposlite.data.CustomerEntity
import com.ihamzah.tenposlite.data.ExpenseCategoryEntity
import com.ihamzah.tenposlite.data.ExpenseEntity
import com.ihamzah.tenposlite.data.PaymentMethods
import com.ihamzah.tenposlite.data.PrintMethods
import com.ihamzah.tenposlite.data.ProductEntity
import com.ihamzah.tenposlite.data.PromoEntity
import com.ihamzah.tenposlite.data.SaleEntity
import com.ihamzah.tenposlite.data.SaleItemEntity
import com.ihamzah.tenposlite.data.SaleStatuses
import com.ihamzah.tenposlite.data.SaleWithItems
import com.ihamzah.tenposlite.data.StockMovementEntity
import com.ihamzah.tenposlite.data.StoreSettingsEntity
import com.ihamzah.tenposlite.data.TenPosRepository
import com.ihamzah.tenposlite.data.UserRoles
import com.ihamzah.tenposlite.util.BluetoothConnectionState
import com.ihamzah.tenposlite.util.BluetoothPrinterManager
import com.ihamzah.tenposlite.util.ContactImportUtil
import com.ihamzah.tenposlite.util.CryptoUtil
import com.ihamzah.tenposlite.util.DecryptedBackupPreview
import com.ihamzah.tenposlite.util.EscPosUtil
import com.ihamzah.tenposlite.util.Formatters
import com.ihamzah.tenposlite.util.ImageUtil
import com.ihamzah.tenposlite.util.PairedPrinterDevice
import com.ihamzah.tenposlite.util.ParsedReceiptResult
import com.ihamzah.tenposlite.util.PrintExportUtil
import com.ihamzah.tenposlite.util.ReceiptParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val totalDiscount: Long = 0L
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
    val paidSales = sales.filter { it.createdAt in startMillis..endMillis && it.status == SaleStatuses.PAID }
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
    val coaAccounts: List<CoaAccountEntity> = emptyList()
)

data class ReceiptModalState(
    val saleWithItems: SaleWithItems,
    val isCopy: Boolean
)

class TenPosViewModel(private val repo: TenPosRepository) : ViewModel() {

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent = _toastEvent.asSharedFlow()

    val coreData: StateFlow<TenPosCoreData> = combine(
        combine(repo.categories, repo.products, repo.sales, repo.saleItems, repo.stockMovements) { c, p, s, si, sm ->
            listOf(c, p, s, si, sm)
        },
        combine(repo.expenseCategories, repo.expenses, repo.cashEntries, repo.storeSettings, repo.backupHistory) { ec, e, ce, st, bh ->
            listOf(ec, e, ce, st, bh)
        },
        combine(repo.promos, repo.customers, repo.coaAccounts) { pr, cu, coa ->
            Triple(pr, cu, coa)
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
            promos = third.first,
            customers = third.second,
            coaAccounts = third.third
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

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            var initialized = false
            repo.storeSettings.collect { settings ->
                if (!initialized && settings != null) {
                    initialized = true
                    if (!settings.requirePinLoginOnLaunch) {
                        _currentUserRole.value = UserRoles.OWNER
                        _isPinUnlocked.value = true
                    } else {
                        _currentUserRole.value = null
                        _isPinUnlocked.value = false
                    }
                    _isAuthReady.value = true
                }
            }
        }
    }

    private fun emitToast(msg: String) {
        viewModelScope.launch { _toastEvent.emit(msg) }
    }

    private fun resolvePeriodBounds(
        filter: PeriodFilter,
        custom: Pair<Long, Long>
    ): Triple<Long, Long, String> = when (filter) {
        PeriodFilter.TODAY -> {
            val (s, e) = Formatters.dayBounds()
            Triple(s, e - 1, "Hari Ini")
        }
        PeriodFilter.LAST_7 -> {
            Triple(Formatters.startOfDaysAgo(6), Formatters.endOfDay(System.currentTimeMillis()), "7 Hari Terakhir")
        }
        PeriodFilter.LAST_30 -> {
            Triple(Formatters.startOfDaysAgo(29), Formatters.endOfDay(System.currentTimeMillis()), "30 Hari Terakhir")
        }
        PeriodFilter.CUSTOM -> {
            val s = Formatters.dayBounds(custom.first).first
            val e = Formatters.endOfDay(custom.second)
            Triple(s, e, "${Formatters.formatDateShort(s)} - ${Formatters.formatDateShort(e)}")
        }
    }

    // --- Computed Totals & Metrics ---
    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        coreData, _periodFilter, _customRange
    ) { data, filter, custom ->
        val (start, end, label) = resolvePeriodBounds(filter, custom)

        val periodSales = data.sales.filter { it.createdAt in start..end }
        val paidSales = periodSales.filter { it.status == SaleStatuses.PAID }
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
            .sortedByDescending { it.revenue }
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
            totalDiscount = totalDiscount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    val profitLossReport: StateFlow<ProfitLossReport> = combine(
        coreData, _periodFilter, _customRange, _profitLossMode
    ) { data, filter, custom, mode ->
        val (start, end, label) = resolvePeriodBounds(filter, custom)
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
        val allowNeg = coreData.value.settings.allowNegativeStock
        if (product.trackStock && !allowNeg && nextQty > product.stock + 1e-6) {
            emitToast("Stok ${product.name} tidak mencukupi (sisa ${Formatters.formatQty(product.stock)} ${product.unit}).")
            return
        }
        current[product.id] = CartItem(product = product, qty = Math.round(nextQty * 1000.0) / 1000.0)
        _cart.value = current
    }

    fun updateCartQty(productId: Long, newQty: Double) {
        val current = _cart.value.toMutableMap()
        val item = current[productId] ?: return
        val freshProduct = coreData.value.products.firstOrNull { it.id == productId } ?: item.product
        if (newQty <= 0.0) {
            current.remove(productId)
            _cart.value = current
            return
        }
        val rounded = Math.round(newQty * 1000.0) / 1000.0
        val allowNeg = coreData.value.settings.allowNegativeStock
        if (freshProduct.trackStock && !allowNeg && rounded > freshProduct.stock + 1e-6) {
            emitToast("Stok ${freshProduct.name} tersisa ${Formatters.formatQty(freshProduct.stock)} ${freshProduct.unit}.")
            return
        }
        current[productId] = CartItem(product = freshProduct, qty = rounded)
        _cart.value = current
    }

    fun clearCart() {
        _cart.value = emptyMap()
    }

    // --- Checkout & Receipts ---
    fun checkout(
        paymentMethod: String,
        paidAmount: Long,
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
        if (paymentMethod == com.ihamzah.tenposlite.data.PaymentMethods.TUNAI && paidAmount < finalTotal) {
            emitToast("Uang dibayar kurang dari total belanja.")
            return
        }
        _isCheckingOut.value = true
        viewModelScope.launch {
            try {
                val saleWithItems = repo.completeSale(
                    cartItems = items,
                    paymentMethod = paymentMethod,
                    paidAmount = paidAmount,
                    note = note,
                    allowNegativeStock = coreData.value.settings.allowNegativeStock,
                    appliedDiscount = appliedDiscount?.copy(amount = discountAmt),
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
        if (!verifyOwnerPin(ownerPin)) {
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
        if (product.name.trim().isEmpty()) {
            emitToast("Nama produk wajib diisi.")
            return
        }
        if (product.sellPrice <= 0L) {
            emitToast("Harga jual harus lebih dari Rp0.")
            return
        }
        viewModelScope.launch {
            repo.saveProduct(product, isNew)
            emitToast(if (isNew) "Produk ditambahkan." else "Produk diperbarui.")
            onDone()
        }
    }

    fun deleteOrDeactivateProduct(product: ProductEntity) {
        viewModelScope.launch {
            val deleted = repo.deleteOrDeactivateProduct(product)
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
            repo.updateStoreSettings(settings)
            emitToast("Pengaturan toko disimpan.")
        }
    }

    fun saveQrisImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = ImageUtil.compressAndSaveImage(context, uri, "qris", maxDimension = 900, quality = 85)
            if (savedPath != null) {
                repo.updateStoreSettings(coreData.value.settings.copy(qrisImagePath = savedPath))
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
                repo.updateStoreSettings(
                    coreData.value.settings.copy(
                        storeLogoPath = savedPath,
                        showLogoOnReceipt = true
                    )
                )
                emitToast("Logo usaha berhasil disimpan.")
            } else {
                emitToast("Gagal menyimpan logo usaha.")
            }
        }
    }

    fun removeStoreLogo() {
        viewModelScope.launch {
            val oldPath = coreData.value.settings.storeLogoPath
            repo.updateStoreSettings(coreData.value.settings.copy(storeLogoPath = null))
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
                repo.updateStoreSettings(
                    coreData.value.settings.copy(
                        printMethod = PrintMethods.BLUETOOTH,
                        lastPrinterName = device.name,
                        lastPrinterAddress = device.address
                    )
                )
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
        val settings = settingsOverride ?: coreData.value.settings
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
        val settings = settingsOverride ?: coreData.value.settings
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
            repo.updateStoreSettings(coreData.value.settings.copy(cashReconciledDiff = diff))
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

    fun verifyOwnerPin(pin: String): Boolean {
        val s = coreData.value.settings
        val hash = s.ownerPinHash?.takeIf { it.isNotBlank() } ?: s.pinHash
        val salt = s.ownerPinSalt?.takeIf { it.isNotBlank() } ?: s.pinSalt
        return CryptoUtil.verifyPinStrict(pin, hash, salt)
    }

    fun verifyCashierPin(pin: String): Boolean {
        val s = coreData.value.settings
        return CryptoUtil.verifyPinStrict(pin, s.cashierPinHash, s.cashierPinSalt)
    }

    fun loginAsOwner(pin: String): Boolean {
        val ok = verifyOwnerPin(pin)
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
        val ok = verifyOwnerPin(pin)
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
    }

    fun updateOwnerPin(newPin: String): Boolean {
        if (newPin.length != 6 || !newPin.all { it.isDigit() }) {
            emitToast("PIN Owner harus 6 digit angka.")
            return false
        }
        viewModelScope.launch {
            val salt = CryptoUtil.generateSaltHex()
            val hash = CryptoUtil.hashPin(newPin, salt)
            repo.updateStoreSettings(
                coreData.value.settings.copy(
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

    fun updateCashierPin(newPin: String): Boolean {
        if (newPin.length != 6 || !newPin.all { it.isDigit() }) {
            emitToast("PIN Kasir harus 6 digit angka.")
            return false
        }
        viewModelScope.launch {
            val salt = CryptoUtil.generateSaltHex()
            val hash = CryptoUtil.hashPin(newPin, salt)
            repo.updateStoreSettings(
                coreData.value.settings.copy(
                    cashierPinHash = hash,
                    cashierPinSalt = salt
                )
            )
            emitToast("PIN Kasir berhasil diperbarui.")
        }
        return true
    }

    fun setRequirePinLoginOnLaunch(enabled: Boolean) {
        viewModelScope.launch {
            repo.updateStoreSettings(coreData.value.settings.copy(requirePinLoginOnLaunch = enabled))
            emitToast(
                if (enabled) "Login PIN saat buka aplikasi diaktifkan."
                else "Login PIN saat buka aplikasi dinonaktifkan."
            )
        }
    }

    fun isPinEnabled(): Boolean = coreData.value.settings.requirePinLoginOnLaunch ||
        !coreData.value.settings.ownerPinHash.isNullOrBlank() ||
        !coreData.value.settings.pinHash.isNullOrBlank()

    fun setPin(newPin: String) {
        if (newPin.length !in 4..6 || !newPin.all { it.isDigit() }) {
            emitToast("PIN harus 4–6 digit angka.")
            return
        }
        viewModelScope.launch {
            val salt = CryptoUtil.generateSaltHex()
            val hash = CryptoUtil.hashPin(newPin, salt)
            repo.updateStoreSettings(
                coreData.value.settings.copy(
                    pinHash = hash,
                    pinSalt = salt,
                    ownerPinHash = hash,
                    ownerPinSalt = salt
                )
            )
            _isPinUnlocked.value = true
            emitToast("PIN Owner diperbarui.")
        }
    }

    fun removePin() {
        viewModelScope.launch {
            repo.updateStoreSettings(coreData.value.settings.copy(requirePinLoginOnLaunch = false))
            _isPinUnlocked.value = true
            emitToast("Login PIN otomatis dinonaktifkan.")
        }
    }

    fun verifyPinAndUnlock(pin: String): Boolean = elevateToOwner(pin)

    fun verifyPinForAction(pin: String): Boolean = verifyOwnerPin(pin)

    fun lockSession() {
        logoutOrLockAccount()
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
                        incompleteCost = m.hasIncompleteCostData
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

    // --- Encrypted Backup & Restore (.posbackup) ---
    fun writeEncryptedBackupToUri(context: Context, uri: Uri, passphrase: String, fileName: String) {
        if (passphrase.length < 6) {
            emitToast("Kata sandi cadangan minimal 6 karakter.")
            return
        }
        viewModelScope.launch {
            _isCryptoBusy.value = true
            try {
                val snapshot = repo.getSnapshot()
                val (encryptedBytes, checksumShort) = withContext(Dispatchers.Default) {
                    CryptoUtil.encryptBackup(snapshot, passphrase)
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(encryptedBytes) }
                }
                repo.logBackupHistory(fileName, "BACKUP", snapshot.totalRecordCount(), checksumShort)
                emitToast("File cadangan berhasil disimpan ($fileName).")
            } catch (e: Exception) {
                emitToast("Gagal mencadangkan data: ${e.message}")
            } finally {
                _isCryptoBusy.value = false
            }
        }
    }

    fun decryptBackupForPreview(context: Context, uri: Uri, passphrase: String, displayName: String) {
        if (passphrase.isEmpty()) {
            emitToast("Masukkan kata sandi cadangan.")
            return
        }
        viewModelScope.launch {
            _isCryptoBusy.value = true
            try {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("File tidak bisa dibaca.")
                }
                val preview = withContext(Dispatchers.Default) {
                    CryptoUtil.decryptBackup(bytes, passphrase)
                }
                _restorePreview.value = preview to displayName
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
    }

    fun confirmRestore() {
        val pending = _restorePreview.value ?: return
        viewModelScope.launch {
            _isCryptoBusy.value = true
            try {
                repo.restoreSnapshot(pending.first.data, pending.second, pending.first.checksumShort)
                _restorePreview.value = null
                _cart.value = emptyMap()
                emitToast("Data berhasil dipulihkan.")
            } catch (e: Exception) {
                emitToast("Gagal memulihkan data: ${e.message}")
            } finally {
                _isCryptoBusy.value = false
            }
        }
    }

    class Factory(private val repo: TenPosRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TenPosViewModel(repo) as T
        }
    }
}
