package com.ihamzah.tenposlite.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Layar diagnostik sengaja memakai font bawaan Android dan tanpa logo/ikon,
 * supaya tetap bisa tampil bila masalahnya ada di resource/font aplikasi.
 */
@Composable
fun StartupDiagnosticScreen(
    title: String,
    detail: String,
    primaryLabel: String,
    onPrimary: () -> Unit
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("startup_diagnostic_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            fontFamily = FontFamily.Default,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F172A)
        )
        Text(
            text = "Aplikasi belum bisa dibuka dengan aman. Foto layar ini atau salin detailnya lalu kirim ke pengembang. Detail ini tidak berisi PIN atau data usaha.",
            fontFamily = FontFamily.Default,
            fontSize = 15.sp,
            color = Color(0xFF334155)
        )
        SelectionContainer {
            Text(
                text = detail,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = Color(0xFF0F172A),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .padding(12.dp)
                    .testTag("startup_diagnostic_detail")
            )
        }
        Button(
            onClick = onPrimary,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("startup_diagnostic_primary")
        ) {
            Text(primaryLabel, fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("Diagnostik TenPOS Lite", detail))
                copied = true
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text(if (copied) "Detail sudah disalin" else "Salin detail", fontFamily = FontFamily.Default)
        }
        OutlinedButton(
            onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Diagnostik startup TenPOS Lite")
                    putExtra(Intent.EXTRA_TEXT, detail)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(intent, "Bagikan detail diagnostik"))
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Bagikan detail", fontFamily = FontFamily.Default)
        }
    }
}
