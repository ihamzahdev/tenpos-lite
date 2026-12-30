package com.ihamzah.tenposlite.data

import com.ihamzah.tenposlite.util.Formatters
import kotlinx.coroutines.flow.Flow

class TenPosRepository(private val dao: TenPosDao) {
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val products: Flow<List<ProductEntity>> = dao.observeProducts()
    val sales: Flow<List<SaleEntity>> = dao.observeSales()
    val saleItems: Flow<List<SaleItemEntity>> = dao.observeSaleItems()
    val stockMovements: Flow<List<StockMovementEntity>> = dao.observeStockMovements()
    val expenseCategories: Flow<List<ExpenseCategoryEntity>> = dao.observeExpenseCategories()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeExpenses()
    val cashEntries: Flow<List<CashEntryEntity>> = dao.observeCashEntries()
    val storeSettings: Flow<StoreSettingsEntity?> = dao.observeStoreSettings()
    val backupHistory: Flow<List<BackupHistoryEntity>> = dao.observeBackupHistory()
    val promos: Flow<List<PromoEntity>> = dao.observePromos()
    val customers: Flow<List<CustomerEntity>> = dao.observeCustomers()
    val coaAccounts: Flow<List<CoaAccountEntity>> = dao.observeCoaAccounts()

    suspend fun ensureSeeded() {
        TenPosDatabase.seedIfEmpty(dao)
    }

    suspend fun generateInvoiceNumber(now: Long = System.currentTimeMillis()): String {
        val (startOfDay, endOfDay) = Formatters.dayBounds(now)
        val seq = dao.countSalesInRange(startOfDay, endOfDay) + 1
        return Formatters.buildInvoiceNumber(seq, now)
    }

    suspend fun completeSale(
        cartItems: List<CartItem>,
        paymentMethod: String,
        paidAmount: Long,
        note: String,
        allowNegativeStock: Boolean,
        appliedDiscount: AppliedDiscount? = null,
        customerName: String? = null,
        customerPhone: String? = null
    ): SaleWithItems {
        val now = System.currentTimeMillis()
        val invoice = generateInvoiceNumber(now)
        return dao.completeSaleAtomic(
            invoiceNumber = invoice,
            cartItems = cartItems,
            paymentMethod = paymentMethod,
            paidAmount = paidAmount,
            note = note,
            allowNegativeStock = allowNegativeStock,
            appliedDiscount = appliedDiscount,
            customerName = customerName,
            customerPhone = customerPhone,
            now = now
        )
    }

    suspend fun voidSale(saleId: Long, reason: String, approvedBy: String? = "Owner") {
        dao.voidSaleAtomic(saleId, reason, approvedBy = approvedBy)
    }

    suspend fun getSaleWithItems(saleId: Long): SaleWithItems? {
        val sale = dao.getSaleById(saleId) ?: return null
        val items = dao.getItemsForSale(saleId)
        return SaleWithItems(sale, items)
    }

    suspend fun saveCategory(name: String, existingId: Long = 0L) {
        val trimmed = name.trim()
        if (existingId == 0L) {
            dao.insertCategory(CategoryEntity(name = trimmed))
        } else {
            dao.updateCategory(CategoryEntity(id = existingId, name = trimmed))
        }
    }

    suspend fun deleteCategory(category: CategoryEntity): Boolean {
        val count = dao.countProductsInCategory(category.id)
        if (count > 0) return false
        dao.deleteCategory(category)
        return true
    }

