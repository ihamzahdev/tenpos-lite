package com.ihamzah.tenposlite.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.ihamzah.tenposlite.ui.theme.CanvasBg
import com.ihamzah.tenposlite.ui.theme.ForestGreen
import com.ihamzah.tenposlite.ui.theme.StatusError
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import com.ihamzah.tenposlite.util.PinPolicy

private fun String.onlyPinDigits(): String = filter { it.isDigit() }.take(PinPolicy.PIN_LENGTH)

@Composable
private fun PinField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.onlyPinDigits()) },
        label = { Text(label) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

/**
 * Pengaturan awal instalasi baru. Tidak ada PIN bawaan dan tidak ada data
 * contoh yang terpasang otomatis.
 */
@Composable
fun OnboardingScreen(
    onComplete: (
        storeName: String,
        storeAddress: String,
        storePhone: String,
        ownerPin: String,
        cashierPin: String,
        useSampleData: Boolean
    ) -> Boolean
) {
    var storeName by remember { mutableStateOf("") }
    var storeAddress by remember { mutableStateOf("") }
    var storePhone by remember { mutableStateOf("") }
    var ownerPin by remember { mutableStateOf("") }
    var ownerPinConfirm by remember { mutableStateOf("") }
    var cashierPin by remember { mutableStateOf("") }
    var useSampleData by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("onboarding_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Selamat datang di TenPOS Lite",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        Text(
            text = "Isi pengaturan awal usaha Anda. PIN dibuat oleh Anda sendiri, " +
                "tidak ada PIN bawaan. Rekening dan QRIS bisa diisi nanti di Pengaturan.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        OutlinedTextField(
            value = storeName,
            onValueChange = { storeName = it },
            label = { Text("Nama usaha (wajib)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_store_name")
        )
        OutlinedTextField(
            value = storeAddress,
            onValueChange = { storeAddress = it },
            label = { Text("Alamat usaha (opsional)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = storePhone,
            onValueChange = { storePhone = it },
            label = { Text("Nomor telepon/WhatsApp (opsional)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(4.dp))
        Text("Buat PIN Owner (6 digit)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        PinField(ownerPin, { ownerPin = it }, "PIN Owner", "onboarding_owner_pin")
        PinField(ownerPinConfirm, { ownerPinConfirm = it }, "Ulangi PIN Owner", "onboarding_owner_pin_confirm")
        Text("Buat PIN Kasir (6 digit, berbeda dari PIN Owner)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        PinField(cashierPin, { cashierPin = it }, "PIN Kasir", "onboarding_cashier_pin")
        Text(
            text = "Hindari PIN yang mudah ditebak, misalnya angka sama semua atau berurutan.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        Spacer(Modifier.height(4.dp))
        Text("Mulai dengan data apa?", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !useSampleData,
                onClick = { useSampleData = false },
                label = { Text("Mulai kosong") },
                modifier = Modifier.weight(1f).height(48.dp)
            )
            FilterChip(
                selected = useSampleData,
                onClick = { useSampleData = true },
                label = { Text("Mulai dengan contoh") },
                modifier = Modifier.weight(1f).height(48.dp)
            )
        }
        Text(
            text = if (useSampleData) {
                "Produk contoh berlabel [Contoh] akan dimuat dan bisa dihapus sekaligus di Manajemen."
            } else {
                "Tidak ada produk contoh. Anda menambahkan produk sendiri setelah masuk."
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        error?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = StatusError)
        }

        Button(
            onClick = {
                error = when {
                    storeName.isBlank() -> "Nama usaha wajib diisi."
                    ownerPin != ownerPinConfirm -> "PIN Owner dan ulangannya tidak sama."
                    else -> PinPolicy.validatePinPair(ownerPin, cashierPin)
                }
                if (error == null) {
                    onComplete(storeName, storeAddress, storePhone, ownerPin, cashierPin, useSampleData)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_submit")
        ) {
            Text("Simpan dan Mulai", fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Layar ganti PIN wajib untuk instalasi lama setelah upgrade.
 * Versi lama memakai PIN bawaan bersama, jadi PIN Owner dan Kasir harus
 * diganti sekali sebelum dashboard dibuka.
 */
@Composable
fun RequiredPinChangeScreen(
    isOwner: Boolean,
    onComplete: (ownerPin: String, cashierPin: String) -> Boolean,
    onLogout: () -> Unit
) {
    var ownerPin by remember { mutableStateOf("") }
    var ownerPinConfirm by remember { mutableStateOf("") }
    var cashierPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("required_pin_change_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Ganti PIN Anda",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        if (!isOwner) {
            Text(
                text = "Demi keamanan, PIN harus diganti oleh Owner terlebih dahulu. " +
                    "Keluar lalu masuk sebagai Owner untuk mengganti PIN Owner dan PIN Kasir.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Keluar dan Masuk sebagai Owner")
            }
            return@Column
        }
        Text(
            text = "Versi lama memakai PIN bawaan yang sama untuk semua pengguna. " +
                "Buat PIN Owner dan PIN Kasir baru Anda sendiri sebelum melanjutkan. " +
                "Data usaha Anda tidak berubah.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        PinField(ownerPin, { ownerPin = it }, "PIN Owner baru (6 digit)", "required_owner_pin")
        PinField(ownerPinConfirm, { ownerPinConfirm = it }, "Ulangi PIN Owner baru", "required_owner_pin_confirm")
        PinField(cashierPin, { cashierPin = it }, "PIN Kasir baru (6 digit)", "required_cashier_pin")
        Text(
            text = "PIN Owner dan Kasir harus berbeda dan tidak mudah ditebak.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        error?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = StatusError)
        }
        Button(
            onClick = {
                error = if (ownerPin != ownerPinConfirm) {
                    "PIN Owner dan ulangannya tidak sama."
                } else {
                    PinPolicy.validatePinPair(ownerPin, cashierPin)
                }
                if (error == null) {
                    onComplete(ownerPin, cashierPin)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("required_pin_submit")
        ) {
            Text("Ganti PIN dan Lanjutkan", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = onLogout,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Keluar")
        }
    }
}
