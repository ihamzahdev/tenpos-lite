package com.tenpos.lite.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object ProductUnits {
    const val PCS = "pcs"
    const val KG = "kg"
    const val LITER = "liter"
    const val METER = "meter"
    val ALL = listOf(PCS, KG, LITER, METER)

    // Satuan bawaan lama: hanya pcs yang bulat. Satuan custom membawa flag
    // desimalnya sendiri di tabel product_units.
    fun allowsDecimal(unit: String): Boolean = unit != PCS
}

@Entity(tableName = "product_units", indices = [Index(value = ["name"], unique = true)])
data class ProductUnitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val allowsDecimal: Boolean = false,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

object DefaultUnitSeed {
    fun units(now: Long = System.currentTimeMillis()): List<ProductUnitEntity> = listOf(
        ProductUnitEntity(name = ProductUnits.PCS, allowsDecimal = false, isDefault = true, createdAt = now),
        ProductUnitEntity(name = ProductUnits.KG, allowsDecimal = true, isDefault = true, createdAt = now),
        ProductUnitEntity(name = ProductUnits.LITER, allowsDecimal = true, isDefault = true, createdAt = now),
        ProductUnitEntity(name = ProductUnits.METER, allowsDecimal = true, isDefault = true, createdAt = now)
    )
}

object PaymentMethods {
    const val TUNAI = "TUNAI"
    const val QRIS = "QRIS"
    const val TRANSFER = "TRANSFER"
    // Nilai ringkasan di sales.paymentMethod untuk transaksi multi-metode/DP.
    const val SPLIT = "SPLIT"
    const val DP = "DP"

    val ALL = listOf(TUNAI, QRIS, TRANSFER)

    fun label(code: String): String = when (code) {
        TUNAI -> "Tunai"
        QRIS -> "QRIS Statis"
        TRANSFER -> "Transfer"
        SPLIT -> "Split Payment"
        DP -> "DP / Belum Lunas"
        else -> code
    }

    fun channelOf(method: String): String =
        if (method == TUNAI) CashChannels.TUNAI else CashChannels.NON_TUNAI
}

/** Satu baris pembayaran yang benar-benar diterima untuk sebuah penjualan. */
@Entity(
    tableName = "sale_payments",
    indices = [Index(value = ["saleId"]), Index(value = ["createdAt"])]
)
data class SalePaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: Long,
    val method: String, // TUNAI, QRIS, TRANSFER
    val amount: Long, // nominal terpakai (tunai sudah dikurangi kembalian)
    val kind: String = PaymentKinds.FULL, // FULL, DP, PELUNASAN
    val createdAt: Long = System.currentTimeMillis()
)

object PaymentKinds {
    const val FULL = "FULL"
    const val DP = "DP"
    const val PELUNASAN = "PELUNASAN"

    fun label(code: String): String = when (code) {
        DP -> "DP"
        PELUNASAN -> "Pelunasan"
        else -> "Lunas"
    }
}

/** Input pembayaran dari checkout/pelunasan sebelum disimpan. */
data class SalePaymentInput(
    val method: String,
    val amount: Long
)

object CashChannels {
    const val TUNAI = "TUNAI"
    const val NON_TUNAI = "NON_TUNAI"

    fun label(code: String): String = when (code) {
        TUNAI -> "Kas Tunai"
        NON_TUNAI -> "QRIS / Transfer"
        else -> code
    }
}

object CashEntryTypes {
    const val PENJUALAN = "PENJUALAN"
    const val PEMASUKAN_LAIN = "PEMASUKAN_LAIN"
    const val PENGELUARAN = "PENGELUARAN"
    const val MUTASI_MODAL_MASUK = "MUTASI_MODAL_MASUK"
    const val MUTASI_PRIVE = "MUTASI_PRIVE"
    const val MUTASI_TRANSFER = "MUTASI_TRANSFER"
    const val VOID_PEMBALIK = "VOID_PEMBALIK"

