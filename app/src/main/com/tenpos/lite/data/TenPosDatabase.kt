package com.tenpos.lite.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
        CoaAccountEntity::class,
        SalePaymentEntity::class,
        ProductUnitEntity::class
    ],
    version = 11,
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

                // Tidak ada PIN bawaan. Bila PIN lama ada, pakai sebagai PIN Owner;
                // PIN Kasir dikosongkan dan wajib dibuat Owner pada onboarding/ganti PIN.
                if (!legacyHash.isNullOrBlank() && !legacySalt.isNullOrBlank()) {
                    db.execSQL(
                        "UPDATE `store_settings` SET `ownerPinHash` = ?, `ownerPinSalt` = ? WHERE `id` = 1",
                        arrayOf<Any>(legacyHash, legacySalt)
                    )
                }
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Instalasi lama dianggap sudah onboarding, tetapi wajib mengganti
                // PIN sekali karena versi lama memakai PIN bawaan bersama.
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `onboardingCompleted` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `pinChangeRequired` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `ownerPinFailedAttempts` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `ownerPinLockedUntilMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `cashierPinFailedAttempts` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `cashierPinLockedUntilMs` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Mode akun: instalasi lama yang sudah punya PIN Kasir tetap
                // TIM; yang belum punya PIN Kasir menjadi SOLO dan tidak
                // dipaksa onboarding ulang (onboardingCompleted tidak disentuh).
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `accountMode` TEXT NOT NULL DEFAULT 'TIM'")
                db.execSQL(
                    "UPDATE `store_settings` SET `accountMode` = 'SOLO' " +
                        "WHERE `cashierPinHash` IS NULL OR `cashierPinHash` = ''"
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Rincian pembayaran per metode (split payment & DP).
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sale_payments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `saleId` INTEGER NOT NULL,
                        `method` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `kind` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_payments_saleId` ON `sale_payments` (`saleId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_payments_createdAt` ON `sale_payments` (`createdAt`)")
                // Backfill deskriptif dari penjualan lama: nominal terpakai
                // dibatasi total tagihan (tunai lama menyimpan uang diserahkan
                // termasuk kembalian). Entri kas lama tidak disentuh, jadi
                // saldo tidak dobel.
                db.execSQL(
                    """
                    INSERT INTO `sale_payments` (`saleId`, `method`, `amount`, `kind`, `createdAt`)
                    SELECT `id`, `paymentMethod`,
                           CASE WHEN `paidAmount` > `totalAmount` THEN `totalAmount` ELSE `paidAmount` END,
                           'FULL', `createdAt`
                    FROM `sales`
                    WHERE `totalAmount` > 0 AND `paidAmount` > 0
                      AND `paymentMethod` IN ('TUNAI', 'QRIS', 'TRANSFER')
                    """.trimIndent()
                )

                // Satuan produk yang bisa dikelola pengguna.
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `product_units` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `allowsDecimal` INTEGER NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_product_units_name` ON `product_units` (`name`)")
                val now = System.currentTimeMillis()
                DefaultUnitSeed.units(now).forEach { unit ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO `product_units` (`name`, `allowsDecimal`, `isDefault`, `createdAt`) VALUES (?, ?, ?, ?)",
                        arrayOf<Any>(unit.name, if (unit.allowsDecimal) 1 else 0, 1, unit.createdAt)
                    )
                }
                // Satuan custom yang sudah dipakai produk lama ikut terdaftar.
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `product_units` (`name`, `allowsDecimal`, `isDefault`, `createdAt`)
                    SELECT DISTINCT `unit`, CASE WHEN `unit` = 'pcs' THEN 0 ELSE 1 END, 0, ?
                    FROM `products` WHERE TRIM(`unit`) <> ''
                    """.trimIndent(),
                    arrayOf<Any>(now)
                )

                // COA neraca: piutang, hutang, modal awal (tanpa duplikat).
                DefaultCoaSeed.accounts(now)
                    .filter { it.code in setOf("1-101", "2-101", "3-101") }
                    .forEach { acc ->
                        db.execSQL(
                            "INSERT OR IGNORE INTO `coa_accounts` (`code`, `name`, `group`, `isActive`, `createdAt`) VALUES (?, ?, ?, ?, ?)",
                            arrayOf<Any>(acc.code, acc.name, acc.group, 1, acc.createdAt)
                        )
                    }
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Catatan persetujuan legal + pilihan laporan bug. Nilai awal
                // kosong/mati agar instalasi lama tidak dianggap sudah
                // menyetujui dokumen yang belum pernah mereka lihat.
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `termsVersion` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `privacyVersion` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `legalConsentAcceptedAtMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `store_settings` ADD COLUMN `bugReportsEnabled` INTEGER NOT NULL DEFAULT 0")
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
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11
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
                // Instalasi baru mulai kosong: tanpa PIN bawaan, tanpa produk
                // contoh, dan tanpa identitas/rekening contoh. Pengguna mengisi
                // semuanya lewat onboarding sebelum masuk dashboard.
                dao.upsertStoreSettings(
                    StoreSettingsEntity(
                        onboardingCompleted = false,
                        pinChangeRequired = false,
                        accountMode = AccountModes.SOLO,
                        requirePinLoginOnLaunch = true
                    )
                )
                // Kategori generik saja (bukan data usaha nyata).
                dao.insertCategory(CategoryEntity(name = "Minuman"))
                dao.insertCategory(CategoryEntity(name = "Makanan"))
                dao.insertCategory(CategoryEntity(name = "Snack & Roti"))
                val expenseDefaults = listOf(
                    "Bahan Baku",
                    "Operasional",
                    "Kemasan",
                    "Transportasi",
                    "Peralatan",
                    "Lainnya"
                )
                dao.insertExpenseCategories(expenseDefaults.map { ExpenseCategoryEntity(name = it) })
                dao.insertCoaAccounts(DefaultCoaSeed.accounts())
                dao.insertProductUnits(DefaultUnitSeed.units())
                return
            }

            // Instalasi lama: pastikan satuan bawaan & COA neraca ada
            // (idempoten, tidak menimpa data pengguna).
            dao.insertProductUnits(DefaultUnitSeed.units())
            dao.insertCoaAccounts(
                DefaultCoaSeed.accounts().filter { it.code in setOf("1-101", "2-101", "3-101") }
            )

            // Instalasi lama: bersihkan identitas contoh bawaan versi lama hanya
            // bila seluruh field masih persis sama dengan bawaan lama. Data yang
            // sudah diubah pengguna tidak disentuh.
            if (
                existingSettings.storeName == LEGACY_SAMPLE_STORE_NAME &&
                existingSettings.storeAddress == LEGACY_SAMPLE_ADDRESS &&
                existingSettings.storePhone == LEGACY_SAMPLE_PHONE &&
                existingSettings.bankName == LEGACY_SAMPLE_BANK &&
                existingSettings.bankAccountNumber == LEGACY_SAMPLE_ACCOUNT &&
                existingSettings.bankAccountHolder == LEGACY_SAMPLE_STORE_NAME
            ) {
                dao.upsertStoreSettings(
                    existingSettings.copy(
                        storeName = "",
                        storeAddress = "",
                        storePhone = "",
                        bankName = "",
                        bankAccountNumber = "",
                        bankAccountHolder = ""
                    )
                )
            }
        }

        // Nilai bawaan versi lama, hanya untuk mendeteksi dan membersihkan
        // identitas contoh pada instalasi lama. Bukan data yang dipakai aplikasi.
        private const val LEGACY_SAMPLE_STORE_NAME = "TenPOS Store"
        private const val LEGACY_SAMPLE_ADDRESS = "Jl. Merdeka No. 10, Bandung"
        private const val LEGACY_SAMPLE_PHONE = "0812-3456-7890"
        private const val LEGACY_SAMPLE_BANK = "BCA"
        private const val LEGACY_SAMPLE_ACCOUNT = "1234567890"
    }
}
