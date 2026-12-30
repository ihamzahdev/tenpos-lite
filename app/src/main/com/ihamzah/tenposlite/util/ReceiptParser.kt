package com.ihamzah.tenposlite.util

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.ihamzah.tenposlite.data.ExpenseItem
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

data class AmountCandidate(
    val amount: Long,
    val label: String,
    val lineText: String,
    val priority: Int
)

data class ParsedReceiptResult(
    val rawText: String,
    val merchantName: String,
    val suggestedCategoryName: String?,
    val candidates: List<AmountCandidate>,
    val primaryAmount: Long?,
    val items: List<ExpenseItem> = emptyList(),
    val totalNota: Long? = primaryAmount
)

object ReceiptParser {
    private val highPriorityPatterns = listOf(
        "GRAND TOTAL" to 100,
        "TOTAL BELANJA" to 95,
        "TOTAL BAYAR" to 92,
        "TOTAL PEMBAYARAN" to 90,
        "JUMLAH BAYAR" to 88,
        "TOTAL TAGIHAN" to 87,
        "TAGIHAN" to 84,
        "TOTAL" to 80,
        "JUMLAH" to 72
    )

    private val excludeKeywords = listOf(
        "SUBTOTAL", "SUB TOTAL", "DISKON", "DISCOUNT", "HEMAT",
        "KEMBALI", "KEMBALIAN", "CHANGE", "TUNAI", "CASH", "BAYAR CASH",
        "PPN", "PAJAK", "TAX", "POIN", "POINT", "TELP", "HP ", "NPWP", "NO.", "ID ",
        "BRG QTY", "@HARGA", "HARGA TOTAL"
    )

    private val itemSkipKeywords = listOf(
        "SUBTOTAL", "SUB TOTAL", "TOTAL", "GRAND TOTAL", "JUMLAH", "TOT.",
        "TUNAI", "CASH", "BAYAR", "DEBIT", "KREDIT", "CREDIT", "CARD", "EDC",
        "QRIS", "TRANSFER", "BCA", "BRI", "MANDIRI", "BNI", "OVO", "GOPAY", "DANA", "SHOPEE",
        "KEMBALI", "KEMBALIAN", "CHANGE", "VOUCHER", "PROMO",
        "PPN", "PAJAK", "TAX", "DPP", "DISKON", "DISCOUNT", "DISC", "POTONGAN", "HEMAT", "BIAYA LAYANAN",
        "KASIR", "OPERATOR", "ADMIN", "PELANGGAN", "MEMBER", "POIN", "POINT", "CUST",
        "TANGGAL", "TGL", "WAKTU", "JAM", "TIME", "DATE",
        "TELP", "TLP", "PHONE", "HP:", "HP ", "WA:", "WA ", "FAX", "EMAIL", "HTTP", "WWW.", "IG:", "IG ",
        "ALAMAT", "JL.", "JL ", "JALAN", "KOTA", "KAB.", "KEC.", "NPWP", "PKP",
        "STRUK", "NOTA", "INVOICE", "INV.", "INV:", "INV ", "RECEIPT", "FAKTUR",
        "NO.", "NO:", "REF", "TRACE", "APPR", "ORDER", "ID:", "KODE:", "TRX",
        "TERIMA KASIH", "TERIMAKASIH", "THANK YOU", "THANKS", "SELAMAT", "KUNJUNGAN",
        "BARANG YANG", "MAAF", "LAYANAN KONSUMEN", "POWERED BY",
        "@HARGA", "BRG QTY", "NAMA BARANG", "NAMA ITEM", "QTY HARGA", "DESKRIPSI QTY"
    )

    private val tableHeaderRegex = Regex(
        """^(?:no\.?\s+)?(?:brg|barang|item|produk|deskripsi|nama)\b.*\b(?:qty|jml|jumlah|harga|@harga|total|sub\s*total)\b""",
        RegexOption.IGNORE_CASE
    )

