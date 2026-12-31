package com.ihamzah.tenposlite.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.ihamzah.tenposlite.R
import com.ihamzah.tenposlite.data.CoaGroups
import com.ihamzah.tenposlite.data.ExpenseEntity
import com.ihamzah.tenposlite.data.PaymentMethods
import com.ihamzah.tenposlite.data.SaleEntity
import com.ihamzah.tenposlite.data.SaleItemEntity
import com.ihamzah.tenposlite.data.SalePaymentEntity
import com.ihamzah.tenposlite.data.SaleStatuses
import com.ihamzah.tenposlite.data.SaleWithItems
import com.ihamzah.tenposlite.data.StoreSettingsEntity
import com.ihamzah.tenposlite.viewmodel.ProfitLossMode
import com.ihamzah.tenposlite.viewmodel.ProfitLossReport
import java.io.FileOutputStream
import java.util.Locale

object PrintExportUtil {

    /**
     * Rincian pembayaran per metode (digabung per metode agar struk ringkas).
     * Bila baris pembayaran tidak tersedia (transaksi lama), pakai metode
     * ringkasan penjualan bila itu metode tunggal; split/DP tanpa rincian
     * mengembalikan daftar kosong dan pemanggil tetap menampilkan status,
     * sudah dibayar, dan sisa piutang dari data penjualan.
     */
    private fun paymentBreakdown(saleWithItems: SaleWithItems): List<Pair<String, Long>> {
        val sale = saleWithItems.sale
        if (saleWithItems.payments.isNotEmpty()) {
            return saleWithItems.payments
                .groupBy { it.method }
                .map { (method, rows) -> PaymentMethods.label(method) to rows.sumOf { it.amount } }
        }
        return if (sale.paymentMethod in PaymentMethods.ALL && sale.paidAmount > 0L) {
            listOf(PaymentMethods.label(sale.paymentMethod) to sale.paidAmount)
        } else {
            emptyList()
        }
    }

    /** True bila struk perlu rincian per metode + sudah dibayar/sisa. */
    private fun needsPaymentDetail(saleWithItems: SaleWithItems): Boolean {
        val sale = saleWithItems.sale
        return sale.status == SaleStatuses.PARTIAL ||
            sale.paymentMethod == PaymentMethods.SPLIT ||
            sale.paymentMethod == PaymentMethods.DP ||
            saleWithItems.payments.map { it.method }.distinct().size > 1
    }

    private fun sudahDibayar(saleWithItems: SaleWithItems): Long =
        if (saleWithItems.payments.isNotEmpty()) {
            saleWithItems.payments.sumOf { it.amount }
        } else {
            saleWithItems.sale.paidAmount
        }

    fun formatReceiptText(
        saleWithItems: SaleWithItems,
        settings: StoreSettingsEntity,
        isCopy: Boolean
    ): String {
        val sale = saleWithItems.sale
        val lineWidth = if (settings.paperWidthMm >= 80) 42 else 32
        val sep = "-".repeat(lineWidth)
        return buildString {
            appendLine(settings.storeName.uppercase())
            if (settings.storeAddress.isNotBlank()) appendLine(settings.storeAddress)
            if (settings.storePhone.isNotBlank()) appendLine("Telp: ${settings.storePhone}")
            if (isCopy) appendLine("*** SALINAN STRUK ***")
            if (sale.status == SaleStatuses.VOID) appendLine("*** TRANSAKSI DIBATALKAN ***")
            if (sale.status == SaleStatuses.PARTIAL) appendLine("*** DP / BELUM LUNAS ***")
            appendLine(sep)
            appendLine("No  : ${sale.invoiceNumber}")
            appendLine("Tgl : ${Formatters.formatDateTime(sale.createdAt)}")
            appendLine("Bayar: ${PaymentMethods.label(sale.paymentMethod)}")
            if (!sale.customerName.isNullOrBlank()) {
                val phoneSuffix = if (!sale.customerPhone.isNullOrBlank()) " (${ContactImportUtil.formatWaDisplay(sale.customerPhone)})" else ""
                appendLine("Plg : ${sale.customerName}$phoneSuffix")
            }
            appendLine(sep)
            for (item in saleWithItems.items) {
                appendLine(item.productNameSnapshot)
                val left = "${Formatters.formatQty(item.qty)} ${item.unitSnapshot} x ${Formatters.formatRupiah(item.unitPriceSnapshot, false)}"
                val right = Formatters.formatRupiah(item.subtotal)
                val spaces = (lineWidth - left.length - right.length).coerceAtLeast(1)
                appendLine(left + " ".repeat(spaces) + right)
            }
            appendLine(sep)
            if (sale.discountAmount > 0L) {
                appendLine(twoCol("Subtotal", Formatters.formatRupiah(sale.effectiveSubtotal), lineWidth))
                val discLabel = if (!sale.discountName.isNullOrBlank()) "Diskon (${sale.discountName})" else "Diskon"
                appendLine(twoCol(discLabel, "-${Formatters.formatRupiah(sale.discountAmount)}", lineWidth))
            }
            appendLine(twoCol("TOTAL", Formatters.formatRupiah(sale.totalAmount), lineWidth))
            if (needsPaymentDetail(saleWithItems)) {
                paymentBreakdown(saleWithItems).forEach { (label, amount) ->
                    appendLine(twoCol("Bayar $label", Formatters.formatRupiah(amount), lineWidth))
                }
                appendLine(twoCol("Sudah Dibayar", Formatters.formatRupiah(sudahDibayar(saleWithItems)), lineWidth))
                if (sale.status == SaleStatuses.PARTIAL) {
                    appendLine(twoCol("Sisa Piutang", Formatters.formatRupiah(sale.remainingAmount), lineWidth))
                }
                if (sale.changeAmount > 0L) {
                    appendLine(twoCol("Kembali", Formatters.formatRupiah(sale.changeAmount), lineWidth))
                }
            } else if (sale.paymentMethod == PaymentMethods.TUNAI) {
                appendLine(twoCol("Dibayar", Formatters.formatRupiah(sale.paidAmount), lineWidth))
                appendLine(twoCol("Kembali", Formatters.formatRupiah(sale.changeAmount), lineWidth))
            }
            if (!sale.voidReason.isNullOrBlank()) {
                appendLine(sep)
                appendLine("Alasan Pembatalan: ${sale.voidReason}")
            }
            appendLine(sep)
            if (settings.receiptFooter.isNotBlank()) appendLine(settings.receiptFooter)
            appendLine("TenPOS Lite")
        }
    }