    fun label(code: String): String = when (code) {
        PENJUALAN -> "Penjualan"
        PEMASUKAN_LAIN -> "Pemasukan Lain"
        PENGELUARAN -> "Pengeluaran"
        MUTASI_MODAL_MASUK -> "Modal Masuk"
        MUTASI_PRIVE -> "Ambil Pribadi"
        MUTASI_TRANSFER -> "Transfer Antar Kas"
        VOID_PEMBALIK -> "Pembatalan Transaksi"
        else -> code
    }
}

object SaleStatuses {
    const val PAID = "PAID"
    const val PARTIAL = "PARTIAL" // DP diterima, sisa jadi piutang
    const val VOID = "VOID"

    fun label(code: String): String = when (code) {
        PARTIAL -> "DP / Belum Lunas"
        VOID -> "Dibatalkan"
        else -> "Lunas"
    }

    /** Penjualan yang barangnya sudah diserahkan (lunas maupun DP). */
    fun isSale(code: String): Boolean = code == PAID || code == PARTIAL
}

object AccountModes {
    const val SOLO = "SOLO"
    const val TIM = "TIM"
}

object UserRoles {
    const val OWNER = "OWNER"
    const val KASIR = "KASIR"

    fun label(role: String?): String = when (role) {
        OWNER -> "Owner"
        KASIR -> "Kasir"
        else -> ""
    }
}

object DiscountTypes {
    const val PERCENT = "PERCENT"
    const val FIXED = "FIXED"

    fun label(code: String?): String = when (code) {
        PERCENT -> "%"
        FIXED -> "Rp"
        else -> ""
    }
}

object PrintMethods {
    const val SYSTEM_PRINT = "SYSTEM_PRINT"
    const val BLUETOOTH = "BLUETOOTH"
    const val RAWBT = "RAWBT"

    fun label(code: String): String = when (code) {
        BLUETOOTH -> "Printer Bluetooth"
        RAWBT -> "Aplikasi RawBT"
        else -> "Cetak via Sistem HP"
    }
}

object StockMovementTypes {
    const val INITIAL = "INITIAL"
    const val SALE = "SALE"
    const val VOID_RETURN = "VOID_RETURN"
    const val ADJUSTMENT = "ADJUSTMENT"

    fun label(code: String): String = when (code) {
        INITIAL -> "Stok Awal"
        SALE -> "Penjualan"
        VOID_RETURN -> "Batal Transaksi"
        ADJUSTMENT -> "Koreksi Stok"
        else -> code
    }
}

object CoaGroups {
    const val ASSET = "ASSET"
    const val LIABILITY = "LIABILITY"
    const val EQUITY = "EQUITY"
    const val REVENUE = "REVENUE"
    const val COGS = "COGS"
    const val OPEX = "OPEX"

    val ALL = listOf(ASSET, LIABILITY, EQUITY, REVENUE, COGS, OPEX)

    fun label(code: String): String = when (code) {
        ASSET -> "Aset"
        LIABILITY -> "Kewajiban / Hutang"
        EQUITY -> "Modal"
        REVENUE -> "Pendapatan"
        COGS -> "Biaya Bahan / Modal Produk"
        OPEX -> "Biaya Operasional"
        else -> code
    }

    fun shortLabel(code: String): String = when (code) {
        ASSET -> "Aset"
        LIABILITY -> "Hutang"
        EQUITY -> "Modal"
        REVENUE -> "Pendapatan"
        COGS -> "Biaya Bahan"
        OPEX -> "Operasional"
        else -> code
    }
}

@Entity(
    tableName = "coa_accounts",
    indices = [Index(value = ["code"], unique = true), Index(value = ["group"])]
)
data class CoaAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val group: String, // REVENUE, COGS, OPEX
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

