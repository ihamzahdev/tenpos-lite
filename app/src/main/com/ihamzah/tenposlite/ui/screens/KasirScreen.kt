package com.ihamzah.tenposlite.ui.screens

import android.content.Context

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ihamzah.tenposlite.data.AppliedDiscount
import com.ihamzah.tenposlite.data.CartItem
import com.ihamzah.tenposlite.data.CategoryEntity
import com.ihamzah.tenposlite.data.CustomerEntity
import com.ihamzah.tenposlite.data.ProductEntity
import com.ihamzah.tenposlite.data.SalePaymentInput
import com.ihamzah.tenposlite.data.SaleStatuses
import com.ihamzah.tenposlite.data.UserRoles
import com.ihamzah.tenposlite.ui.components.AmountText
import com.ihamzah.tenposlite.ui.components.KpiCard
import com.ihamzah.tenposlite.ui.components.ProductImageThumb
import com.ihamzah.tenposlite.ui.components.SelectableChip
import com.ihamzah.tenposlite.ui.components.TenPosHeader
import com.ihamzah.tenposlite.ui.theme.AccentOrange
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CanvasBg
import com.ihamzah.tenposlite.ui.theme.CardWhite
import com.ihamzah.tenposlite.ui.theme.ForestGreen
import com.ihamzah.tenposlite.ui.theme.MintSoft
import com.ihamzah.tenposlite.ui.theme.StatusError
import com.ihamzah.tenposlite.ui.theme.StatusErrorBg
import com.ihamzah.tenposlite.ui.theme.StatusWarning
import com.ihamzah.tenposlite.ui.theme.StatusWarningBg
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import com.ihamzah.tenposlite.util.Formatters
import com.ihamzah.tenposlite.viewmodel.TenPosCoreData

/**
 * Identitas item LazyGrid kasir.
 *
 * Crash 1.1.5 ("Place was called on a node which was placed already"):
 * header grid tidak punya key, strip piutang bersifat kondisional sehingga
 * indeks item bergeser, dan span produk berubah 1<->2 pada key yang sama
 * saat switch grid/list. Kombinasi itu bisa membuat Compose menempatkan
 * node yang sama dua kali. Perbaikannya: semua item ber-key stabil
 * ber-namespace, daftar tampilan dideduplikasi per id, dan komposisi grid
 * dibuat ulang saat mode berubah (key(viewMode) di bawah).
 */
internal object KasirGridKeys {
    const val SUMMARY = "kasir-summary"
    const val RECEIVABLE = "kasir-receivable"
    const val SEARCH = "kasir-search"
    const val CATEGORIES = "kasir-categories"
    const val EMPTY = "kasir-empty"
    const val CATEGORY_ALL = "category-all"
    fun product(id: Long): String = "product-$id"
    fun category(id: Long): String = "category-$id"
    fun productContentType(viewMode: String): String = "product-$viewMode"
}

/** Deduplikasi tampilan saja; data DB tidak diubah. Id 0/duplikat dari
 *  data contoh/import tidak boleh menghasilkan key LazyGrid yang sama. */
internal fun dedupeProductsForDisplay(products: List<ProductEntity>): List<ProductEntity> {
    val seen = HashSet<Long>()
    return products.filter { seen.add(it.id) }
}

internal fun dedupeCategoriesForDisplay(categories: List<CategoryEntity>): List<CategoryEntity> {
    val seen = HashSet<Long>()
    return categories.filter { seen.add(it.id) }
}

