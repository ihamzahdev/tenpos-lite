package com.ihamzah.tenposlite.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ihamzah.tenposlite.data.AccountModes
import com.ihamzah.tenposlite.data.UserRoles
import com.ihamzah.tenposlite.ui.components.TentaLogoMark
import com.ihamzah.tenposlite.ui.theme.AccentOrange
import com.ihamzah.tenposlite.ui.theme.AccentOrangeSoft
import com.ihamzah.tenposlite.ui.theme.AccentOrangeText
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CanvasBg
import com.ihamzah.tenposlite.ui.theme.CardWhite
import com.ihamzah.tenposlite.ui.theme.ForestGreen
import com.ihamzah.tenposlite.ui.theme.JetBrainsMono
import com.ihamzah.tenposlite.ui.theme.MintSoft
import com.ihamzah.tenposlite.ui.theme.MintText
import com.ihamzah.tenposlite.ui.theme.StatusError
import com.ihamzah.tenposlite.ui.theme.StatusErrorBg
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary

@Composable
fun LoginPinScreen(
    storeName: String,
    accountMode: String = AccountModes.TIM,
    onLoginOwner: (String) -> Boolean,
    onLoginKasir: (String) -> Boolean,
    pinError: String? = null
) {
    val isSolo = accountMode == AccountModes.SOLO
    // Mode solo langsung ke PIN pemilik, tanpa pilihan peran.
    var selectedRole by remember(accountMode) {
        mutableStateOf<String?>(if (isSolo) UserRoles.OWNER else null)
    }
    var pinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    if (selectedRole != null && !isSolo) {
        BackHandler {
            selectedRole = null
            pinInput = ""
            errorMessage = null
        }
    }

    fun submitPin(pin: String) {
        val role = selectedRole ?: return
        if (pin.length < 4) return
        val ok = if (role == UserRoles.OWNER) onLoginOwner(pin) else onLoginKasir(pin)
        if (!ok) {
            errorMessage = pinError ?: if (role == UserRoles.OWNER) {
                "PIN Owner salah. Silakan coba lagi."
            } else {
                "PIN Kasir salah. Silakan coba lagi."
            }
            pinInput = ""
        } else {
            errorMessage = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .safeDrawingPadding()
            .testTag("login_pin_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            TentaLogoMark(size = 64)
            Spacer(Modifier.height(12.dp))
            Text(
                text = storeName.ifBlank { "TenPOS Lite" },
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isSolo) "Masukkan PIN Anda" else if (selectedRole == null) "Pilih akun untuk mulai shift"
                else "Masukkan PIN ${UserRoles.label(selectedRole)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            if (selectedRole == null) {
                // Account Selection Cards
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RoleChoiceCard(
                        title = "Masuk sebagai Kasir",
                        subtitle = "Penjualan, cetak struk, kirim WA, dan riwayat transaksi.",
                        icon = Icons.Rounded.PointOfSale,
                        accentBg = MintSoft,
                        accentColor = ForestGreen,
                        badge = "Akses Kasir",
                        testTag = "login_role_kasir_card",
                        onClick = {
                            selectedRole = UserRoles.KASIR
                            pinInput = ""
                            errorMessage = null
                        }
                    )
                    RoleChoiceCard(
                        title = "Masuk sebagai Owner",
                        subtitle = "Akses penuh: Kasir, Keuangan, Ringkasan, Manajemen, cadangan data, dan kelola PIN.",
                        icon = Icons.Rounded.AdminPanelSettings,
                        accentBg = AccentOrangeSoft,
                        accentColor = AccentOrangeText,
                        badge = "Akses Penuh",
                        testTag = "login_role_owner_card",
                        onClick = {
                            selectedRole = UserRoles.OWNER
                            pinInput = ""
                            errorMessage = null
                        }
                    )
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Masukkan PIN Anda (4-6 digit) untuk mulai menggunakan TenPOS Lite.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                val isOwner = selectedRole == UserRoles.OWNER
                val accentColor = if (isOwner) AccentOrangeText else ForestGreen
                val accentBg = if (isOwner) AccentOrangeSoft else MintSoft

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (isSolo) {
                                Spacer(Modifier.size(48.dp))
                            } else {
                                IconButton(
                                    onClick = {
                                        selectedRole = null
                                        pinInput = ""
                                        errorMessage = null
                                    },
                                    modifier = Modifier.testTag("login_back_to_roles_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = TextPrimary)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accentBg
                            ) {
                                Text(
                                    text = if (isSolo) "Pemilik" else if (isOwner) "Akun Owner" else "Akun Kasir",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Spacer(Modifier.size(48.dp))
                        }

                        // 6-Digit PIN Dot Indicators
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(6) { idx ->
                                val filled = idx < pinInput.length
                                val dotColor by animateColorAsState(
                                    targetValue = when {
                                        errorMessage != null -> StatusError
                                        filled -> if (isOwner) AccentOrange else ForestGreen
                                        else -> BorderHairline
                                    },
                                    label = "pin_dot"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                        .border(
                                            width = if (filled) 0.dp else 1.dp,
                                            color = if (filled) Color.Transparent else TextSecondary.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                )
                            }
                        }

                        if (errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusErrorBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = pinError ?: errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = StatusError,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("login_pin_error_text")
                                )
                            }
                        } else {
                            Text(
                                text = "Masukkan PIN Anda (4-6 digit), lalu tekan Masuk",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        // Numeric Keypad
                        NumericPinKeypad(
                            onDigit = { digit ->
                                if (pinInput.length < 6) {
                                    errorMessage = null
                                    val next = pinInput + digit
                                    pinInput = next
                                    if (next.length == 6) {
                                        submitPin(next)
                                    }
                                }
                            },
                            onClear = {
                                pinInput = ""
                                errorMessage = null
                            },
                            onBackspace = {
                                if (pinInput.isNotEmpty()) {
                                    pinInput = pinInput.dropLast(1)
                                    errorMessage = null
                                }
                            }
                        )

                        Button(
                            onClick = { submitPin(pinInput) },
                            enabled = pinInput.length in 4..6,
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("login_pin_submit_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Masuk", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentBg: Color,
    accentColor: Color,
    badge: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(28.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(shape = RoundedCornerShape(6.dp), color = accentBg) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun NumericPinKeypad(
    onDigit: (String) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("C", "0", "DEL")
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { key ->
                    val isAction = key == "C" || key == "DEL"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAction) SurfaceMuted else CardWhite,
                        border = BorderStroke(1.dp, BorderHairline),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                when (key) {
                                    "C" -> onClear()
                                    "DEL" -> onBackspace()
                                    else -> onDigit(key)
                                }
                            }
                            .testTag("pin_key_$key")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when (key) {
                                "DEL" -> Icon(
                                    Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Hapus digit",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                "C" -> Text(
                                    "C",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = StatusError
                                )
                                else -> Text(
                                    key,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dialog untuk membuka tab terkunci (Keuangan, Ringkasan, Manajemen) saat sedang login sebagai Kasir.
 */
@Composable
fun OwnerPinPromptDialog(
    targetFeatureLabel: String,
    onDismiss: () -> Unit,
    onVerifyOwnerPin: (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(22.dp),
            color = CardWhite
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(AccentOrangeSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = AccentOrangeText, modifier = Modifier.size(26.dp))
                }
                Text(
                    text = "Akses Owner Diperlukan",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Masukkan PIN Owner (4-6 digit) untuk membuka tab $targetFeatureLabel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pin = it; error = null } },
                    label = { Text("PIN Owner (4-6 digit)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_unlock_pin_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Batal") }
                    Button(
                        onClick = {
                            if (onVerifyOwnerPin(pin)) {
                                onUnlocked()
                            } else {
                                error = "PIN Owner salah. Akses ditolak."
                            }
                        },
                        enabled = pin.length in 4..6,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("owner_unlock_confirm_button")
                    ) { Text("Buka Akses", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/**
 * Dialog "Izin Owner Diperlukan" saat Kasir mencoba melakukan VOID transaksi.
 * Mewajibkan PIN Owner (4-6 digit) dan Alasan Pembatalan.
 */
@Composable
fun OwnerVoidApprovalDialog(
    invoiceNumber: String,
    onDismiss: () -> Unit,
    onConfirmVoidWithPin: (ownerPin: String, reason: String) -> Boolean
) {
    var ownerPin by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(StatusErrorBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = StatusError)
            }
        },
        title = {
            Text(
                "Izin Owner Diperlukan",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Pembatalan transaksi $invoiceNumber membutuhkan persetujuan PIN Owner. Stok & kas akan dikembalikan otomatis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = ownerPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { ownerPin = it; pinError = null } },
                    label = { Text("PIN Owner (4-6 digit)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = pinError != null,
                    supportingText = pinError?.let { { Text(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("void_owner_pin_input")
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Alasan Pembatalan (wajib)") },
                    placeholder = { Text("Contoh: Salah input item / pelanggan batal") },
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("void_owner_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = onConfirmVoidWithPin(ownerPin, reason)
                    if (!ok) {
                        pinError = "PIN Owner salah. Pembatalan ditolak."
                    } else {
                        onDismiss()
                    }
                },
                enabled = ownerPin.length in 4..6 && reason.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("void_owner_confirm_button")
            ) {
                Text("Setujui Pembatalan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Batal")
            }
        }
    )
}