object DefaultCoaSeed {
    fun accounts(now: Long = System.currentTimeMillis()): List<CoaAccountEntity> = listOf(
        // Aset, kewajiban, modal (neraca sederhana)
        CoaAccountEntity(code = "1-101", name = "Piutang Usaha", group = CoaGroups.ASSET, isActive = true, createdAt = now),
        CoaAccountEntity(code = "2-101", name = "Hutang Usaha", group = CoaGroups.LIABILITY, isActive = true, createdAt = now),
        CoaAccountEntity(code = "3-101", name = "Modal Awal Pemilik", group = CoaGroups.EQUITY, isActive = true, createdAt = now),
        // Pendapatan (REVENUE)
        CoaAccountEntity(code = "4-101", name = "Penjualan Produk", group = CoaGroups.REVENUE, isActive = true, createdAt = now),
        CoaAccountEntity(code = "4-102", name = "Pemasukan Lain-lain", group = CoaGroups.REVENUE, isActive = true, createdAt = now),
        // HPP / Biaya Pokok (COGS)
        CoaAccountEntity(code = "5-101", name = "Bahan Baku & Persediaan", group = CoaGroups.COGS, isActive = true, createdAt = now),
        CoaAccountEntity(code = "5-102", name = "Kemasan Produk", group = CoaGroups.COGS, isActive = true, createdAt = now),
        // Beban Operasional (OPEX)
        CoaAccountEntity(code = "6-101", name = "Gaji & Upah", group = CoaGroups.OPEX, isActive = true, createdAt = now),
        CoaAccountEntity(code = "6-102", name = "Listrik, Air & Internet", group = CoaGroups.OPEX, isActive = true, createdAt = now),
        CoaAccountEntity(code = "6-103", name = "Sewa Tempat", group = CoaGroups.OPEX, isActive = true, createdAt = now),
        CoaAccountEntity(code = "6-104", name = "Transportasi & Bensin", group = CoaGroups.OPEX, isActive = true, createdAt = now),
        CoaAccountEntity(code = "6-105", name = "Perlengkapan & Kebersihan", group = CoaGroups.OPEX, isActive = true, createdAt = now),
        CoaAccountEntity(code = "6-106", name = "Promosi & Iklan", group = CoaGroups.OPEX, isActive = true, createdAt = now),
        CoaAccountEntity(code = "6-107", name = "Pemeliharaan Peralatan", group = CoaGroups.OPEX, isActive = true, createdAt = now),
        CoaAccountEntity(code = "6-199", name = "Beban Lain-lain", group = CoaGroups.OPEX, isActive = true, createdAt = now)
    )
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "products",
    indices = [Index(value = ["categoryId"]), Index(value = ["isActive"])]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sku: String = "",
    val categoryId: Long,
    val sellPrice: Long, // integer Rupiah
    val costPrice: Long? = null, // integer Rupiah (HPP, opsional)
    val unit: String = ProductUnits.PCS,
    val trackStock: Boolean = true,
    val stock: Double = 0.0,
    val minStock: Double = 5.0,
    val imageKey: String = "", // bundled drawable key or local path
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sales",
    indices = [Index(value = ["invoiceNumber"], unique = true), Index(value = ["createdAt"])]
)
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val totalAmount: Long, // integer Rupiah (total akhir setelah diskon)
    val paidAmount: Long, // integer Rupiah
    val changeAmount: Long, // integer Rupiah
    val paymentMethod: String, // TUNAI, QRIS, TRANSFER
    val status: String = SaleStatuses.PAID, // PAID, VOID
    val voidReason: String? = null,
    val voidedAt: Long? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val subtotalAmount: Long = 0L, // integer Rupiah (sebelum diskon)
    val discountName: String? = null,
    val discountType: String? = null, // PERCENT or FIXED
    val discountValue: Long = 0L,
    val discountAmount: Long = 0L,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val voidApprovedBy: String? = null
) {
    val effectiveSubtotal: Long
        get() = if (subtotalAmount > 0L) subtotalAmount else (totalAmount + discountAmount)

    /** Sisa piutang untuk transaksi DP; 0 bila lunas/void. */
    val remainingAmount: Long
        get() = if (status == SaleStatuses.PARTIAL) (totalAmount - paidAmount).coerceAtLeast(0L) else 0L
}

