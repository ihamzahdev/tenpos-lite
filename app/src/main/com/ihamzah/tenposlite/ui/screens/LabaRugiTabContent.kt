package com.ihamzah.tenposlite.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.ihamzah.tenposlite.data.CoaGroups
import com.ihamzah.tenposlite.ui.components.SectionCard
import com.ihamzah.tenposlite.ui.components.SelectableChip
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CardWhite
import com.ihamzah.tenposlite.ui.theme.ForestGreen
import com.ihamzah.tenposlite.ui.theme.JetBrainsMono
import com.ihamzah.tenposlite.ui.theme.MintSoft
import com.ihamzah.tenposlite.ui.theme.MintText
import com.ihamzah.tenposlite.ui.theme.StatusError
import com.ihamzah.tenposlite.ui.theme.StatusErrorBg
import com.ihamzah.tenposlite.ui.theme.StatusInfo
import com.ihamzah.tenposlite.ui.theme.StatusInfoBg
import com.ihamzah.tenposlite.ui.theme.StatusWarning
import com.ihamzah.tenposlite.ui.theme.StatusWarningBg
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import com.ihamzah.tenposlite.util.Formatters
import com.ihamzah.tenposlite.viewmodel.ProfitLossMode
import com.ihamzah.tenposlite.viewmodel.ProfitLossReport
import java.util.Locale

