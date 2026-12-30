package com.ihamzah.tenposlite.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("SELECT COUNT(*) FROM sale_items WHERE productId = :productId")
    suspend fun countSalesForProduct(productId: Long): Int

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    // --- Sales ---
    @Query("SELECT * FROM sales ORDER BY createdAt DESC")
    fun observeSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales ORDER BY createdAt DESC")
    suspend fun getAllSales(): List<SaleEntity>

    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1")
    suspend fun getSaleById(id: Long): SaleEntity?

    @Query("SELECT COUNT(*) FROM sales WHERE createdAt >= :startOfDay AND createdAt < :endOfDay")
    suspend fun countSalesInRange(startOfDay: Long, endOfDay: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovement(movement: StockMovementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovements(movements: List<StockMovementEntity>)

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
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
        invoiceNumber: String,
        cartItems: List<CartItem>,
        paymentMethod: String,
        paidAmount: Long,
        note: String,
        allowNegativeStock: Boolean,
        appliedDiscount: AppliedDiscount? = null,
        customerName: String? = null,
        customerPhone: String? = null,
        now: Long = System.currentTimeMillis()
    ): SaleWithItems {
        // Validate stocks fresh from DB inside transaction
        val verifiedProducts = mutableMapOf<Long, ProductEntity>()
        for (item in cartItems) {
            val fresh = getProductById(item.product.id)
                ?: throw IllegalStateException("Produk '${item.product.name}' tidak ditemukan.")
            if (fresh.trackStock && !allowNegativeStock && (fresh.stock - item.qty) < -1e-6) {
                throw IllegalStateException("Stok '${fresh.name}' tidak cukup (sisa ${fresh.stock}).")
            }
            verifiedProducts[fresh.id] = fresh
        }

        val subtotalAmount = cartItems.sumOf { Math.round(verifiedProducts[it.product.id]!!.sellPrice * it.qty) }
        val discountAmount = appliedDiscount?.let { disc ->
            when (disc.type) {
                DiscountTypes.PERCENT -> Math.round(subtotalAmount * (disc.value.coerceIn(0L, 100L) / 100.0))
                DiscountTypes.FIXED -> disc.value.coerceIn(0L, subtotalAmount)
                else -> disc.amount.coerceIn(0L, subtotalAmount)
            }
        }?.coerceIn(0L, subtotalAmount) ?: 0L
        val totalAmount = (subtotalAmount - discountAmount).coerceAtLeast(0L)
        val actualPaid = if (paymentMethod == PaymentMethods.TUNAI) paidAmount else totalAmount
        val change = if (paymentMethod == PaymentMethods.TUNAI) (actualPaid - totalAmount).coerceAtLeast(0L) else 0L

        val sale = SaleEntity(
            invoiceNumber = invoiceNumber,
            totalAmount = totalAmount,
            paidAmount = actualPaid,
            changeAmount = change,
            paymentMethod = paymentMethod,
            status = SaleStatuses.PAID,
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
        val saleId = insertSale(sale)

        val saleItems = mutableListOf<SaleItemEntity>()
        for (item in cartItems) {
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
                val after = ((prod.stock - item.qty) * 1000.0).let { Math.round(it) / 1000.0 }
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

        val channel = if (paymentMethod == PaymentMethods.TUNAI) CashChannels.TUNAI else CashChannels.NON_TUNAI
        insertCashEntry(
            CashEntryEntity(
                type = CashEntryTypes.PENJUALAN,
                direction = "IN",
                channel = channel,
                amount = totalAmount,
                description = "Penjualan $invoiceNumber (${PaymentMethods.label(paymentMethod)})",
                referenceId = invoiceNumber,
                createdAt = now
            )
        )

        return SaleWithItems(sale = sale.copy(id = saleId), items = saleItems)
    }

    @Transaction
    suspend fun voidSaleAtomic(
        saleId: Long,
        reason: String,
        approvedBy: String? = "Owner",
        now: Long = System.currentTimeMillis()
    ) {
        val sale = getSaleById(saleId) ?: throw IllegalStateException("Transaksi tidak ditemukan.")
        if (sale.status == SaleStatuses.VOID) return
        val items = getItemsForSale(saleId)
        val approver = approvedBy?.trim()?.takeIf { it.isNotBlank() } ?: "Owner"

        updateSale(
            sale.copy(
                status = SaleStatuses.VOID,
                voidReason = reason.trim(),
                voidedAt = now,
                voidApprovedBy = approver
            )
        )

        for (item in items) {
            val prod = getProductById(item.productId) ?: continue
            if (prod.trackStock) {
                val after = ((prod.stock + item.qty) * 1000.0).let { Math.round(it) / 1000.0 }
                updateProduct(prod.copy(stock = after, updatedAt = now))
                insertStockMovement(
                    StockMovementEntity(
                        productId = prod.id,
                        productNameSnapshot = prod.name,
                        type = StockMovementTypes.VOID_RETURN,
                        delta = item.qty,
                        beforeStock = prod.stock,
                        afterStock = after,
                        reason = "VOID ${sale.invoiceNumber} ($approver): ${reason.trim()}",
                        referenceId = sale.invoiceNumber,
                        createdAt = now
                    )
                )
            }
        }

        val channel = if (sale.paymentMethod == PaymentMethods.TUNAI) CashChannels.TUNAI else CashChannels.NON_TUNAI
        insertCashEntry(
            CashEntryEntity(
                type = CashEntryTypes.VOID_PEMBALIK,
                direction = "OUT",
                channel = channel,
                amount = sale.totalAmount,
                description = "VOID ${sale.invoiceNumber} ($approver): ${reason.trim()}",
                referenceId = sale.invoiceNumber,
                createdAt = now
            )
        )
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
        val prod = getProductById(productId) ?: throw IllegalStateException("Produk tidak ditemukan.")
        val roundedNew = Math.round(newStock * 1000.0) / 1000.0
        val delta = Math.round((roundedNew - prod.stock) * 1000.0) / 1000.0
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
        insertBackupHistory(restoreLog)
    }
}