@Entity(
    tableName = "sale_items",
    indices = [Index(value = ["saleId"]), Index(value = ["productId"])]
)
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: Long,
    val productId: Long,
    val productNameSnapshot: String,
    val unitSnapshot: String,
    val unitPriceSnapshot: Long, // integer Rupiah
    val unitCostSnapshot: Long?, // integer Rupiah (null if product had no HPP)
    val qty: Double,
    val subtotal: Long // integer Rupiah
)

@Entity(
    tableName = "stock_movements",
    indices = [Index(value = ["productId"]), Index(value = ["createdAt"])]
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val productNameSnapshot: String,
    val type: String, // INITIAL, SALE, VOID_RETURN, ADJUSTMENT
    val delta: Double,
    val beforeStock: Double,
    val afterStock: Double,
    val reason: String,
    val referenceId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "expense_categories")
data class ExpenseCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class ExpenseItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val qty: Double = 1.0,
    val unitPrice: Long = 0L,
    val subtotal: Long = Math.round(qty * unitPrice),
    val coaId: Long? = null,
    val coaCode: String? = null,
    val coaName: String? = null
)

object ExpenseItemCodec {
    fun encode(items: List<ExpenseItem>): String? {
        if (items.isEmpty()) return null
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("qty", item.qty)
                    put("unitPrice", item.unitPrice)
                    put("subtotal", item.subtotal)
                    put("coaId", item.coaId ?: JSONObject.NULL)
                    put("coaCode", item.coaCode ?: JSONObject.NULL)
                    put("coaName", item.coaName ?: JSONObject.NULL)
                }
            )
        }
        return arr.toString()
    }

    fun decode(json: String?): List<ExpenseItem> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val result = mutableListOf<ExpenseItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val qty = obj.optDouble("qty", 1.0)
                val unitPrice = obj.optLong("unitPrice", 0L)
                val subtotal = if (obj.has("subtotal")) obj.optLong("subtotal", Math.round(qty * unitPrice)) else Math.round(qty * unitPrice)
                val coaId = if (!obj.has("coaId") || obj.isNull("coaId")) null else obj.optLong("coaId")
                val coaCode = if (!obj.has("coaCode") || obj.isNull("coaCode")) null else obj.optString("coaCode").takeIf { it.isNotBlank() }
                val coaName = if (!obj.has("coaName") || obj.isNull("coaName")) null else obj.optString("coaName").takeIf { it.isNotBlank() }
                result.add(
                    ExpenseItem(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = obj.optString("name"),
                        qty = qty,
                        unitPrice = unitPrice,
                        subtotal = subtotal,
                        coaId = coaId,
                        coaCode = coaCode,
                        coaName = coaName
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["categoryId"]), Index(value = ["createdAt"])]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Long, // integer Rupiah
    val categoryId: Long,
    val categoryNameSnapshot: String,
    val channel: String = CashChannels.TUNAI, // TUNAI or NON_TUNAI
    val merchantName: String = "",
    val note: String = "",
    val receiptImagePath: String? = null,
    val rawOcrText: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val itemsJson: String? = null
) {
    val items: List<ExpenseItem>
        get() = ExpenseItemCodec.decode(itemsJson)
}

@Entity(
    tableName = "cash_entries",
    indices = [Index(value = ["createdAt"]), Index(value = ["channel"])]
)
data class CashEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // PENJUALAN, PEMASUKAN_LAIN, PENGELUARAN, MUTASI_MODAL_MASUK, MUTASI_PRIVE, MUTASI_TRANSFER, VOID_PEMBALIK
    val direction: String, // IN or OUT
    val channel: String, // TUNAI or NON_TUNAI
    val amount: Long, // positive integer Rupiah
    val description: String,
    val referenceId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "store_settings")
