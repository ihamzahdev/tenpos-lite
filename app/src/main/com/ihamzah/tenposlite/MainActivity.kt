package com.ihamzah.tenposlite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.ihamzah.tenposlite.data.TenPosDatabase
import com.ihamzah.tenposlite.data.TenPosRepository
import com.ihamzah.tenposlite.ui.TenPosApp
import com.ihamzah.tenposlite.ui.theme.TenPosTheme
import com.ihamzah.tenposlite.viewmodel.TenPosViewModel

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: TenPosViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.parseColor("#F8FAFC"),
                android.graphics.Color.parseColor("#F8FAFC")
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )

        val db = TenPosDatabase.getInstance(applicationContext)
        val repository = TenPosRepository(db.tenPosDao())
        viewModel = ViewModelProvider(
            this,
            TenPosViewModel.Factory(repository)
        )[TenPosViewModel::class.java]

        setContent {
            TenPosTheme {
                TenPosApp(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (::viewModel.isInitialized) viewModel.onAppBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        if (::viewModel.isInitialized) viewModel.onAppForegrounded()
    }
}
