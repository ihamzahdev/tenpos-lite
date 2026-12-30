package com.ihamzah.tenposlite

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ihamzah.tenposlite.util.StartupDiagnostics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StartupDiagnosticsTest {

    @Test
    fun checkpointAndCrashRecordPersistUntilAcknowledged() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StartupDiagnostics.install(context)
        StartupDiagnostics.checkpoint(context, "seed_start")
        assertEquals("seed_start", StartupDiagnostics.lastCheckpoint(context))

        StartupDiagnostics.recordCrash(
            context,
            Thread.currentThread(),
            IllegalStateException("database test failure")
        )
        val pending = StartupDiagnostics.pendingCrash(context)
        assertNotNull(pending)
        assertTrue(pending!!.contains("Tahap terakhir: seed_start"))
        assertTrue(pending.contains("IllegalStateException"))
        assertFalse(pending.contains("PIN Owner"))

        StartupDiagnostics.acknowledgeCrash(context)
        assertNull(StartupDiagnostics.pendingCrash(context))
    }

    @Test
    fun formattedCrashIsBoundedAndContainsStage() {
        val detail = StartupDiagnostics.formatCrash(
            throwable = RuntimeException("x".repeat(10_000)),
            threadName = "main",
            checkpoint = "viewmodel_create",
            appVersion = "1.1.3 (5)",
            sdkInt = 34,
            device = "samsung SM-A045F",
            timeMillis = 0L
        )
        assertTrue(detail.contains("viewmodel_create"))
        assertTrue(detail.length <= 6_600)
    }
}
