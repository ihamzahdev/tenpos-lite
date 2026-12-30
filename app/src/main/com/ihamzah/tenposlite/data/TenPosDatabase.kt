package com.ihamzah.tenposlite.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ihamzah.tenposlite.util.CryptoUtil

@Database(
    entities = [
        CategoryEntity::class,
        ProductEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        StockMovementEntity::class,
        ExpenseCategoryEntity::class,
        ExpenseEntity::class,
        CashEntryEntity::class,
        StoreSettingsEntity::class,
        BackupHistoryEntity::class,
        PromoEntity::class,
        CustomerEntity::class,
        CoaAccountEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class TenPosDatabase : RoomDatabase() {
    abstract fun tenPosDao(): TenPosDao

    companion object {
        @Volatile
        private var INSTANCE: TenPosDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE store_settings ADD COLUMN receiptFooter TEXT NOT NULL DEFAULT 'Terima kasih sudah berbelanja!'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN showLogoOnReceipt INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN autoPrintReceipt INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `promos` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `code` TEXT NOT NULL,
                        `discountType` TEXT NOT NULL,
                        `discountValue` INTEGER NOT NULL,
                        `minPurchase` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_promos_isActive` ON `promos` (`isActive`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_promos_code` ON `promos` (`code`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `customers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_customers_name` ON `customers` (`name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_customers_phone` ON `customers` (`phone`)")

                db.execSQL("ALTER TABLE `sales` ADD COLUMN `subtotalAmount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `sales` SET `subtotalAmount` = `totalAmount` WHERE `subtotalAmount` = 0")
                db.execSQL("ALTER TABLE `sales` ADD COLUMN `discountName` TEXT")
                db.execSQL("ALTER TABLE `sales` ADD COLUMN `discountType` TEXT")
                db.execSQL("ALTER TABLE `sales` ADD COLUMN `discountValue` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `sales` ADD COLUMN `discountAmount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `sales` ADD COLUMN `customerName` TEXT")
                db.execSQL("ALTER TABLE `sales` ADD COLUMN `customerPhone` TEXT")

                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `autoOpenWhatsAppAfterSale` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `storeLogoPath` TEXT")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `printMethod` TEXT NOT NULL DEFAULT 'SYSTEM_PRINT'")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `lastPrinterName` TEXT")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `lastPrinterAddress` TEXT")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `expenses` ADD COLUMN `itemsJson` TEXT")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `coa_accounts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `code` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `group` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_coa_accounts_code` ON `coa_accounts` (`code`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_coa_accounts_group` ON `coa_accounts` (`group`)")
                val now = System.currentTimeMillis()
                DefaultCoaSeed.accounts(now).forEach { acc ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO `coa_accounts` (`code`, `name`, `group`, `isActive`, `createdAt`) VALUES (?, ?, ?, ?, ?)",
                        arrayOf<Any>(acc.code, acc.name, acc.group, if (acc.isActive) 1 else 0, acc.createdAt)
                    )
                }
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `sales` ADD COLUMN `voidApprovedBy` TEXT")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `ownerPinHash` TEXT")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `ownerPinSalt` TEXT")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `cashierPinHash` TEXT")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `cashierPinSalt` TEXT")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `requirePinLoginOnLaunch` INTEGER NOT NULL DEFAULT 1")

                var legacyHash: String? = null
                var legacySalt: String? = null
                db.query("SELECT `pinHash`, `pinSalt` FROM `store_settings` WHERE `id` = 1").use { cursor ->
                    if (cursor.moveToFirst()) {
                        legacyHash = if (cursor.isNull(0)) null else cursor.getString(0)
                        legacySalt = if (cursor.isNull(1)) null else cursor.getString(1)
                    }
                }

                val ownerSalt: String
                val ownerHash: String
                if (!legacyHash.isNullOrBlank() && !legacySalt.isNullOrBlank()) {
                    ownerHash = legacyHash!!
                    ownerSalt = legacySalt!!
                } else {
                    ownerSalt = CryptoUtil.generateSaltHex()
                    ownerHash = CryptoUtil.hashPin(CryptoUtil.DEFAULT_OWNER_PIN, ownerSalt)
                }
                val cashierSalt = CryptoUtil.generateSaltHex()
                val cashierHash = CryptoUtil.hashPin(CryptoUtil.DEFAULT_CASHIER_PIN, cashierSalt)

                db.execSQL(
                    "UPDATE `store_settings` SET `ownerPinHash` = ?, `ownerPinSalt` = ?, `cashierPinHash` = ?, `cashierPinSalt` = ? WHERE `id` = 1",
                    arrayOf<Any>(ownerHash, ownerSalt, cashierHash, cashierSalt)
                )
            }
        }

        fun getInstance(context: Context): TenPosDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TenPosDatabase::class.java,
                    "tenpos_offline.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .fallbackToDestructiveMigration(false)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun seedIfEmpty(dao: TenPosDao) {
            val existingSettings = dao.getStoreSettings()
            if (existingSettings == null) {
                val ownerSalt = CryptoUtil.generateSaltHex()
                val ownerHash = CryptoUtil.hashPin(CryptoUtil.DEFAULT_OWNER_PIN, ownerSalt)
                val cashierSalt = CryptoUtil.generateSaltHex()
                val cashierHash = CryptoUtil.hashPin(CryptoUtil.DEFAULT_CASHIER_PIN, cashierSalt)
                dao.upsertStoreSettings(
                    StoreSettingsEntity(
                        ownerPinHash = ownerHash,
                        ownerPinSalt = ownerSalt,
                        cashierPinHash = cashierHash,
                        cashierPinSalt = cashierSalt,
                        requirePinLoginOnLaunch = true
                    )
                )
            } else if (
                existingSettings.ownerPinHash.isNullOrBlank() ||
                existingSettings.ownerPinSalt.isNullOrBlank() ||
                existingSettings.cashierPinHash.isNullOrBlank() ||
                existingSettings.cashierPinSalt.isNullOrBlank()
            ) {
                val ownerSalt = existingSettings.ownerPinSalt?.takeIf { it.isNotBlank() }
                    ?: existingSettings.pinSalt?.takeIf { it.isNotBlank() }
                    ?: CryptoUtil.generateSaltHex()
                val ownerHash = existingSettings.ownerPinHash?.takeIf { it.isNotBlank() }
                    ?: existingSettings.pinHash?.takeIf { it.isNotBlank() }
                    ?: CryptoUtil.hashPin(CryptoUtil.DEFAULT_OWNER_PIN, ownerSalt)
                val cashierSalt = existingSettings.cashierPinSalt?.takeIf { it.isNotBlank() }
                    ?: CryptoUtil.generateSaltHex()
                val cashierHash = existingSettings.cashierPinHash?.takeIf { it.isNotBlank() }
                    ?: CryptoUtil.hashPin(CryptoUtil.DEFAULT_CASHIER_PIN, cashierSalt)
                dao.upsertStoreSettings(
                    existingSettings.copy(
                        ownerPinHash = ownerHash,
                        ownerPinSalt = ownerSalt,
                        cashierPinHash = cashierHash,
                        cashierPinSalt = cashierSalt
                    )
                )
            }

            if (dao.getAllCategories().isEmpty()) {
                val catMinuman = dao.insertCategory(CategoryEntity(name = "Minuman"))
                val catMakanan = dao.insertCategory(CategoryEntity(name = "Makanan"))
                val catSnack = dao.insertCategory(CategoryEntity(name = "Snack & Roti"))

                if (dao.getAllProducts().isEmpty()) {
                    val now = System.currentTimeMillis()
                    val seedProducts = listOf(
                        ProductEntity(
                            name = "Kopi",
                            sku = "MN-001",
                            categoryId = catMinuman,
                            sellPrice = 8_000L,
                            costPrice = 3_500L,
                            unit = ProductUnits.PCS,
                            trackStock = true,
                            stock = 40.0,
                            minStock = 10.0,
                            imageKey = "img_prod_kopi",
                            createdAt = now,
                            updatedAt = now
                        ),
                        ProductEntity(
                            name = "Roti",
                            sku = "SN-001",
                            categoryId = catSnack,
                            sellPrice = 5_000L,
                            costPrice = 2_500L,
                            unit = ProductUnits.PCS,
                            trackStock = true,
                            stock = 25.0,
                            minStock = 6.0,
                            imageKey = "img_prod_roti",
                            createdAt = now,
                            updatedAt = now
                        ),
                        ProductEntity(
                            name = "Teh",
                            sku = "MN-002",
                            categoryId = catMinuman,
                            sellPrice = 4_000L,
                            costPrice = 1_500L,
                            unit = ProductUnits.PCS,
                            trackStock = true,
                            stock = 50.0,
                            minStock = 10.0,
                            imageKey = "img_prod_teh",
                            createdAt = now,
                            updatedAt = now
                        ),
                        ProductEntity(
                            name = "Air Mineral",
                            sku = "MN-003",
                            categoryId = catMinuman,
                            sellPrice = 3_000L,
                            costPrice = 1_800L,
                            unit = ProductUnits.PCS,
                            trackStock = true,
                            stock = 60.0,
                            minStock = 12.0,
                            imageKey = "",
                            createdAt = now,
                            updatedAt = now
                        ),
                        ProductEntity(
                            name = "Nasi",
                            sku = "MK-001",
                            categoryId = catMakanan,
                            sellPrice = 12_000L,
                            costPrice = 6_000L,
                            unit = ProductUnits.PCS,
                            trackStock = true,
                            stock = 30.0,
                            minStock = 8.0,
                            imageKey = "img_prod_nasi",
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                    for (prod in seedProducts) {
                        val id = dao.insertProduct(prod)
                        dao.insertStockMovement(
                            StockMovementEntity(
                                productId = id,
                                productNameSnapshot = prod.name,
                                type = StockMovementTypes.INITIAL,
                                delta = prod.stock,
                                beforeStock = 0.0,
                                afterStock = prod.stock,
                                reason = "Stok awal produk contoh",
                                createdAt = now
                            )
                        )
                    }
                }
            }

            if (dao.getAllExpenseCategories().isEmpty()) {
                val defaults = listOf(
                    "Bahan Baku",
                    "Operasional",
                    "Kemasan",
                    "Transportasi",
                    "Peralatan",
                    "Lainnya"
                )
                dao.insertExpenseCategories(defaults.map { ExpenseCategoryEntity(name = it) })
            }

            if (dao.getAllCoaAccounts().isEmpty()) {
                dao.insertCoaAccounts(DefaultCoaSeed.accounts())
            }
        }
    }
}