data class StoreSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val storeName: String = "",
    val storeAddress: String = "",
    val storePhone: String = "",
    val receiptFooter: String = "Terima kasih sudah berbelanja!",
    val showLogoOnReceipt: Boolean = true,
    val autoPrintReceipt: Boolean = false,
    val qrisImagePath: String? = null,
    val bankName: String = "",
    val bankAccountNumber: String = "",
    val bankAccountHolder: String = "",
    val allowNegativeStock: Boolean = false,
    val paperWidthMm: Int = 58, // 58 or 80
    val pinHash: String? = null, // salted SHA-256 hex
    val pinSalt: String? = null,
    val cashReconciledDiff: Long = 0L, // optional manual selisih kas recorded
    val autoOpenWhatsAppAfterSale: Boolean = false,
    val storeLogoPath: String? = null,
    val printMethod: String = PrintMethods.SYSTEM_PRINT,
    val lastPrinterName: String? = null,
    val lastPrinterAddress: String? = null,
    val ownerPinHash: String? = null,
    val ownerPinSalt: String? = null,
    val cashierPinHash: String? = null,
    val cashierPinSalt: String? = null,
    val requirePinLoginOnLaunch: Boolean = true,
    // Instalasi lama (migrasi) dianggap sudah onboarding; instalasi baru
    // dibuat eksplisit dengan false oleh seed lalu diisi lewat onboarding.
    @ColumnInfo(defaultValue = "1")
    val onboardingCompleted: Boolean = false,
    // Instalasi lama wajib mengganti PIN sekali setelah upgrade karena PIN
    // bawaan versi lama tidak bisa dideteksi tanpa menanam nilainya di kode.
    @ColumnInfo(defaultValue = "1")
    val pinChangeRequired: Boolean = true,
    // Lockout PIN dipersist agar tidak reset hanya dengan force-stop aplikasi.
    @ColumnInfo(defaultValue = "0")
    val ownerPinFailedAttempts: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val ownerPinLockedUntilMs: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val cashierPinFailedAttempts: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val cashierPinLockedUntilMs: Long = 0L,
    // SOLO = dijalankan 1 orang (tanpa PIN Kasir), TIM = ada Owner + Kasir.
    // Default entity SOLO untuk instalasi baru; kolom DB default 'TIM' agar
    // instalasi lama yang sudah punya PIN Kasir tetap mode tim (migrasi 8->9
    // menurunkan ke SOLO bila PIN Kasir kosong).
    @ColumnInfo(defaultValue = "'TIM'")
    val accountMode: String = AccountModes.SOLO,
    // Persetujuan dokumen legal saat setup. Instalasi lama hasil migrasi
    // kosong/0 sampai pengguna menyetujui versi saat ini di halaman Tentang;
    // mereka tidak dipaksa mengulang setup usaha.
    @ColumnInfo(defaultValue = "''")
    val termsVersion: String = "",
    @ColumnInfo(defaultValue = "''")
    val privacyVersion: String = "",
    @ColumnInfo(defaultValue = "0")
    val legalConsentAcceptedAtMs: Long = 0L,
    // Laporan bug anonim termasuk Syarat Penggunaan saat setup baru.
    // Pengguna dapat mematikan pengiriman berikutnya di halaman Tentang.
    @ColumnInfo(defaultValue = "0")
    val bugReportsEnabled: Boolean = false
)

@Entity(
    tableName = "promos",
    indices = [Index(value = ["isActive"]), Index(value = ["code"])]
)
data class PromoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String = "",
    val discountType: String = DiscountTypes.PERCENT, // PERCENT or FIXED
    val discountValue: Long = 0L,
    val minPurchase: Long = 0L,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "customers",
    indices = [Index(value = ["name"]), Index(value = ["phone"])]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String, // normalized WA format (e.g. 62812xxxx)
    val createdAt: Long = System.currentTimeMillis()
)

data class AppliedDiscount(
    val name: String,
    val type: String, // PERCENT or FIXED
    val value: Long,
    val amount: Long,
    val minPurchase: Long = 0L
)

@Entity(tableName = "backup_history")
data class BackupHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val action: String, // BACKUP or RESTORE
    val recordCount: Int,
    val checksumShort: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class SaleWithItems(
    val sale: SaleEntity,
    val items: List<SaleItemEntity>,
    val payments: List<SalePaymentEntity> = emptyList()
)

data class CartItem(
    val product: ProductEntity,
    val qty: Double
) {
    val subtotal: Long
        get() = Math.round(product.sellPrice * qty)
}
