package com.tenpos.lite.ui.screens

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.tenpos.lite.data.AccountModes
import com.tenpos.lite.ui.components.SelectableChip
import com.tenpos.lite.ui.theme.CanvasBg
import com.tenpos.lite.ui.theme.ForestGreen
import com.tenpos.lite.ui.theme.StatusError
import com.tenpos.lite.ui.theme.TextPrimary
import com.tenpos.lite.ui.theme.TextSecondary
import com.tenpos.lite.util.PinPolicy

private fun String.onlyPinDigits(): String =
    filter { it.isDigit() }.take(PinPolicy.PIN_MAX_LENGTH)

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
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    )
}

/**
 * Pengaturan awal instalasi baru. Pertama ditanya usaha dijalankan sendiri
 * atau ada kasir: mode solo hanya nama usaha + PIN pemilik, mode tim
 * menambah PIN Kasir. Tidak ada PIN bawaan.
 */
@Composable
fun OnboardingScreen(
    onComplete: (
        storeName: String,
        storeAddress: String,
        storePhone: String,
        ownerPin: String,
        cashierPin: String?,
        useSampleData: Boolean
    ) -> Boolean
) {
    var accountMode by remember { mutableStateOf(AccountModes.SOLO) }
    var storeName by remember { mutableStateOf("") }
    var ownerPin by remember { mutableStateOf("") }
    var ownerPinConfirm by remember { mutableStateOf("") }
    var cashierPin by remember { mutableStateOf("") }
    var cashierPinConfirm by remember { mutableStateOf("") }
    var useSampleData by remember { mutableStateOf(false) }
    var legalAccepted by remember { mutableStateOf(false) }
    var legalKind by remember { mutableStateOf<LegalDocumentKind?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val isTeam = accountMode == AccountModes.TIM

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
            text = "Usaha ini dijalankan siapa? PIN dibuat oleh Anda sendiri, " +
                "tidak ada PIN bawaan. Alamat, telepon, rekening, dan QRIS " +
                "bisa diisi nanti di Pengaturan.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectableChip(
                label = "Saya sendiri",
                selected = !isTeam,
                onClick = { accountMode = AccountModes.SOLO },
                modifier = Modifier.weight(1f).height(48.dp).testTag("onboarding_mode_solo")
            )
            SelectableChip(
                label = "Ada kasir/karyawan",
                selected = isTeam,
                onClick = { accountMode = AccountModes.TIM },
                modifier = Modifier.weight(1f).height(48.dp).testTag("onboarding_mode_tim")
            )
        }
        Text(
            text = if (isTeam) {
                "Owner dan Kasir punya PIN sendiri-sendiri. Kasir bisa transaksi, " +
                    "menu Owner tetap terkunci PIN Owner."
            } else {
                "Cukup satu PIN pemilik. PIN Kasir bisa ditambah kapan saja di Pengaturan."
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        OutlinedTextField(
            value = storeName,
            onValueChange = { storeName = it },
            label = { Text("Nama usaha (wajib)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_store_name")
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (isTeam) "Buat PIN Owner (4-6 digit)" else "Buat PIN Anda (4-6 digit)",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        PinField(ownerPin, { ownerPin = it }, "PIN Owner", "onboarding_owner_pin")
        PinField(ownerPinConfirm, { ownerPinConfirm = it }, "Ulangi PIN Owner", "onboarding_owner_pin_confirm")
        if (isTeam) {
            Text(
                "Buat PIN Kasir (4-6 digit, berbeda dari PIN Owner)",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            PinField(cashierPin, { cashierPin = it }, "PIN Kasir", "onboarding_cashier_pin")
            PinField(cashierPinConfirm, { cashierPinConfirm = it }, "Ulangi PIN Kasir", "onboarding_cashier_pin_confirm")
        }
        Text(
            text = "PIN bebas, boleh angka yang mudah Anda ingat. Jangan bagikan ke orang lain.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(4.dp))
        Text("Data contoh (opsional)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectableChip(
                label = "Mulai kosong",
                selected = !useSampleData,
                onClick = { useSampleData = false },
                modifier = Modifier.weight(1f).height(48.dp).testTag("onboarding_sample_off")
            )
            SelectableChip(
                label = "Muat data contoh",
                selected = useSampleData,
                onClick = { useSampleData = true },
                modifier = Modifier.weight(1f).height(48.dp).testTag("onboarding_sample_on")
            )
        }
        Text(
            text = if (useSampleData) {
                "Produk contoh berlabel [Contoh] akan dimuat untuk belajar. " +
                    "Nanti bisa dihapus sekaligus di Pengaturan Toko."
            } else {
                "Pilihan awal: tanpa data contoh. Anda menambahkan produk sendiri setelah masuk."
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Row(
            verticalAlignment = androidx.compose.ui.Alignment.Top,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_legal_consent_row")
        ) {
            Checkbox(
                checked = legalAccepted,
                onCheckedChange = { legalAccepted = it },
                modifier = Modifier.testTag("onboarding_legal_consent")
            )
            Column(modifier = Modifier.weight(1f).padding(top = 10.dp)) {
                Text(
                    "Saya menyetujui Syarat Penggunaan dan memahami Kebijakan Privasi " +
                        "TenPOS Lite, termasuk ketentuan laporan bug anonim berupa data " +
                        "teknis terbatas. Data usaha saya tidak dikirim.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { legalKind = LegalDocumentKind.TERMS }) {
                        Text("Baca Syarat Penggunaan")
                    }
                    TextButton(onClick = { legalKind = LegalDocumentKind.PRIVACY }) {
                        Text("Baca Kebijakan Privasi")
                    }
                }
            }
        }
        error?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = StatusError)
        }
        Button(
            onClick = {
                error = when {
                    !legalAccepted ->
                        "Centang persetujuan Syarat Penggunaan dan Kebijakan Privasi untuk melanjutkan."
                    storeName.isBlank() -> "Nama usaha wajib diisi."
                    ownerPin != ownerPinConfirm -> "PIN Owner dan ulangannya tidak sama."
                    isTeam && cashierPin != cashierPinConfirm ->
                        "PIN Kasir dan ulangannya tidak sama."
                    isTeam -> PinPolicy.validatePinPair(ownerPin, cashierPin)
                    else -> PinPolicy.validateNewPin(ownerPin, "PIN Owner")
                }
                if (error == null) {
                    onComplete(storeName, "", "", ownerPin, if (isTeam) cashierPin else null, useSampleData)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_submit")
        ) {
            Text("Simpan dan Mulai", fontWeight = FontWeight.Bold)
        }
    }
    legalKind?.let { kind ->
        LegalDocumentDialog(kind = kind, onDismiss = { legalKind = null })
    }
}

/**
 * Layar buat/ganti PIN wajib: instalasi lama setelah upgrade atau setelah
 * restore backup polos yang tidak membawa PIN. Mode solo hanya PIN Owner.
 */
@Composable
fun RequiredPinChangeScreen(
    accountMode: String,
    isOwner: Boolean = true,
    title: String = "Ganti PIN Anda",
    subtitle: String = "Versi lama memakai PIN bawaan yang sama untuk semua pengguna. " +
        "Buat PIN baru Anda sendiri sebelum melanjutkan. Data usaha Anda tidak berubah.",
    onComplete: (ownerPin: String, cashierPin: String?) -> Boolean,
    onLogout: (() -> Unit)?
) {
    var ownerPin by remember { mutableStateOf("") }
    var ownerPinConfirm by remember { mutableStateOf("") }
    var cashierPin by remember { mutableStateOf("") }
    var cashierPinConfirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val isTeam = accountMode == AccountModes.TIM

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
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        if (!isOwner) {
            Text(
                text = "Demi keamanan, PIN harus diganti oleh Owner terlebih dahulu. " +
                    "Keluar lalu masuk sebagai Owner untuk mengganti PIN.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            if (onLogout != null) {
                OutlinedButton(
                    onClick = onLogout,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Keluar dan Masuk sebagai Owner")
                }
            }
            return@Column
        }
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        PinField(ownerPin, { ownerPin = it }, "PIN Owner baru (4-6 digit)", "required_owner_pin")
        PinField(ownerPinConfirm, { ownerPinConfirm = it }, "Ulangi PIN Owner baru", "required_owner_pin_confirm")
        if (isTeam) {
            PinField(cashierPin, { cashierPin = it }, "PIN Kasir baru (4-6 digit)", "required_cashier_pin")
            PinField(cashierPinConfirm, { cashierPinConfirm = it }, "Ulangi PIN Kasir baru", "required_cashier_pin_confirm")
        }
        Text(
            text = if (isTeam) {
                "PIN bebas, boleh mudah diingat, tetapi PIN Owner dan Kasir harus berbeda."
            } else {
                "PIN bebas, boleh angka yang mudah Anda ingat."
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
                    ownerPin != ownerPinConfirm -> "PIN Owner dan ulangannya tidak sama."
                    isTeam && cashierPin != cashierPinConfirm ->
                        "PIN Kasir dan ulangannya tidak sama."
                    isTeam -> PinPolicy.validatePinPair(ownerPin, cashierPin)
                    else -> PinPolicy.validateNewPin(ownerPin, "PIN Owner")
                }
                if (error == null) {
                    onComplete(ownerPin, if (isTeam) cashierPin else null)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("required_pin_submit")
        ) {
            Text("Simpan PIN dan Lanjutkan", fontWeight = FontWeight.Bold)
        }
        if (onLogout != null) {
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Keluar")
            }
        }
    }
}
