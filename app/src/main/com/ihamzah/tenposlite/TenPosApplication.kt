package com.ihamzah.tenposlite

import android.app.Application
import android.content.Context
import com.ihamzah.tenposlite.util.StartupDiagnostics

class TenPosApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // Sedini mungkin agar crash provider/startup berikutnya tercatat.
        StartupDiagnostics.install(base)
    }

    override fun onCreate() {
        super.onCreate()
        StartupDiagnostics.checkpoint(this, "application_create")
    }
}