    fun formatWhatsAppReceiptText(
        saleWithItems: SaleWithItems,
        settings: StoreSettingsEntity,
        isCopy: Boolean
    ): String {
        val sale = saleWithItems.sale
        return buildString {
            appendLine("*${settings.storeName.uppercase()}*")
            if (settings.storeAddress.isNotBlank()) appendLine(settings.storeAddress)
            if (settings.storePhone.isNotBlank()) appendLine("Telp: ${settings.storePhone}")
            if (isCopy) appendLine("_*** SALINAN STRUK ***_")
            if (sale.status == SaleStatuses.VOID) appendLine("_*** TRANSAKSI DIBATALKAN ***_")
            if (sale.status == SaleStatuses.PARTIAL) appendLine("_*** DP / BELUM LUNAS ***_")
            appendLine("--------------------------------")
            appendLine("No. Invoice : ${sale.invoiceNumber}")
            appendLine("Tanggal     : ${Formatters.formatDateTime(sale.createdAt)}")
            if (!sale.customerName.isNullOrBlank()) {
                appendLine("Pelanggan   : ${sale.customerName}")
            }
            appendLine("--------------------------------")
            for (item in saleWithItems.items) {
                appendLine(item.productNameSnapshot)
                appendLine("${Formatters.formatQty(item.qty)} ${item.unitSnapshot} x ${Formatters.formatRupiah(item.unitPriceSnapshot, false)} = ${Formatters.formatRupiah(item.subtotal)}")
            }
            appendLine("--------------------------------")
            if (sale.discountAmount > 0L) {
                appendLine("Subtotal    : ${Formatters.formatRupiah(sale.effectiveSubtotal)}")
                val discLabel = if (!sale.discountName.isNullOrBlank()) " (${sale.discountName})" else ""
                appendLine("Diskon$discLabel : -${Formatters.formatRupiah(sale.discountAmount)}")
            }
            appendLine("*TOTAL      : ${Formatters.formatRupiah(sale.totalAmount)}*")
            appendLine("Pembayaran  : ${PaymentMethods.label(sale.paymentMethod)}")
            appendLine("Status      : ${SaleStatuses.label(sale.status)}")
            if (needsPaymentDetail(saleWithItems)) {
                paymentBreakdown(saleWithItems).forEach { (label, amount) ->
                    appendLine("Bayar $label : ${Formatters.formatRupiah(amount)}")
                }
                appendLine("Sudah Dibayar : ${Formatters.formatRupiah(sudahDibayar(saleWithItems))}")
                if (sale.status == SaleStatuses.PARTIAL) {
                    appendLine("*Sisa Piutang : ${Formatters.formatRupiah(sale.remainingAmount)}*")
                }
                if (sale.changeAmount > 0L) {
                    appendLine("Kembalian   : ${Formatters.formatRupiah(sale.changeAmount)}")
                }
            } else if (sale.paymentMethod == PaymentMethods.TUNAI) {
                appendLine("Dibayar     : ${Formatters.formatRupiah(sale.paidAmount)}")
                appendLine("Kembalian   : ${Formatters.formatRupiah(sale.changeAmount)}")
            }
            if (!sale.voidReason.isNullOrBlank()) {
                appendLine("Alasan Pembatalan : ${sale.voidReason}")
            }
            appendLine("--------------------------------")
            if (settings.receiptFooter.isNotBlank()) appendLine(settings.receiptFooter)
            appendLine("TenPOS Lite")
        }.trim()
    }