@Composable
fun KasirScreen(
    data: TenPosCoreData,
    cart: Map<Long, CartItem>,
    isCheckingOut: Boolean,
    currentRole: String,
    onAddToCart: (ProductEntity) -> Unit,
    onUpdateCartQty: (Long, Double) -> Boolean,
    onClearCart: () -> Unit,
    onCheckout: (List<SalePaymentInput>, Long, Boolean, String, AppliedDiscount?, String?, String?, () -> Unit) -> Unit,
    onSettleSale: (Long, List<SalePaymentInput>, Long, () -> Unit) -> Unit,
    onSaveCustomer: (CustomerEntity, (CustomerEntity) -> Unit) -> Unit,
    onReprintSale: (Long) -> Unit,
    onVoidSale: (Long, String) -> Unit,
    onVoidSaleWithOwnerPin: (Long, String, String) -> Boolean,
    onSwitchAccount: () -> Unit,
    onModalVisibilityChanged: (Boolean) -> Unit = {},
    dayTickerMillis: Long = System.currentTimeMillis(),
    onNotify: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    // Pilihan tampilan produk (grid/list) disimpan agar tetap sama
    // setelah aplikasi ditutup dan dibuka lagi.
    val context = LocalContext.current
    val uiPrefs = remember(context) {
        context.getSharedPreferences("tenpos_ui", Context.MODE_PRIVATE)
    }
    var viewMode by remember {
        mutableStateOf(
            if (uiPrefs.getString("kasir_view_mode", "grid") == "list") "list" else "grid"
        )
    }
    fun setViewMode(mode: String) {
        viewMode = mode
        uiPrefs.edit().putString("kasir_view_mode", mode).apply()
    }

    LaunchedEffect(showCheckoutSheet, showHistorySheet) {
        onModalVisibilityChanged(showCheckoutSheet || showHistorySheet)
    }

    // Batas hari mengikuti penanda hari ViewModel (bergeser setelah tengah
    // malam), bukan hanya saat jumlah penjualan berubah.
    val (todayStart, todayEnd) = remember(dayTickerMillis) { Formatters.dayBounds(dayTickerMillis) }
    // Penjualan hari ini menghitung yang lunas maupun DP (barang sudah
    // diserahkan); yang dibatalkan tidak ikut.
    val todaySales by remember(data.sales, todayStart, todayEnd) {
        derivedStateOf {
            data.sales.filter { SaleStatuses.isSale(it.status) && it.createdAt in todayStart until todayEnd }
        }
    }
    val todayRevenue by remember(todaySales) {
        derivedStateOf { todaySales.sumOf { it.totalAmount } }
    }
    val todayTxCount = todaySales.size
    val todayReceivable = todaySales.sumOf { it.remainingAmount }
    val totalReceivable = data.totalReceivable

    val filteredProducts by remember(data.products, searchQuery, selectedCategoryId) {
        derivedStateOf {
            dedupeProductsForDisplay(data.products).filter { prod ->
                prod.isActive &&
                    (selectedCategoryId == null || prod.categoryId == selectedCategoryId) &&
                    (searchQuery.isBlank() ||
                        prod.name.contains(searchQuery, ignoreCase = true) ||
                        prod.sku.contains(searchQuery, ignoreCase = true))
            }
        }
    }

    val cartTotal by remember(cart) {
        derivedStateOf { cart.values.sumOf { it.subtotal } }
    }
    val cartCount by remember(cart) {
        derivedStateOf { cart.values.size }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TenPosHeader(
                title = "TenPOS Lite",
                subtitle = "${UserRoles.label(currentRole)} • ${Formatters.formatHeaderDate()}",
                trailingAction = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onSwitchAccount,
                            shape = RoundedCornerShape(12.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, BorderHairline),
                            modifier = Modifier.testTag("kasir_switch_account_button")
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Ganti Akun / Kunci",
                                    tint = ForestGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = { showHistorySheet = true },
                            shape = RoundedCornerShape(12.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, BorderHairline),
                            modifier = Modifier.testTag("open_sales_history_button")
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = "Riwayat Penjualan",
                                    tint = ForestGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            )

            // Komposisi grid dibuat ulang saat mode berubah agar node item
            // lama tidak ditempatkan ulang dengan span berbeda.
            key(viewMode) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 4.dp,
                    bottom = if (cart.isNotEmpty()) 148.dp else 28.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Summary Cards
                item(key = KasirGridKeys.SUMMARY, contentType = "header", span = { GridItemSpan(2) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            label = "Penjualan Hari Ini • ${Formatters.formatDateShort(dayTickerMillis)}",
                            value = Formatters.formatRupiah(todayRevenue),
                            icon = Icons.Rounded.Payments,
                            badgeText = "Tunai & Non-Tunai",
                            modifier = Modifier.weight(1.3f)
                        )
                        KpiCard(
                            label = "Transaksi",
                            value = "$todayTxCount",
                            icon = Icons.Rounded.ReceiptLong,
                            badgeText = "Lihat Riwayat",
                            modifier = Modifier.weight(0.9f),
                            onClick = { showHistorySheet = true }
                        )
                    }
                }

                if (totalReceivable > 0L) {
                    item(key = KasirGridKeys.RECEIVABLE, contentType = "header", span = { GridItemSpan(2) }) {
                        Surface(
                            onClick = { showHistorySheet = true },
                            shape = RoundedCornerShape(12.dp),
                            color = StatusWarningBg,
                            border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kasir_receivable_strip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sisa piutang DP",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = StatusWarning
                                )
                                Text(
                                    text = if (todayReceivable > 0L) {
                                        "${Formatters.formatRupiah(totalReceivable)} (hari ini ${Formatters.formatRupiah(todayReceivable)})"
                                    } else {
                                        Formatters.formatRupiah(totalReceivable)
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = StatusWarning,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Search Bar + switch tampilan grid/list
                item(key = KasirGridKeys.SEARCH, contentType = "header", span = { GridItemSpan(2) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Cari produk atau SKU...", maxLines = 1) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Hapus pencarian")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CardWhite,
                                unfocusedContainerColor = CardWhite,
                                focusedBorderColor = ForestGreen,
                                unfocusedBorderColor = BorderHairline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kasir_search_input")
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, BorderHairline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(54.dp)
                                    .padding(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    Triple("grid", Icons.Rounded.GridView, "Tampilan grid"),
                                    Triple("list", Icons.Rounded.ViewList, "Tampilan list")
                                ).forEach { (mode, icon, desc) ->
                                    val selected = viewMode == mode
                                    Surface(
                                        onClick = { setViewMode(mode) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) ForestGreen else Color.Transparent,
                                        modifier = Modifier.testTag("kasir_view_${mode}_button")
                                    ) {
                                        Box(
                                            modifier = Modifier.size(46.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = desc,
                                                tint = if (selected) Color.White else TextSecondary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Category Chips
                item(key = KasirGridKeys.CATEGORIES, contentType = "header", span = { GridItemSpan(2) }) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 0.dp)
                    ) {
                        item(key = KasirGridKeys.CATEGORY_ALL, contentType = "category") {
                            SelectableChip(
                                label = "Semua",
                                selected = selectedCategoryId == null,
                                onClick = { selectedCategoryId = null },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                        items(dedupeCategoriesForDisplay(data.categories), key = { KasirGridKeys.category(it.id) }, contentType = { "category" }) { cat ->
                            val selected = selectedCategoryId == cat.id
                            SelectableChip(
                                label = cat.name,
                                selected = selected,
                                onClick = { selectedCategoryId = if (selected) null else cat.id },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                // Empty State
                if (filteredProducts.isEmpty()) {
                    item(key = KasirGridKeys.EMPTY, contentType = "empty", span = { GridItemSpan(2) }) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ShoppingCart,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(36.dp)
                                )
                                val noProductsAtAll = data.products.none { it.isActive }
                                Text(
                                    if (noProductsAtAll) "Belum ada produk" else "Produk tidak ditemukan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    if (noProductsAtAll) "Tambahkan produk pertama Anda di tab Manajemen." else "Coba ubah pencarian atau kategori.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    gridItems(
                        filteredProducts,
                        key = { KasirGridKeys.product(it.id) },
                        contentType = { KasirGridKeys.productContentType(viewMode) },
                        span = { if (viewMode == "list") GridItemSpan(2) else GridItemSpan(1) }
                    ) { product ->
                        val qtyInCart = cart[product.id]?.qty ?: 0.0
                        if (viewMode == "list") {
                            ProductListRow(
                                product = product,
                                qtyInCart = qtyInCart,
                                onTap = { onAddToCart(product) }
                            )
                        } else {
                            ProductGridCard(
                                product = product,
                                qtyInCart = qtyInCart,
                                onTap = { onAddToCart(product) }
                            )
                        }
                    }
                }
            }
            }
        }

        // Persistent Bottom Cart Bar
        AnimatedVisibility(
            visible = cart.isNotEmpty(),
            enter = slideInVertically(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)
            ) { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ForestGreen,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cart_bottom_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AccentOrange)
                                .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$cartCount",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = "$cartCount jenis item di keranjang",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintSoft
                            )
                            AmountText(
                                amount = cartTotal,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                    Button(
                        onClick = { showCheckoutSheet = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = ForestGreen
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("cart_pay_button")
                    ) {
                        Text("Bayar", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }

    if (showCheckoutSheet) {
        CheckoutModalDialog(
            cartItems = cart.values.toList(),
            productUnits = data.productUnits,
            settings = data.settings,
            promos = data.promos,
            customers = data.customers,
            isCheckingOut = isCheckingOut,
            onDismiss = { showCheckoutSheet = false },
            onUpdateQty = onUpdateCartQty,
            onClearCart = {
                onClearCart()
                showCheckoutSheet = false
            },
            onSaveCustomer = onSaveCustomer,
            onConfirmPayment = { payments, cashTendered, isDp, note, discount, custName, custPhone ->
                onCheckout(payments, cashTendered, isDp, note, discount, custName, custPhone) {
                    showCheckoutSheet = false
                }
            },
            onNotify = onNotify
        )
    }

    if (showHistorySheet) {
        SalesHistoryModalDialog(
            sales = data.sales,
            saleItems = data.saleItems,
            salePayments = data.salePayments,
            isSettling = isCheckingOut,
            onSettleSale = onSettleSale,
            settings = data.settings,
            customers = data.customers,
            currentRole = currentRole,
            onDismiss = { showHistorySheet = false },
            onReprint = { saleId ->
                showHistorySheet = false
                onReprintSale(saleId)
            },
            onVoid = onVoidSale,
            onVoidWithOwnerPin = onVoidSaleWithOwnerPin,
            onNotify = onNotify
        )
    }

}

@Composable
private fun ProductGridCard(
    product: ProductEntity,
    qtyInCart: Double,
    onTap: () -> Unit
) {
    val isOutOfStock = product.trackStock && product.stock <= 0.0
    val isLowStock = product.trackStock && product.stock > 0.0 && product.stock <= product.minStock

    Card(
        onClick = onTap,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(
            width = if (qtyInCart > 0) 2.dp else 1.dp,
            color = if (qtyInCart > 0) ForestGreen else BorderHairline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ProductImageThumb(
                    imageKey = product.imageKey,
                    productName = product.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                )
                if (qtyInCart > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(AccentOrange)
                            .border(2.dp, Color.White, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = Formatters.formatQty(qtyInCart),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AmountText(
                    amount = product.sellPrice,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ForestGreen
                )
                Text(
                    text = "/${product.unit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.height(6.dp))
            if (product.trackStock) {
                val (bg, fg, label) = when {
                    isOutOfStock -> Triple(StatusErrorBg, StatusError, "Habis")
                    isLowStock -> Triple(StatusWarningBg, StatusWarning, "Sisa ${Formatters.formatQty(product.stock)}")
                    else -> Triple(SurfaceMuted, TextSecondary, "Stok ${Formatters.formatQty(product.stock)}")
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(bg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = fg
                    )
                }
            } else {
                Text(
                    text = "Stok tidak dilacak",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ProductListRow(
    product: ProductEntity,
    qtyInCart: Double,
    onTap: () -> Unit
) {
    val isOutOfStock = product.trackStock && product.stock <= 0.0
    val isLowStock = product.trackStock && product.stock > 0.0 && product.stock <= product.minStock
    val stockLabel = when {
        !product.trackStock -> "Stok tidak dilacak"
        isOutOfStock -> "Habis"
        isLowStock -> "Sisa ${Formatters.formatQty(product.stock)} ${product.unit}"
        else -> "Stok ${Formatters.formatQty(product.stock)} ${product.unit}"
    }
    val stockColor = when {
        isOutOfStock -> StatusError
        isLowStock -> StatusWarning
        else -> TextSecondary
    }

    Card(
        onClick = onTap,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(
            width = if (qtyInCart > 0) 2.dp else 1.dp,
            color = if (qtyInCart > 0) ForestGreen else BorderHairline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProductImageThumb(
                imageKey = product.imageKey,
                productName = product.name,
                modifier = Modifier.size(52.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AmountText(
                        amount = product.sellPrice,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ForestGreen
                    )
                    Text(
                        text = "/${product.unit} • $stockLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = stockColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (qtyInCart > 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(AccentOrange)
                        .border(2.dp, Color.White, CircleShape)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = Formatters.formatQty(qtyInCart),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White
                    )
                }
            }
        }
    }
}
