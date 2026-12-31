package com.tenpos.lite

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.tenpos.lite.data.StoreSettingsEntity
import com.tenpos.lite.data.TenPosDatabase
import com.tenpos.lite.data.TenPosRepository
import com.tenpos.lite.legal.LegalDocuments
import com.tenpos.lite.viewmodel.TenPosViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PublishReadinessTest {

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
        shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    private fun waitUntil(description: String, condition: () -> Boolean) {
        repeat(1_000) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(10)
        }
        fail("Timeout menunggu: $description")
    }

    @Test
    fun publishIdentity_isTenPosLite120() {
        assertEquals("com.tenpos.lite", BuildConfig.APPLICATION_ID)
        assertEquals("1.2.0", BuildConfig.VERSION_NAME)
        assertEquals(10, BuildConfig.VERSION_CODE)
        assertEquals("com.tenpos.lite.MainActivity", MainActivity::class.java.name)
    }

    @Test
    fun legalDocuments_areBundledWithTentaRekaDigitalContacts() {
        assertEquals("Tenta Reka Digital", LegalDocuments.DEVELOPER_NAME)
        assertEquals("https://tenta.biz.id", LegalDocuments.WEBSITE_URL)
        assertEquals("support@tenta.biz.id", LegalDocuments.SUPPORT_EMAIL)
        assertEquals("https://www.instagram.com/tentabiz", LegalDocuments.INSTAGRAM_URL)
        assertTrue(LegalDocuments.TERMS_TEXT.contains("laporan bug anonim"))
        assertTrue(LegalDocuments.PRIVACY_TEXT.contains("Data usaha"))
        assertFalse(LegalDocuments.TERMS_TEXT.contains("usaha perorangan", ignoreCase = true))
        assertFalse(LegalDocuments.PRIVACY_TEXT.contains("usaha perorangan", ignoreCase = true))
    }

    @Test
    fun onboarding_recordsLegalConsentAndBugToggleCanBeTurnedOff() {
        val repo = TenPosRepository(database.tenPosDao())
        val viewModel = TenPosViewModel(repo)
        waitUntil("auth siap") { viewModel.isAuthReady.value }

        assertTrue(
            viewModel.completeOnboarding(
                storeName = "Warung Publish",
                storeAddress = "",
                storePhone = "",
                ownerPin = "1234",
                cashierPin = null,
                useSampleData = false
            )
        )
        waitUntil("consent tersimpan") {
            runBlocking { database.tenPosDao().getStoreSettings() }
                ?.legalConsentAcceptedAtMs?.let { it > 0L } == true
        }
        val saved = runBlocking { database.tenPosDao().getStoreSettings() }!!
        assertEquals(LegalDocuments.TERMS_VERSION, saved.termsVersion)
        assertEquals(LegalDocuments.PRIVACY_VERSION, saved.privacyVersion)
        assertTrue(saved.bugReportsEnabled)

        viewModel.setBugReportsEnabled(false)
        waitUntil("laporan bug dimatikan") {
            runBlocking { database.tenPosDao().getStoreSettings() }?.bugReportsEnabled == false
        }
        val afterToggle = runBlocking { database.tenPosDao().getStoreSettings() }!!
        assertEquals(saved.legalConsentAcceptedAtMs, afterToggle.legalConsentAcceptedAtMs)
        assertEquals(LegalDocuments.TERMS_VERSION, afterToggle.termsVersion)
    }

    @Test
    fun migration10to11_oldInstallHasNoInventedConsent() {
        val callback = object : SupportSQLiteOpenHelper.Callback(10) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE store_settings (" +
                        "id INTEGER PRIMARY KEY NOT NULL, " +
                        "onboardingCompleted INTEGER NOT NULL DEFAULT 1)"
                )
            }

            override fun onUpgrade(
                db: SupportSQLiteDatabase,
                oldVersion: Int,
                newVersion: Int
            ) = Unit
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
        db.execSQL("INSERT INTO store_settings (id, onboardingCompleted) VALUES (1, 1)")
        TenPosDatabase.MIGRATION_10_11.migrate(db)
        db.query(
            "SELECT onboardingCompleted, termsVersion, privacyVersion, " +
                "legalConsentAcceptedAtMs, bugReportsEnabled FROM store_settings WHERE id = 1"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
            assertEquals("", cursor.getString(1))
            assertEquals("", cursor.getString(2))
            assertEquals(0L, cursor.getLong(3))
            assertEquals(0, cursor.getInt(4))
        }
        helper.close()
    }

    @Test
    fun defaultSettings_doNotClaimConsent() {
        val settings = StoreSettingsEntity()
        assertEquals("", settings.termsVersion)
        assertEquals("", settings.privacyVersion)
        assertEquals(0L, settings.legalConsentAcceptedAtMs)
        assertFalse(settings.bugReportsEnabled)
    }
}
