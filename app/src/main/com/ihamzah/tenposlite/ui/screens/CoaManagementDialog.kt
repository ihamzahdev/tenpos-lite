package com.ihamzah.tenposlite.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ihamzah.tenposlite.data.CoaAccountEntity
import com.ihamzah.tenposlite.data.CoaGroups
import com.ihamzah.tenposlite.ui.components.SelectableChip
import com.ihamzah.tenposlite.ui.theme.AccentOrangeSoft
import com.ihamzah.tenposlite.ui.theme.AccentOrangeText
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CardWhite
import com.ihamzah.tenposlite.ui.theme.ForestGreen
import com.ihamzah.tenposlite.ui.theme.JetBrainsMono
import com.ihamzah.tenposlite.ui.theme.MintSoft
import com.ihamzah.tenposlite.ui.theme.MintText
import com.ihamzah.tenposlite.ui.theme.StatusInfo
import com.ihamzah.tenposlite.ui.theme.StatusInfoBg
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary

@Composable
fun ManageCoaDialog(
    accounts: List<CoaAccountEntity>,
    onDismiss: () -> Unit,
    onSaveAccount: (CoaAccountEntity) -> Unit,
    onToggleActive: (CoaAccountEntity) -> Unit
) {
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var editingAccount by remember { mutableStateOf<CoaAccountEntity?>(null) }
    var showCreateForm by remember { mutableStateOf(false) }

    val filtered = remember(accounts, selectedGroup) {
        val base = if (selectedGroup == null) accounts else accounts.filter { it.group == selectedGroup }
        base.sortedBy { it.code }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            shape = RoundedCornerShape(22.dp),
            color = CardWhite
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .heightIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kategori Keuangan", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            "${accounts.count { it.isActive }} akun aktif dari ${accounts.size} total",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            "Aset, Hutang, dan Modal adalah akun neraca — tidak masuk laba rugi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text("Tutup")
                    }
                }

                // Filter Group Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val options = listOf<Pair<String?, String>>(null to "Semua") +
                        CoaGroups.ALL.map { it to CoaGroups.shortLabel(it) }
                    items(options) { (code, label) ->
                        SelectableChip(
                            label = label,
                            selected = selectedGroup == code,
                            onClick = { selectedGroup = code },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                Button(
                    onClick = { showCreateForm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_coa_account_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tambah Akun")
                }

                if (filtered.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceMuted,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Belum ada akun pada kelompok ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(filtered, key = { it.id }) { acc ->
                            CoaAccountRowCard(
                                account = acc,
                                onEdit = { editingAccount = acc },
                                onToggleActive = { onToggleActive(acc) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateForm) {
        CoaAccountEditorDialog(
            existing = null,
            defaultGroup = selectedGroup ?: CoaGroups.OPEX,
            onDismiss = { showCreateForm = false },
            onSave = {
                onSaveAccount(it)
                showCreateForm = false
            }
        )
    }

    editingAccount?.let { acc ->
        CoaAccountEditorDialog(
            existing = acc,
            defaultGroup = acc.group,
            onDismiss = { editingAccount = null },
            onSave = {
                onSaveAccount(it)
                editingAccount = null
            }
        )
    }
}

@Composable
private fun CoaAccountRowCard(
    account: CoaAccountEntity,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit
) {
    val (groupBg, groupText) = when (account.group) {
        CoaGroups.REVENUE, CoaGroups.EQUITY -> MintSoft to MintText
        CoaGroups.COGS, CoaGroups.LIABILITY -> AccentOrangeSoft to AccentOrangeText
        else -> StatusInfoBg to StatusInfo // ASSET, OPEX
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (account.isActive) CardWhite else SurfaceMuted,
        border = BorderStroke(1.dp, BorderHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coa_item_${account.code}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(groupBg)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            account.code,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = groupText
                        )
                    }
                    Text(
                        CoaGroups.shortLabel(account.group),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    if (!account.isActive) {
                        Text(
                            "• Nonaktif",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Text(
                    account.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (account.isActive) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Ubah Akun ${account.code}", tint = ForestGreen, modifier = Modifier.size(20.dp))
            }
            Switch(
                checked = account.isActive,
                onCheckedChange = { onToggleActive() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ForestGreen,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = TextSecondary,
                    uncheckedBorderColor = TextSecondary
                )
            )
        }
    }
}

@Composable
private fun CoaAccountEditorDialog(
    existing: CoaAccountEntity?,
    defaultGroup: String,
    onDismiss: () -> Unit,
    onSave: (CoaAccountEntity) -> Unit
) {
    val isEdit = existing != null
    var codeText by remember { mutableStateOf(existing?.code ?: defaultPrefixForGroup(defaultGroup)) }
    var nameText by remember { mutableStateOf(existing?.name ?: "") }
    var group by remember { mutableStateOf(existing?.group ?: defaultGroup) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Ubah Akun" else "Tambah Akun") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kelompok Akun", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CoaGroups.ALL) { g ->
                        SelectableChip(
                            label = CoaGroups.label(g),
                            selected = group == g,
                            onClick = {
                                group = g
                                if (!isEdit && (codeText.isBlank() || codeText.matches(Regex("[1-6]-")))) {
                                    codeText = defaultPrefixForGroup(g)
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Text(
                    if (group == CoaGroups.ASSET || group == CoaGroups.LIABILITY || group == CoaGroups.EQUITY) {
                        "Akun neraca: tampil di Kategori Keuangan, tidak masuk laba rugi."
                    } else {
                        "Akun ini masuk laporan laba rugi."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = codeText,
                    onValueChange = { codeText = it.take(12) },
                    label = { Text("Kode Akun (contoh: ${defaultPrefixForGroup(group)}108)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("coa_code_input")
                )
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text("Nama Akun") },
                    placeholder = {
                        Text(
                            when (group) {
                                CoaGroups.ASSET -> "Contoh: Piutang Usaha"
                                CoaGroups.LIABILITY -> "Contoh: Hutang Usaha"
                                CoaGroups.EQUITY -> "Contoh: Modal Awal Pemilik"
                                else -> "Contoh: Iuran Keamanan & Sampah"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("coa_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = (existing ?: CoaAccountEntity(code = codeText, name = nameText, group = group))
                        .copy(code = codeText.trim(), name = nameText.trim(), group = group)
                    onSave(entity)
                },
                enabled = codeText.isNotBlank() && nameText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("coa_save_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Batal")
            }
        }
    )
}

private fun defaultPrefixForGroup(group: String): String = when (group) {
    CoaGroups.ASSET -> "1-"
    CoaGroups.LIABILITY -> "2-"
    CoaGroups.EQUITY -> "3-"
    CoaGroups.REVENUE -> "4-"
    CoaGroups.COGS -> "5-"
    else -> "6-"
}

/**
 * Pemilih pos biaya pengeluaran: hanya Biaya Bahan (COGS) dan Operasional
 * (OPEX). Akun neraca (Aset/Hutang/Modal) dan Pendapatan sengaja tidak
 * ditawarkan di sini agar tidak bocor ke laba rugi sebagai biaya.
 */
@Composable
fun CoaPickerDialog(
    coaAccounts: List<CoaAccountEntity>,
    selectedCoaId: Long?,
    selectedCoaCode: String?,
    onDismiss: () -> Unit,
    onSelect: (CoaAccountEntity) -> Unit
) {
    val activeCogs = remember(coaAccounts) {
        coaAccounts.filter { it.isActive && it.group == CoaGroups.COGS }.sortedBy { it.code }
    }
    val activeOpex = remember(coaAccounts) {
        coaAccounts.filter { it.isActive && it.group == CoaGroups.OPEX }.sortedBy { it.code }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = CardWhite
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .heightIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pilih Pos Biaya", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Biaya bahan/modal produk & operasional", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text("Tutup")
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (activeCogs.isNotEmpty()) {
                        item {
                            Text(
                                "Biaya Bahan / Modal Produk",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = AccentOrangeText,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                        items(activeCogs, key = { it.id }) { acc ->
                            val isSelected = acc.id == selectedCoaId || (!selectedCoaCode.isNullOrBlank() && acc.code == selectedCoaCode)
                            CoaPickerRow(
                                account = acc,
                                isSelected = isSelected,
                                badgeBg = AccentOrangeSoft,
                                badgeText = AccentOrangeText,
                                onClick = {
                                    onSelect(acc)
                                    onDismiss()
                                }
                            )
                        }
                    }

                    if (activeOpex.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            HorizontalDivider(color = BorderHairline)
                            Text(
                                "Biaya Operasional",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = StatusInfo,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(activeOpex, key = { it.id }) { acc ->
                            val isSelected = acc.id == selectedCoaId || (!selectedCoaCode.isNullOrBlank() && acc.code == selectedCoaCode)
                            CoaPickerRow(
                                account = acc,
                                isSelected = isSelected,
                                badgeBg = StatusInfoBg,
                                badgeText = StatusInfo,
                                onClick = {
                                    onSelect(acc)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoaPickerRow(
    account: CoaAccountEntity,
    isSelected: Boolean,
    badgeBg: Color,
    badgeText: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) ForestGreen else SurfaceMuted,
        border = BorderStroke(1.dp, if (isSelected) ForestGreen else BorderHairline),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("coa_picker_option_${account.code}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) Color.White.copy(alpha = 0.18f) else badgeBg)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    account.code,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isSelected) Color.White else badgeText
                )
            }
            Text(
                account.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isSelected) Color.White else TextPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isSelected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Dipilih", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}