@Composable
fun LabaRugiTabContent(
    report: ProfitLossReport,
    selectedMode: ProfitLossMode,
    onSelectMode: (ProfitLossMode) -> Unit,
    onExportCsv: () -> Unit,
    onPrintPdf: (includeZeroAccounts: Boolean) -> Unit
) {
    var showZeroAccounts by remember { mutableStateOf(false) }

    // Laba rugi hanya memuat Biaya Bahan (COGS) dan Operasional (OPEX);
    // akun neraca (Aset/Hutang/Modal) disaring keluar secara defensif.
    val displayedCogs = remember(report.cogsLines, showZeroAccounts) {
        val lines = report.cogsLines.filter { it.group == CoaGroups.COGS }
        if (showZeroAccounts) lines else lines.filter { it.amount > 0L }
    }
    val displayedOpex = remember(report.opexLines, showZeroAccounts) {
        val lines = report.opexLines.filter { it.group == CoaGroups.OPEX }
        if (showZeroAccounts) lines else lines.filter { it.amount > 0L }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Segmented Toggle: Mode Kas (COA) | HPP Produk (Akrual Sederhana)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceMuted,
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pnl_mode_toggle_container")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProfitLossMode.entries.forEach { mode ->
                        val active = selectedMode == mode
                        val tag = if (mode == ProfitLossMode.CASH_COA) {
                            "pnl_mode_cash_coa"
                        } else {
                            "pnl_mode_product_hpp"
                        }
                        Surface(
                            onClick = { onSelectMode(mode) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) ForestGreen else CardWhite,
                            border = BorderStroke(1.dp, if (active) ForestGreen else BorderHairline),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag(tag)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = if (active) "✓ ${mode.shortTitle}" else mode.shortTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) Color.White else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = mode.shortSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MintSoft else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            Text(
                text = "Aktif: ${report.mode.fullLabel}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // 1. PENDAPATAN
        SectionCard(modifier = Modifier.fillMaxWidth()) {
            PnlSectionHeader(number = "1", title = "PENDAPATAN")
            Spacer(Modifier.height(10.dp))
            PnlRow(
                code = "4-101",
                label = "Penjualan Kotor (${report.paidSaleCount} trx)",
                amount = report.grossSales
            )
            Spacer(Modifier.height(6.dp))
            PnlRow(
                code = null,
                label = "(Dikurangi) Total Diskon Penjualan",
                amount = -report.totalDiscounts,
                valueColor = if (report.totalDiscounts > 0L) StatusError else TextSecondary
            )
            Spacer(Modifier.height(6.dp))
            PnlRow(
                code = "4-102",
                label = "Pemasukan Lain-lain",
                amount = report.otherIncome
            )
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = BorderHairline)
            Spacer(Modifier.height(8.dp))
            PnlTotalRow(
                label = "Total Pendapatan Bersih",
                amount = report.netRevenue,
                valueColor = ForestGreen
            )
        }

        // 2. HARGA POKOK / BIAYA BAHAN (COGS)
        SectionCard(modifier = Modifier.fillMaxWidth()) {
            PnlSectionHeader(
                number = "2",
                title = if (report.mode == ProfitLossMode.CASH_COA) {
                    "BIAYA BAHAN / MODAL PRODUK"
                } else {
                    "MODAL PRODUK TERJUAL (HPP)"
                }
            )
            Spacer(Modifier.height(10.dp))

            if (report.mode == ProfitLossMode.CASH_COA) {
                if (displayedCogs.isEmpty()) {
                    Text(
                        if (showZeroAccounts) "Belum ada pos biaya bahan terdaftar."
                        else "Belum ada biaya bahan tercatat pada periode ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    displayedCogs.forEachIndexed { idx, line ->
                        PnlRow(
                            code = line.code,
                            label = line.name,
                            amount = line.amount,
                            valueColor = if (line.amount == 0L) TextSecondary else TextPrimary
                        )
                        if (idx != displayedCogs.lastIndex) Spacer(Modifier.height(6.dp))
                    }
                }
            } else {
                PnlRow(
                    code = "HPP",
                    label = "Estimasi HPP produk terjual (${report.paidSaleCount} trx)",
                    amount = report.productCogsTotal,
                    valueColor = if (report.productCogsTotal == 0L) TextSecondary else TextPrimary
                )
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = BorderHairline)
            Spacer(Modifier.height(8.dp))
            PnlTotalRow(
                label = "Total Biaya Bahan / Modal Produk",
                amount = report.totalCogs,
                valueColor = TextPrimary
            )

            // Informative non-double-counting comparison note
            Spacer(Modifier.height(8.dp))
            if (report.mode == ProfitLossMode.CASH_COA) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MintSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pnl_cogs_comparison_note")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(16.dp))
                        val noteText = if (report.productCostReference != null) {
                            "Pembanding: Estimasi HPP produk terjual ${Formatters.formatRupiah(report.productCostReference)} (tidak ikut dikurangkan)"
                        } else {
                            "Pembanding: Estimasi HPP produk terjual Rp0 — belum ada HPP produk tercatat (tidak ikut dikurangkan)"
                        }
                        Text(
                            noteText,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MintText
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StatusInfoBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pnl_cogs_comparison_note")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = StatusInfo, modifier = Modifier.size(16.dp))
                        Text(
                            "Belanja bahan baku ${Formatters.formatRupiah(report.coaCogsTotal)} dicatat sebagai pembelian stok (tidak mengurangi laba periode ini)",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = StatusInfo
                        )
                    }
                }
                if (report.hasIncompleteProductCost) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusWarningBg,
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pnl_missing_hpp_warning")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(16.dp))
                            Text(
                                "Beberapa produk belum ada HPP — estimasi laba mungkin lebih tinggi.",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // 3. LABA KOTOR + MARGIN
        val isGrossProfit = report.grossProfit >= 0L
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isGrossProfit) MintSoft else StatusErrorBg,
            border = BorderStroke(1.dp, if (isGrossProfit) ForestGreen.copy(alpha = 0.25f) else StatusError.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "LABA KOTOR",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isGrossProfit) MintText else StatusError
                    )
                    val marginLabel = report.grossMarginPercent?.let {
                        String.format(Locale.US, "Margin Kotor %.1f%%", it)
                    } ?: "Margin Kotor -"
                    Text(
                        marginLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = if (isGrossProfit) MintText.copy(alpha = 0.8f) else StatusError.copy(alpha = 0.85f)
                    )
                }
                Text(
                    Formatters.formatRupiah(report.grossProfit),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isGrossProfit) ForestGreen else StatusError
                )
            }
        }

        // 4. BEBAN OPERASIONAL (OPEX)
        SectionCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PnlSectionHeader(number = "3", title = "BIAYA OPERASIONAL", modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Pos biaya bernilai Rp0",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                SelectableChip(
                    label = "Tampilkan pos Rp0",
                    selected = showZeroAccounts,
                    onClick = { showZeroAccounts = !showZeroAccounts },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("toggle_zero_coa_switch")
                )
            }
            Spacer(Modifier.height(6.dp))
            if (displayedOpex.isEmpty()) {
                Text(
                    if (showZeroAccounts) "Belum ada pos biaya operasional terdaftar."
                    else "Belum ada biaya operasional tercatat pada periode ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                displayedOpex.forEachIndexed { idx, line ->
                    PnlRow(
                        code = line.code,
                        label = line.name,
                        amount = line.amount,
                        valueColor = if (line.amount == 0L) TextSecondary else TextPrimary
                    )
                    if (idx != displayedOpex.lastIndex) Spacer(Modifier.height(6.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = BorderHairline)
            Spacer(Modifier.height(8.dp))
            PnlTotalRow(
                label = "Total Biaya Operasional",
                amount = report.totalOpex,
                valueColor = TextPrimary
            )
        }

        // 5. LABA / RUGI BERSIH SEDERHANA
        val isNetProfit = report.netProfit >= 0L
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isNetProfit) ForestGreen else StatusErrorBg,
            border = if (isNetProfit) null else BorderStroke(1.5.dp, StatusError.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pnl_net_profit_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (isNetProfit) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                            contentDescription = null,
                            tint = if (isNetProfit) MintSoft else StatusError,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            if (isNetProfit) "LABA BERSIH SEDERHANA" else "RUGI BERSIH SEDERHANA",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isNetProfit) Color.White else StatusError
                        )
                    }
                }
                Text(
                    Formatters.formatRupiah(report.netProfit),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isNetProfit) Color.White else StatusError
                )
                HorizontalDivider(
                    color = if (isNetProfit) Color.White.copy(alpha = 0.18f) else StatusError.copy(alpha = 0.2f)
                )
                Text(
                    report.mode.footerNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isNetProfit) MintSoft else StatusError.copy(alpha = 0.85f)
                )
            }
        }

        // Dedicated CSV & PDF Export Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onExportCsv,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pnl_export_csv_button")
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ekspor CSV", maxLines = 1)
            }
            Button(
                onClick = { onPrintPdf(showZeroAccounts) },
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pnl_export_pdf_button")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cetak / PDF", maxLines = 1)
            }
        }
    }
}

@Composable
private fun PnlSectionHeader(
    number: String,
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MintSoft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                number,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ForestGreen
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = ForestGreen
        )
    }
}

@Composable
private fun PnlRow(
    code: String?,
    label: String,
    amount: Long,
    valueColor: Color = TextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!code.isNullOrBlank()) {
                Text(
                    code,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextSecondary
                )
            }
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        val formatted = if (amount < 0L) "-${Formatters.formatRupiah(-amount)}" else Formatters.formatRupiah(amount)
        Text(
            formatted,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun PnlTotalRow(
    label: String,
    amount: Long,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            Formatters.formatRupiah(amount),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            maxLines = 1
        )
    }
}
