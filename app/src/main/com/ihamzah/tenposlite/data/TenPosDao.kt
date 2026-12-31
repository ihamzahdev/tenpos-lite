package com.ihamzah.tenposlite.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ihamzah.tenposlite.util.Formatters
import kotlinx.coroutines.flow.Flow

@Dao
interface TenPosDao {
    // --- Categories ---
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY name ASC")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("SELECT COUNT(*) FROM products WHERE categoryId = :categoryId")
    suspend fun countProductsInCategory(categoryId: Long): Int

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    // --- Products ---
    @Query("SELECT * FROM products ORDER BY isActive DESC, name ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY name ASC")
    suspend fun getAllProducts(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("SELECT COUNT(*) FROM sale_items WHERE productId = :productId")
    suspend fun countSalesForProduct(productId: Long): Int

    @Query("UPDATE products SET isActive = :isActive, updatedAt = :updatedAt WHERE id = :productId")
    suspend fun updateProductActive(productId: Long, isActive: Boolean, updatedAt: Long)

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    @Query("SELECT COUNT(*) FROM products WHERE unit = :unit")
    suspend fun countProductsWithUnit(unit: String): Int

    // --- Product Units ---
    @Query("SELECT * FROM product_units ORDER BY isDefault DESC, name ASC")
    fun observeProductUnits(): Flow<List<ProductUnitEntity>>

    @Query("SELECT * FROM product_units ORDER BY isDefault DESC, name ASC")
    suspend fun getAllProductUnits(): List<ProductUnitEntity>

    @Query("SELECT * FROM product_units WHERE id = :id LIMIT 1")
    suspend fun getProductUnitById(id: Long): ProductUnitEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProductUnits(units: List<ProductUnitEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProductUnit(unit: ProductUnitEntity): Long

    @Delete
    suspend fun deleteProductUnit(unit: ProductUnitEntity)

    @Query("DELETE FROM product_units")
    suspend fun clearProductUnits()

    // --- Sale Payments ---
    @Query("SELECT * FROM sale_payments ORDER BY createdAt ASC, id ASC")
    fun observeSalePayments(): Flow<List<SalePaymentEntity>>

    @Query("SELECT * FROM sale_payments ORDER BY id ASC")
    suspend fun getAllSalePayments(): List<SalePaymentEntity>

    @Query("SELECT * FROM sale_payments WHERE saleId = :saleId ORDER BY id ASC")
    suspend fun getPaymentsForSale(saleId: Long): List<SalePaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalePayments(payments: List<SalePaymentEntity>)

    @Query("DELETE FROM sale_payments")
    suspend fun clearSalePayments()

    // --- Sales ---
    @Query("SELECT * FROM sales ORDER BY createdAt DESC")
    fun observeSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales ORDER BY createdAt DESC")
    suspend fun getAllSales(): List<SaleEntity>

    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1")
    suspend fun getSaleById(id: Long): SaleEntity?

    @Query("SELECT COUNT(*) FROM sales WHERE createdAt >= :startOfDay AND createdAt < :endOfDay")
    suspend fun countSalesInRange(startOfDay: Long, endOfDay: Long): Int

    @Query("SELECT COUNT(*) FROM sales WHERE invoiceNumber = :invoiceNumber")
    suspend fun countSalesByInvoice(invoiceNumber: String): Int

    @Query(
        "UPDATE sales SET status = 'VOID', voidReason = :reason, voidedAt = :voidedAt, " +
            "voidApprovedBy = :approvedBy WHERE id = :saleId AND status IN ('PAID', 'PARTIAL')"
    )
    suspend fun markSaleVoidIfPaid(saleId: Long, reason: String, voidedAt: Long, approvedBy: String): Int

    // Pelunasan DP tepat satu kali: hanya transaksi PARTIAL yang berubah.
    @Query(
        "UPDATE sales SET status = 'PAID', paidAmount = :paidAmount, changeAmount = :changeAmount, " +
            "paymentMethod = :paymentMethod WHERE id = :saleId AND status = 'PARTIAL'"
    )
    suspend fun markSaleSettled(
        saleId: Long,
        paidAmount: Long,
        changeAmount: Long,
        paymentMethod: String
    ): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSale(sale: SaleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSales(sales: List<SaleEntity>)

    @Update
    suspend fun updateSale(sale: SaleEntity)

    @Query("DELETE FROM sales")
    suspend fun clearSales()

    // --- Sale Items ---
    @Query("SELECT * FROM sale_items ORDER BY id ASC")
    fun observeSaleItems(): Flow<List<SaleItemEntity>>

    @Query("SELECT * FROM sale_items ORDER BY id ASC")
    suspend fun getAllSaleItems(): List<SaleItemEntity>

    @Query("SELECT * FROM sale_items WHERE saleId = :saleId ORDER BY id ASC")
    suspend fun getItemsForSale(saleId: Long): List<SaleItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Query("DELETE FROM sale_items")
    suspend fun clearSaleItems()

    // --- Stock Movements ---
    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC")
    fun observeStockMovements(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC")
    suspend fun getAllStockMovements(): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStockMovement(movement: StockMovementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovements(movements: List<StockMovementEntity>)

    @Query("DELETE FROM stock_movements WHERE productId = :productId")
    suspend fun deleteStockMovementsForProduct(productId: Long)

    @Query("SELECT * FROM stock_movements WHERE referenceId = :referenceId AND type = :type ORDER BY id ASC")
    suspend fun getStockMovementsByReference(referenceId: String, type: String): List<StockMovementEntity>

    @Query("DELETE FROM stock_movements")
    suspend fun clearStockMovements()

    // --- Expense Categories ---
    @Query("SELECT * FROM expense_categories ORDER BY name ASC")
    fun observeExpenseCategories(): Flow<List<ExpenseCategoryEntity>>

    @Query("SELECT * FROM expense_categories ORDER BY name ASC")
    suspend fun getAllExpenseCategories(): List<ExpenseCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenseCategory(category: ExpenseCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenseCategories(categories: List<ExpenseCategoryEntity>)

    @Query("DELETE FROM expense_categories")
    suspend fun clearExpenseCategories()

    // --- Expenses ---
    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    suspend fun getAllExpenses(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: Long): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    // --- Cash Entries ---
    @Query("SELECT * FROM cash_entries ORDER BY createdAt DESC")
    fun observeCashEntries(): Flow<List<CashEntryEntity>>

    @Query("SELECT * FROM cash_entries ORDER BY createdAt DESC")
    suspend fun getAllCashEntries(): List<CashEntryEntity>

    @Query("SELECT * FROM cash_entries WHERE referenceId = :referenceId LIMIT 1")
    suspend fun getCashEntryByReference(referenceId: String): CashEntryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCashEntry(entry: CashEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCashEntries(entries: List<CashEntryEntity>)

    @Update
    suspend fun updateCashEntry(entry: CashEntryEntity)

    @Query("DELETE FROM cash_entries WHERE referenceId = :referenceId")
    suspend fun deleteCashEntryByReference(referenceId: String)

    @Query("DELETE FROM cash_entries")
    suspend fun clearCashEntries()

    // --- Store Settings ---
    @Query("SELECT * FROM store_settings WHERE id = 1 LIMIT 1")
    fun observeStoreSettings(): Flow<StoreSettingsEntity?>

    @Query("SELECT * FROM store_settings WHERE id = 1 LIMIT 1")
    suspend fun getStoreSettings(): StoreSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStoreSettings(settings: StoreSettingsEntity)

    @Query("DELETE FROM store_settings")
    suspend fun clearStoreSettings()

    // Update lockout terarah: tidak pernah menimpa seluruh baris settings,
    // jadi snapshot basi tidak bisa menghapus PIN/onboarding.
    @Query(
        "UPDATE store_settings SET ownerPinFailedAttempts = :attempts, " +
            "ownerPinLockedUntilMs = :lockedUntilMs WHERE id = 1"
    )
    suspend fun updateOwnerPinLockout(attempts: Int, lockedUntilMs: Long)

    @Query(
        "UPDATE store_settings SET cashierPinFailedAttempts = :attempts, " +
            "cashierPinLockedUntilMs = :lockedUntilMs WHERE id = 1"
    )
    suspend fun updateCashierPinLockout(attempts: Int, lockedUntilMs: Long)

    // --- Backup History ---
    @Query("SELECT * FROM backup_history ORDER BY createdAt DESC")
    fun observeBackupHistory(): Flow<List<BackupHistoryEntity>>

    @Query("SELECT * FROM backup_history ORDER BY createdAt DESC")
    suspend fun getAllBackupHistory(): List<BackupHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupHistory(entry: BackupHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupHistories(entries: List<BackupHistoryEntity>)

    @Query("DELETE FROM backup_history")
    suspend fun clearBackupHistory()

    // --- Promos ---
    @Query("SELECT * FROM promos ORDER BY isActive DESC, name ASC")
    fun observePromos(): Flow<List<PromoEntity>>

    @Query("SELECT * FROM promos ORDER BY isActive DESC, name ASC")
    suspend fun getAllPromos(): List<PromoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPromo(promo: PromoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPromos(promos: List<PromoEntity>)

    @Update
    suspend fun updatePromo(promo: PromoEntity)

    @Delete
    suspend fun deletePromo(promo: PromoEntity)

    @Query("DELETE FROM promos")
    suspend fun clearPromos()

    // --- Customers ---
    @Query("SELECT * FROM customers ORDER BY name ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY name ASC")
    suspend fun getAllCustomers(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE phone = :phone LIMIT 1")
    suspend fun getCustomerByPhone(phone: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers")
    suspend fun clearCustomers()

    // --- COA Accounts ---
    @Query("SELECT * FROM coa_accounts ORDER BY code ASC")
    fun observeCoaAccounts(): Flow<List<CoaAccountEntity>>

    @Query("SELECT * FROM coa_accounts ORDER BY code ASC")
    suspend fun getAllCoaAccounts(): List<CoaAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoaAccount(account: CoaAccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCoaAccounts(accounts: List<CoaAccountEntity>)

    @Update
    suspend fun updateCoaAccount(account: CoaAccountEntity)

    @Delete
    suspend fun deleteCoaAccount(account: CoaAccountEntity)

    @Query("DELETE FROM coa_accounts")
    suspend fun clearCoaAccounts()

    // --- Atomic Transactions ---
    @Transaction
    suspend fun completeSaleAtomic(
        cartItems: List<CartItem>,
        payments: List<SalePaymentInput>,
        cashTendered: Long,
        isDp: Boolean,
        note: String,
        appliedDiscount: AppliedDiscount? = null,
        customerName: String? = null,
        customerPhone: String? = null,
        now: Long = System.currentTimeMillis()
    ): SaleWithItems {
        val aggregated = CheckoutValidator.aggregateCart(cartItems)
        val allowNegativeStock = getStoreSettings()?.allowNegativeStock ?: false

        // Validasi produk dan stok segar dari database di dalam transaksi.
        val verifiedProducts = mutableMapOf<Long, ProductEntity>()
        for (item in aggregated) {
            val fresh = getProductById(item.product.id)
                ?: throw IllegalStateException("Produk '${item.product.name}' tidak ditemukan.")
            require(fresh.isActive) { "Produk '${fresh.name}' sedang nonaktif dan tidak bisa dijual." }
            require(fresh.sellPrice > 0L) { "Harga produk '${fresh.name}' tidak valid." }
            if (fresh.trackStock && !allowNegativeStock && (fresh.stock - item.qty) < -1e-6) {
                throw IllegalStateException("Stok '${fresh.name}' tidak cukup (sisa ${fresh.stock}).")
            }
            verifiedProducts[fresh.id] = fresh
        }

        val subtotalAmount = aggregated.sumOf {
            Math.round(verifiedProducts[it.product.id]!!.sellPrice * it.qty)
        }
        val discountAmount = CheckoutValidator.discountAmount(subtotalAmount, appliedDiscount)
        val totalAmount = subtotalAmount - discountAmount
        // Split: total terpakai = tagihan. DP: diterima < tagihan, sisa piutang.
        // Kembalian hanya dari tunai yang diserahkan di atas porsi tunai.
        val change = CheckoutValidator.validatePayments(payments, cashTendered, totalAmount, isDp)
        val actualPaid = payments.sumOf { it.amount }
        if (isDp) {
            require(!customerName.isNullOrBlank()) {
                "Nama pelanggan wajib diisi untuk DP agar sisa tagihan tercatat."
            }
        }
        val summaryMethod = when {
            isDp -> PaymentMethods.DP
            payments.size == 1 -> payments.first().method
            else -> PaymentMethods.SPLIT
        }

        // Nomor invoice dibuat di dalam transaksi yang sama dan dicek unik.
        val (startOfDay, endOfDay) = Formatters.dayBounds(now)
        var seq = countSalesInRange(startOfDay, endOfDay) + 1
        var invoiceNumber = Formatters.buildInvoiceNumber(seq, now)
        var attempts = 0
        while (countSalesByInvoice(invoiceNumber) > 0) {
            attempts += 1
            require(attempts <= 20) { "Gagal membuat nomor invoice unik. Coba lagi." }
            seq += 1
            invoiceNumber = Formatters.buildInvoiceNumber(seq, now)
        }

        val sale = SaleEntity(
            invoiceNumber = invoiceNumber,
            totalAmount = totalAmount,
            paidAmount = actualPaid,
            changeAmount = change,
            paymentMethod = summaryMethod,
            status = if (isDp) SaleStatuses.PARTIAL else SaleStatuses.PAID,
            note = note,
            createdAt = now,
            subtotalAmount = subtotalAmount,
            discountName = if (discountAmount > 0L) appliedDiscount?.name else null,
            discountType = if (discountAmount > 0L) appliedDiscount?.type else null,
            discountValue = if (discountAmount > 0L) (appliedDiscount?.value ?: 0L) else 0L,
            discountAmount = discountAmount,
            customerName = customerName?.trim()?.ifBlank { null },
            customerPhone = customerPhone?.trim()?.ifBlank { null }
        )
        // Insert ABORT: tabrakan invoice menolak transaksi baru, tidak menimpa lama.
        val saleId = insertSale(sale)

        val saleItems = mutableListOf<SaleItemEntity>()
        for (item in aggregated) {
            val prod = verifiedProducts[item.product.id]!!
            val subtotal = Math.round(prod.sellPrice * item.qty)
            saleItems += SaleItemEntity(
                saleId = saleId,
                productId = prod.id,
                productNameSnapshot = prod.name,
                unitSnapshot = prod.unit,
                unitPriceSnapshot = prod.sellPrice,
                unitCostSnapshot = prod.costPrice,
                qty = item.qty,
                subtotal = subtotal
            )
            if (prod.trackStock) {
                val after = CheckoutValidator.roundQty(prod.stock - item.qty)
                updateProduct(prod.copy(stock = after, updatedAt = now))
                insertStockMovement(
                    StockMovementEntity(
                        productId = prod.id,
                        productNameSnapshot = prod.name,
                        type = StockMovementTypes.SALE,
                        delta = -item.qty,
                        beforeStock = prod.stock,
                        afterStock = after,
                        reason = "Penjualan $invoiceNumber",
                        referenceId = invoiceNumber,
                        createdAt = now
                    )
                )
            }
        }
        insertSaleItems(saleItems)

        val paymentRows = payments.map {
            SalePaymentEntity(
                saleId = saleId,
                method = it.method,
                amount = it.amount,
                kind = if (isDp) PaymentKinds.DP else PaymentKinds.FULL,
                createdAt = now
            )
        }
        insertSalePayments(paymentRows)

        // Saldo kas hanya bertambah sebesar uang yang benar-benar diterima
        // pada kejadian ini, dialokasikan per kanal (tunai vs QRIS/transfer).
        // DP tidak menggelembungkan kas sebesar tagihan penuh.
        payments.groupBy { PaymentMethods.channelOf(it.method) }.forEach { (channel, rows) ->
            val amount = rows.sumOf { it.amount }
            if (amount > 0L) {
                val labels = rows.joinToString(" + ") { PaymentMethods.label(it.method) }
                insertCashEntry(
                    CashEntryEntity(
                        type = CashEntryTypes.PENJUALAN,
                        direction = "IN",
                        channel = channel,
                        amount = amount,
                        description = if (isDp) {
                            "DP penjualan $invoiceNumber ($labels), sisa piutang ${totalAmount - actualPaid}"
                        } else {
                            "Penjualan $invoiceNumber ($labels)"
                        },
                        referenceId = invoiceNumber,
                        createdAt = now
                    )
                )
            }
        }

        return SaleWithItems(sale = sale.copy(id = saleId), items = saleItems, payments = paymentRows)
    }

    /**
     * Lunasi sisa DP. Kas hanya bertambah sebesar sisa yang diterima sekarang,
     * jadi pendapatan/kas tidak dobel dengan DP awal.
     */
    @Transaction
    suspend fun settleSaleAtomic(
        saleId: Long,
        payments: List<SalePaymentInput>,
        cashTendered: Long,
        now: Long = System.currentTimeMillis()
    ): SaleWithItems {
        val sale = getSaleById(saleId) ?: throw IllegalStateException("Transaksi tidak ditemukan.")
        require(sale.status == SaleStatuses.PARTIAL) { "Transaksi ini tidak punya sisa DP." }
        val remaining = sale.remainingAmount
        require(remaining > 0L) { "Sisa tagihan sudah nol." }
        val change = CheckoutValidator.validatePayments(payments, cashTendered, remaining, isDp = false)

        val existing = getPaymentsForSale(saleId)
        val allMethods = (existing.map { it.method } + payments.map { it.method }).distinct()
        val summaryMethod = if (allMethods.size == 1) allMethods.first() else PaymentMethods.SPLIT
        val updated = markSaleSettled(
            saleId = saleId,
            paidAmount = sale.paidAmount + remaining,
            changeAmount = change,
            paymentMethod = summaryMethod
        )
        require(updated == 1) { "Transaksi sudah dilunasi atau dibatalkan." }

        val paymentRows = payments.map {
            SalePaymentEntity(
                saleId = saleId,
                method = it.method,
                amount = it.amount,
                kind = PaymentKinds.PELUNASAN,
                createdAt = now
            )
        }
        insertSalePayments(paymentRows)
        payments.groupBy { PaymentMethods.channelOf(it.method) }.forEach { (channel, rows) ->
            val amount = rows.sumOf { it.amount }
            if (amount > 0L) {
                val labels = rows.joinToString(" + ") { PaymentMethods.label(it.method) }
                insertCashEntry(
                    CashEntryEntity(
                        type = CashEntryTypes.PENJUALAN,
                        direction = "IN",
                        channel = channel,
                        amount = amount,
                        description = "Pelunasan DP ${sale.invoiceNumber} ($labels)",
                        referenceId = sale.invoiceNumber,
                        createdAt = now
                    )
                )
            }
        }
        val fresh = getSaleById(saleId) ?: sale
        return SaleWithItems(
            sale = fresh,
            items = getItemsForSale(saleId),
            payments = getPaymentsForSale(saleId)
        )
    }

    @Transaction
    suspend fun voidSaleAtomic(
        saleId: Long,
        reason: String,
        approvedBy: String? = "Owner",
        now: Long = System.currentTimeMillis()
    ) {
        val cleanReason = reason.trim()
        require(cleanReason.isNotEmpty()) { "Alasan pembatalan wajib diisi." }
        val sale = getSaleById(saleId) ?: throw IllegalStateException("Transaksi tidak ditemukan.")
        if (sale.status == SaleStatuses.VOID) return
        val approver = approvedBy?.trim()?.takeIf { it.isNotBlank() } ?: "Owner"

        // Tepat satu kali: hanya transaksi PAID/PARTIAL yang bisa menjadi VOID.
        val updated = markSaleVoidIfPaid(saleId, cleanReason, now, approver)
        if (updated == 0) return

        // Stok dikembalikan berdasarkan mutasi SALE yang benar-benar mengurangi
        // stok saat penjualan. Aturan ini konsisten walau trackStock diubah
        // setelah penjualan: yang dulu dikurangi, itu yang dikembalikan.
        val saleMovements = getStockMovementsByReference(sale.invoiceNumber, StockMovementTypes.SALE)
        val returnedByProduct = saleMovements
            .groupBy { it.productId }
            .mapValues { (_, movements) -> movements.sumOf { -it.delta } }
        val items = getItemsForSale(saleId)
        for ((productId, returnedQty) in returnedByProduct) {
            if (returnedQty <= 0.0) continue
            val snapshotName = items.firstOrNull { it.productId == productId }?.productNameSnapshot
                ?: saleMovements.firstOrNull { it.productId == productId }?.productNameSnapshot
                ?: "Produk"
            val prod = getProductById(productId)
            if (prod != null) {
                val after = CheckoutValidator.roundQty(prod.stock + returnedQty)
                updateProduct(prod.copy(stock = after, updatedAt = now))
                insertStockMovement(
                    StockMovementEntity(
                        productId = prod.id,
                        productNameSnapshot = prod.name,
                        type = StockMovementTypes.VOID_RETURN,
                        delta = returnedQty,
                        beforeStock = prod.stock,
                        afterStock = after,
                        reason = "VOID ${sale.invoiceNumber} ($approver): $cleanReason",
                        referenceId = sale.invoiceNumber,
                        createdAt = now
                    )
                )
            } else {
                // Produk sudah terhapus: stok tidak bisa dikembalikan ke produk,
                // tetapi pengembalian tetap dicatat sebagai mutasi audit.
                insertStockMovement(
                    StockMovementEntity(
                        productId = productId,
                        productNameSnapshot = snapshotName,
                        type = StockMovementTypes.VOID_RETURN,
                        delta = returnedQty,
                        beforeStock = 0.0,
                        afterStock = 0.0,
                        reason = "VOID ${sale.invoiceNumber} ($approver): $cleanReason (produk sudah terhapus)",
                        referenceId = sale.invoiceNumber,
                        createdAt = now
                    )
                )
            }
        }

        // Pembalik kas per kanal sebesar uang yang benar-benar pernah
        // diterima (split: per metode; DP belum lunas: hanya DP-nya).
        // Data lama tanpa baris pembayaran memakai metode tunggal lama.
        val receivedRows = getPaymentsForSale(saleId)
        val receivedByChannel: Map<String, Long> = if (receivedRows.isNotEmpty()) {
            receivedRows.groupBy { PaymentMethods.channelOf(it.method) }
                .mapValues { (_, rows) -> rows.sumOf { it.amount } }
        } else {
            val received = sale.paidAmount.coerceIn(0L, sale.totalAmount)
            if (received > 0L) {
                mapOf(PaymentMethods.channelOf(sale.paymentMethod) to received)
            } else {
                emptyMap()
            }
        }
        receivedByChannel.forEach { (channel, amount) ->
            if (amount > 0L) {
                insertCashEntry(
                    CashEntryEntity(
                        type = CashEntryTypes.VOID_PEMBALIK,
                        direction = "OUT",
                        channel = channel,
                        amount = amount,
                        description = "VOID ${sale.invoiceNumber} ($approver): $cleanReason",
                        referenceId = sale.invoiceNumber,
                        createdAt = now
                    )
                )
            }
        }
    }

    @Transaction
    suspend fun recordExpenseAtomic(
        amount: Long,
        categoryId: Long,
        categoryName: String,
        channel: String,
        merchantName: String,
        note: String,
        receiptImagePath: String?,
        rawOcrText: String?,
        itemsJson: String? = null,
        now: Long = System.currentTimeMillis()
    ) {
        val expenseId = insertExpense(
            ExpenseEntity(
                amount = amount,
                categoryId = categoryId,
                categoryNameSnapshot = categoryName,
                channel = channel,
                merchantName = merchantName.trim(),
                note = note.trim(),
                receiptImagePath = receiptImagePath,
                rawOcrText = rawOcrText,
                createdAt = now,
                itemsJson = itemsJson
            )
        )
        val desc = buildExpenseDescription(categoryName, merchantName, note)
        insertCashEntry(
            CashEntryEntity(
                type = CashEntryTypes.PENGELUARAN,
                direction = "OUT",
                channel = channel,
                amount = amount,
                description = desc,
                referenceId = "EXP-$expenseId",
                createdAt = now
            )
        )
    }

    @Transaction
    suspend fun updateExpenseAtomic(updated: ExpenseEntity) {
        updateExpense(updated)
        val ref = "EXP-${updated.id}"
        val existingCash = getCashEntryByReference(ref)
        val desc = buildExpenseDescription(updated.categoryNameSnapshot, updated.merchantName, updated.note)
        if (existingCash != null) {
            updateCashEntry(
                existingCash.copy(
                    amount = updated.amount,
                    channel = updated.channel,
                    description = desc
                )
            )
        }
    }

    @Transaction
    suspend fun deleteExpenseAtomic(expenseId: Long) {
        val existing = getExpenseById(expenseId) ?: return
        deleteExpense(existing)
        deleteCashEntryByReference("EXP-$expenseId")
    }

    private fun buildExpenseDescription(categoryName: String, merchantName: String, note: String): String {
        return buildString {
            append(categoryName)
            if (merchantName.isNotBlank()) append(" • ${merchantName.trim()}")
            if (note.isNotBlank()) append(" (${note.trim()})")
        }
    }

    @Transaction
    suspend fun recordTransferBetweenChannelsAtomic(
        fromChannel: String,
        amount: Long,
        note: String,
        now: Long = System.currentTimeMillis()
    ) {
        val toChannel = if (fromChannel == CashChannels.TUNAI) CashChannels.NON_TUNAI else CashChannels.TUNAI
        val suffix = if (note.isNotBlank()) " • ${note.trim()}" else ""
        insertCashEntry(
            CashEntryEntity(
                type = CashEntryTypes.MUTASI_TRANSFER,
                direction = "OUT",
                channel = fromChannel,
                amount = amount,
                description = "Transfer ke ${CashChannels.label(toChannel)}$suffix",
                createdAt = now
            )
        )
        insertCashEntry(
            CashEntryEntity(
                type = CashEntryTypes.MUTASI_TRANSFER,
                direction = "IN",
                channel = toChannel,
                amount = amount,
                description = "Transfer dari ${CashChannels.label(fromChannel)}$suffix",
                createdAt = now + 1
            )
        )
    }

    @Transaction
    suspend fun adjustStockAtomic(
        productId: Long,
        newStock: Double,
        reason: String,
        now: Long = System.currentTimeMillis()
    ) {
        require(newStock.isFinite() && newStock >= 0.0) { "Stok baru tidak valid." }
        require(reason.trim().isNotEmpty()) { "Alasan koreksi stok wajib diisi." }
        val prod = getProductById(productId) ?: throw IllegalStateException("Produk tidak ditemukan.")
        val roundedNew = CheckoutValidator.roundQty(newStock)
        val delta = CheckoutValidator.roundQty(roundedNew - prod.stock)
        if (delta == 0.0) return
        updateProduct(prod.copy(stock = roundedNew, updatedAt = now))
        insertStockMovement(
            StockMovementEntity(
                productId = prod.id,
                productNameSnapshot = prod.name,
                type = StockMovementTypes.ADJUSTMENT,
                delta = delta,
                beforeStock = prod.stock,
                afterStock = roundedNew,
                reason = reason.trim(),
                createdAt = now
            )
        )
    }

    @Transaction
    suspend fun saveProductAtomic(
        product: ProductEntity,
        isNew: Boolean,
        initialReason: String = "Stok awal produk",
        now: Long = System.currentTimeMillis()
    ): Long {
        require(product.name.trim().isNotEmpty()) { "Nama produk wajib diisi." }
        require(product.sellPrice > 0L) { "Harga jual harus lebih dari Rp0." }
        require(product.stock.isFinite() && product.stock >= 0.0) { "Stok produk tidak valid." }
        return if (isNew) {
            val id = insertProduct(product.copy(id = 0L, createdAt = now, updatedAt = now))
            if (product.trackStock && product.stock != 0.0) {
                insertStockMovement(
                    StockMovementEntity(
                        productId = id,
                        productNameSnapshot = product.name,
                        type = StockMovementTypes.INITIAL,
                        delta = product.stock,
                        beforeStock = 0.0,
                        afterStock = product.stock,
                        reason = initialReason,
                        createdAt = now
                    )
                )
            }
            id
        } else {
            val fresh = getProductById(product.id)
                ?: throw IllegalStateException("Produk tidak ditemukan.")
            // Stok tidak bisa diubah lewat form produk; perubahan stok wajib
            // lewat koreksi stok beralasan agar tercatat sebagai mutasi.
            updateProduct(
                product.copy(
                    stock = fresh.stock,
                    createdAt = fresh.createdAt,
                    updatedAt = now
                )
            )
            if (fresh.trackStock != product.trackStock) {
                insertStockMovement(
                    StockMovementEntity(
                        productId = fresh.id,
                        productNameSnapshot = fresh.name,
                        type = StockMovementTypes.ADJUSTMENT,
                        delta = 0.0,
                        beforeStock = fresh.stock,
                        afterStock = fresh.stock,
                        reason = if (product.trackStock) "Lacak stok diaktifkan" else "Lacak stok dinonaktifkan",
                        createdAt = now
                    )
                )
            }
            fresh.id
        }
    }

    @Transaction
    suspend fun insertSampleDataAtomic(now: Long = System.currentTimeMillis()): Int {
        val existingMovements = getAllStockMovements()
        val existingProducts = getAllProducts()
        require(existingProducts.none { SampleSeed.isSampleProduct(it, existingMovements) }) {
            "Data contoh sudah ada."
        }
        val categoriesByName = getAllCategories().associateBy { it.name }.toMutableMap()
        var inserted = 0
        for (sample in SampleSeed.products) {
            val categoryId = categoriesByName[sample.categoryName]?.id ?: run {
                val newId = insertCategory(CategoryEntity(name = sample.categoryName, createdAt = now))
                categoriesByName[sample.categoryName] =
                    CategoryEntity(id = newId, name = sample.categoryName, createdAt = now)
                newId
            }
            val productId = insertProduct(
                ProductEntity(
                    name = sample.name,
                    sku = sample.sku,
                    categoryId = categoryId,
                    sellPrice = sample.sellPrice,
                    costPrice = sample.costPrice,
                    unit = ProductUnits.PCS,
                    trackStock = true,
                    stock = sample.stock,
                    minStock = sample.minStock,
                    imageKey = sample.imageKey,
                    createdAt = now,
                    updatedAt = now
                )
            )
            insertStockMovement(
                StockMovementEntity(
                    productId = productId,
                    productNameSnapshot = sample.name,
                    type = StockMovementTypes.INITIAL,
                    delta = sample.stock,
                    beforeStock = 0.0,
                    afterStock = sample.stock,
                    reason = "Stok awal produk contoh",
                    referenceId = SampleSeed.SAMPLE_REFERENCE,
                    createdAt = now
                )
            )
            inserted += 1
        }
        return inserted
    }

    @Transaction
    suspend fun deleteSampleDataAtomic(): Int {
        val movements = getAllStockMovements()
        val sampleProducts = getAllProducts().filter { SampleSeed.isSampleProduct(it, movements) }
        var removed = 0
        for (product in sampleProducts) {
            if (countSalesForProduct(product.id) == 0) {
                deleteStockMovementsForProduct(product.id)
                deleteProduct(product)
            } else {
                // Sudah pernah terjual: nonaktifkan agar riwayat tetap utuh.
                updateProductActive(product.id, false, System.currentTimeMillis())
            }
            removed += 1
        }
        // Hapus kategori contoh yang sudah kosong.
        for (category in getAllCategories()) {
            if (category.name.startsWith("[Contoh]") && countProductsInCategory(category.id) == 0) {
                deleteCategory(category)
            }
        }
        return removed
    }

    @Transaction
    suspend fun replaceAllDataAtomic(
        categories: List<CategoryEntity>,
        products: List<ProductEntity>,
        sales: List<SaleEntity>,
        saleItems: List<SaleItemEntity>,
        stockMovements: List<StockMovementEntity>,
        expenseCategories: List<ExpenseCategoryEntity>,
        expenses: List<ExpenseEntity>,
        cashEntries: List<CashEntryEntity>,
        settings: StoreSettingsEntity,
        backupHistories: List<BackupHistoryEntity>,
        promos: List<PromoEntity> = emptyList(),
        customers: List<CustomerEntity> = emptyList(),
        coaAccounts: List<CoaAccountEntity> = emptyList(),
        salePayments: List<SalePaymentEntity> = emptyList(),
        productUnits: List<ProductUnitEntity> = emptyList(),
        restoreLog: BackupHistoryEntity
    ) {
        clearCategories()
        clearProducts()
        clearSales()
        clearSaleItems()
        clearStockMovements()
        clearExpenseCategories()
        clearExpenses()
        clearCashEntries()
        clearStoreSettings()
        clearBackupHistory()
        clearPromos()
        clearCustomers()
        clearCoaAccounts()
        clearSalePayments()
        clearProductUnits()

        if (categories.isNotEmpty()) insertCategories(categories)
        if (products.isNotEmpty()) insertProducts(products)
        if (sales.isNotEmpty()) insertSales(sales)
        if (saleItems.isNotEmpty()) insertSaleItems(saleItems)
        if (stockMovements.isNotEmpty()) insertStockMovements(stockMovements)
        if (expenseCategories.isNotEmpty()) insertExpenseCategories(expenseCategories)
        if (expenses.isNotEmpty()) insertExpenses(expenses)
        if (cashEntries.isNotEmpty()) insertCashEntries(cashEntries)
        upsertStoreSettings(settings)
        if (backupHistories.isNotEmpty()) insertBackupHistories(backupHistories)
        if (promos.isNotEmpty()) insertPromos(promos)
        if (customers.isNotEmpty()) insertCustomers(customers)
        if (coaAccounts.isNotEmpty()) insertCoaAccounts(coaAccounts)
        if (salePayments.isNotEmpty()) insertSalePayments(salePayments)
        if (productUnits.isNotEmpty()) insertProductUnits(productUnits)
        insertBackupHistory(restoreLog)
    }
}
