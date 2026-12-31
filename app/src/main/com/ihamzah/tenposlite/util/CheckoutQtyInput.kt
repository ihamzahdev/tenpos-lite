package com.ihamzah.tenposlite.util

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Parser/validator qty checkout yang diketik langsung (mis. pesanan 500 pcs).
 *
 * Murni tanpa Android/Compose agar bisa diuji unit test. Aturan:
 * - kosong = belum selesai mengetik, bukan perintah menghapus item;
 * - nol = status tersendiri, penghapusan item butuh aksi jelas pengguna;
 * - satuan bulat (pcs/custom non-desimal) menolak desimal;
 * - satuan desimal menerima koma/titik dengan maks 3 angka di belakang koma
 *   (presisi qty keranjang memang dibulatkan ke 3 desimal);
 * - qty dibatasi agar subtotal tidak overflow Long.
 */
object CheckoutQtyInput {

    /** Batas qty per item; jauh di atas pesanan besar UMKM (500 pcs). */
    const val MAX_QTY: Double = 1_000_000.0

    /** Batas subtotal per item (Rp1 kuadriliun) agar total tidak overflow. */
    const val MAX_LINE_SUBTOTAL: Long = 1_000_000_000_000_000L

    /** Panjang teks maksimum di field; cukup untuk memicu pesan batas. */
    const val MAX_TEXT_LENGTH: Int = 15

    sealed interface Result {
        /** Field kosong: pengguna masih mengetik, qty lama dipertahankan. */
        data object Empty : Result

        /** Qty nol: item hanya dihapus lewat aksi "Hapus item" yang jelas. */
        data object Zero : Result

        data class Valid(val qty: Double) : Result

        /** Qty melebihi stok yang dilacak dan stok minus tidak diizinkan. */
        data class ExceedsStock(val qty: Double, val stock: Double, val unit: String) : Result {
            val message: String
                get() = "Stok tersisa ${Formatters.formatQty(stock)} $unit. " +
                    "Qty ${Formatters.formatQty(qty)} $unit melebihi stok."
        }

        data class Invalid(val message: String) : Result
    }

    /**
     * Saring ketikan field: hanya digit dan (untuk satuan desimal) satu
     * pemisah desimal. Huruf/tanda minus tidak pernah masuk field, jadi
     * qty negatif mustahil dari keyboard.
     */
    fun sanitize(input: String, allowsDecimal: Boolean): String {
        val builder = StringBuilder()
        var separatorSeen = false
        for (ch in input) {
            when {
                ch.isDigit() -> builder.append(ch)
                allowsDecimal && (ch == ',' || ch == '.') && !separatorSeen -> {
                    builder.append(',')
                    separatorSeen = true
                }
            }
            if (builder.length >= MAX_TEXT_LENGTH) break
        }
        return builder.toString()
    }

    /** Teks awal field dari qty keranjang, tanpa pemisah ribuan. */
    fun formatForInput(qty: Double, allowsDecimal: Boolean): String {
        if (!allowsDecimal || abs(qty - qty.roundToLong()) < 1e-9) {
            return qty.roundToLong().toString()
        }
        // formatQty memakai pemisah ribuan titik dan desimal koma (id-ID);
        // untuk input, ribuan dibuang dan koma desimal dipertahankan.
        return Formatters.formatQty(qty).replace(".", "")
    }

    fun parse(
        input: String,
        allowsDecimal: Boolean,
        unit: String,
        trackStock: Boolean,
        allowNegativeStock: Boolean,
        stock: Double,
        sellPrice: Long
    ): Result {
        val text = input.trim()
        if (text.isEmpty()) return Result.Empty

        if (text.any { it.isLetter() } || text.startsWith("-") || text.startsWith("+")) {
            return Result.Invalid("Qty hanya boleh berisi angka.")
        }

        val qty: Double = if (allowsDecimal) {
            val normalized = text.replace(',', '.')
            val parts = normalized.split('.')
            if (parts.size > 2 || parts.any { part -> part.any { !it.isDigit() } }) {
                return Result.Invalid("Qty tidak valid. Contoh: 0,5 atau 2,25.")
            }
            val fraction = parts.getOrNull(1).orEmpty()
            if (fraction.length > 3) {
                return Result.Invalid("Qty desimal maksimal 3 angka di belakang koma.")
            }
            if (parts[0].isEmpty() && fraction.isEmpty()) return Result.Empty
            normalized.toDoubleOrNull()
                ?: return Result.Invalid("Qty tidak valid. Contoh: 0,5 atau 2,25.")
        } else {
            if (text.contains(',') || text.contains('.')) {
                return Result.Invalid("Satuan $unit hanya bilangan bulat, tanpa desimal.")
            }
            if (text.any { !it.isDigit() }) {
                return Result.Invalid("Qty hanya boleh berisi angka.")
            }
            // toLongOrNull menolak angka raksasa di luar Long.
            val whole = text.toLongOrNull()
                ?: return Result.Invalid(tooLargeMessage(unit))
            whole.toDouble()
        }

        if (!qty.isFinite() || qty < 0.0) {
            return Result.Invalid("Qty hanya boleh berisi angka.")
        }
        if (qty == 0.0) return Result.Zero
        if (qty > MAX_QTY) return Result.Invalid(tooLargeMessage(unit))
        if (sellPrice > 0L && qty > MAX_LINE_SUBTOTAL.toDouble() / sellPrice.toDouble()) {
            return Result.Invalid(
                "Qty terlalu besar untuk harga produk ini. Maksimal subtotal " +
                    "${Formatters.formatRupiah(MAX_LINE_SUBTOTAL)} per item."
            )
        }
        if (trackStock && !allowNegativeStock && qty > stock + 1e-6) {
            return Result.ExceedsStock(qty = qty, stock = stock, unit = unit)
        }
        // Samakan presisi dengan keranjang (3 desimal).
        val rounded = Math.round(qty * 1000.0) / 1000.0
        if (rounded <= 0.0) return Result.Zero
        return Result.Valid(rounded)
    }

    private fun tooLargeMessage(unit: String): String =
        "Qty terlalu besar. Maksimal ${Formatters.formatQty(MAX_QTY)} $unit per item."

    /** Subtotal baris, sama dengan CartItem.subtotal. */
    fun lineSubtotal(sellPrice: Long, qty: Double): Long =
        Math.round(sellPrice * qty)
}
