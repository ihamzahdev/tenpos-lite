package com.ihamzah.tenposlite.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ihamzah.tenposlite.data.BackupHistoryEntity
import com.ihamzah.tenposlite.ui.components.PinPromptDialog
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CardWhite
import com.ihamzah.tenposlite.ui.theme.ForestGreen
import com.ihamzah.tenposlite.ui.theme.JetBrainsMono
import com.ihamzah.tenposlite.ui.theme.MintSoft
import com.ihamzah.tenposlite.ui.theme.StatusError
import com.ihamzah.tenposlite.ui.theme.StatusWarning
import com.ihamzah.tenposlite.ui.theme.StatusWarningBg
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import com.ihamzah.tenposlite.util.DecryptedBackupPreview
import com.ihamzah.tenposlite.util.Formatters

@Composable
fun BackupRestoreDialog(
    backupHistory: List<BackupHistoryEntity>,
    isCryptoBusy: Boolean,
    restorePreview: Pair<DecryptedBackupPreview, String>?,
    restoreNeedsPassphrase: Boolean = false,
    isPinEnabled: Boolean,
    onDismiss: () -> Unit,
    onCreateBackup: (Uri, String) -> Unit,
    onPreviewBackup: (Uri, String?, String) -> Unit,
    onCancelPreview: () -> Unit,
    onConfirmRestore: () -> Unit,
    onPreviewSafetySnapshot: (String?) -> Unit = {},
    onVerifyPin: (String) -> Boolean
) {
    var mode by remember { mutableStateOf("BACKUP") } // BACKUP or RESTORE
    var restorePass by remember { mutableStateOf("") }
    var selectedRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var selectedRestoreName by remember { mutableStateOf("") }
    var showPinForRestore by remember { mutableStateOf(false) }

    val defaultFileName = remember { "tenpos-backup-${Formatters.formatFileDate()}.json" }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onCreateBackup(uri, defaultFileName)
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedRestoreUri = uri
            selectedRestoreName = uri.lastPathSegment?.substringAfterLast('/') ?: "tenpos-backup.json"
        }
    }

    Dialog(
        onDismissRequest = { if (!isCryptoBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 22.dp),
            shape = RoundedCornerShape(20.dp),
            color = CardWhite
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = ForestGreen)
                        Text(
                            "Cadangkan & Pulihkan Data",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isCryptoBusy,
                        colors = TextButtonDefaults.textButtonColors(
                            containerColor = MintSoft,
                            contentColor = ForestGreen,
                            disabledContainerColor = SurfaceMuted,
                            disabledContentColor = TextSecondary
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Tutup", fontWeight = FontWeight.Bold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == "BACKUP",
                        onClick = { mode = "BACKUP" },
                        label = { Text("Cadangkan Data") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    FilterChip(
                        selected = mode == "RESTORE",
                        onClick = { mode = "RESTORE" },
                        label = { Text("Pulihkan Data") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }

                if (mode == "BACKUP") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusWarningBg,
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(20.dp))
                            Text(
                                "Tanpa kata sandi: file cadangan langsung bisa disimpan ke Google Drive pribadi Anda. " +
                                    "File ini berisi data usaha (rekening, pelanggan, riwayat), jadi jangan dibagikan ke orang lain. " +
                                    "PIN tidak ikut di dalam file; setelah pemulihan Anda membuat PIN baru.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusWarning
                            )
                        }
                    }

                    Text(
                        "Seluruh data toko disimpan dalam satu file, termasuk rekening, nomor pelanggan, " +
                            "riwayat usaha, dan gambar logo/QRIS/foto nota. Pilih Google Drive Anda saat menyimpan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Button(
                        onClick = { createBackupLauncher.launch(defaultFileName) },
                        enabled = !isCryptoBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen,
                            contentColor = Color.White,
                            disabledContainerColor = SurfaceMuted,
                            disabledContentColor = TextSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("create_backup_button")
                    ) {
                        if (isCryptoBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Simpan $defaultFileName", maxLines = 1)
                        }
                    }
                } else {
                    Text(
                        "Pilih file cadangan untuk melihat isi data sebelum memulihkan. " +
                            "Kata sandi hanya diminta bila file-nya cadangan lama yang terenkripsi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    OutlinedButton(
                        onClick = { openBackupLauncher.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(selectedRestoreName.ifBlank { "Pilih File Cadangan" }, maxLines = 1)
                    }

                    if (restoreNeedsPassphrase) {
                        OutlinedTextField(
                            value = restorePass,
                            onValueChange = { restorePass = it },
                            label = { Text("Kata Sandi Cadangan Lama") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("restore_passphrase_input")
                        )
                    }

                    OutlinedButton(
                        onClick = { onPreviewSafetySnapshot(restorePass.ifEmpty { null }) },
                        enabled = !isCryptoBusy && (!restoreNeedsPassphrase || restorePass.isNotEmpty()),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Pulihkan Snapshot Pengaman Terakhir")
                    }
                    Text(
                        "Snapshot pengaman dibuat otomatis sebelum pemulihan sebelumnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Button(
                        onClick = {
                            val uri = selectedRestoreUri ?: return@Button
                            onPreviewBackup(uri, restorePass.ifEmpty { null }, selectedRestoreName)
                        },
                        enabled = selectedRestoreUri != null && !isCryptoBusy && (!restoreNeedsPassphrase || restorePass.isNotEmpty()),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isCryptoBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Verifikasi & Lihat Pratinjau")
                        }
                    }
                }

                // Backup History
                HorizontalDivider(color = BorderHairline)
                Text("Riwayat Cadangan & Pemulihan", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                if (backupHistory.isEmpty()) {
                    Text("Belum ada riwayat cadangan data.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                } else {
                    backupHistory.take(6).forEach { log ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceMuted,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val actionLabel = if (log.action == "RESTORE") "Pemulihan" else "Cadangan"
                                    Text("$actionLabel • ${log.fileName}", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    Text(
                                        "${Formatters.formatDateTime(log.createdAt)} • ${log.recordCount} data",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Decrypted Backup Preview & Explicit Confirmation Dialog
    restorePreview?.let { (preview, fileName) ->
        AlertDialog(
            onDismissRequest = onCancelPreview,
            title = { Text("Konfirmasi Pemulihan Data") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("File cadangan siap dipulihkan:", style = MaterialTheme.typography.labelLarge, color = ForestGreen)
                    Text("• Nama file: $fileName", style = MaterialTheme.typography.bodySmall)
                    Text("• Tanggal cadangan: ${Formatters.formatDateTime(preview.backupDateMillis)}", style = MaterialTheme.typography.bodySmall)
                    Text("• Produk: ${preview.data.products.size} item", style = MaterialTheme.typography.bodySmall)
                    Text("• Penjualan: ${preview.data.sales.size} transaksi", style = MaterialTheme.typography.bodySmall)
                    Text("• Pengeluaran: ${preview.data.expenses.size} nota", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(StatusWarningBg)
                            .padding(10.dp)
                    ) {
                        Text(
                            "Peringatan: Seluruh data di perangkat saat ini akan DIGANTI dengan isi file cadangan ini. " +
                                "Sebelum diganti, data saat ini otomatis disimpan sebagai snapshot pengaman di penyimpanan aplikasi. " +
                                if (preview.requiresNewPin) {
                                    "Setelah pemulihan, Anda diminta membuat PIN baru."
                                } else {
                                    "Setelah pemulihan, Anda wajib masuk lagi dengan PIN dari file cadangan."
                                },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = StatusError
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isPinEnabled) showPinForRestore = true
                        else onConfirmRestore()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusError,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Ya, Ganti Data")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onCancelPreview,
                    colors = TextButtonDefaults.textButtonColors(
                        containerColor = MintSoft,
                        contentColor = ForestGreen
                    ),
                    modifier = Modifier.height(48.dp)
                ) { Text("Batal", fontWeight = FontWeight.Bold) }
            }
        )
    }

    if (showPinForRestore) {
        PinPromptDialog(
            title = "Verifikasi PIN",
            subtitle = "Masukkan PIN Anda untuk memulihkan data dari file cadangan.",
            onDismiss = { showPinForRestore = false },
            onVerify = onVerifyPin,
            onUnlocked = {
                showPinForRestore = false
                onConfirmRestore()
            }
        )
    }
}