    suspend fun saveProduct(product: ProductEntity, isNew: Boolean, initialReason: String = "Stok awal produk") {
        val now = System.currentTimeMillis()
        if (isNew) {
            val id = dao.insertProduct(product.copy(createdAt = now, updatedAt = now))
            if (product.trackStock && product.stock != 0.0) {
                dao.insertStockMovement(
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
        } else {
            dao.updateProduct(product.copy(updatedAt = now))
        }
    }

    suspend fun canDeleteProductPermanently(productId: Long): Boolean {
        return dao.countSalesForProduct(productId) == 0
    }

    suspend fun deleteOrDeactivateProduct(product: ProductEntity): Boolean {
        return if (canDeleteProductPermanently(product.id)) {
            dao.deleteProduct(product)
            true // permanently deleted
        } else {
            dao.updateProduct(product.copy(isActive = false, updatedAt = System.currentTimeMillis()))
            false // deactivated instead
        }
    }

    suspend fun toggleProductActive(product: ProductEntity) {
        dao.updateProduct(product.copy(isActive = !product.isActive, updatedAt = System.currentTimeMillis()))
    }

    suspend fun adjustStock(productId: Long, newStock: Double, reason: String) {
        dao.adjustStockAtomic(productId, newStock, reason)
    }

    suspend fun saveExpenseCategory(name: String) {
        dao.insertExpenseCategory(ExpenseCategoryEntity(name = name.trim()))
    }

    suspend fun recordExpense(
        amount: Long,
        categoryId: Long,
        categoryName: String,
        channel: String,
        merchantName: String,
        note: String,
        receiptImagePath: String?,
        rawOcrText: String?,
        itemsJson: String? = null
    ) {
        dao.recordExpenseAtomic(
            amount = amount,
            categoryId = categoryId,
            categoryName = categoryName,
            channel = channel,
            merchantName = merchantName,
            note = note,
            receiptImagePath = receiptImagePath,
            rawOcrText = rawOcrText,
            itemsJson = itemsJson
        )
    }

    suspend fun updateExpense(expense: ExpenseEntity) {
        dao.updateExpenseAtomic(expense)
    }

    suspend fun deleteExpense(expenseId: Long) {
        dao.deleteExpenseAtomic(expenseId)
    }

    suspend fun recordOtherIncome(amount: Long, channel: String, description: String) {
        dao.insertCashEntry(
            CashEntryEntity(
                type = CashEntryTypes.PEMASUKAN_LAIN,
                direction = "IN",
                channel = channel,
                amount = amount,
                description = description.trim().ifBlank { "Pemasukan lain" }
            )
        )
    }

    suspend fun recordCapitalIn(amount: Long, channel: String, description: String) {
        dao.insertCashEntry(
            CashEntryEntity(
                type = CashEntryTypes.MUTASI_MODAL_MASUK,
                direction = "IN",
                channel = channel,
                amount = amount,
                description = description.trim().ifBlank { "Modal masuk" }
            )
        )
    }

    suspend fun recordOwnerDraw(amount: Long, channel: String, description: String) {
        dao.insertCashEntry(
            CashEntryEntity(
                type = CashEntryTypes.MUTASI_PRIVE,
                direction = "OUT",
                channel = channel,
                amount = amount,
                description = description.trim().ifBlank { "Pengambilan pribadi" }
            )
        )
    }

    suspend fun recordTransferBetweenChannels(fromChannel: String, amount: Long, note: String) {
        dao.recordTransferBetweenChannelsAtomic(fromChannel, amount, note)
    }

    suspend fun updateStoreSettings(settings: StoreSettingsEntity) {
        dao.upsertStoreSettings(settings)
    }

    suspend fun savePromo(promo: PromoEntity) {
        if (promo.id == 0L) {
            dao.insertPromo(promo.copy(createdAt = System.currentTimeMillis()))
        } else {
            dao.updatePromo(promo)
        }
    }

    suspend fun togglePromoActive(promo: PromoEntity) {
        dao.updatePromo(promo.copy(isActive = !promo.isActive))
    }

    suspend fun deletePromo(promo: PromoEntity) {
        dao.deletePromo(promo)
    }

    suspend fun saveCustomer(customer: CustomerEntity): CustomerEntity {
        val cleanName = customer.name.trim()
        val cleanPhone = customer.phone.trim()
        return if (customer.id == 0L) {
            val existing = if (cleanPhone.isNotBlank()) dao.getCustomerByPhone(cleanPhone) else null
            if (existing != null) {
                val updated = existing.copy(name = cleanName)
                dao.updateCustomer(updated)
                updated
            } else {
                val newId = dao.insertCustomer(CustomerEntity(name = cleanName, phone = cleanPhone))
                CustomerEntity(id = newId, name = cleanName, phone = cleanPhone)
            }
        } else {
            val updated = customer.copy(name = cleanName, phone = cleanPhone)
            dao.updateCustomer(updated)
            updated
        }
    }

    suspend fun deleteCustomer(customer: CustomerEntity) {
        dao.deleteCustomer(customer)
    }

    suspend fun importCustomersBulk(entries: List<Pair<String, String>>): Pair<Int, Int> {
        val existingPhones = dao.getAllCustomers().map { it.phone }.toMutableSet()
        val toInsert = mutableListOf<CustomerEntity>()
        var skipped = 0
        for ((name, phone) in entries) {
            val cleanName = name.trim()
            val cleanPhone = phone.trim()
            if (cleanName.isBlank() || cleanPhone.isBlank()) {
                skipped++
                continue
            }
            if (existingPhones.contains(cleanPhone)) {
                skipped++
                continue
            }
            existingPhones.add(cleanPhone)
            toInsert.add(CustomerEntity(name = cleanName, phone = cleanPhone))
        }
        if (toInsert.isNotEmpty()) {
            dao.insertCustomers(toInsert)
        }
        return toInsert.size to skipped
    }

    suspend fun saveCoaAccount(account: CoaAccountEntity) {
        if (account.id == 0L) {
            dao.insertCoaAccount(account.copy(code = account.code.trim(), name = account.name.trim()))
        } else {
            dao.updateCoaAccount(account.copy(code = account.code.trim(), name = account.name.trim()))
        }
    }

    suspend fun toggleCoaActive(account: CoaAccountEntity) {
        dao.updateCoaAccount(account.copy(isActive = !account.isActive))
    }

    suspend fun getSnapshot(): BackupPayloadData {
        return BackupPayloadData(
            categories = dao.getAllCategories(),
            products = dao.getAllProducts(),
            sales = dao.getAllSales(),
            saleItems = dao.getAllSaleItems(),
            stockMovements = dao.getAllStockMovements(),
            expenseCategories = dao.getAllExpenseCategories(),
            expenses = dao.getAllExpenses(),
            cashEntries = dao.getAllCashEntries(),
            storeSettings = dao.getStoreSettings() ?: StoreSettingsEntity(),
            backupHistory = dao.getAllBackupHistory(),
            promos = dao.getAllPromos(),
            customers = dao.getAllCustomers(),
            coaAccounts = dao.getAllCoaAccounts()
        )
    }

    suspend fun logBackupHistory(fileName: String, action: String, recordCount: Int, checksumShort: String) {
        dao.insertBackupHistory(
            BackupHistoryEntity(
                fileName = fileName,
                action = action,
                recordCount = recordCount,
                checksumShort = checksumShort
            )
        )
    }

    suspend fun restoreSnapshot(data: BackupPayloadData, fileName: String, checksumShort: String) {
        val log = BackupHistoryEntity(
            fileName = fileName,
            action = "RESTORE",
            recordCount = data.totalRecordCount(),
            checksumShort = checksumShort
        )
        dao.replaceAllDataAtomic(
            categories = data.categories,
            products = data.products,
            sales = data.sales,
            saleItems = data.saleItems,
            stockMovements = data.stockMovements,
            expenseCategories = data.expenseCategories,
            expenses = data.expenses,
            cashEntries = data.cashEntries,
            settings = data.storeSettings,
            backupHistories = data.backupHistory,
            promos = data.promos,
            customers = data.customers,
            coaAccounts = data.coaAccounts.ifEmpty { DefaultCoaSeed.accounts() },
            restoreLog = log
        )
    }
}

data class BackupPayloadData(
    val categories: List<CategoryEntity>,
    val products: List<ProductEntity>,
    val sales: List<SaleEntity>,
    val saleItems: List<SaleItemEntity>,
    val stockMovements: List<StockMovementEntity>,
    val expenseCategories: List<ExpenseCategoryEntity>,
    val expenses: List<ExpenseEntity>,
    val cashEntries: List<CashEntryEntity>,
    val storeSettings: StoreSettingsEntity,
    val backupHistory: List<BackupHistoryEntity>,
    val promos: List<PromoEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val coaAccounts: List<CoaAccountEntity> = emptyList()
) {
    fun totalRecordCount(): Int =
        categories.size + products.size + sales.size + saleItems.size +
            stockMovements.size + expenseCategories.size + expenses.size +
            cashEntries.size + 1 + backupHistory.size + promos.size + customers.size + coaAccounts.size
}
