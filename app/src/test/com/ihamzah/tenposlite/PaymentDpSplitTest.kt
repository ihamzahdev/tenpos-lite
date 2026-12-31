package com.ihamzah.tenposlite

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.ihamzah.tenposlite.data.CartItem
import com.ihamzah.tenposlite.data.CategoryEntity
import com.ihamzah.tenposlite.data.CheckoutValidator
import com.ihamzah.tenposlite.data.DefaultCoaSeed
import com.ihamzah.tenposlite.data.PaymentKinds
import com.ihamzah.tenposlite.data.PaymentMethods
import com.ihamzah.tenposlite.data.ProductEntity
import com.ihamzah.tenposlite.data.SalePaymentInput
import com.ihamzah.tenposlite.data.SaleStatuses
import com.ihamzah.tenposlite.data.TenPosDatabase
import com.ihamzah.tenposlite.data.TenPosRepository
import com.ihamzah.tenposlite.data.mergeDefaultCoa
import com.ihamzah.tenposlite.data.mergeDefaultUnits
import com.ihamzah.tenposlite.data.synthesizePayments
import com.ihamzah.tenposlite.viewmodel.TopProductStat
import com.ihamzah.tenposlite.viewmodel.sortTopProducts
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Split payment, DP/piutang, satuan, COA neraca, dan produk terlaris qty.
 * Bukti utama: kas hanya bertambah sebesar uang diterima, tidak dobel.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PaymentDpSplitTest {

    private lateinit var database: TenPosDatabase
    private lateinit var repo: TenPosRepository
    private var productId: Long = 0L

    @Before
    fun setUp() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TenPosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TenPosRepository(database.tenPosDao())
        repo.ensureSeeded()
        val dao = database.tenPosDao()
        val categoryId = dao.insertCategory(CategoryEntity(name = "Uji"))
        productId = dao.insertProduct(
            ProductEntity(
                name = "Kopi Uji",
                categoryId = categoryId,
                sellPrice = 10_000L,
                costPrice = 6_000L,
                stock = 100.0
            )
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun cart(qty: Double = 2.0): List<CartItem> = runBlocking {
        val product = database.tenPosDao().getProductById(productId)!!
        listOf(CartItem(product, qty))
    }

    private fun cashBalance(channel: String): Long = runBlocking {
        database.tenPosDao().getAllCashEntries()
            .filter { it.channel == channel }
            .sumOf { if (it.direction == "IN") it.amount else -it.amount }
    }

    @Test
    fun validator_splitExactTotalAndCashChange() {
        val change = CheckoutValidator.validatePayments(
            payments = listOf(
                SalePaymentInput(PaymentMethods.TUNAI, 12_000L),
                SalePaymentInput(PaymentMethods.QRIS, 8_000L)
            ),
            cashTendered = 20_000L,
            totalAmount = 20_000L,
            isDp = false
        )
        assertEquals(8_000L, change)
    }

    @Test
    fun validator_rejectsMismatchDuplicateAndFullDp() {
        fun expectFail(block: () -> Unit) {
            try {
                block()
                fail("Seharusnya ditolak")
            } catch (_: IllegalArgumentException) {
                // diharapkan
            }
        }
        expectFail {
            CheckoutValidator.validatePayments(
                listOf(SalePaymentInput(PaymentMethods.QRIS, 19_000L)), 0L, 20_000L, false
            )
        }
        expectFail {
            CheckoutValidator.validatePayments(
                listOf(
                    SalePaymentInput(PaymentMethods.TUNAI, 10_000L),
                    SalePaymentInput(PaymentMethods.TUNAI, 10_000L)
                ), 10_000L, 20_000L, false
            )
        }
        expectFail {
            CheckoutValidator.validatePayments(
                listOf(SalePaymentInput(PaymentMethods.TUNAI, 20_000L)), 20_000L, 20_000L, true
            )
        }
        expectFail {
            CheckoutValidator.validatePayments(
                listOf(SalePaymentInput(PaymentMethods.TUNAI, 5_000L)), 4_000L, 20_000L, true
            )
        }
    }

    @Test
    fun splitPayment_allocatesCashAndNonCash() = runBlocking {
        val result = repo.completeSale(
            cartItems = cart(2.0), // total 20.000
            payments = listOf(
                SalePaymentInput(PaymentMethods.TUNAI, 12_000L),
                SalePaymentInput(PaymentMethods.QRIS, 8_000L)
            ),
            cashTendered = 20_000L,
            isDp = false,
            note = ""
        )
        assertEquals(SaleStatuses.PAID, result.sale.status)
        assertEquals(PaymentMethods.SPLIT, result.sale.paymentMethod)
        assertEquals(20_000L, result.sale.paidAmount)
        assertEquals(8_000L, result.sale.changeAmount)
        assertEquals(2, result.payments.size)
        assertEquals(12_000L, cashBalance("TUNAI"))
        assertEquals(8_000L, cashBalance("NON_TUNAI"))
    }

    @Test
    fun dp_recordsReceivableAndSettleDoesNotDoubleCount() = runBlocking {
        val dp = repo.completeSale(
            cartItems = cart(2.0), // total 20.000
            payments = listOf(SalePaymentInput(PaymentMethods.TUNAI, 5_000L)),
            cashTendered = 10_000L,
            isDp = true,
            note = "",
            customerName = "Bu Sari"
        )
        assertEquals(SaleStatuses.PARTIAL, dp.sale.status)
        assertEquals(PaymentMethods.DP, dp.sale.paymentMethod)
        assertEquals(5_000L, dp.sale.paidAmount)
        assertEquals(15_000L, dp.sale.remainingAmount)
        assertEquals(5_000L, dp.sale.changeAmount)
        assertEquals(PaymentKinds.DP, dp.payments.single().kind)
        // Kas hanya bertambah DP, bukan tagihan penuh.
        assertEquals(5_000L, cashBalance("TUNAI"))
        assertEquals(0L, cashBalance("NON_TUNAI"))

        val settled = repo.settleSale(
            saleId = dp.sale.id,
            payments = listOf(
                SalePaymentInput(PaymentMethods.TUNAI, 10_000L),
                SalePaymentInput(PaymentMethods.TRANSFER, 5_000L)
            ),
            cashTendered = 10_000L
        )
        assertEquals(SaleStatuses.PAID, settled.sale.status)
        assertEquals(20_000L, settled.sale.paidAmount)
        assertEquals(0L, settled.sale.remainingAmount)
        assertEquals(PaymentMethods.SPLIT, settled.sale.paymentMethod)
        assertEquals(3, settled.payments.size)
        // Total kas = tagihan persis, tidak dobel.
        assertEquals(15_000L, cashBalance("TUNAI"))
        assertEquals(5_000L, cashBalance("NON_TUNAI"))

        // Pelunasan kedua harus ditolak.
        try {
            repo.settleSale(dp.sale.id, listOf(SalePaymentInput(PaymentMethods.TUNAI, 1L)), 1L)
            fail("Pelunasan kedua seharusnya ditolak")
        } catch (_: Exception) {
            // diharapkan
        }
    }

    @Test
    fun dp_requiresCustomerName() = runBlocking {
        try {
            repo.completeSale(
                cartItems = cart(1.0),
                payments = listOf(SalePaymentInput(PaymentMethods.QRIS, 4_000L)),
                cashTendered = 0L,
                isDp = true,
                note = "",
                customerName = null
            )
            fail("DP tanpa nama pelanggan seharusnya ditolak")
        } catch (_: IllegalArgumentException) {
            // diharapkan
        }
        assertEquals(0L, cashBalance("NON_TUNAI"))
    }

    @Test
    fun voidDp_reversesOnlyReceivedAndReturnsStockOnce() = runBlocking {
        val dp = repo.completeSale(
            cartItems = cart(2.0),
            payments = listOf(
                SalePaymentInput(PaymentMethods.TUNAI, 5_000L),
                SalePaymentInput(PaymentMethods.QRIS, 3_000L)
            ),
            cashTendered = 5_000L,
            isDp = true,
            note = "",
            customerName = "Pak Budi"
        )
        val stockAfterSale = database.tenPosDao().getProductById(productId)!!.stock
        assertEquals(98.0, stockAfterSale, 0.001)

        repo.voidSale(dp.sale.id, "Salah input")
        repo.voidSale(dp.sale.id, "Salah input lagi") // tidak boleh dobel

        assertEquals(0L, cashBalance("TUNAI"))
        assertEquals(0L, cashBalance("NON_TUNAI"))
        assertEquals(100.0, database.tenPosDao().getProductById(productId)!!.stock, 0.001)
        val sale = database.tenPosDao().getSaleById(dp.sale.id)!!
        assertEquals(SaleStatuses.VOID, sale.status)
        assertEquals(0L, sale.remainingAmount)
    }

    @Test
    fun units_defaultSeededCustomCrudAndInUseGuard() = runBlocking {
        val dao = database.tenPosDao()
        val seeded = dao.getAllProductUnits()
        assertTrue(seeded.any { it.name == "pcs" && it.isDefault && !it.allowsDecimal })
        assertTrue(seeded.any { it.name == "kg" && it.isDefault && it.allowsDecimal })

        val custom = repo.addProductUnit("Dus", allowsDecimal = false)
        assertEquals("dus", custom.name)
        try {
            repo.addProductUnit("dus", allowsDecimal = true)
            fail("Satuan duplikat seharusnya ditolak")
        } catch (_: IllegalArgumentException) {
            // diharapkan
        }
        // Satuan bawaan tidak bisa dihapus.
        try {
            repo.deleteProductUnit(seeded.first { it.name == "pcs" })
            fail("Satuan bawaan seharusnya tidak bisa dihapus")
        } catch (_: IllegalArgumentException) {
            // diharapkan
        }
        // Satuan yang dipakai produk tidak bisa dihapus.
        val categoryId = dao.getAllCategories().first().id
        dao.insertProduct(
            ProductEntity(name = "Teh Dus", categoryId = categoryId, sellPrice = 5_000L, unit = "dus")
        )
        try {
            repo.deleteProductUnit(custom)
            fail("Satuan yang dipakai produk seharusnya tidak bisa dihapus")
        } catch (_: IllegalArgumentException) {
            // diharapkan
        }
        // Satuan custom bebas bisa dihapus.
        val free = repo.addProductUnit("ikat", allowsDecimal = false)
        repo.deleteProductUnit(free)
        assertTrue(dao.getAllProductUnits().none { it.name == "ikat" })
    }

    @Test
    fun coaSeed_hasReceivablePayableAndCapital() = runBlocking {
        val accounts = database.tenPosDao().getAllCoaAccounts()
        assertTrue(accounts.any { it.code == "1-101" && it.name.contains("Piutang") })
        assertTrue(accounts.any { it.code == "2-101" && it.name.contains("Hutang") })
        assertTrue(accounts.any { it.code == "3-101" && it.name.contains("Modal Awal") })
        assertEquals(accounts.size, accounts.map { it.code }.distinct().size)
    }

    @Test
    fun backupHelpers_synthesizeAndMergeWithoutDuplicates() {
        val legacySale = com.ihamzah.tenposlite.data.SaleEntity(
            id = 7L,
            invoiceNumber = "INV-1",
            totalAmount = 20_000L,
            paidAmount = 50_000L, // tunai diserahkan lama, termasuk kembalian
            changeAmount = 30_000L,
            paymentMethod = PaymentMethods.TUNAI,
            createdAt = 123L
        )
        val synthesized = synthesizePayments(listOf(legacySale))
        assertEquals(1, synthesized.size)
        assertEquals(20_000L, synthesized.single().amount)

        val mergedCoa = mergeDefaultCoa(DefaultCoaSeed.accounts().take(3))
        assertEquals(mergedCoa.size, mergedCoa.map { it.code }.distinct().size)
        assertTrue(mergedCoa.any { it.code == "4-101" })

        val mergedUnits = mergeDefaultUnits(
            existing = emptyList(),
            products = listOf(
                ProductEntity(name = "X", categoryId = 1L, sellPrice = 1L, unit = "botol")
            )
        )
        assertTrue(mergedUnits.any { it.name == "pcs" && it.isDefault })
        assertTrue(mergedUnits.any { it.name == "botol" })
        assertEquals(mergedUnits.size, mergedUnits.map { it.name.lowercase() }.distinct().size)
    }

    @Test
    fun topProducts_sortedByQtyThenRevenueThenName() {
        val stats = listOf(
            TopProductStat("Mahal Jarang", "pcs", qtySold = 2.0, revenue = 200_000L),
            TopProductStat("Laris", "pcs", qtySold = 50.0, revenue = 100_000L),
            TopProductStat("Seri B", "pcs", qtySold = 10.0, revenue = 30_000L),
            TopProductStat("Seri A", "pcs", qtySold = 10.0, revenue = 30_000L),
            TopProductStat("Seri Kaya", "pcs", qtySold = 10.0, revenue = 40_000L)
        )
        val sorted = sortTopProducts(stats)
        assertEquals(
            listOf("Laris", "Seri Kaya", "Seri A", "Seri B", "Mahal Jarang"),
            sorted.map { it.name }
        )
    }

    @Test
    fun migration9to10_backfillsPaymentsUnitsAndCoaWithoutDuplicates() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val callback = object : SupportSQLiteOpenHelper.Callback(9) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE sales (id INTEGER PRIMARY KEY NOT NULL, " +
                        "totalAmount INTEGER NOT NULL, paidAmount INTEGER NOT NULL, " +
                        "paymentMethod TEXT NOT NULL, createdAt INTEGER NOT NULL)"
                )
                db.execSQL("CREATE TABLE products (id INTEGER PRIMARY KEY NOT NULL, unit TEXT NOT NULL)")
                db.execSQL(
                    "CREATE TABLE coa_accounts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "code TEXT NOT NULL, name TEXT NOT NULL, `group` TEXT NOT NULL, " +
                        "isActive INTEGER NOT NULL, createdAt INTEGER NOT NULL)"
                )
                db.execSQL("CREATE UNIQUE INDEX index_coa_accounts_code ON coa_accounts (code)")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val factory = Class.forName(
            "androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory"
        ).getDeclaredConstructor().newInstance() as SupportSQLiteOpenHelper.Factory
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(callback)
                .build()
        )
        val db = helper.writableDatabase
        // Penjualan tunai lama: paidAmount = uang diserahkan (ada kembalian).
        db.execSQL("INSERT INTO sales VALUES (1, 20000, 50000, 'TUNAI', 1000)")
        db.execSQL("INSERT INTO sales VALUES (2, 15000, 15000, 'QRIS', 2000)")
        db.execSQL("INSERT INTO products VALUES (1, 'botol')")
        db.execSQL("INSERT INTO products VALUES (2, 'pcs')")
        db.execSQL(
            "INSERT INTO coa_accounts (code, name, `group`, isActive, createdAt) " +
                "VALUES ('1-101', 'Piutang Saya', 'ASSET', 1, 1)"
        )

        TenPosDatabase.MIGRATION_9_10.migrate(db)

        fun queryLong(sql: String): Long = db.query(sql).use { cursor ->
            assertTrue(cursor.moveToFirst())
            cursor.getLong(0)
        }
        // Backfill dibatasi total tagihan, bukan uang diserahkan.
        assertEquals(20_000L, queryLong("SELECT amount FROM sale_payments WHERE saleId = 1"))
        assertEquals(15_000L, queryLong("SELECT amount FROM sale_payments WHERE saleId = 2"))
        // Satuan bawaan + custom lama, tanpa duplikat pcs.
        assertEquals(1L, queryLong("SELECT COUNT(*) FROM product_units WHERE name = 'pcs'"))
        assertEquals(1L, queryLong("SELECT COUNT(*) FROM product_units WHERE name = 'botol' AND isDefault = 0"))
        assertEquals(1L, queryLong("SELECT COUNT(*) FROM product_units WHERE name = 'kg' AND isDefault = 1"))
        // COA neraca ditambah; 1-101 lama tidak diduplikat/ditimpa.
        assertEquals(1L, queryLong("SELECT COUNT(*) FROM coa_accounts WHERE code = '1-101'"))
        assertEquals(1L, queryLong("SELECT COUNT(*) FROM coa_accounts WHERE code = '2-101'"))
        assertEquals(1L, queryLong("SELECT COUNT(*) FROM coa_accounts WHERE code = '3-101'"))
        helper.close()
    }
}