    private val amountTokenPattern = """(?:RP\.?\s*)?[\dOoIl]{1,3}(?:[.,][\dOoIl]{3})+(?:[.,][\dOoIl]{2}|,-)?|(?:RP\.?\s*)?[\dOoIl]{3,9}(?:[.,][\dOoIl]{2}|,-)?"""
    private val amountRegex = Regex(amountTokenPattern, RegexOption.IGNORE_CASE)

    private val unitPattern = """(?:pcs|pc|pck|pack|pak|bh|btl|bks|bungkus|kg|gr|g|ons|ltr|liter|l|ml|dus|box|ctn|karton|botol|sach|sachet|roll|rol|lusin|lsn|ikat|set|unit|lembar|lbr)"""
    private val priceTokenPattern = """(?:rp\.?\s*)?[\dOoIl]{1,3}(?:[.,][\dOoIl]{3})+(?:[.,][\dOoIl]{2}|,-)?|(?:rp\.?\s*)?[\dOoIl]{2,9}(?:[.,][\dOoIl]{2}|,-)?"""

    // Pola A (baris kedua dari format 2-baris Toko/Bakery/Grosir/Risol Super):
    // Mendukung awalan "Rp" opsional di depan harga satuan maupun subtotal, spasi, dan diskon "-0 %".
    // Contoh:
    // - "6x Rp 2.000,00   Rp 12.000,00"
    // - "2x Rp 3.500,00   Rp 7.000,00"
    // - "2 x 9.000 -0 % 18.000"
    // - "2 @ 9.000 18.000"
    private val multiLineRpDetailRegex = Regex(
        """^\s*(\d+(?:[.,]\d+)?)\s*$unitPattern?\s*[xX×*@]\s*(?:Rp\.?\s*)?([\dOoIl.,]+?)(?:\s+-\d+\s*%)?(?:\s+(?:Rp\.?\s*)?([\dOoIl.,]+))?\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val multiLineDetailRegex = multiLineRpDetailRegex

    // Pola B1 (1 baris lengkap dengan x/@/*):
    // Contoh: "Indomie Goreng 5x 3.000 15.000", "Aqua 600ml 2 x 4.000 8.000"
    private val singleLineFullSymbolRegex = Regex(
        """^(.+?)\s+(\d+(?:[.,]\d{1,3})?)\s*$unitPattern?\s*[xX×*@]\s*($priceTokenPattern)(?:\s+($priceTokenPattern))?$""",
        RegexOption.IGNORE_CASE
    )

    // Pola B2 (1 baris lengkap tanpa x/@, format Minimarket/Indomaret/Alfamart):
    // Contoh: "Minyak Goreng 2L   1   34.000   34.000"
    private val singleLineFullSpaceRegex = Regex(
        """^(.+?)\s+(\d+(?:[.,]\d{1,3})?)\s+($priceTokenPattern)\s+($priceTokenPattern)$""",
        RegexOption.IGNORE_CASE
    )

    // Pola D (Qty di awal baris):
    // Contoh: "2 Kopi Susu Gula Aren 36.000", "3x Teh Tarik 45.000"
    private val leadingQtyItemRegex = Regex(
        """^(\d{1,3}(?:[.,]\d{1,2})?)\s*[xX×*]?\s*(?:$unitPattern\s+)?([A-Za-z].+?)\s+($priceTokenPattern)$""",
        RegexOption.IGNORE_CASE
    )

    // Pola C (1 baris sederhana: Nama + Total saja):
    // Contoh: "Gula Pasir 1kg        17.500", "Plastik Kresek         2.000"
    private val nameSubtotalRegex = Regex(
        """^(.+?)\s+($priceTokenPattern)$""",
        RegexOption.IGNORE_CASE
    )

    private val percentDiscountRegex = Regex("""[-+]?\s*\d+(?:[.,]\d+)?\s*%""")
    private val namedDiscountTokenRegex = Regex("""\b(?:disc|diskon|pot)\.?\s*[-+]?\s*[\d.,]+\s*%?""", RegexOption.IGNORE_CASE)
    private val dateRegex = Regex("""\b\d{1,2}[/\-.]\d{1,2}[/\-.]\d{2,4}\b""")
    private val timeRegex = Regex("""\b\d{1,2}:\d{2}(?::\d{2})?\b""")
    private val separatorRegex = Regex("""^[\-=*_~.:\s/\\|+]+$""")
    private val phoneRegex = Regex("""(?:\+?62|08)\d{7,12}""")
    private val longDigitsRegex = Regex("""\b\d{9,}\b""")
    private val numberedPrefixRegex = Regex("""^\d{1,2}[\.)]\s+""")

    suspend fun recognizeTextFromFile(imagePath: String): Result<String> {
        return try {
            val bitmap = BitmapFactory.decodeFile(imagePath)
                ?: return Result.failure(IllegalStateException("Gagal membaca gambar nota yang sudah diluruskan."))
            val image = InputImage.fromBitmap(bitmap, 0)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val text = suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        cont.resume(Result.success(visionText.text))
                    }
                    .addOnFailureListener { e ->
                        cont.resume(Result.failure(e))
                    }
                cont.invokeOnCancellation {
                    try {
                        recognizer.close()
                    } catch (_: Exception) {
                    }
                }
            }
            bitmap.recycle()
            text
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recognizeTextOnDevice(context: Context, imageUri: Uri): Result<String> {
        return try {
            val image = InputImage.fromFilePath(context, imageUri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val text = suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        cont.resume(Result.success(visionText.text))
                    }
                    .addOnFailureListener { e ->
                        cont.resume(Result.failure(e))
                    }
                cont.invokeOnCancellation {
                    try {
                        recognizer.close()
                    } catch (_: Exception) {
                    }
                }
            }
            text
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Helper normalisasi nominal Rupiah tahan salah baca OCR:
     * - Mengubah `O`/`o` -> `0` dan `l`/`I` -> `1`
     * - Menghapus prefix `Rp`/`IDR`, spasi, titik/koma ribuan
     * - Mengabaikan akhiran `,-`, `.00`, atau `,00`
     * - Menolak persentase (`%`), nomor telepon (`08...`, >= 9 digit murni), dan nilai tidak wajar
     */
    fun parseRupiah(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.contains('%')) return null
        if (dateRegex.containsMatchIn(trimmed) || timeRegex.containsMatchIn(trimmed)) return null

        // Normalisasi spasi setelah titik/koma pada angka (mis. "Rp 2. 000, 00" -> "2.000,00")
        var token = trimmed
            .replace(Regex("""^(?:rp|idr)\.?\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""([.,])\s+(?=\d)"""), "$1")
            .replace(" ", "")

        // Normalisasi karakter salah baca OCR umum pada angka
        token = token
            .replace('O', '0')
            .replace('o', '0')
            .replace('l', '1')
            .replace('I', '1')

        // Tolak jika masih ada huruf lain (misal kode invoice / teks campuran)
        if (token.any { it.isLetter() }) return null

        // Tolak pola nomor telepon Indonesia (08..., +62..., 628...) atau nomor panjang >= 9 digit
        val digitsOnly = token.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return null
        if (digitsOnly.startsWith("08") && digitsOnly.length >= 9) return null
        if (digitsOnly.startsWith("628") && digitsOnly.length >= 10) return null
        if (!token.contains('.') && !token.contains(',') && digitsOnly.length >= 9) return null

        // Abaikan akhiran ",-" (contoh: 15.000,-)
        if (token.endsWith(",-") || token.endsWith(".-")) {
            token = token.dropLast(2)
        }

        // Abaikan akhiran desimal sen .00 atau ,00 (contoh: 2.000,00 atau 15000.00 -> 2000 / 15000)
        if (token.endsWith(",00") && token.length > 3) {
            token = token.dropLast(3)
        } else if (token.endsWith(".00") && token.length > 3 && !token.matches(Regex("""^\d{1,3}\.00$"""))) {
            token = token.dropLast(3)
        } else if (Regex("""[.,]\d{2}$""").containsMatchIn(token) && token.contains('.') && token.contains(',')) {
            // Tangani kasus desimal selain ,00 jika ada kedua pemisah (mis. 2.000,50 -> 2.000)
            token = token.substringBeforeLast(',')
        }

        // Hapus pemisah ribuan dan tanda baca tersisa
        val clean = token.filter { it.isDigit() }
        val value = clean.toLongOrNull() ?: return null
        return value.takeIf { it in 1L..500_000_000L }
    }

    fun parseReceiptText(rawText: String): ParsedReceiptResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val candidates = mutableListOf<AmountCandidate>()

        for ((idx, line) in lines.withIndex()) {
            val upper = line.uppercase()

            val matchedPriority = highPriorityPatterns.firstOrNull { (keyword, _) ->
                upper.contains(keyword) &&
                    !(keyword == "TOTAL" && upper.contains("SUBTOTAL")) &&
                    !(keyword == "TOTAL" && upper.contains("SUB TOTAL"))
            }

            val isExcluded = excludeKeywords.any { kw ->
                if (matchedPriority != null && kw == "TUNAI") false
                else upper.contains(kw)
            }
            if (isExcluded && matchedPriority == null) continue

            val numbers = extractAmounts(line).toMutableList()
            if (numbers.isEmpty() && matchedPriority != null && idx + 1 < lines.size) {
                numbers.addAll(extractAmounts(lines[idx + 1]))
            }

            for (num in numbers) {
                if (num < 100L || num > 500_000_000L) continue
                val priority = when {
                    matchedPriority != null && !isExcluded -> matchedPriority.second
                    matchedPriority != null -> matchedPriority.second - 25
                    upper.contains("RP") -> 40
                    else -> 15
                }
                val label = matchedPriority?.first ?: if (upper.contains("RP")) "Nominal (Rp)" else "Angka Terdeteksi"
                candidates.add(
                    AmountCandidate(
                        amount = num,
                        label = label,
                        lineText = line.take(64),
                        priority = priority
                    )
                )
            }
        }

        val deduped = candidates
            .groupBy { it.amount }
            .map { (_, group) -> group.maxBy { it.priority } }
            .sortedWith(compareByDescending<AmountCandidate> { it.priority }.thenByDescending { it.amount })
            .take(5)

        val merchant = guessMerchantName(lines)
        val parsedItems = parseLineItemsMultiPattern(lines, merchant)
        val category = guessExpenseCategory(rawText.uppercase())

        val totalNota = deduped.firstOrNull { it.priority >= 60 }?.amount
            ?: if (parsedItems.isNotEmpty()) parsedItems.sumOf { it.subtotal }
            else deduped.firstOrNull()?.amount

        return ParsedReceiptResult(
            rawText = rawText,
            merchantName = merchant,
            suggestedCategoryName = category,
            candidates = deduped,
            primaryAmount = totalNota,
            items = parsedItems,
            totalNota = totalNota
        )
    }

    /**
     * Strategi Multi-Pattern berlapis untuk berbagai jenis nota Indonesia:
     * Pola A: 2 Baris (Toko/Bakery/Grosir)
     * Pola B: 1 Baris Lengkap (Minimarket / Indomaret / Alfamart)
     * Pola C: 1 Baris Sederhana (Nama + Total)
     * Pola D: Qty di Awal Baris ("2 Kopi Susu Gula Aren 36.000")
     */
    private fun parseLineItemsMultiPattern(lines: List<String>, merchantName: String): List<ExpenseItem> {
        val items = mutableListOf<ExpenseItem>()
        val normalizedMerchant = merchantName.trim().uppercase()
        var i = 0

        while (i < lines.size) {
            val rawLine = lines[i].trim()
            val line = normalizeSpaces(rawLine)

            if (line.length < 2 || separatorRegex.matches(line)) {
                i++
                continue
            }

            val upper = line.uppercase()
            if (shouldSkipForItem(line, upper, normalizedMerchant)) {
                i++
                continue
            }

            // ---------------------------------------------------------
            // POLA A — 2 Baris (Multi-Line Toko / Bakery / Grosir / Risol Super)
            // Baris i   : Nama barang (bukan harga/simbol & >= 3 huruf)
            // Baris i+1 : [Qty] x [Rp?] [Harga] [opsional diskon/-0 %] [Rp?] [Subtotal]
            // ---------------------------------------------------------
            if (i + 1 < lines.size) {
                val nextLineSanitized = stripInlineDiscountTokens(normalizeOcrNumberSpaces(lines[i + 1]))
                val mDetail = multiLineDetailRegex.matchEntire(nextLineSanitized)
                if (mDetail != null && !isDetailOnlyLine(line) && !isPriceOrSymbolOnlyLine(line)) {
                    val itemName = cleanItemName(line)
                    val qty = parseQty(mDetail.groupValues[1])
                    val unitPrice = parseRupiah(mDetail.groupValues[2])
                    val subToken = mDetail.groupValues.getOrNull(3).orEmpty()
                    val explicitSub = if (subToken.isNotBlank()) parseRupiah(subToken) else null

                    if (isValidItemName(itemName) && qty != null && qty > 0.0 && unitPrice != null && unitPrice >= 50L) {
                        val subtotal = explicitSub?.takeIf { it >= 50L } ?: (qty * unitPrice).roundToLong()
                        items.add(
                            ExpenseItem(
                                name = itemName,
                                qty = qty,
                                unitPrice = unitPrice,
                                subtotal = subtotal
                            )
                        )
                        i += 2
                        continue
                    }
                }
            }

            // Abaikan baris yang hanya berisi harga/simbol (contoh: "Rp 12.000,00", "Rp 3.", "43.000")
            if (isPriceOrSymbolOnlyLine(line)) {
                i++
                continue
            }

            // Bersihkan token diskon persentase (misal "-0 %", "disc 5%") sebelum Pola B/C/D
            val cleanLine = stripInlineDiscountTokens(line)

            // ---------------------------------------------------------
            // POLA B — 1 Baris Lengkap (Minimarket / Indomaret / Alfamart)
            // B1: [Nama] [Qty]x/@ [Harga] [Subtotal?]
            // B2: [Nama] [Qty] [Harga] [Subtotal]
            // ---------------------------------------------------------
            val mB1 = singleLineFullSymbolRegex.matchEntire(cleanLine)
            if (mB1 != null) {
                val name = cleanItemName(mB1.groupValues[1])
                val qty = parseQty(mB1.groupValues[2])
                val unitPrice = parseRupiah(mB1.groupValues[3])
                val subToken = mB1.groupValues.getOrNull(4).orEmpty()
                val explicitSub = if (subToken.isNotBlank()) parseRupiah(subToken) else null

                if (isValidItemName(name) && qty != null && qty > 0.0 && unitPrice != null && unitPrice >= 50L) {
                    val subtotal = explicitSub?.takeIf { it >= 50L } ?: (qty * unitPrice).roundToLong()
                    items.add(
                        ExpenseItem(
                            name = name,
                            qty = qty,
                            unitPrice = unitPrice,
                            subtotal = subtotal
                        )
                    )
                    i++
                    continue
                }
            }

            val mB2 = singleLineFullSpaceRegex.matchEntire(cleanLine)
            if (mB2 != null) {
                val name = cleanItemName(mB2.groupValues[1])
                val qty = parseQty(mB2.groupValues[2])
                val unitPrice = parseRupiah(mB2.groupValues[3])
                val subtotal = parseRupiah(mB2.groupValues[4])

                if (isValidItemName(name) && qty != null && qty in 0.01..500.0 &&
                    unitPrice != null && unitPrice >= 100L &&
                    subtotal != null && subtotal >= 100L
                ) {
                    val expected = qty * unitPrice
                    val tolerance = max(500.0, expected * 0.20)
                    val looksConsistent = abs(subtotal - expected) <= tolerance ||
                        (qty == 1.0 && subtotal == unitPrice)
                    if (looksConsistent) {
                        items.add(
                            ExpenseItem(
                                name = name,
                                qty = qty,
                                unitPrice = unitPrice,
                                subtotal = subtotal
                            )
                        )
                        i++
                        continue
                    }
                }
            }

            // ---------------------------------------------------------
            // POLA D — Qty di Awal Baris ("2 Kopi Susu Gula Aren 36.000")
            // (Dieksekusi tepat sebelum Pola C agar angka qty di awal tidak
            //  terbaca sebagai bagian dari nama produk.)
            // ---------------------------------------------------------
            val hasListNumberPrefix = numberedPrefixRegex.containsMatchIn(cleanLine)
            if (!hasListNumberPrefix) {
                val mD = leadingQtyItemRegex.matchEntire(cleanLine)
                if (mD != null) {
                    val qty = parseQty(mD.groupValues[1])
                    val name = cleanItemName(mD.groupValues[2])
                    val subtotal = parseRupiah(mD.groupValues[3])
                    if (isValidItemName(name) && qty != null && qty in 0.01..500.0 &&
                        subtotal != null && subtotal >= 100L &&
                        !isLikelyYearOrCode(mD.groupValues[3], subtotal, cleanLine)
                    ) {
                        val unitPrice = (subtotal / qty).roundToLong()
                        items.add(
                            ExpenseItem(
                                name = name,
                                qty = qty,
                                unitPrice = unitPrice,
                                subtotal = subtotal
                            )
                        )
                        i++
                        continue
                    }
                }
            }

            // ---------------------------------------------------------
            // POLA C — 1 Baris Sederhana (Nama + Total Saja)
            // Contoh: "Gula Pasir 1kg        17.500"
            // ---------------------------------------------------------
            val mC = nameSubtotalRegex.matchEntire(cleanLine)
            if (mC != null) {
                val name = cleanItemName(mC.groupValues[1])
                val amountRaw = mC.groupValues[2]
                val subtotal = parseRupiah(amountRaw)
                if (isValidItemName(name) && subtotal != null && subtotal >= 100L &&
                    !isLikelyYearOrCode(amountRaw, subtotal, cleanLine)
                ) {
                    items.add(
                        ExpenseItem(
                            name = name,
                            qty = 1.0,
                            unitPrice = subtotal,
                            subtotal = subtotal
                        )
                    )
                    i++
                    continue
                }
            }

            i++
        }

        return items
    }

    private fun isDetailOnlyLine(line: String): Boolean {
        return multiLineDetailRegex.matches(stripInlineDiscountTokens(line))
    }

    private fun isLikelyYearOrCode(rawToken: String, amount: Long, fullLine: String): Boolean {
        val hasSeparator = rawToken.contains('.') || rawToken.contains(',')
        val hasRp = rawToken.contains("Rp", ignoreCase = true) || fullLine.contains("Rp", ignoreCase = true)
        return amount in 1990L..2040L && !hasSeparator && !hasRp
    }

    private fun normalizeSpaces(text: String): String {
        return text.replace(Regex("""\s+"""), " ").trim()
    }

    /**
     * Normalisasi spasi OCR di sekitar titik/koma angka & awalan Rp
     * Contoh: "Rp 2. 000, 00   Rp 12. 000, 00" -> "Rp 2.000,00 Rp 12.000,00"
     */
    fun normalizeOcrNumberSpaces(text: String): String {
        return text
            .replace(Regex("""([.,])\s+(?=\d)"""), "$1")
            .replace(Regex("""\b(rp|idr)\.?\s+""", RegexOption.IGNORE_CASE), "Rp ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    /**
     * True jika setelah menghapus `Rp`/`IDR`, spasi, titik, koma, tanda hubung, dan angka,
     * sisa huruf kurang dari 3 karakter (mis. "Rp 12.000,00", "Rp 3.", "Rp 0,00", "43.000").
     */
    private fun isPriceOrSymbolOnlyLine(line: String): Boolean {
        val stripped = line
            .replace(Regex("""(?:rp|idr)\.?\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[\s.,\d\-+/\\|:*]+"""), "")
        return stripped.count { it.isLetter() } < 3
    }

    private fun stripInlineDiscountTokens(line: String): String {
        return line
            .replace(namedDiscountTokenRegex, " ")
            .replace(percentDiscountRegex, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun shouldSkipForItem(line: String, upper: String, normalizedMerchant: String): Boolean {
        if (normalizedMerchant.isNotBlank() && upper == normalizedMerchant) return true
        val compact = line.replace("-", "").replace(" ", "")
        if (phoneRegex.containsMatchIn(compact)) return true
        if (dateRegex.containsMatchIn(line) && timeRegex.containsMatchIn(line)) return true
        if (dateRegex.containsMatchIn(line) && line.count { it.isLetter() } < 4) return true
        if (tableHeaderRegex.containsMatchIn(line)) return true
        if (itemSkipKeywords.any { kw -> upper.contains(kw) }) return true
        return false
    }

    private fun cleanItemName(raw: String): String {
        return raw
            .replace(numberedPrefixRegex, "") // hapus "1. " atau "2) "
            .replace(Regex("""^\d{8,14}\s+"""), "") // hapus barcode di depan jika ada
            .replace(Regex("""\s*[-:•]+\s*$"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .take(64)
    }

    private fun isValidItemName(name: String): Boolean {
        if (name.length < 3) return false
        val stripped = name
            .replace(Regex("""\b(?:rp|idr)\b\.?\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[\s.,\d\-+/\\|:*]+"""), "")
        val coreLetters = stripped.count { it.isLetter() }
        if (coreLetters < 3) return false
        val allLetters = name.count { it.isLetter() }
        return allLetters >= 3 && allLetters * 3 >= name.length
    }

    private fun parseQty(token: String): Double? {
        val clean = token.trim().replace(",", ".")
        val q = clean.toDoubleOrNull() ?: return null
        return if (q in 0.001..10_000.0) Math.round(q * 1000.0) / 1000.0 else null
    }

    private fun extractAmounts(line: String): List<Long> {
        val result = mutableListOf<Long>()
        val sanitized = normalizeOcrNumberSpaces(line)
            .replace(dateRegex, " ")
            .replace(timeRegex, " ")
            .replace(percentDiscountRegex, " ")
            .replace(longDigitsRegex, " ")

        for (match in amountRegex.findAll(sanitized)) {
            parseRupiah(match.value)?.let { result.add(it) }
        }
        return result
    }

    private fun guessMerchantName(lines: List<String>): String {
        val badHeader = listOf("STRUK", "NOTA", "INVOICE", "RECEIPT", "JL.", "JALAN", "TELP", "HP:", "TANGGAL", "KASIR", "BRG QTY")
        return lines.take(4).firstOrNull { line ->
            val u = line.uppercase()
            line.length in 3..40 &&
                line.any { it.isLetter() } &&
                badHeader.none { u.startsWith(it) } &&
                line.count { it.isDigit() } < line.length / 2
        } ?: ""
    }

    private fun guessExpenseCategory(upperText: String): String? {
        return when {
            listOf("BERAS", "GULA", "KOPI", "SUSU", "TEPUNG", "MINYAK", "TELUR", "SAYUR", "BAHAN", "GAS", "ES BATU", "ROTI", "TEH", "MIE", "INDOMIE", "COKLAT", "CHOCOLATE", "KEJU", "MENTEGA")
                .any { upperText.contains(it) } -> "Bahan Baku"
            listOf("PLASTIK", "CUP", "GELAS", "BOX", "KARDUS", "KEMASAN", "SEDOTAN", "KANTONG", "STIKER", "PAPER BAG", "KRESEK")
                .any { upperText.contains(it) } -> "Kemasan"
            listOf("PERTALITE", "PERTAMAX", "BENSIN", "SOLAR", "SPBU", "PARKIR", "TOL", "GOJEK", "GRAB", "ONGKIR", "EKSPEDISI")
                .any { upperText.contains(it) } -> "Transportasi"
            listOf("LISTRIK", "PLN", "PDAM", "WIFI", "INTERNET", "PULSA", "TOKEN", "SEWA", "KEBERSIHAN")
                .any { upperText.contains(it) } -> "Operasional"
            listOf("KOMPOR", "BLENDER", "PANCI", "TIMBANGAN", "PRINTER", "RAK", "MEJA", "KURSI", "PERALATAN")
                .any { upperText.contains(it) } -> "Peralatan"
            else -> null
        }
    }
}
