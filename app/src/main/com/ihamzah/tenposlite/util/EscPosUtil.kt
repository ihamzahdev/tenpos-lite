package com.ihamzah.tenposlite.util

import com.ihamzah.tenposlite.data.PaymentMethods
import com.ihamzah.tenposlite.data.SaleEntity
import com.ihamzah.tenposlite.data.SaleItemEntity
import com.ihamzah.tenposlite.data.SaleStatuses
import com.ihamzah.tenposlite.data.SaleWithItems
import com.ihamzah.tenposlite.data.StoreSettingsEntity
import java.io.ByteArrayOutputStream
import java.text.Normalizer

/**
 * Pure ESC/POS byte buffer generator for 58mm (32 chars/line) and 80mm (48 chars/line) thermal printers.
 */
object EscPosUtil {
    private val CMD_INIT = byteArrayOf(0x1B, 0x40)
    private val CMD_ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00)
    private val CMD_ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01)
    private val CMD_BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01)
    private val CMD_BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00)
    private val CMD_DOUBLE_HEIGHT_ON = byteArrayOf(0x1D, 0x21, 0x01)
    private val CMD_NORMAL_SIZE = byteArrayOf(0x1D, 0x21, 0x00)
    private val CMD_FEED_LINES = byteArrayOf(0x0A, 0x0A, 0x0A, 0x0A)
    private val CMD_PARTIAL_CUT = byteArrayOf(0x1D, 0x56, 0x01)

    fun buildReceiptBuffer(
        saleWithItems: SaleWithItems,
        settings: StoreSettingsEntity,
        isCopy: Boolean,
        includeCut: Boolean = false
    ): ByteArray {
        val sale = saleWithItems.sale
        val width = if (settings.paperWidthMm >= 80) 48 else 32
        val sep = "-".repeat(width)
        val out = ByteArrayOutputStream()

        fun writeRaw(bytes: ByteArray) = out.write(bytes)
        fun writeLine(text: String = "") {
            val ascii = sanitizeAscii(text)
            out.write(ascii.toByteArray(Charsets.US_ASCII))
            out.write(0x0A)
        }

        // 1. Initialize printer
        writeRaw(CMD_INIT)

        // 2. Centered Header: Nama Usaha, Alamat, No. HP
        writeRaw(CMD_ALIGN_CENTER)
        writeRaw(CMD_BOLD_ON)
        writeRaw(CMD_DOUBLE_HEIGHT_ON)
        writeLine(settings.storeName.uppercase().take(width))
        writeRaw(CMD_NORMAL_SIZE)
        writeRaw(CMD_BOLD_OFF)

        if (settings.storeAddress.isNotBlank()) {
            wrapText(settings.storeAddress, width).forEach { writeLine(it) }
        }
        if (settings.storePhone.isNotBlank()) {
            writeLine("HP: ${settings.storePhone}")
        }
        if (isCopy) {
            writeRaw(CMD_BOLD_ON)
            writeLine("*** SALINAN ***")
            writeRaw(CMD_BOLD_OFF)
        }
        if (sale.status == SaleStatuses.VOID) {
            writeRaw(CMD_BOLD_ON)
            writeLine("*** TRANSAKSI DIBATALKAN ***")
            writeRaw(CMD_BOLD_OFF)
        }
        if (sale.status == SaleStatuses.PARTIAL) {
            writeRaw(CMD_BOLD_ON)
            writeLine("*** DP / BELUM LUNAS ***")
            writeRaw(CMD_BOLD_OFF)
        }

        // 3. Transaction Metadata
        writeRaw(CMD_ALIGN_LEFT)
        writeLine(sep)
        writeLine("No   : ${sale.invoiceNumber}")
        writeLine("Tgl  : ${Formatters.formatDateTime(sale.createdAt)}")
        if (!sale.customerName.isNullOrBlank()) {
            writeLine("Plg  : ${sale.customerName.take(width - 7)}")
        }
        writeLine("Bayar: ${PaymentMethods.label(sale.paymentMethod)}")
        writeLine(sep)

        // 4. Itemized Rows
        for (item in saleWithItems.items) {
            writeLine(item.productNameSnapshot.take(width))
            val left = "${Formatters.formatQty(item.qty)} ${item.unitSnapshot} x ${Formatters.formatRupiah(item.unitPriceSnapshot, false)}"
            val right = Formatters.formatRupiah(item.subtotal)
            writeLine(twoColumns(left, right, width))
        }
        writeLine(sep)

        // 5. Subtotal, Diskon, Total (bold), Paid, Change
        if (sale.discountAmount > 0L) {
            writeLine(twoColumns("Subtotal", Formatters.formatRupiah(sale.effectiveSubtotal), width))
            val discLabel = if (!sale.discountName.isNullOrBlank()) {
                "Diskon (${sale.discountName})"
            } else {
                "Diskon"
            }
            writeLine(twoColumns(discLabel.take(width - 14), "-${Formatters.formatRupiah(sale.discountAmount)}", width))
        }

        writeRaw(CMD_BOLD_ON)
        writeLine(twoColumns("TOTAL", Formatters.formatRupiah(sale.totalAmount), width))
        writeRaw(CMD_BOLD_OFF)

        val needsPaymentDetail = sale.status == SaleStatuses.PARTIAL ||
            sale.paymentMethod == PaymentMethods.SPLIT ||
            sale.paymentMethod == PaymentMethods.DP ||
            saleWithItems.payments.map { it.method }.distinct().size > 1
        if (needsPaymentDetail) {
            // Rincian per metode digabung agar struk 58/80mm tetap ringkas.
            val breakdown = if (saleWithItems.payments.isNotEmpty()) {
                saleWithItems.payments
                    .groupBy { it.method }
                    .map { (method, rows) -> PaymentMethods.label(method) to rows.sumOf { it.amount } }
            } else if (sale.paymentMethod in PaymentMethods.ALL && sale.paidAmount > 0L) {
                listOf(PaymentMethods.label(sale.paymentMethod) to sale.paidAmount)
            } else {
                emptyList()
            }
            breakdown.forEach { (label, amount) ->
                writeLine(twoColumns("Bayar $label", Formatters.formatRupiah(amount), width))
            }
            val sudahDibayar = if (saleWithItems.payments.isNotEmpty()) {
                saleWithItems.payments.sumOf { it.amount }
            } else {
                sale.paidAmount
            }
            writeLine(twoColumns("Sudah Dibayar", Formatters.formatRupiah(sudahDibayar), width))
            if (sale.status == SaleStatuses.PARTIAL) {
                writeRaw(CMD_BOLD_ON)
                writeLine(twoColumns("Sisa Piutang", Formatters.formatRupiah(sale.remainingAmount), width))
                writeRaw(CMD_BOLD_OFF)
            }
            if (sale.changeAmount > 0L) {
                writeLine(twoColumns("Kembalian", Formatters.formatRupiah(sale.changeAmount), width))
            }
        } else if (sale.paymentMethod == PaymentMethods.TUNAI) {
            writeLine(twoColumns("Dibayar", Formatters.formatRupiah(sale.paidAmount), width))
            writeLine(twoColumns("Kembalian", Formatters.formatRupiah(sale.changeAmount), width))
        }

        if (!sale.voidReason.isNullOrBlank()) {
            writeLine(sep)
            wrapText("Alasan Pembatalan: ${sale.voidReason}", width).forEach { writeLine(it) }
        }

        // 6. Store Footer + Plain Text Watermark (no logo/icon)
        writeLine(sep)
        writeRaw(CMD_ALIGN_CENTER)
        val footer = settings.receiptFooter.ifBlank { "Terima kasih sudah berbelanja!" }
        wrapText(footer, width).forEach { writeLine(it) }
        writeLine()
        writeLine("TenPOS Lite")

        // 7. Feed lines (& optional cut)
        writeRaw(CMD_FEED_LINES)
        if (includeCut) writeRaw(CMD_PARTIAL_CUT)

        return out.toByteArray()
    }

    fun buildTestReceiptBuffer(settings: StoreSettingsEntity): ByteArray {
        val now = System.currentTimeMillis()
        val dummySale = SaleEntity(
            id = 0,
            invoiceNumber = "TEST-${Formatters.formatFileDate(now).replace("-", "")}-001",
            totalAmount = 18_000L,
            paidAmount = 20_000L,
            changeAmount = 2_000L,
            paymentMethod = PaymentMethods.TUNAI,
            status = SaleStatuses.PAID,
            createdAt = now,
            subtotalAmount = 20_000L,
            discountName = "Tes Promo",
            discountType = "FIXED",
            discountValue = 2_000L,
            discountAmount = 2_000L,
            customerName = "Pelanggan Tes"
        )
        val dummyItems = listOf(
            SaleItemEntity(0, 0, 1, "Kopi Susu", "pcs", 8_000L, 3_500L, 1.0, 8_000L),
            SaleItemEntity(0, 0, 2, "Nasi Goreng", "pcs", 12_000L, 6_000L, 1.0, 12_000L)
        )
        return buildReceiptBuffer(SaleWithItems(dummySale, dummyItems), settings, isCopy = true)
    }

    private fun twoColumns(left: String, right: String, width: Int): String {
        val maxLeft = (width - right.length - 1).coerceAtLeast(1)
        val cleanLeft = if (left.length > maxLeft) left.take(maxLeft) else left
        val spaces = (width - cleanLeft.length - right.length).coerceAtLeast(1)
        return cleanLeft + " ".repeat(spaces) + right
    }

    private fun wrapText(text: String, width: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            if (current.isEmpty()) {
                current.append(word.take(width))
            } else if (current.length + 1 + word.length <= width) {
                current.append(' ').append(word)
            } else {
                lines.add(current.toString())
                current = StringBuilder(word.take(width))
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun sanitizeAscii(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return normalized.map { ch ->
            when {
                ch.code in 0x20..0x7E -> ch
                ch == '\u2022' || ch == '\u00B7' -> '-'
                else -> ' '
            }
        }.joinToString("")
    }
}
