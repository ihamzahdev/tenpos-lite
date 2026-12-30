package com.ihamzah.tenposlite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ihamzah.tenposlite.data.TenPosDatabase
import com.ihamzah.tenposlite.data.TenPosRepository
import com.ihamzah.tenposlite.ui.TenPosApp
import com.ihamzah.tenposlite.ui.screens.StartupDiagnosticScreen
import com.ihamzah.tenposlite.ui.theme.TenPosTheme
import com.ihamzah.tenposlite.util.StartupDiagnostics
import com.ihamzah.tenposlite.viewmodel.TenPosViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var viewModel: TenPosViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        StartupDiagnostics.checkpoint(this, "activity_before_create")
        super.onCreate(savedInstanceState)
        StartupDiagnostics.checkpoint(this, "activity_create")
        setContent {
            MaterialTheme {
                StartupGate(
                    createViewModel = {
                        StartupDiagnostics.checkpoint(this, "database_open")
                        val db = TenPosDatabase.getInstance(applicationContext)
                        StartupDiagnostics.checkpoint(this, "repository_create")
                        val repository = TenPosRepository(db.tenPosDao())
                        StartupDiagnostics.checkpoint(this, "viewmodel_create")
                        ViewModelProvider(
                            this,
                            TenPosViewModel.Factory(repository)
                        )[TenPosViewModel::class.java].also { viewModel = it }
                    }
                )
            }
        }
        StartupDiagnostics.checkpoint(this, "compose_content_set")
    }

    override fun onStop() {
        super.onStop()
        viewModel?.onAppBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        viewModel?.onAppForegrounded()
    }

    @Composable
    private fun StartupGate(createViewModel: () -> TenPosViewModel) {
        val context = this@MainActivity
        var attempt by remember { mutableIntStateOf(0) }
        var pendingCrash by remember { mutableStateOf(StartupDiagnostics.pendingCrash(context)) }
        var viewModelState by remember { mutableStateOf<TenPosViewModel?>(null) }
        var startupError by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(attempt, pendingCrash) {
            if (pendingCrash != null) return@LaunchedEffect
            delay(16)
            StartupDiagnostics.checkpoint(context, "startup_gate_frame")
            runCatching { createViewModel() }
                .onSuccess {
                    viewModelState = it
                    startupError = null
                    StartupDiagnostics.checkpoint(context, "viewmodel_ready")
                }
                .onFailure { throwable ->
                    StartupDiagnostics.checkpoint(context, "viewmodel_failed")
                    startupError = StartupDiagnostics.formatStartupError(context, throwable)
                }
        }

        val crash = pendingCrash
        if (crash != null) {
            StartupDiagnosticScreen(
                title = "Aplikasi tertutup pada pembukaan sebelumnya",
                detail = crash,
                primaryLabel = "Coba buka aplikasi",
                onPrimary = {
                    StartupDiagnostics.acknowledgeCrash(context)
                    pendingCrash = null
                    attempt++
                }
            )
            return
        }

        val error = startupError
        if (error != null) {
            StartupDiagnosticScreen(
                title = "Aplikasi belum bisa dibuka",
                detail = error,
                primaryLabel = "Coba lagi",
                onPrimary = {
                    startupError = null
                    viewModelState = null
                    attempt++
                }
            )
            return
        }

        val vm = viewModelState
        if (vm == null) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xFFF8FAFC)).testTag("startup_loading"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text("TenPOS Lite", fontFamily = FontFamily.Default, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F4C3A))
                    CircularProgressIndicator(color = Color(0xFFE88B3A))
                    Text("Menyiapkan aplikasi...", fontFamily = FontFamily.Default, fontSize = 14.sp, color = Color(0xFF475569))
                }
            }
            return
        }

        val vmStartupError by vm.startupError.collectAsStateWithLifecycle()
        val currentVmError = vmStartupError
        if (currentVmError != null) {
            StartupDiagnosticScreen(
                title = "Aplikasi belum bisa dibuka",
                detail = currentVmError,
                primaryLabel = "Coba lagi",
                onPrimary = vm::retryStartup
            )
            return
        }

        TenPosTheme {
            TenPosApp(viewModel = vm)
        }
    }
}