    fun openWhatsAppReceipt(
        context: Context,
        phone: String,
        text: String,
        onError: (String) -> Unit
    ) {
        val normalized = ContactImportUtil.normalizeWaPhone(phone)
        if (normalized.length < 8) {
            onError("Nomor WhatsApp tidak valid.")
            return
        }
        val url = "https://wa.me/$normalized?text=${Uri.encode(text)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            onError("Tidak dapat membuka WhatsApp. Pastikan WhatsApp atau browser terpasang.")
        }
    }

    private fun twoCol(left: String, right: String, width: Int): String {
        val spaces = (width - left.length - right.length).coerceAtLeast(1)
        return left + " ".repeat(spaces) + right
    }

    fun shareReceiptText(context: Context, text: String, invoice: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Struk $invoice")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Struk"))
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun printTestReceipt(context: Context, settings: StoreSettingsEntity) {
        val now = System.currentTimeMillis()
        val dummySale = SaleEntity(
            id = 0,
            invoiceNumber = "TEST-${Formatters.formatFileDate(now).replace("-", "")}-001",
            totalAmount = 20_000L,
            paidAmount = 50_000L,
            changeAmount = 30_000L,
            paymentMethod = PaymentMethods.TUNAI,
            status = SaleStatuses.PAID,
            createdAt = now
        )
        val dummyItems = listOf(
            SaleItemEntity(0, 0, 1, "Kopi", "pcs", 8_000L, 3_500L, 1.0, 8_000L),
            SaleItemEntity(0, 0, 2, "Nasi", "pcs", 12_000L, 6_000L, 1.0, 12_000L)
        )
        printThermalReceipt(context, SaleWithItems(dummySale, dummyItems), settings, isCopy = true)
    }

    fun printThermalReceipt(
        context: Context,
        saleWithItems: SaleWithItems,
        settings: StoreSettingsEntity,
        isCopy: Boolean
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "TenPOS_Struk_${saleWithItems.sale.invoiceNumber}"
        val is80mm = settings.paperWidthMm >= 80
        val pageWidthPt = if (is80mm) 227 else 164
        val hasCustomLogo = settings.showLogoOnReceipt &&
            !settings.storeLogoPath.isNullOrBlank() &&
            java.io.File(settings.storeLogoPath).exists()
        val logoExtraPt = if (hasCustomLogo) 38 else 0
        val paymentDetailLines = if (needsPaymentDetail(saleWithItems)) {
            paymentBreakdown(saleWithItems).size + 2 +
                (if (saleWithItems.sale.status == SaleStatuses.PARTIAL) 1 else 0) +
                (if (saleWithItems.sale.changeAmount > 0L) 1 else 0)
        } else {
            0
        }
        val extraLinesPt = (if (saleWithItems.sale.discountAmount > 0L) 24 else 0) +
            (if (!saleWithItems.sale.customerName.isNullOrBlank()) 12 else 0) +
            (if (saleWithItems.sale.status == SaleStatuses.PARTIAL) 12 else 0) +
            paymentDetailLines * 11
        val estimatedHeightPt = (248 + logoExtraPt + extraLinesPt + saleWithItems.items.size * 34).coerceAtLeast(290)

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = PdfDocument()
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPt, estimatedHeightPt, 1).create()
                    val page = doc.startPage(pageInfo)
                    drawThermalReceipt(context, page.canvas, pageWidthPt.toFloat(), saleWithItems, settings, isCopy)
                    doc.finishPage(page)
                    FileOutputStream(destination.fileDescriptor).use { doc.writeTo(it) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }
        val mediaSize = if (is80mm) {
            PrintAttributes.MediaSize("THERMAL_80MM", "Thermal 80mm", 3150, 8000)
        } else {
            PrintAttributes.MediaSize("THERMAL_58MM", "Thermal 58mm", 2283, 8000)
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    private fun drawThermalReceipt(
        context: Context,
        canvas: Canvas,
        width: Float,
        saleWithItems: SaleWithItems,
        settings: StoreSettingsEntity,
        isCopy: Boolean
    ) {
        val sale = saleWithItems.sale
        val margin = 10f
        var y = 14f

        if (settings.showLogoOnReceipt && !settings.storeLogoPath.isNullOrBlank()) {
            try {
                val logoFile = java.io.File(settings.storeLogoPath)
                if (logoFile.exists()) {
                    val logoBmp = BitmapFactory.decodeFile(logoFile.absolutePath)
                    if (logoBmp != null) {
                        val size = 30f
                        val left = (width - size) / 2f
                        val rect = RectF(left, y, left + size, y + size)
                        canvas.drawBitmap(logoBmp, null, rect, null)
                        logoBmp.recycle()
                        y += size + 8f
                    }
                }
            } catch (_: Exception) {
                // Skip logo gracefully if decode fails
            }
        }

        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 9.5f
        }
        val regularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = 7.5f
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = 6.5f
        }
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 0.7f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(3f, 2f), 0f)
        }

        boldPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(settings.storeName.uppercase(), width / 2f, y, boldPaint)
        y += 11f
        smallPaint.textAlign = Paint.Align.CENTER
        if (settings.storeAddress.isNotBlank()) {
            canvas.drawText(settings.storeAddress.take(36), width / 2f, y, smallPaint)
            y += 9f
        }
        if (settings.storePhone.isNotBlank()) {
            canvas.drawText(settings.storePhone, width / 2f, y, smallPaint)
            y += 10f
        }
        if (isCopy) {
            boldPaint.textSize = 8f
            canvas.drawText("*** SALINAN ***", width / 2f, y, boldPaint)
            y += 10f
        }
        if (sale.status == SaleStatuses.VOID) {
            boldPaint.textSize = 8f
            canvas.drawText("*** DIBATALKAN ***", width / 2f, y, boldPaint)
            y += 10f
        }
        if (sale.status == SaleStatuses.PARTIAL) {
            boldPaint.textSize = 8f
            canvas.drawText("*** DP / BELUM LUNAS ***", width / 2f, y, boldPaint)
            y += 10f
        }

        canvas.drawLine(margin, y, width - margin, y, dashPaint)
        y += 11f

        regularPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("No: ${sale.invoiceNumber}", margin, y, regularPaint)
        y += 10f
        canvas.drawText("Tgl: ${Formatters.formatDateTime(sale.createdAt)}", margin, y, regularPaint)
        y += 10f
        canvas.drawText("Metode: ${PaymentMethods.label(sale.paymentMethod)}", margin, y, regularPaint)
        y += 8f
        if (!sale.customerName.isNullOrBlank()) {
            canvas.drawText("Plg: ${sale.customerName.take(26)}", margin, y + 2f, regularPaint)
            y += 10f
        }

        canvas.drawLine(margin, y, width - margin, y, dashPaint)
        y += 11f

        for (item in saleWithItems.items) {
            regularPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(item.productNameSnapshot.take(26), margin, y, regularPaint)
            y += 9f
            val qtyPrice = "${Formatters.formatQty(item.qty)} ${item.unitSnapshot} x ${Formatters.formatRupiah(item.unitPriceSnapshot, false)}"
            canvas.drawText(qtyPrice, margin, y, smallPaint)
            regularPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(Formatters.formatRupiah(item.subtotal), width - margin, y, regularPaint)
            y += 12f
        }

        canvas.drawLine(margin, y, width - margin, y, dashPaint)
        y += 12f

        if (sale.discountAmount > 0L) {
            regularPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Subtotal", margin, y, regularPaint)
            regularPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(Formatters.formatRupiah(sale.effectiveSubtotal), width - margin, y, regularPaint)
            y += 10f
            val discLabel = if (!sale.discountName.isNullOrBlank()) "Diskon (${sale.discountName.take(14)})" else "Diskon"
            regularPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(discLabel, margin, y, regularPaint)
            regularPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("-${Formatters.formatRupiah(sale.discountAmount)}", width - margin, y, regularPaint)
            y += 11f
        }

        boldPaint.textSize = 8.5f
        boldPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("TOTAL", margin, y, boldPaint)
        boldPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(Formatters.formatRupiah(sale.totalAmount), width - margin, y, boldPaint)
        y += 11f

        fun drawAmountRow(label: String, amount: Long, bold: Boolean = false) {
            val paint = if (bold) boldPaint else regularPaint
            if (bold) paint.textSize = 8.5f
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(label.take(24), margin, y, paint)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText(Formatters.formatRupiah(amount), width - margin, y, paint)
            y += 10f
        }
        if (needsPaymentDetail(saleWithItems)) {
            paymentBreakdown(saleWithItems).forEach { (label, amount) ->
                drawAmountRow("Bayar $label", amount)
            }
            drawAmountRow("Sudah Dibayar", sudahDibayar(saleWithItems))
            if (sale.status == SaleStatuses.PARTIAL) {
                drawAmountRow("Sisa Piutang", sale.remainingAmount, bold = true)
            }
            if (sale.changeAmount > 0L) {
                drawAmountRow("Kembali", sale.changeAmount)
            }
        } else if (sale.paymentMethod == PaymentMethods.TUNAI) {
            drawAmountRow("Dibayar", sale.paidAmount)
            drawAmountRow("Kembali", sale.changeAmount)
        }

        if (!sale.voidReason.isNullOrBlank()) {
            canvas.drawLine(margin, y, width - margin, y, dashPaint)
            y += 10f
            smallPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Alasan Pembatalan: ${sale.voidReason.take(24)}", margin, y, smallPaint)
            y += 10f
        }

        canvas.drawLine(margin, y, width - margin, y, dashPaint)
        y += 12f
        smallPaint.textAlign = Paint.Align.CENTER
        val footerMsg = settings.receiptFooter.ifBlank { "Terima kasih sudah berbelanja!" }
        canvas.drawText(footerMsg.take(36), width / 2f, y, smallPaint)
        y += 10f
        boldPaint.textSize = 6.5f
        boldPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("TenPOS Lite", width / 2f, y, boldPaint)
    }

    fun generateReportCsvUtf8(
        periodLabel: String,
        sales: List<SaleEntity>,
        expenses: List<ExpenseEntity>,
        totalRevenue: Long,
        totalExpenses: Long,
        estimatedProfit: Long?,
        incompleteCost: Boolean,
        // Rincian pembayaran per transaksi untuk split/DP; pemanggil lama
        // tanpa argumen ini tetap jalan (rincian memakai metode ringkasan).
        salePayments: List<SalePaymentEntity> = emptyList()
    ): ByteArray {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("LAPORAN TENPOS LITE - $periodLabel")
        sb.appendLine("Ringkasan,Nominal (Rp)")
        // Transaksi DP (PARTIAL) tetap penjualan: ikut hitungan & diskon.
        val totalDiscount = sales.filter { SaleStatuses.isSale(it.status) }.sumOf { it.discountAmount }
        sb.appendLine("Omzet Penjualan,$totalRevenue")
        sb.appendLine("Total Diskon Diberikan,$totalDiscount")
        sb.appendLine("Pengeluaran Tercatat,$totalExpenses")
        sb.appendLine("Jumlah Transaksi,${sales.count { SaleStatuses.isSale(it.status) }}")
        sb.appendLine("Jumlah Transaksi DP Belum Lunas,${sales.count { it.status == SaleStatuses.PARTIAL }}")
        sb.appendLine("Total Sisa Piutang DP,${sales.sumOf { it.remainingAmount }}")
        val profitText = when {
            estimatedProfit == null -> "Data belum lengkap"
            incompleteCost -> "$estimatedProfit (Estimasi - sebagian HPP kosong)"
            else -> "$estimatedProfit (Estimasi)"
        }
        sb.appendLine("Estimasi Laba Kotor,\"$profitText\"")
        sb.appendLine()
        sb.appendLine("PENJUALAN")
        sb.appendLine("Invoice,Tanggal,Pelanggan,No. WA,Metode,Status,Subtotal (Rp),Diskon (Rp),Nama Diskon,Total (Rp),Alasan Pembatalan,Sudah Dibayar (Rp),Sisa Piutang (Rp),Rincian Pembayaran")
        val paymentsBySale = salePayments.groupBy { it.saleId }
        sales.forEach { s ->
            val statusLabel = SaleStatuses.label(s.status)
            val rows = paymentsBySale[s.id].orEmpty()
            val sudahDibayarCsv = if (rows.isNotEmpty()) rows.sumOf { it.amount } else s.paidAmount
            val rincian = if (rows.isNotEmpty()) {
                rows.groupBy { it.method }
                    .map { (method, methodRows) ->
                        "${PaymentMethods.label(method)}: ${methodRows.sumOf { it.amount }}"
                    }
                    .joinToString("; ")
            } else {
                "${PaymentMethods.label(s.paymentMethod)}: ${s.paidAmount}"
            }
            sb.appendLine(
                "\"${s.invoiceNumber}\",\"${Formatters.formatDateTime(s.createdAt)}\"," +
                    "\"${(s.customerName ?: "").replace("\"", "'")}\",\"${s.customerPhone ?: ""}\"," +
                    "${PaymentMethods.label(s.paymentMethod)},$statusLabel,${s.effectiveSubtotal},${s.discountAmount}," +
                    "\"${(s.discountName ?: "").replace("\"", "'")}\",${s.totalAmount}," +
                    "\"${(s.voidReason ?: "").replace("\"", "'")}\"," +
                    "$sudahDibayarCsv,${s.remainingAmount},\"$rincian\""
            )
        }
        sb.appendLine()
        sb.appendLine("PENGELUARAN")
        sb.appendLine("Tanggal,Kategori,Kanal,Toko,Catatan,Nominal (Rp)")
        expenses.forEach { e ->
            sb.appendLine(
                "\"${Formatters.formatDateTime(e.createdAt)}\",\"${e.categoryNameSnapshot}\"," +
                    "${e.channel},\"${e.merchantName.replace("\"", "'")}\"," +
                    "\"${e.note.replace("\"", "'")}\",${e.amount}"
            )
        }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    fun printPeriodReportPdf(
        context: Context,
        settings: StoreSettingsEntity,
        periodLabel: String,
        totalRevenue: Long,
        totalExpenses: Long,
        cashBalance: Long,
        cashDiff: Long,
        txCount: Int,
        estimatedProfit: Long?,
        incompleteCost: Boolean,
        topProducts: List<Pair<String, Double>>,
        totalDiscount: Long = 0L
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "TenPOS_Laporan_${Formatters.formatFileDate()}"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = PdfDocument()
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                    val page = doc.startPage(pageInfo)
                    val c = page.canvas
                    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F4C3A")
                        textSize = 20f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 13f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#334155")
                        textSize = 11f
                    }
                    val linePaint = Paint().apply {
                        color = Color.parseColor("#E2E8F0")
                        strokeWidth = 1f
                    }
                    var y = 52f
                    c.drawText("Laporan Ringkasan TenPOS Lite", 44f, y, titlePaint)
                    y += 22f
                    c.drawText("${settings.storeName} • Periode: $periodLabel", 44f, y, bodyPaint)
                    y += 14f
                    c.drawText("Dicetak: ${Formatters.formatDateTime(System.currentTimeMillis())}", 44f, y, bodyPaint)
                    y += 18f
                    c.drawLine(44f, y, 551f, y, linePaint)
                    y += 26f

                    c.drawText("Ringkasan Keuangan", 44f, y, headingPaint)
                    y += 22f
                    val rows = listOf(
                        "Omzet Penjualan (Net)" to Formatters.formatRupiah(totalRevenue),
                        "Total Diskon Diberikan" to Formatters.formatRupiah(totalDiscount),
                        "Pengeluaran Tercatat" to Formatters.formatRupiah(totalExpenses),
                        "Saldo Kas Tunai" to Formatters.formatRupiah(cashBalance),
                        "Selisih Kas" to Formatters.formatRupiah(cashDiff),
                        "Jumlah Transaksi" to "$txCount transaksi",
                        "Estimasi Laba Kotor" to when {
                            estimatedProfit == null -> "Data belum lengkap"
                            incompleteCost -> "${Formatters.formatRupiah(estimatedProfit)} (Sebagian HPP kosong)"
                            else -> Formatters.formatRupiah(estimatedProfit)
                        }
                    )
                    rows.forEach { (k, v) ->
                        bodyPaint.textAlign = Paint.Align.LEFT
                        c.drawText(k, 44f, y, bodyPaint)
                        headingPaint.textAlign = Paint.Align.RIGHT
                        headingPaint.textSize = 11.5f
                        c.drawText(v, 551f, y, headingPaint)
                        headingPaint.textAlign = Paint.Align.LEFT
                        headingPaint.textSize = 13f
                        y += 20f
                    }

                    y += 16f
                    c.drawLine(44f, y, 551f, y, linePaint)
                    y += 26f
                    c.drawText("5 Produk Terlaris (berdasarkan qty terjual)", 44f, y, headingPaint)
                    y += 22f
                    if (topProducts.isEmpty()) {
                        c.drawText("Belum ada penjualan pada periode ini.", 44f, y, bodyPaint)
                    } else {
                        topProducts.forEachIndexed { idx, (name, qty) ->
                            c.drawText("${idx + 1}. $name", 44f, y, bodyPaint)
                            headingPaint.textAlign = Paint.Align.RIGHT
                            headingPaint.textSize = 11f
                            c.drawText(Formatters.formatQty(qty), 551f, y, headingPaint)
                            headingPaint.textAlign = Paint.Align.LEFT
                            headingPaint.textSize = 13f
                            y += 19f
                        }
                    }

                    c.drawText("TenPOS Lite", 44f, 800f, bodyPaint)
                    doc.finishPage(page)
                    FileOutputStream(destination.fileDescriptor).use { doc.writeTo(it) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun generateProfitLossCsvUtf8(report: ProfitLossReport): ByteArray {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("LAPORAN LABA RUGI SEDERHANA - ${report.periodLabel}")
        sb.appendLine("Mode Perhitungan: ${report.mode.fullLabel}")
        sb.appendLine("Kelompok,Kode Akun,Keterangan,Nominal (Rp)")
        sb.appendLine("PENDAPATAN,4-101,\"Penjualan Kotor (${report.paidSaleCount} transaksi)\",${report.grossSales}")
        sb.appendLine("PENDAPATAN,-,\"Diskon Penjualan\",-${report.totalDiscounts}")
        sb.appendLine("PENDAPATAN,4-102,\"Pemasukan Lain-lain\",${report.otherIncome}")
        sb.appendLine("TOTAL PENDAPATAN,,\"Total Pendapatan Bersih\",${report.netRevenue}")
        sb.appendLine()
        if (report.mode == ProfitLossMode.CASH_COA) {
            report.cogsLines.filter { it.group == CoaGroups.COGS }.forEach { line ->
                sb.appendLine("BIAYA BAHAN,${line.code},\"${line.name.replace("\"", "'")}\",${line.amount}")
            }
            sb.appendLine("TOTAL BIAYA BAHAN,,\"Total Biaya Bahan / Modal Produk (Mode Kas)\",${report.totalCogs}")
            val refAmount = report.productCostReference ?: 0L
            sb.appendLine("PEMBANDING,,\"Estimasi HPP produk terjual (tidak ikut dikurangkan)\",${refAmount}")
        } else {
            sb.appendLine("MODAL PRODUK,HPP,\"Estimasi HPP produk terjual (qty x HPP)\",${report.productCogsTotal}")
            sb.appendLine("TOTAL MODAL PRODUK,,\"Total Biaya Bahan / Modal Produk\",${report.totalCogs}")
            sb.appendLine("INFO BELANJA,,\"Belanja bahan baku (tidak mengurangi laba periode ini)\",${report.coaCogsTotal}")
            if (report.hasIncompleteProductCost) {
                sb.appendLine("PERINGATAN,,\"Beberapa produk belum ada HPP — estimasi laba mungkin lebih tinggi.\",")
            }
        }
        sb.appendLine()
        val marginText = report.grossMarginPercent?.let {
            String.format(Locale.US, "%.1f%%", it)
        } ?: "-"
        sb.appendLine("LABA KOTOR,,\"Laba Kotor (Margin $marginText)\",${report.grossProfit}")
        sb.appendLine()
        report.opexLines.filter { it.group == CoaGroups.OPEX }.forEach { line ->
            sb.appendLine("BIAYA OPERASIONAL,${line.code},\"${line.name.replace("\"", "'")}\",${line.amount}")
        }
        sb.appendLine("TOTAL BIAYA OPERASIONAL,,\"Total Biaya Operasional\",${report.totalOpex}")
        sb.appendLine()
        sb.appendLine("LABA/RUGI BERSIH,,\"Laba / Rugi Bersih Sederhana\",${report.netProfit}")
        sb.appendLine()
        sb.appendLine("Catatan,,\"${report.mode.footerNote}\",")
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    fun printProfitLossPdf(
        context: Context,
        settings: StoreSettingsEntity,
        report: ProfitLossReport,
        includeZeroAccounts: Boolean = false
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "TenPOS_LabaRugi_${Formatters.formatFileDate()}"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = PdfDocument()
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                    val page = doc.startPage(pageInfo)
                    val c = page.canvas

                    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F4C3A")
                        textSize = 18f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F4C3A")
                        textSize = 11.5f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#334155")
                        textSize = 10.5f
                    }
                    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 10.5f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#64748B")
                        textSize = 9f
                    }
                    val linePaint = Paint().apply {
                        color = Color.parseColor("#CBD5E1")
                        strokeWidth = 1f
                    }

                    var y = 46f
                    c.drawText("Laporan Laba Rugi Sederhana", 44f, y, titlePaint)
                    y += 18f
                    c.drawText("${settings.storeName} • Periode: ${report.periodLabel}", 44f, y, bodyPaint)
                    y += 14f
                    c.drawText("Mode Perhitungan: ${report.mode.fullLabel}", 44f, y, boldPaint)
                    y += 13f
                    c.drawText("Dicetak: ${Formatters.formatDateTime(System.currentTimeMillis())}", 44f, y, mutedPaint)
                    y += 12f
                    c.drawLine(44f, y, 551f, y, linePaint)
                    y += 20f

                    fun drawRow(label: String, value: String, paint: Paint = bodyPaint, valueColor: Int = paint.color) {
                        if (y > 775f) return
                        paint.textAlign = Paint.Align.LEFT
                        c.drawText(label, 48f, y, paint)
                        val oldColor = paint.color
                        paint.color = valueColor
                        paint.textAlign = Paint.Align.RIGHT
                        c.drawText(value, 547f, y, paint)
                        paint.color = oldColor
                        paint.textAlign = Paint.Align.LEFT
                        y += 16f
                    }

                    // 1. Pendapatan
                    c.drawText("1. PENDAPATAN", 44f, y, sectionPaint); y += 16f
                    drawRow("4-101  Penjualan Kotor (${report.paidSaleCount} trx)", Formatters.formatRupiah(report.grossSales))
                    drawRow("       Diskon Penjualan", "-${Formatters.formatRupiah(report.totalDiscounts)}", bodyPaint, Color.parseColor("#DC2626"))
                    drawRow("4-102  Pemasukan Lain-lain", Formatters.formatRupiah(report.otherIncome))
                    c.drawLine(48f, y - 6f, 547f, y - 6f, linePaint)
                    drawRow("Total Pendapatan Bersih", Formatters.formatRupiah(report.netRevenue), boldPaint, Color.parseColor("#0F4C3A"))
                    y += 8f

                    // 2. Biaya Bahan / Modal Produk
                    val cogsTitle = if (report.mode == ProfitLossMode.CASH_COA) {
                        "2. BIAYA BAHAN / MODAL PRODUK"
                    } else {
                        "2. MODAL PRODUK TERJUAL (HPP)"
                    }
                    c.drawText(cogsTitle, 44f, y, sectionPaint); y += 16f
                    if (report.mode == ProfitLossMode.CASH_COA) {
                        val cogsOnly = report.cogsLines.filter { it.group == CoaGroups.COGS }
                        val shownCogs = if (includeZeroAccounts) cogsOnly else cogsOnly.filter { it.amount > 0L }
                        if (shownCogs.isEmpty()) {
                            drawRow("Belum ada biaya bahan tercatat", "Rp0", mutedPaint)
                        } else {
                            shownCogs.forEach { drawRow("${it.code}  ${it.name}", Formatters.formatRupiah(it.amount)) }
                        }
                        c.drawLine(48f, y - 6f, 547f, y - 6f, linePaint)
                        drawRow("Total Biaya Bahan / Modal Produk", Formatters.formatRupiah(report.totalCogs), boldPaint)
                        val refVal = Formatters.formatRupiah(report.productCostReference ?: 0L)
                        drawRow("Pembanding: Est. HPP produk terjual (tidak dikurangkan)", refVal, mutedPaint)
                    } else {
                        drawRow("HPP    Estimasi HPP produk terjual (${report.paidSaleCount} trx)", Formatters.formatRupiah(report.productCogsTotal))
                        c.drawLine(48f, y - 6f, 547f, y - 6f, linePaint)
                        drawRow("Total Biaya Bahan / Modal Produk", Formatters.formatRupiah(report.totalCogs), boldPaint)
                        drawRow("Info: Belanja bahan (tidak mengurangi laba)", Formatters.formatRupiah(report.coaCogsTotal), mutedPaint)
                        if (report.hasIncompleteProductCost) {
                            drawRow("Catatan: Beberapa produk belum ada HPP", "", mutedPaint, Color.parseColor("#B45309"))
                        }
                    }
                    y += 6f

                    // 3. Laba Kotor
                    val marginStr = report.grossMarginPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "-"
                    val gpColor = if (report.grossProfit >= 0L) Color.parseColor("#0F4C3A") else Color.parseColor("#DC2626")
                    val gpBox = Paint().apply { color = Color.parseColor("#E6F4EF") }
                    c.drawRoundRect(RectF(44f, y - 12f, 551f, y + 12f), 6f, 6f, gpBox)
                    y += 4f
                    drawRow("LABA KOTOR (Margin $marginStr)", Formatters.formatRupiah(report.grossProfit), boldPaint, gpColor)
                    y += 10f

                    // 4. Biaya Operasional
                    c.drawText("3. BIAYA OPERASIONAL", 44f, y, sectionPaint); y += 16f
                    val opexOnly = report.opexLines.filter { it.group == CoaGroups.OPEX }
                    val shownOpex = if (includeZeroAccounts) opexOnly else opexOnly.filter { it.amount > 0L }
                    if (shownOpex.isEmpty()) {
                        drawRow("Belum ada biaya operasional tercatat", "Rp0", mutedPaint)
                    } else {
                        shownOpex.forEach { drawRow("${it.code}  ${it.name}", Formatters.formatRupiah(it.amount)) }
                    }
                    c.drawLine(48f, y - 6f, 547f, y - 6f, linePaint)
                    drawRow("Total Biaya Operasional", Formatters.formatRupiah(report.totalOpex), boldPaint)
                    y += 12f

                    // 5. Net Profit / Loss
                    val isProfit = report.netProfit >= 0L
                    val netBg = Paint().apply {
                        color = Color.parseColor(if (isProfit) "#0F4C3A" else "#FEF2F2")
                    }
                    val netLabelColor = if (isProfit) Color.WHITE else Color.parseColor("#B91C1C")
                    c.drawRoundRect(RectF(44f, y - 14f, 551f, y + 20f), 8f, 8f, netBg)
                    val netTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = netLabelColor
                        textSize = 13f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    netTitlePaint.textAlign = Paint.Align.LEFT
                    c.drawText(
                        if (isProfit) "LABA BERSIH SEDERHANA" else "RUGI BERSIH SEDERHANA",
                        56f, y + 7f, netTitlePaint
                    )
                    netTitlePaint.textAlign = Paint.Align.RIGHT
                    c.drawText(Formatters.formatRupiah(report.netProfit), 539f, y + 7f, netTitlePaint)

                    c.drawText(report.mode.footerNote, 44f, 796f, mutedPaint)
                    c.drawText("TenPOS Lite", 44f, 812f, mutedPaint)
                    doc.finishPage(page)
                    FileOutputStream(destination.fileDescriptor).use { doc.writeTo(it) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
