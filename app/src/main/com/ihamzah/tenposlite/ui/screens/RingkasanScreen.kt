package com.ihamzah.tenposlite.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ihamzah.tenposlite.ui.components.AmountText
import com.ihamzah.tenposlite.ui.components.KpiCard
import com.ihamzah.tenposlite.ui.components.PinPromptDialog
import com.ihamzah.tenposlite.ui.components.SectionCard
import com.ihamzah.tenposlite.ui.components.SelectableChip
import com.ihamzah.tenposlite.ui.components.TenPosHeader
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CanvasBg
import com.ihamzah.tenposlite.ui.theme.ForestGreen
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
import com.ihamzah.tenposlite.util.PrintExportUtil
import com.ihamzah.tenposlite.viewmodel.ChartBarPoint
import com.ihamzah.tenposlite.viewmodel.DashboardMetrics
import com.ihamzah.tenposlite.viewmodel.PeriodFilter
import com.ihamzah.tenposlite.viewmodel.ProfitLossMode
import com.ihamzah.tenposlite.viewmodel.ProfitLossReport
import com.ihamzah.tenposlite.viewmodel.TenPosCoreData
import java.util.Calendar

@Composable
fun RingkasanScreen(
    data: TenPosCoreData,
    metrics: DashboardMetrics,
    profitLossReport: ProfitLossReport,
    profitLossMode: ProfitLossMode = ProfitLossMode.CASH_COA,
    periodFilter: PeriodFilter,
    isPinEnabled: Boolean,
    isPinUnlocked: Boolean,
    onSetPeriod: (PeriodFilter) -> Unit,
    onSetProfitLossMode: (ProfitLossMode) -> Unit = {},
    onSetCustomRange: (Long, Long) -> Unit,
    onVerifyPinAndUnlock: (String) -> Boolean,
    onLockSession: () -> Unit,
    onUpdateCashDiff: (Long) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onExportProfitLossCsv: (Uri) -> Unit
) {
    val context = LocalContext.current
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Ringkasan, 1 = Laba Rugi
    var showUnlockDialog by remember { mutableStateOf(false) }
    var showCashDiffDialog by remember { mutableStateOf(false) }

    val csvExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportCsv(uri)
    }
    val pnlCsvExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportProfitLossCsv(uri)
    }

    if (isPinEnabled && !isPinUnlocked) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CanvasBg)
        ) {
            TenPosHeader(title = "Ringkasan", subtitle = "Dilindungi PIN")
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                SectionCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(MintSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(30.dp))
                        }
                        Text("Dashboard Terkunci", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            "Masukkan PIN Anda untuk melihat ringkasan omzet, pengeluaran, dan laporan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { showUnlockDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("unlock_dashboard_button")
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Buka dengan PIN")
                        }
                    }
                }
            }
        }
        if (showUnlockDialog) {
            PinPromptDialog(
                onDismiss = { showUnlockDialog = false },
                onVerify = onVerifyPinAndUnlock,
                onUnlocked = { showUnlockDialog = false }
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
    ) {
        TenPosHeader(
            title = if (selectedSubTab == 0) "Ringkasan" else "Laba Rugi",
            subtitle = metrics.periodLabel,
            trailingAction = if (isPinEnabled) {
                {
                    IconButton(onClick = onLockSession) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Kunci Dashboard", tint = ForestGreen)
                    }
                }
            } else null
        )

        // Sub-Tab Switcher (Ringkasan | Laba Rugi)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceMuted,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Ringkasan" to "subtab_ringkasan", "Laba Rugi" to "subtab_laba_rugi").forEachIndexed { idx, (label, tag) ->
                    SelectableChip(
                        label = label,
                        selected = selectedSubTab == idx,
                        onClick = { selectedSubTab = idx },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag(tag)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Shared Period Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PeriodFilter.entries) { filter ->
                        val selected = periodFilter == filter
                        SelectableChip(
                            label = filter.label,
                            selected = selected,
                            onClick = {
                                if (filter == PeriodFilter.CUSTOM) {
                                    val cal = Calendar.getInstance()
                                    DatePickerDialog(
                                        context,
                                        { _, y1, m1, d1 ->
                                            val startCal = Calendar.getInstance().apply { set(y1, m1, d1, 0, 0, 0) }
                                            DatePickerDialog(
                                                context,
                                                { _, y2, m2, d2 ->
                                                    val endCal = Calendar.getInstance().apply { set(y2, m2, d2, 23, 59, 59) }
                                                    onSetCustomRange(startCal.timeInMillis, endCal.timeInMillis)
                                                },
                                                y1, m1, d1
                                            ).apply { setTitle("Pilih Tanggal Akhir") }.show()
                                        },
                                        cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
                                    ).apply { setTitle("Pilih Tanggal Mulai") }.show()
                                } else {
                                    onSetPeriod(filter)
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            if (selectedSubTab == 1) {
                item {
                    LabaRugiTabContent(
                        report = profitLossReport,
                        selectedMode = profitLossMode,
                        onSelectMode = onSetProfitLossMode,
                        onExportCsv = {
                            pnlCsvExporter.launch("tenpos-laba-rugi-${Formatters.formatFileDate()}.csv")
                        },
                        onPrintPdf = { includeZero ->
                            PrintExportUtil.printProfitLossPdf(
                                context = context,
                                settings = data.settings,
                                report = profitLossReport,
                                includeZeroAccounts = includeZero
                            )
                        }
                    )
                }
            } else {
            // Metrics Grid (2x3)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            label = "Omzet Penjualan",
                            value = Formatters.formatRupiah(metrics.revenue),
                            icon = Icons.Rounded.TrendingUp,
                            badgeText = "${metrics.txCount} transaksi",
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Pengeluaran Tercatat",
                            value = Formatters.formatRupiah(metrics.expenses),
                            valueColor = StatusError,
                            icon = Icons.Rounded.Assessment,
                            iconTint = StatusError,
                            badgeText = "${metrics.periodExpenses.size} nota",
                            badgeBg = StatusErrorBg,
                            badgeColor = StatusError,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            label = "Saldo Kas Tunai",
                            value = Formatters.formatRupiah(metrics.cashTunaiBalance),
                            icon = Icons.Rounded.Payments,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Selisih Kas",
                            value = Formatters.formatRupiah(metrics.cashDiff),
                            badgeText = "Ketuk untuk koreksi",
                            badgeBg = if (metrics.cashDiff == 0L) MintSoft else StatusWarningBg,
                            badgeColor = if (metrics.cashDiff == 0L) MintText else StatusWarning,
                            modifier = Modifier.weight(1f),
                            onClick = { showCashDiffDialog = true }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            label = "Jumlah Transaksi",
                            value = "${metrics.txCount}",
                            icon = Icons.Rounded.ReceiptLong,
                            badgeText = metrics.periodLabel,
                            badgeBg = StatusInfoBg,
                            badgeColor = StatusInfo,
                            modifier = Modifier.weight(0.85f)
                        )
                        val profitValue = when {
                            metrics.estimatedGrossProfit == null -> "Belum Lengkap"
                            else -> Formatters.formatRupiah(metrics.estimatedGrossProfit)
                        }
                        val profitBadge = when {
                            metrics.estimatedGrossProfit == null -> "Data belum lengkap"
                            metrics.hasIncompleteCostData -> "Estimasi • Sebagian HPP kosong"
                            else -> "Estimasi Laba Kotor"
                        }
                        KpiCard(
                            label = "Estimasi Laba Kotor",
                            value = profitValue,
                            badgeText = profitBadge,
                            badgeBg = if (metrics.hasIncompleteCostData || metrics.estimatedGrossProfit == null) StatusWarningBg else MintSoft,
                            badgeColor = if (metrics.hasIncompleteCostData || metrics.estimatedGrossProfit == null) StatusWarning else MintText,
                            modifier = Modifier.weight(1.35f)
                        )
                    }
                }
            }

            // Piutang DP belum lunas (semua waktu, akun 1-101)
            if (metrics.totalReceivable > 0L) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StatusWarningBg,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            StatusWarning.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_receivable_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Piutang Usaha (1-101)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                Text(
                                    "${metrics.receivableCount} transaksi DP belum lunas — rincian di menu Keuangan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                Formatters.formatRupiah(metrics.totalReceivable),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = StatusWarning
                            )
                        }
                    }
                }
            }

            // Sales vs Expenses Bar Chart
            item {
                SalesExpenseBarChartCard(metrics.chartBars)
            }

            // Export Actions (CSV UTF-8 & PDF)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            csvExporter.launch("tenpos-laporan-${Formatters.formatFileDate()}.csv")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_csv_button")
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ekspor CSV", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            PrintExportUtil.printPeriodReportPdf(
                                context = context,
                                settings = data.settings,
                                periodLabel = metrics.periodLabel,
                                totalRevenue = metrics.revenue,
                                totalExpenses = metrics.expenses,
                                cashBalance = metrics.cashTunaiBalance,
                                cashDiff = metrics.cashDiff,
                                txCount = metrics.txCount,
                                estimatedProfit = metrics.estimatedGrossProfit,
                                incompleteCost = metrics.hasIncompleteCostData,
                                topProducts = metrics.topProducts.map { "${it.name} (${it.unit})" to it.qtySold },
                                totalDiscount = metrics.totalDiscount
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ekspor PDF", maxLines = 1)
                    }
                }
            }

            // Top 5 Products
            item {
                SectionCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "5 Produk Terlaris (berdasarkan qty terjual)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        "Diurutkan dari qty terjual terbanyak pada periode ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    if (metrics.topProducts.isEmpty()) {
                        Text(
                            "Belum ada penjualan pada periode ${metrics.periodLabel}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        metrics.topProducts.forEachIndexed { idx, stat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MintSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = ForestGreen
                                        )
                                    }
                                    Column {
                                        Text(stat.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            "Terjual ${Formatters.formatQty(stat.qtySold)} ${stat.unit}",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = ForestGreen
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    AmountText(
                                        amount = stat.revenue,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        "nominal penjualan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            if (idx != metrics.topProducts.lastIndex) HorizontalDivider(color = BorderHairline)
                        }
                    }
                }
            }
            } // end else (selectedSubTab == 0)
        }
    }

    if (showCashDiffDialog) {
        var diffInput by remember { mutableStateOf(data.settings.cashReconciledDiff.toString()) }
        AlertDialog(
            onDismissRequest = { showCashDiffDialog = false },
            title = { Text("Catat Selisih Kas") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Masukkan selisih antara kas fisik di laci dan catatan kas (gunakan tanda minus '-' jika kurang).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = diffInput,
                        onValueChange = { if (it.isEmpty() || it == "-" || it.toLongOrNull() != null) diffInput = it },
                        label = { Text("Selisih Kas (Rp)") },
                        prefix = { Text("Rp") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateCashDiff(diffInput.toLongOrNull() ?: 0L)
                        showCashDiffDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    modifier = Modifier.height(48.dp)
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showCashDiffDialog = false }, modifier = Modifier.height(48.dp)) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SalesExpenseBarChartCard(bars: List<ChartBarPoint>) {
    val maxVal = bars.maxOfOrNull { maxOf(it.sales, it.expenses) }?.coerceAtLeast(1L) ?: 1L
    SectionCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Penjualan vs Pengeluaran", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(color = ForestGreen, label = "Jual")
                LegendDot(color = StatusError, label = "Keluar")
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEach { bar ->
                val saleFraction = (bar.sales.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val expFraction = (bar.expenses.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .fillMaxHeight(if (bar.sales == 0L) 0.03f else saleFraction.coerceAtLeast(0.06f))
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(if (bar.sales == 0L) SurfaceMuted else ForestGreen)
                        )
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .fillMaxHeight(if (bar.expenses == 0L) 0.03f else expFraction.coerceAtLeast(0.06f))
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(if (bar.expenses == 0L) SurfaceMuted else StatusError)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = bar.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
