package com.ihamzah.tenposlite

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.ihamzah.tenposlite.data.AccountModes
import com.ihamzah.tenposlite.data.BackupPayloadData
import com.ihamzah.tenposlite.data.PaymentMethods
import com.ihamzah.tenposlite.data.SaleEntity
import com.ihamzah.tenposlite.data.SaleStatuses
import com.ihamzah.tenposlite.data.StoreSettingsEntity
import com.ihamzah.tenposlite.data.TenPosDatabase
import com.ihamzah.tenposlite.data.TenPosRepository
import com.ihamzah.tenposlite.data.UserRoles
import com.ihamzah.tenposlite.util.BackupNeedsPassphraseException
import com.ihamzah.tenposlite.util.CryptoUtil
import com.ihamzah.tenposlite.util.Formatters
import com.ihamzah.tenposlite.viewmodel.TenPosViewModel
import com.ihamzah.tenposlite.viewmodel.paidSalesInRange
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Regresi feedback uji HP 1.1.3: onboarding persisten setelah restart,
 * penjualan hari ini multi-transaksi, backup polos tanpa PIN, mode solo/tim.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FeedbackRegressionTest {

    private lateinit var context: Context
    private lateinit var database: TenPosDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TenPosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        idleMain()
        database.close()
    }

    private fun idleMain() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun waitUntil(description: String, condition: () -> Boolean) {
        repeat(1_000) {
            idleMain()
            if (condition()) return
            Thread.sleep(10)
        }
        fail("Timeout menunggu: $description")
    }

    private fun settingsFromDb(): StoreSettingsEntity? = runBlocking {
        database.tenPosDao().getStoreSettings()
    }

    @Test
    fun onboardingSolo_persistsAfterRestartAndEasyPinCanLogin() {
        val repo = TenPosRepository(database.tenPosDao())
        val firstLaunch = TenPosViewModel(repo)
        waitUntil("auth siap instalasi baru") { firstLaunch.isAuthReady.value }
        assertFalse(firstLaunch.currentSettings.value!!.onboardingCompleted)

        assertTrue(
            firstLaunch.completeOnboarding(
                storeName = "Warung Uji",
                storeAddress = "",
                storePhone = "",
                ownerPin = "1234",
                cashierPin = null,
                useSampleData = false
            )
        )
        waitUntil("onboarding tersimpan") {
            settingsFromDb()?.onboardingCompleted == true &&
                firstLaunch.currentUserRole.value == UserRoles.OWNER
        }
        val saved = settingsFromDb()!!
        assertEquals("Warung Uji", saved.storeName)
        assertEquals(AccountModes.SOLO, saved.accountMode)
        assertNotNull(saved.ownerPinHash)
        assertNull(saved.cashierPinHash)

        // Simulasi aplikasi ditutup lalu dibuka lagi: ViewModel baru di atas
        // database yang sama tidak boleh kembali ke form setup awal.
        val afterRestart = TenPosViewModel(repo)
        waitUntil("auth siap setelah restart") {
            afterRestart.isAuthReady.value && afterRestart.currentSettings.value != null
        }
        assertTrue(afterRestart.currentSettings.value!!.onboardingCompleted)
        assertEquals("Warung Uji", afterRestart.currentSettings.value!!.storeName)
        assertNull(afterRestart.currentUserRole.value)
        assertTrue(afterRestart.loginAsOwner("1234"))
        assertEquals(UserRoles.OWNER, afterRestart.currentUserRole.value)
        waitUntil("lockout login benar tersimpan") {
            (settingsFromDb()?.ownerPinFailedAttempts ?: -1) == 0
        }
    }

    @Test
    fun wrongPinLockout_doesNotWipeSettings() {
        val repo = TenPosRepository(database.tenPosDao())
        val firstLaunch = TenPosViewModel(repo)
        waitUntil("auth siap") { firstLaunch.isAuthReady.value }
        assertTrue(
            firstLaunch.completeOnboarding(
                storeName = "Toko Tetap",
                storeAddress = "",
                storePhone = "",
                ownerPin = "1111",
                cashierPin = "2222",
                useSampleData = false
            )
        )
        waitUntil("onboarding tim tersimpan") {
            settingsFromDb()?.onboardingCompleted == true
        }
        val before = settingsFromDb()!!

        val afterRestart = TenPosViewModel(repo)
        waitUntil("login siap setelah restart") {
            afterRestart.isAuthReady.value && afterRestart.currentSettings.value != null
        }
        assertFalse(afterRestart.loginAsOwner("9999"))
        waitUntil("lockout tersimpan") {
            (settingsFromDb()?.ownerPinFailedAttempts ?: 0) == 1
        }

        val afterWrongPin = settingsFromDb()!!
        assertEquals(before.storeName, afterWrongPin.storeName)
        assertTrue(afterWrongPin.onboardingCompleted)
        assertEquals(before.ownerPinHash, afterWrongPin.ownerPinHash)
        assertEquals(before.cashierPinHash, afterWrongPin.cashierPinHash)
        assertEquals(AccountModes.TIM, afterWrongPin.accountMode)

        // PIN benar tetap bisa masuk setelah satu kali salah.
        assertTrue(afterRestart.loginAsOwner("1111"))
        waitUntil("lockout reset setelah login benar") {
            (settingsFromDb()?.ownerPinFailedAttempts ?: -1) == 0
        }
    }

    @Test
    fun requiredPinChangeAfterPlainRestore_preservesStoreSettings() = runBlocking {
        val dao = database.tenPosDao()
        dao.upsertStoreSettings(
            StoreSettingsEntity(
                storeName = "Usaha Pulihan",
                storeAddress = "Jl. Uji No. 1",
                bankName = "Bank Uji",
                bankAccountNumber = "1234567890",
                qrisImagePath = "/tmp/qris-uji.jpg",
                ownerPinHash = null,
                ownerPinSalt = null,
                cashierPinHash = null,
                cashierPinSalt = null,
                onboardingCompleted = true,
                pinChangeRequired = true,
                accountMode = AccountModes.SOLO
            )
        )

        val viewModel = TenPosViewModel(TenPosRepository(dao))
        waitUntil("gerbang buat PIN siap") {
            viewModel.isAuthReady.value && viewModel.currentSettings.value != null
        }
        assertTrue(viewModel.completeRequiredPinChange("1234", null))
        waitUntil("PIN baru tersimpan") {
            settingsFromDb()?.ownerPinHash != null &&
                viewModel.currentUserRole.value == UserRoles.OWNER
        }

        val saved = settingsFromDb()!!
        assertEquals("Usaha Pulihan", saved.storeName)
        assertEquals("Jl. Uji No. 1", saved.storeAddress)
        assertEquals("Bank Uji", saved.bankName)
        assertEquals("1234567890", saved.bankAccountNumber)
        assertEquals("/tmp/qris-uji.jpg", saved.qrisImagePath)
        assertTrue(saved.onboardingCompleted)
        assertFalse(saved.pinChangeRequired)
        assertEquals(AccountModes.SOLO, saved.accountMode)
    }

    @Test
    fun migration8to9_teamStaysTeamSoloBecomesSoloOnboardingUntouched() {
        fun migratedMode(cashierHash: String?): Pair<String, Int> {
            val callback = object : SupportSQLiteOpenHelper.Callback(8) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE store_settings (" +
                            "id INTEGER PRIMARY KEY NOT NULL, " +
                            "cashierPinHash TEXT, " +
                            "onboardingCompleted INTEGER NOT NULL DEFAULT 1)"
                    )
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int
                ) = Unit
            }
            // Factory framework adalah dependensi runtime Room, bukan API
            // compile test; ambil lewat refleksi agar test tetap terkompilasi.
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
            if (cashierHash == null) {
                db.execSQL(
                    "INSERT INTO store_settings (id, cashierPinHash, onboardingCompleted) " +
                        "VALUES (1, NULL, 1)"
                )
            } else {
                db.execSQL(
                    "INSERT INTO store_settings (id, cashierPinHash, onboardingCompleted) " +
                        "VALUES (1, ?, 1)",
                    arrayOf<Any>(cashierHash)
                )
            }
            TenPosDatabase.MIGRATION_8_9.migrate(db)
            val result = db.query(
                "SELECT accountMode, onboardingCompleted FROM store_settings WHERE id = 1"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                cursor.getString(0) to cursor.getInt(1)
            }
            helper.close()
            return result
        }

        assertEquals(AccountModes.TIM to 1, migratedMode("hash-kasir-uji"))
        assertEquals(AccountModes.SOLO to 1, migratedMode(null))
        assertEquals(AccountModes.SOLO to 1, migratedMode(""))
    }

    @Test
    fun paidSalesInRange_countsAllSameDayTransactionsOnly() {
        val timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        val calendar = Calendar.getInstance(timeZone).apply {
            set(2026, Calendar.DECEMBER, 31, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val (start, endExclusive) = Formatters.dayBounds(calendar.timeInMillis, timeZone)
        val endInclusive = endExclusive - 1

        fun sale(id: Long, createdAt: Long, amount: Long, status: String = SaleStatuses.PAID) =
            SaleEntity(
                id = id,
                invoiceNumber = "INV-UJI-$id",
                totalAmount = amount,
                paidAmount = amount,
                changeAmount = 0L,
                paymentMethod = PaymentMethods.TUNAI,
                status = status,
                createdAt = createdAt,
                subtotalAmount = amount
            )

        val sales = listOf(
            sale(1L, start, 10_000L),
            sale(2L, start + 60 * 60 * 1000L, 20_000L),
            sale(3L, endInclusive, 30_000L),
            sale(4L, start + 2 * 60 * 60 * 1000L, 40_000L, SaleStatuses.VOID),
            sale(5L, start - 1L, 50_000L),
            sale(6L, endExclusive, 60_000L)
        )

        val today = paidSalesInRange(sales, start, endInclusive)
        assertEquals(listOf(1L, 2L, 3L), today.map { it.id })
        assertEquals(60_000L, today.sumOf { it.totalAmount })

        // Setelah tengah malam, rentang hari berikutnya hanya berisi transaksi baru.
        val (nextStart, nextEndExclusive) = Formatters.dayBounds(endExclusive, timeZone)
        val tomorrow = paidSalesInRange(sales, nextStart, nextEndExclusive - 1)
        assertEquals(listOf(6L), tomorrow.map { it.id })
    }

    private fun backupPayload(): BackupPayloadData = BackupPayloadData(
        categories = emptyList(),
        products = emptyList(),
        sales = emptyList(),
        saleItems = emptyList(),
        stockMovements = emptyList(),
        expenseCategories = emptyList(),
        expenses = emptyList(),
        cashEntries = emptyList(),
        storeSettings = StoreSettingsEntity(
            storeName = "Warung Cadangan",
            ownerPinHash = "HASH-OWNER-RAHASIA-UJI",
            ownerPinSalt = "SALT-OWNER-RAHASIA-UJI",
            cashierPinHash = "HASH-KASIR-RAHASIA-UJI",
            cashierPinSalt = "SALT-KASIR-RAHASIA-UJI",
            onboardingCompleted = true,
            pinChangeRequired = false,
            accountMode = AccountModes.TIM
        ),
        backupHistory = emptyList()
    )

    @Test
    fun plainBackup_hasNoPinMaterialAndRequiresNewPin() {
        val (bytes, _) = CryptoUtil.encodePlainBackup(backupPayload())
        val text = String(bytes, Charsets.UTF_8)
        assertFalse(text.contains("HASH-OWNER-RAHASIA-UJI"))
        assertFalse(text.contains("SALT-OWNER-RAHASIA-UJI"))
        assertFalse(text.contains("HASH-KASIR-RAHASIA-UJI"))
        assertFalse(text.contains("SALT-KASIR-RAHASIA-UJI"))
        assertFalse(CryptoUtil.isEncryptedBackup(bytes))

        val preview = CryptoUtil.decodeBackup(bytes, null)
        assertFalse(preview.isEncrypted)
        assertTrue(preview.requiresNewPin)
        assertEquals("Warung Cadangan", preview.data.storeSettings.storeName)
        assertEquals(AccountModes.TIM, preview.data.storeSettings.accountMode)
        assertNull(preview.data.storeSettings.ownerPinHash)
        assertNull(preview.data.storeSettings.cashierPinHash)
        assertTrue(preview.data.storeSettings.onboardingCompleted)
    }

    @Test
    fun legacyEncryptedBackup_stillNeedsAndAcceptsPassphrase() {
        val (bytes, _) = CryptoUtil.encryptBackup(backupPayload(), "sandi-uji-123")
        assertTrue(CryptoUtil.isEncryptedBackup(bytes))

        try {
            CryptoUtil.decodeBackup(bytes, null)
            fail("Backup lama tanpa kata sandi seharusnya meminta kata sandi")
        } catch (_: BackupNeedsPassphraseException) {
            // diharapkan
        }

        val preview = CryptoUtil.decodeBackup(bytes, "sandi-uji-123")
        assertTrue(preview.isEncrypted)
        assertFalse(preview.requiresNewPin)
        assertEquals("HASH-OWNER-RAHASIA-UJI", preview.data.storeSettings.ownerPinHash)
    }
}
