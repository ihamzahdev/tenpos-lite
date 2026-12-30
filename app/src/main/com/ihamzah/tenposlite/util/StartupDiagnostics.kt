package com.ihamzah.tenposlite.util

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pencatat diagnostik startup yang sangat kecil dan persisten.
 *
 * Hanya menyimpan tahap terakhir, versi aplikasi/Android, model perangkat,
 * dan stack trace yang dipotong. Tidak menyimpan PIN, data usaha, transaksi,
 * nama pelanggan, atau isi database.
 */
object StartupDiagnostics {
    private const val PREFS = "startup_diagnostics"
    private const val KEY_CHECKPOINT = "checkpoint"
    private const val KEY_CHECKPOINT_AT = "checkpoint_at"
    private const val KEY_CRASH = "last_crash"
    private const val KEY_CRASH_ID = "last_crash_id"
    private const val KEY_ACK_CRASH_ID = "ack_crash_id"
    private const val MAX_CRASH_CHARS = 6_000

    @Volatile
    private var appContext: Context? = null
    @Volatile
    private var handlerInstalled = false

    fun install(context: Context) {
        appContext = context.applicationContext
        checkpoint(context, "application_attach")
        if (handlerInstalled) return
        handlerInstalled = true
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { recordCrash(context, thread, throwable) }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    fun checkpoint(context: Context, stage: String) {
        runCatching {
            prefs(context).edit()
                .putString(KEY_CHECKPOINT, stage.take(80))
                .putLong(KEY_CHECKPOINT_AT, System.currentTimeMillis())
                .commit()
        }
    }

    fun checkpoint(stage: String) {
        appContext?.let { checkpoint(it, stage) }
    }

    fun lastCheckpoint(context: Context): String =
        prefs(context).getString(KEY_CHECKPOINT, "belum_ada") ?: "belum_ada"

    fun recordCrash(context: Context, thread: Thread, throwable: Throwable) {
        val now = System.currentTimeMillis()
        val detail = formatCrash(
            throwable = throwable,
            threadName = thread.name,
            checkpoint = lastCheckpoint(context),
            appVersion = appVersion(context),
            sdkInt = Build.VERSION.SDK_INT,
            device = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            timeMillis = now
        )
        prefs(context).edit()
            .putString(KEY_CRASH, detail)
            .putLong(KEY_CRASH_ID, now)
            .commit()
    }

    fun pendingCrash(context: Context): String? {
        val p = prefs(context)
        val id = p.getLong(KEY_CRASH_ID, 0L)
        if (id == 0L || id == p.getLong(KEY_ACK_CRASH_ID, 0L)) return null
        return p.getString(KEY_CRASH, null)
    }

    fun acknowledgeCrash(context: Context) {
        val p = prefs(context)
        p.edit().putLong(KEY_ACK_CRASH_ID, p.getLong(KEY_CRASH_ID, 0L)).commit()
    }

    fun recordStartupError(throwable: Throwable): String {
        val context = appContext
        return if (context == null) {
            "${throwable.javaClass.name}: ${throwable.message ?: "-"}"
        } else {
            formatStartupError(context, throwable)
        }
    }

    fun formatStartupError(context: Context, throwable: Throwable): String = formatCrash(
        throwable = throwable,
        threadName = Thread.currentThread().name,
        checkpoint = lastCheckpoint(context),
        appVersion = appVersion(context),
        sdkInt = Build.VERSION.SDK_INT,
        device = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
        timeMillis = System.currentTimeMillis()
    )

    internal fun formatCrash(
        throwable: Throwable,
        threadName: String,
        checkpoint: String,
        appVersion: String,
        sdkInt: Int,
        device: String,
        timeMillis: Long
    ): String {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timeMillis))
        val stack = StringWriter().also { writer ->
            throwable.printStackTrace(PrintWriter(writer))
        }.toString()
        val safeStack = stack
            .lineSequence()
            .take(45)
            .joinToString("\n")
            .take(MAX_CRASH_CHARS)
        return buildString {
            appendLine("TenPOS Lite startup diagnostic")
            appendLine("Waktu: $time")
            appendLine("Versi aplikasi: $appVersion")
            appendLine("Android SDK: $sdkInt")
            appendLine("Perangkat: ${device.ifBlank { "tidak diketahui" }}")
            appendLine("Tahap terakhir: $checkpoint")
            appendLine("Thread: $threadName")
            appendLine("Error: ${throwable.javaClass.name}: ${throwable.message ?: "-"}")
            appendLine("Stack trace:")
            append(safeStack)
        }.take(MAX_CRASH_CHARS + 600)
    }

    private fun appVersion(context: Context): String = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        "${info.versionName ?: "?"} (${info.longVersionCode})"
    }.getOrDefault("tidak diketahui")

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
