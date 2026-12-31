package com.ihamzah.tenposlite.util

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.ihamzah.tenposlite.data.ExpenseItem
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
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

/** Satu baris hasil OCR beserta kotak posisinya, untuk menyusun ulang baris nota per baris visual. */
data class OcrTextLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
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
        "KEMBALI", "KEMBALIAN", "CHANGE", "VOUCHER",
        // Kata diskon (DISC/DISKON/POTONGAN/HEMAT/PROMO) sengaja TIDAK di sini:
        // baris item minimarket sering memuatnya sebaris ("... 25.000 DISC -2.000"),
        // jadi ditangani khusus di shouldSkipForItem + extractInlineDiscount.
        "PPN", "PAJAK", "TAX", "DPP", "BIAYA LAYANAN",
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

    // Kata kunci skip dicocokkan per kata utuh, bukan substring: nama produk seperti
    // "SABUN REFILL" (REF), "OVOMALTINE" (OVO), atau "DISCOVERY" (DISC) tidak boleh terbuang.
    private val itemSkipRegexes: List<Regex> = itemSkipKeywords
        .map { it.trim().trimEnd('.', ':') }
        .distinct()
        .map { Regex("""(?<![A-Z0-9])${Regex.escape(it)}(?![A-Z0-9])""") }

    private val discountKeywordRegex = Regex(
        """\b(?:disc|diskon|discount|potongan|hemat|promo)\b""",
        RegexOption.IGNORE_CASE
    )

    private val amountTokenPattern = """(?:(?:rp|idr)\.?\s*)?[\dOoIl]{1,3}(?:[.,][\dOoIl]{3})+(?:[.,][\dOoIl]{2}|,-)?|(?:(?:rp|idr)\.?\s*)?[\dOoIl]{3,9}(?:[.,][\dOoIl]{2}|,-)?"""
    private val amountRegex = Regex(amountTokenPattern, RegexOption.IGNORE_CASE)

    private val unitPattern = """(?:pcs|pc|pck|pack|pak|bh|btl|bks|bungkus|kg|gr|g|ons|ltr|liter|l|ml|dus|box|ctn|karton|botol|sach|sachet|roll|rol|lusin|lsn|ikat|set|unit|lembar|lbr)"""
    private val priceTokenPattern = """(?:(?:rp|idr)\.?\s*)?[\dOoIl]{1,3}(?:[.,][\dOoIl]{3})+(?:[.,][\dOoIl]{2}|,-)?|(?:(?:rp|idr)\.?\s*)?[\dOoIl]{2,9}(?:[.,][\dOoIl]{2}|,-)?"""

    // Qty: bilangan bulat, desimal koma/titik (0,75 kg), pecahan (1/2), tahan salah baca OCR (I/l=1, O=0).
    private val qtyTokenPattern = """(?:\d{1,3}/\d{1,3}|[\dOoIl]+(?:[.,][\dOoIl]{1,3})?)"""

    // Pola A (baris kedua dari format 2-baris Toko/Bakery/Grosir/Risol Super):
    // Mendukung awalan "Rp" opsional di depan harga satuan maupun subtotal, spasi, dan diskon "-0 %".
    // Contoh:
    // - "6x Rp 2.000,00   Rp 12.000,00"
    // - "2x Rp 3.500,00   Rp 7.000,00"
    // - "2 x 9.000 -0 % 18.000"
    // - "2 @ 9.000 18.000"
    private val multiLineRpDetailRegex = Regex(
        """^\s*($qtyTokenPattern)\s*$unitPattern?\s*[xX×*@:]\s*(?:(?:Rp|IDR)\.?\s*)?([\dOoIl.,]+?)(?:\s+-\d+\s*%)?(?:\s+(?:(?:Rp|IDR)\.?\s*)?([\dOoIl.,]+))?\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val multiLineDetailRegex = multiLineRpDetailRegex

    // Pola B1 (1 baris lengkap dengan x/@/*):
    // Contoh: "Indomie Goreng 5x 3.000 15.000", "Aqua 600ml 2 x 4.000 8.000",
    //         "Ayam Broiler 0,75 kg x 32.000 24.000", "NAMA 2x5.000=10.000"
    private val singleLineFullSymbolRegex = Regex(
        """^(.+?)\s+($qtyTokenPattern)\s*$unitPattern?\s*[xX×*@:]\s*($priceTokenPattern)(?:\s*/\s*$unitPattern)?(?:(?:\s+|\s*=\s*)($priceTokenPattern))?$""",
        RegexOption.IGNORE_CASE
    )

    // Pola B2 (1 baris lengkap tanpa x/@, format Minimarket/Indomaret/Alfamart):
    // Contoh: "Minyak Goreng 2L   1   34.000   34.000", "Telur 1,5 KG 28.000 42.000",
    //         "Roti Tawar 1 15,000 15,000" (koma ribuan), "Ayam 0,75KG 32.000 24.000"
    // Grup B2: 1=nama, 2=qty, 3=satuan (boleh menempel "5KG" / terpisah " KG"), 4=harga, 5=subtotal.
    // Grup 3 dipakai membedakan ukuran kemasan menempel dari kolom qty asli.
    private val singleLineFullSpaceRegex = Regex(
        """^(.+?)\s+($qtyTokenPattern)(\s*$unitPattern)?\s+($priceTokenPattern)(?:\s*/\s*$unitPattern)?\s+($priceTokenPattern)$""",
        RegexOption.IGNORE_CASE
    )

    // Pola B3 (harga satuan dulu, baru qty): "Nasi Box @15.000 x 2 30.000"
    // Grup: 1=nama, 2=harga satuan, 3=qty, 4=subtotal (opsional)
    private val singleLinePriceFirstRegex = Regex(
        """^(.+?)\s+@?\s*($priceTokenPattern)(?:\s*/\s*$unitPattern)?\s*[xX×*]\s*($qtyTokenPattern)\s*$unitPattern?(?:(?:\s+|\s*=\s*)($priceTokenPattern))?$""",
        RegexOption.IGNORE_CASE
    )

    // Pola D (Qty di awal baris):
    // Contoh: "2 Kopi Susu Gula Aren 36.000", "3x Teh Tarik 45.000", "1/2 Ayam Kampung 40.000"
    private val leadingQtyItemRegex = Regex(
        """^\(?($qtyTokenPattern)\)?\s*[xX×*]?\s*(?:$unitPattern\s+)?([A-Za-z].+?)\s+($priceTokenPattern)$""",
        RegexOption.IGNORE_CASE
    )

    // Pola C (1 baris sederhana: Nama + Total saja):
    // Contoh: "Gula Pasir 1kg        17.500", "Plastik Kresek         2.000"
    private val nameSubtotalRegex = Regex(
        """^(.+?)\s+($priceTokenPattern)$""",
        RegexOption.IGNORE_CASE
    )

    // Persen hanya dianggap diskon bila ada konteksnya (kata diskon / tanda minus),
    // agar nama seperti "SUSU 100% MURNI" tidak ikut terhapus.
    private val percentDiscountRegex = Regex(
        """(?:\b(?:disc|diskon|discount|potongan|hemat|promo)\b\.?\s*[-+]?\s*|-\s*)(\d+(?:[.,]\d+)?)\s*%""",
        RegexOption.IGNORE_CASE
    )
    private val anyPercentRegex = Regex("""[-+]?\s*\d+(?:[.,]\d+)?\s*%""")
    // Diskon nominal sebaris: "DISC -2.000", "Diskon: 1.500", "HEMAT Rp1.000", "POT. 500"
    private val namedDiscountAmountRegex = Regex(
        """\b(?:disc|diskon|discount|potongan|hemat|pot)\b\.?\s*[:\-]?\s*\(?\s*-?\s*((?:(?:rp|idr)\.?\s*)?[\dOoIl][\dOoIl.,]*)\s*\)?""",
        RegexOption.IGNORE_CASE
    )
    private val promoDiscountAmountRegex = Regex(
        """\bpromo\b\.?\s*[:\-]?\s*\(\s*-?\s*((?:(?:rp|idr)\.?\s*)?[\dOoIl][\dOoIl.,]*)\s*\)|\bpromo\b\.?\s*[:\-]\s*-?\s*((?:(?:rp|idr)\.?\s*)?[\dOoIl][\dOoIl.,]*)""",
        RegexOption.IGNORE_CASE
    )
    // Diskon nominal di ujung baris tanpa kata kunci: "... 10.000 -1.000" / "... 10.000 (1.000)"
    private val trailingNegativeAmountRegex = Regex(
        """\s-\s*((?:(?:rp|idr)\.?\s*)?[\dOoIl][\dOoIl.,]*)\s*$|\s\(\s*-?\s*((?:(?:rp|idr)\.?\s*)?[\dOoIl][\dOoIl.,]*)\s*\)\s*$""",
        RegexOption.IGNORE_CASE
    )
    // Baris diskon berdiri sendiri di bawah item: "Disc. -1.500", "HEMAT 2.000", "-1.000"
    private val discountOnlyLineRegex = Regex(
        """^(?:(?:disc|diskon|discount|potongan|hemat|promo|pot)\b\.?\s*[:\-]?\s*)?\(?\s*-\s*((?:(?:rp|idr)\.?\s*)?[\dOoIl][\dOoIl.,]*)\s*\)?$|^(?:disc|diskon|discount|potongan|hemat|promo|pot)\b\.?\s*[:\-]?\s*\(?\s*-?\s*((?:(?:rp|idr)\.?\s*)?[\dOoIl][\dOoIl.,]*)\s*\)?$""",
        RegexOption.IGNORE_CASE
    )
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
                        cont.resume(Result.success(reconstructVisionText(visionText)))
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
                        cont.resume(Result.success(reconstructVisionText(visionText)))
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
     * Susun ulang teks ML Kit per baris visual, bukan per blok.
     *
     * `visionText.text` mengikuti urutan blok: pada nota minimarket kolom nama dan
     * kolom qty/harga/total sering jadi blok terpisah, sehingga teksnya berbentuk
     * "semua nama, lalu semua angka" dan item satu baris tidak terbaca parser.
     * Di sini baris-baris dari semua blok digabung berdasarkan posisi vertikalnya
     * (baris visual yang sama), lalu diurutkan kiri ke kanan.
     */
    private fun reconstructVisionText(visionText: Text): String {
        val ocrLines = mutableListOf<OcrTextLine>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val box = line.boundingBox ?: continue
                if (line.text.isBlank()) continue
                ocrLines.add(
                    OcrTextLine(
                        text = line.text.trim(),
                        left = box.left,
                        top = box.top,
                        right = box.right,
                        bottom = box.bottom
                    )
                )
            }
        }
        if (ocrLines.isEmpty()) return visionText.text
        val merged = mergeOcrLinesByRow(ocrLines)
        return if (merged.isEmpty()) visionText.text else merged.joinToString("\n")
    }

    /**
     * Gabungkan potongan baris OCR yang berada pada baris visual yang sama
     * (tumpang tindih vertikal > 50% tinggi potongan terkecil), urut kiri ke kanan,
     * dan urutkan baris visual dari atas ke bawah.
     */
    fun mergeOcrLinesByRow(lines: List<OcrTextLine>): List<String> {
        val usable = lines.filter { it.text.isNotBlank() }
        if (usable.isEmpty()) return emptyList()
        val sorted = usable.sortedWith(
            compareBy<OcrTextLine> { (it.top + it.bottom) / 2 }.thenBy { it.left }
        )
        val rows = mutableListOf<MutableList<OcrTextLine>>()
        for (line in sorted) {
            val row = rows.lastOrNull()
            val anchor = row?.firstOrNull()
            val sameRow = if (anchor == null) {
                false
            } else {
                val overlap = minOf(anchor.bottom, line.bottom) - maxOf(anchor.top, line.top)
                val minHeight = minOf(anchor.bottom - anchor.top, line.bottom - line.top)
                minHeight > 0 && overlap * 2 > minHeight
            }
            if (sameRow && row != null) {
                row.add(line)
            } else {
                rows.add(mutableListOf(line))
            }
        }
        return rows.map { row ->
            row.sortedBy { it.left }.joinToString("  ") { it.text.trim() }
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
        // Kurung dan tanda minus di sekeliling nominal (gaya diskon) diabaikan di sini;
        // tanda diskonnya sendiri ditangani extractInlineDiscount.
        var token = trimmed
            .trim('(', ')')
            .replace(Regex("""^-\s*"""), "")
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

        // Abaikan akhiran ",-" / ".-" / "-" (contoh: 15.000,- atau 15.000-)
        if (token.endsWith(",-") || token.endsWith(".-")) {
            token = token.dropLast(2)
        } else if (token.endsWith("-") && token.length > 1) {
            token = token.dropLast(1)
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

    private data class DiscountInfo(val amount: Long? = null, val percent: Double? = null)

    private data class CleanedLine(val text: String, val discount: DiscountInfo)

    private data class DetailParsed(val qty: Double, val unitPrice: Long, val subtotal: Long)

    private val unitOnlyRegex = Regex("""^$unitPattern$""", RegexOption.IGNORE_CASE)
    private val qtyWithUnitRegex = Regex("""^($qtyTokenPattern)($unitPattern)$""", RegexOption.IGNORE_CASE)
    private val amountPerUnitRegex = Regex("""^(.+?)\s*/\s*$unitPattern$""", RegexOption.IGNORE_CASE)
    private val numericTokenRegex = Regex(
        """^(?:(?:rp|idr)\.?\s*)?[\dOoIl]+(?:[.,][\dOoIl]+)*(?:,-|-)?$|^\d{1,3}/\d{1,3}$""",
        RegexOption.IGNORE_CASE
    )
    private val percentDiscountOnlyRegex = Regex(
        """^(?:(?:disc|diskon|discount|potongan|hemat|promo|pot)\b\.?\s*)?[-+]?\s*(\d+(?:[.,]\d+)?)\s*%$""",
        RegexOption.IGNORE_CASE
    )
    private val weightVolumeUnits = setOf("kg", "gr", "g", "ons", "ltr", "liter", "l", "ml")

    /**
     * Strategi Multi-Pattern berlapis untuk berbagai jenis nota Indonesia:
     * Pola A: 2 Baris (nama, lalu detail qty/harga/subtotal dengan atau tanpa x)
     * Pola B: 1 Baris Lengkap (Minimarket / Indomaret / Alfamart, dengan x/@, spasi, atau harga dulu)
     * Pola C: 1 Baris Sederhana (Nama + Total)
     * Pola D: Qty di Awal Baris ("2 Kopi Susu Gula Aren 36.000")
     * Pola E: Sisa token angka di ujung baris (qty+subtotal, harga+subtotal, harga+qty)
     *
     * Selain itu: SKU/barcode di awal nama dibuang, diskon sebaris maupun baris
     * diskon tepat di bawah item diterapkan ke subtotal, dan teks hasil OCR yang
     * terpisah per kolom (semua nama dulu, lalu semua angka) dipasangkan kembali.
     */
    private fun parseLineItemsMultiPattern(lines: List<String>, merchantName: String): List<ExpenseItem> {
        val items = mutableListOf<ExpenseItem>()
        val normalizedMerchant = merchantName.trim().uppercase()
        var i = 0
        var lastItemEndIndex = -2

        while (i < lines.size) {
            val line = normalizeSpaces(normalizeOcrNumberSpaces(lines[i]))

            if (line.length < 2 || separatorRegex.matches(line)) {
                i++
                continue
            }

            // Baris diskon tepat di bawah item ("Disc. -1.500") mengurangi subtotal item terakhir.
            if (items.isNotEmpty() && i == lastItemEndIndex + 1) {
                val discountBelow = parseDiscountOnlyLine(line)
                if (discountBelow != null) {
                    val last = items.last()
                    val gross = (last.qty * last.unitPrice).roundToLong()
                    val discountAmount = discountBelow.amount
                        ?: discountBelow.percent?.let { (last.subtotal * it / 100.0).roundToLong() }
                    if (discountAmount != null && discountAmount in 1 until last.subtotal) {
                        val alreadyNet = abs((gross - discountAmount) - last.subtotal) <=
                            max(100.0, gross * 0.02)
                        if (!alreadyNet) {
                            items[items.lastIndex] = last.copy(subtotal = last.subtotal - discountAmount)
                        }
                    }
                    lastItemEndIndex = i
                    i++
                    continue
                }
            }

            val upper = line.uppercase()
            if (shouldSkipForItem(line, upper, normalizedMerchant)) {
                i++
                continue
            }

            // ---------------------------------------------------------
            // Teks terpisah per kolom (blok nama, lalu blok angka, atau sebaliknya):
            // pasangkan nama dan detail menurut urutannya.
            // ---------------------------------------------------------
            if (isNameOnlyLine(line, upper, normalizedMerchant)) {
                val nameRun = countRun(lines, i) { candidate ->
                    isNameOnlyLine(
                        normalizeSpaces(normalizeOcrNumberSpaces(candidate)),
                        normalizeSpaces(normalizeOcrNumberSpaces(candidate)).uppercase(),
                        normalizedMerchant
                    )
                }
                val detailStart = i + nameRun
                val detailRun = countRun(lines, detailStart) { candidate ->
                    isDetailOnlyLine(normalizeSpaces(normalizeOcrNumberSpaces(candidate)))
                }
                if (nameRun >= 2 && detailRun >= 2) {
                    val pairCount = minOf(nameRun, detailRun)
                    val names = lines.subList(i, i + nameRun).takeLast(pairCount)
                    for (k in 0 until pairCount) {
                        val detail = parseDetailLine(lines[detailStart + k]) ?: continue
                        val name = cleanItemName(normalizeSpaces(normalizeOcrNumberSpaces(names[k])))
                        if (isValidItemName(name)) {
                            items.add(ExpenseItem(name = name, qty = detail.qty, unitPrice = detail.unitPrice, subtotal = detail.subtotal))
                        }
                    }
                    lastItemEndIndex = detailStart + detailRun - 1
                    i = detailStart + detailRun
                    continue
                }
            }

            if (isDetailOnlyLine(line)) {
                val detailRun = countRun(lines, i) { candidate ->
                    isDetailOnlyLine(normalizeSpaces(normalizeOcrNumberSpaces(candidate)))
                }
                val nameStart = i + detailRun
                val nameRun = countRun(lines, nameStart) { candidate ->
                    val normalized = normalizeSpaces(normalizeOcrNumberSpaces(candidate))
                    isNameOnlyLine(normalized, normalized.uppercase(), normalizedMerchant)
                }
                if (detailRun >= 2 && nameRun >= 2) {
                    val pairCount = minOf(detailRun, nameRun)
                    for (k in 0 until pairCount) {
                        val detail = parseDetailLine(lines[i + k]) ?: continue
                        val name = cleanItemName(
                            normalizeSpaces(normalizeOcrNumberSpaces(lines[nameStart + k]))
                        )
                        if (isValidItemName(name)) {
                            items.add(ExpenseItem(name = name, qty = detail.qty, unitPrice = detail.unitPrice, subtotal = detail.subtotal))
                        }
                    }
                    lastItemEndIndex = nameStart + nameRun - 1
                    i = nameStart + nameRun
                    continue
                }
                // Detail yatim (sisa kolom angka / nominal lepas) bukan item.
                i++
                continue
            }

            // ---------------------------------------------------------
            // POLA A — 2 Baris: nama, lalu detail
            // Detail boleh "2 x 9.000 18.000", "2 9.000 18.000" (minimarket tanpa x),
            // "9.000 18.000", atau satu nominal saja.
            // ---------------------------------------------------------
            if (i + 1 < lines.size && !containsPriceLikeAmount(line)) {
                val itemName = cleanItemName(line)
                val detail = parseDetailLine(lines[i + 1])
                if (detail != null && isValidItemName(itemName)) {
                    items.add(ExpenseItem(name = itemName, qty = detail.qty, unitPrice = detail.unitPrice, subtotal = detail.subtotal))
                    lastItemEndIndex = i + 1
                    i += 2
                    continue
                }
            }

            // Pisahkan diskon sebaris sebelum pola 1-baris; barisnya tidak dibuang.
            val cleaned = extractInlineDiscount(line)
            val cleanLine = cleaned.text
            val discount = cleaned.discount

            // ---------------------------------------------------------
            // POLA B1 — 1 Baris Lengkap dengan x/@ ("NAMA 2 x 5.000 10.000")
            // ---------------------------------------------------------
            val mB1 = singleLineFullSymbolRegex.matchEntire(cleanLine)
            if (mB1 != null) {
                val name = cleanItemName(mB1.groupValues[1])
                val qty = parseQty(mB1.groupValues[2])
                val unitPrice = parseRupiah(mB1.groupValues[3])
                val subToken = mB1.groupValues.getOrNull(4).orEmpty()
                val explicitSub = if (subToken.isNotBlank()) parseRupiah(subToken) else null

                if (isValidItemName(name) && qty != null && qty in 0.001..500.0 &&
                    unitPrice != null && unitPrice >= 50L
                ) {
                    val subtotal = adjustSubtotal(
                        qty, unitPrice, explicitSub?.takeIf { it >= 50L }, discount, grossKnown = true
                    )
                    items.add(ExpenseItem(name = name, qty = qty, unitPrice = unitPrice, subtotal = subtotal))
                    lastItemEndIndex = i
                    i++
                    continue
                }
            }

            // ---------------------------------------------------------
            // POLA B2 — 1 Baris Lengkap tanpa x ("NAMA 1 34.000 34.000")
            // Subtotal tercetak dipercaya apa adanya: promo/diskon membuat
            // subtotal lebih kecil dari qty x harga, itu bukan alasan membuang baris.
            // ---------------------------------------------------------
            val mB2 = singleLineFullSpaceRegex.matchEntire(cleanLine)
            if (mB2 != null) {
                var name = cleanItemName(mB2.groupValues[1])
                val qty = parseQty(mB2.groupValues[2])
                val unitPart = mB2.groupValues[3]
                val unitPrice = parseRupiah(mB2.groupValues[4])
                val subtotal = parseRupiah(mB2.groupValues[5])

                if (isValidItemName(name) && qty != null && qty in 0.001..500.0 &&
                    unitPrice != null && unitPrice >= 50L &&
                    subtotal != null && subtotal >= 50L
                ) {
                    var effectiveQty = qty
                    // Ukuran kemasan menempel ("BERAS PREMIUM 5KG 65.000 65.000")
                    // bukan kolom qty: harga == subtotal dan qty x harga jauh dari subtotal.
                    if (unitPart.isNotBlank() && !unitPart.first().isWhitespace() &&
                        unitPrice == subtotal &&
                        abs(qty * unitPrice - subtotal) > max(500.0, subtotal * 0.20)
                    ) {
                        name = cleanItemName("$name ${mB2.groupValues[2]}${unitPart.trim()}")
                        effectiveQty = 1.0
                    }
                    val adjusted = adjustSubtotal(effectiveQty, unitPrice, subtotal, discount, grossKnown = true)
                    items.add(ExpenseItem(name = name, qty = effectiveQty, unitPrice = unitPrice, subtotal = adjusted))
                    lastItemEndIndex = i
                    i++
                    continue
                }
            }

            // ---------------------------------------------------------
            // POLA B3 — Harga dulu, baru qty ("Nasi Box @15.000 x 2 30.000")
            // ---------------------------------------------------------
            val mB3 = singleLinePriceFirstRegex.matchEntire(cleanLine)
            if (mB3 != null) {
                val name = cleanItemName(mB3.groupValues[1])
                val unitPrice = parseRupiah(mB3.groupValues[2])
                val qty = parseQty(mB3.groupValues[3])
                val subToken = mB3.groupValues.getOrNull(4).orEmpty()
                val explicitSub = if (subToken.isNotBlank()) parseRupiah(subToken) else null

                if (isValidItemName(name) && qty != null && qty in 0.001..500.0 &&
                    unitPrice != null && unitPrice >= 50L
                ) {
                    val subtotal = adjustSubtotal(
                        qty, unitPrice, explicitSub?.takeIf { it >= 50L }, discount, grossKnown = true
                    )
                    items.add(ExpenseItem(name = name, qty = qty, unitPrice = unitPrice, subtotal = subtotal))
                    lastItemEndIndex = i
                    i++
                    continue
                }
            }

            // ---------------------------------------------------------
            // POLA D — Qty di Awal Baris ("2 Kopi Susu Gula Aren 36.000")
            // ---------------------------------------------------------
            val hasListNumberPrefix = numberedPrefixRegex.containsMatchIn(cleanLine)
            if (!hasListNumberPrefix) {
                val mD = leadingQtyItemRegex.matchEntire(cleanLine)
                if (mD != null) {
                    val qty = parseQty(mD.groupValues[1])
                    val name = cleanItemName(mD.groupValues[2])
                    val subtotal = parseRupiah(mD.groupValues[3])
                    if (isValidItemName(name) && qty != null && qty in 0.001..500.0 &&
                        subtotal != null && subtotal >= 50L &&
                        !isLikelyYearOrCode(mD.groupValues[3], subtotal, cleanLine)
                    ) {
                        val adjusted = adjustSubtotal(qty, (subtotal / qty).roundToLong(), subtotal, discount, grossKnown = false)
                        val unitPrice = (adjusted / qty).roundToLong().coerceAtLeast(1L)
                        items.add(ExpenseItem(name = name, qty = qty, unitPrice = unitPrice, subtotal = adjusted))
                        lastItemEndIndex = i
                        i++
                        continue
                    }
                }
            }

            // ---------------------------------------------------------
            // POLA E — Token angka di ujung baris yang tidak tertangkap pola di atas:
            // "KERUPUK UDANG 3 9.000" (qty+subtotal), "BERAS 5KG 65.000 65.000" (harga+subtotal)
            // ---------------------------------------------------------
            val genericItem = parseGenericSuffixItem(cleanLine, discount)
            if (genericItem != null) {
                items.add(genericItem)
                lastItemEndIndex = i
                i++
                continue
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
                if (isValidItemName(name) && subtotal != null && subtotal >= 50L &&
                    !isLikelyYearOrCode(amountRaw, subtotal, cleanLine)
                ) {
                    val adjusted = adjustSubtotal(1.0, subtotal, subtotal, discount, grossKnown = false)
                    items.add(ExpenseItem(name = name, qty = 1.0, unitPrice = adjusted, subtotal = adjusted))
                    lastItemEndIndex = i
                    i++
                    continue
                }
            }

            i++
        }

        return items
    }

    private fun countRun(lines: List<String>, start: Int, predicate: (String) -> Boolean): Int {
        var count = 0
        while (start + count < lines.size && predicate(lines[start + count])) {
            count++
        }
        return count
    }

    /** Baris yang isinya hanya nama (tanpa nominal harga), calon pasangan baris detail. */
    private fun isNameOnlyLine(line: String, upper: String, normalizedMerchant: String): Boolean {
        if (line.length < 3 || separatorRegex.matches(line)) return false
        if (shouldSkipForItem(line, upper, normalizedMerchant)) return false
        if (isPriceOrSymbolOnlyLine(line)) return false
        if (containsPriceLikeAmount(line)) return false
        if (isDetailOnlyLine(line)) return false
        return isValidItemName(cleanItemName(line))
    }

    private fun isDetailOnlyLine(line: String): Boolean {
        return parseDetailLine(line) != null
    }

    /**
     * True bila baris memuat nominal yang tampak seperti harga (berpemisah ribuan,
     * berawalan Rp/IDR, atau >= 10.000). Angka ukuran ("600ML", "85G") dan potongan
     * barcode panjang tidak dihitung.
     */
    private fun containsPriceLikeAmount(line: String): Boolean {
        for (match in amountRegex.findAll(line)) {
            val before = line.getOrNull(match.range.first - 1)
            val after = line.getOrNull(match.range.last + 1)
            if (before?.isDigit() == true || after?.isDigit() == true) continue
            if (after?.isLetter() == true) continue
            val value = parseRupiah(match.value) ?: continue
            val formatted = match.value.contains('.') || match.value.contains(',') ||
                match.value.contains("rp", ignoreCase = true) ||
                match.value.contains("idr", ignoreCase = true)
            if (value >= 500L && (formatted || value >= 10_000L)) return true
        }
        return false
    }

    /**
     * Pisahkan diskon sebaris dari baris item. Diskon nominal hanya diambil bila
     * sebelum kata diskon sudah ada nominal lain, agar "INDOMIE DISC 3.500"
     * (harga setelah diskon) tidak kehilangan harganya.
     */
    private fun extractInlineDiscount(line: String): CleanedLine {
        var text = line
        var amount: Long? = null
        var percent: Double? = null

        percentDiscountRegex.find(text)?.let { match ->
            percent = match.groupValues[1].replace(',', '.').toDoubleOrNull()
            text = text.removeRange(match.range)
        }

        fun extractNamed(regex: Regex) {
            val matches = regex.findAll(text).toList()
            var total = 0L
            var found = false
            for (match in matches) {
                val prefix = text.substring(0, match.range.first)
                if (extractAmounts(prefix).isEmpty()) continue
                val rawAmount = match.groupValues.drop(1).firstOrNull { it.isNotBlank() } ?: continue
                val value = parseRupiah(rawAmount) ?: continue
                total += value
                found = true
            }
            if (found) {
                amount = (amount ?: 0L) + total
                for (match in matches.asReversed()) {
                    val prefix = text.substring(0, match.range.first)
                    if (extractAmounts(prefix).isNotEmpty()) {
                        text = text.removeRange(match.range)
                    }
                }
            }
        }

        extractNamed(namedDiscountAmountRegex)
        if (amount == null) extractNamed(promoDiscountAmountRegex)

        if (amount == null) {
            trailingNegativeAmountRegex.find(text)?.let { match ->
                val prefix = text.substring(0, match.range.first)
                if (extractAmounts(prefix).isNotEmpty()) {
                    val rawAmount = match.groupValues.drop(1).firstOrNull { it.isNotBlank() }
                    val value = rawAmount?.let { parseRupiah(it) }
                    if (value != null && value > 0L) {
                        amount = value
                        text = text.removeRange(match.range)
                    }
                }
            }
        }

        // Buang kata diskon yang tertinggal bila barisnya memang baris item.
        if ((amount != null || percent != null || extractAmounts(text).isNotEmpty()) &&
            discountKeywordRegex.containsMatchIn(text)
        ) {
            text = text.replace(
                Regex("""\b(?:disc|diskon|discount|potongan|hemat|promo)\b\.?""", RegexOption.IGNORE_CASE),
                " "
            )
        }

        val cleanedText = normalizeSpaces(text).trimEnd { it == ' ' || it == '-' || it == ':' }
        return CleanedLine(
            text = cleanedText,
            discount = DiscountInfo(
                amount = amount?.takeIf { it > 0L },
                percent = percent?.takeIf { it > 0.0 && it <= 100.0 }
            )
        )
    }

    private fun parseDiscountOnlyLine(line: String): DiscountInfo? {
        discountOnlyLineRegex.matchEntire(line)?.let { match ->
            val rawAmount = match.groupValues.drop(1).firstOrNull { it.isNotBlank() }
            val value = rawAmount?.let { parseRupiah(it) }
            if (value != null && value > 0L) return DiscountInfo(amount = value)
        }
        percentDiscountOnlyRegex.matchEntire(line)?.let { match ->
            val value = match.groupValues[1].replace(',', '.').toDoubleOrNull()
            if (value != null && value > 0.0 && value <= 100.0) return DiscountInfo(percent = value)
        }
        return null
    }

    /**
     * Terapkan diskon ke subtotal. Bila subtotal tercetak sudah persis
     * (qty x harga - diskon), subtotal itu sudah net dan tidak dikurangi lagi.
     */
    private fun adjustSubtotal(
        qty: Double,
        unitPrice: Long,
        explicitSubtotal: Long?,
        discount: DiscountInfo,
        grossKnown: Boolean
    ): Long {
        val gross = (qty * unitPrice).roundToLong()
        val base = explicitSubtotal ?: gross
        val discountAmount = discount.amount
            ?: discount.percent?.let { ((if (grossKnown) gross else base) * it / 100.0).roundToLong() }
            ?: return base
        if (discountAmount <= 0L || discountAmount >= base) return base
        if (explicitSubtotal != null && grossKnown) {
            val tolerance = max(100.0, gross * 0.02)
            if (abs((gross - discountAmount) - explicitSubtotal) <= tolerance) {
                return explicitSubtotal
            }
        }
        return base - discountAmount
    }

    /** Parse baris detail tanpa nama: "2 x 9.000 18.000", "2 9.000 18.000", "9.000 18.000", "18.000". */
    private fun parseDetailLine(rawLine: String): DetailParsed? {
        val cleaned = extractInlineDiscount(normalizeSpaces(normalizeOcrNumberSpaces(rawLine)))
        val text = cleaned.text
        if (text.isBlank()) return null

        val mDetail = multiLineDetailRegex.matchEntire(text)
        if (mDetail != null) {
            val qty = parseQty(mDetail.groupValues[1])
            val unitPrice = parseRupiah(mDetail.groupValues[2])
            val subToken = mDetail.groupValues.getOrNull(3).orEmpty()
            val explicitSub = if (subToken.isNotBlank()) parseRupiah(subToken) else null
            if (qty != null && qty in 0.001..500.0 && unitPrice != null && unitPrice >= 50L) {
                val subtotal = adjustSubtotal(
                    qty, unitPrice, explicitSub?.takeIf { it >= 50L }, cleaned.discount, grossKnown = true
                )
                return DetailParsed(qty, unitPrice, subtotal)
            }
            return null
        }

        val numericTokens = mutableListOf<String>()
        for (token in text.split(" ")) {
            if (token.isBlank()) continue
            val numeric = numericTokenValue(token)
            when {
                numeric != null -> numericTokens.add(numeric)
                isSymbolOrUnitToken(token) -> Unit
                else -> return null
            }
        }
        if (numericTokens.isEmpty()) return null
        return interpretNumericTokens(numericTokens, cleaned.discount, allowSingleAmount = true)
    }

    /** Pola E: tafsirkan token angka di ujung baris bernama. */
    private fun parseGenericSuffixItem(cleanLine: String, discount: DiscountInfo): ExpenseItem? {
        val tokens = cleanLine.split(" ").filter { it.isNotBlank() }
        if (tokens.size < 3) return null

        var suffixStart = tokens.size
        while (suffixStart > 0 && isGenericSuffixToken(tokens[suffixStart - 1])) {
            suffixStart--
        }
        if (suffixStart == 0 || suffixStart == tokens.size) return null

        val nameTokens = tokens.subList(0, suffixStart)
        val suffix = tokens.subList(suffixStart, tokens.size)
        val numericTokens = suffix.mapNotNull { numericTokenValue(it) }
        if (numericTokens.size < 2) return null

        // Ukuran kemasan terpisah ("AQUA 600 ML 4.000") bukan qty+harga;
        // biarkan Pola C yang menangani sebagai nama + total.
        if (numericTokens.size == 2 && suffix.size >= 3) {
            val sizeValue = parseQty(suffix[0])
            if (sizeValue != null && sizeValue >= 10.0 &&
                suffix[1].lowercase() in weightVolumeUnits
            ) {
                return null
            }
        }

        val detail = interpretNumericTokens(numericTokens, discount, allowSingleAmount = false)
            ?: return null
        if (detail.subtotal < 50L) return null
        val name = cleanItemName(nameTokens.joinToString(" "))
        if (!isValidItemName(name)) return null
        return ExpenseItem(name = name, qty = detail.qty, unitPrice = detail.unitPrice, subtotal = detail.subtotal)
    }

    private fun isGenericSuffixToken(token: String): Boolean {
        if (isSymbolOrUnitToken(token)) return true
        val qtyUnit = qtyWithUnitRegex.matchEntire(token)
        if (qtyUnit != null) {
            val qty = parseQty(qtyUnit.groupValues[1]) ?: return false
            val unit = qtyUnit.groupValues[2].lowercase()
            // Qty timbangan desimal ("0,75KG") dan satuan hitung ("2pcs") adalah qty;
            // ukuran kemasan bulat ("5KG", "600ML") bagian dari nama.
            return qtyUnit.groupValues[1].contains(',') || qtyUnit.groupValues[1].contains('.') ||
                unit !in weightVolumeUnits || qty < 1.0
        }
        return numericTokenValue(token) != null
    }

    private fun isSymbolOrUnitToken(token: String): Boolean {
        val t = token.trim(';', ',')
        return t.equals("x", ignoreCase = true) || t == "×" || t == "*" || t == "@" ||
            t == "=" || t == ":" || t.equals("rp", ignoreCase = true) ||
            t.equals("idr", ignoreCase = true) || unitOnlyRegex.matches(t)
    }

    /** Kembalikan bagian numerik token ("0,75kg" -> "0,75", "32.000/kg" -> "32.000"), atau null. */
    private fun numericTokenValue(token: String): String? {
        val t = token.trim(';').trim('(', ')')
        if (numericTokenRegex.matches(t)) return t
        qtyWithUnitRegex.matchEntire(t)?.let { return it.groupValues[1] }
        amountPerUnitRegex.matchEntire(t)?.let { match ->
            val amountPart = match.groupValues[1].trim()
            if (numericTokenRegex.matches(amountPart)) return amountPart
        }
        return null
    }

    private fun isStrictQtyToken(token: String): Boolean {
        if (token.contains("rp", ignoreCase = true) || token.contains("idr", ignoreCase = true)) {
            return false
        }
        if (token.contains('/')) return parseQty(token) != null
        // Desimal pendek atau bilangan bulat; "5.000" adalah nominal ribuan, bukan qty.
        if (!Regex("""^[\dOoIl]+(?:[.,][\dOoIl]{1,2})?$|^0[.,][\dOoIl]{1,3}$""").matches(token)) {
            return false
        }
        val qty = parseQty(token) ?: return false
        return qty in 0.001..500.0
    }

    private fun isAmountToken(token: String): Boolean {
        val value = parseRupiah(token) ?: return false
        return value >= 50L
    }

    /**
     * Tafsirkan deretan token angka tanpa nama menjadi qty/harga/subtotal.
     * Urutan yang didukung: [qty, harga, subtotal], [harga, qty, subtotal],
     * [qty, subtotal], [harga, qty], [harga, subtotal], [subtotal].
     */
    private fun interpretNumericTokens(
        tokens: List<String>,
        discount: DiscountInfo,
        allowSingleAmount: Boolean
    ): DetailParsed? {
        if (tokens.size == 1) {
            if (!allowSingleAmount) return null
            val amount = parseRupiah(tokens[0]) ?: return null
            if (amount < 100L) return null
            val subtotal = adjustSubtotal(1.0, amount, amount, discount, grossKnown = false)
            return DetailParsed(1.0, amount, subtotal)
        }

        val t = if (tokens.size > 3) tokens.takeLast(3) else tokens

        if (t.size == 3) {
            val unitPrice = parseRupiah(t[1])
            val subtotal = parseRupiah(t[2])
            val looseQty = if (t[0].contains("rp", ignoreCase = true)) null else parseQty(t[0])
            // [qty, harga, subtotal] — qty boleh desimal 3 angka ("1,500" kg)
            // bila konsisten dengan harga dan subtotalnya.
            if (looseQty != null && looseQty in 0.001..500.0 &&
                unitPrice != null && unitPrice >= 50L &&
                subtotal != null && subtotal >= 50L
            ) {
                val expected = looseQty * unitPrice
                val consistent = subtotal <= expected * 1.05 && subtotal >= expected * 0.25
                if (consistent || isStrictQtyToken(t[0])) {
                    val adjusted = adjustSubtotal(looseQty, unitPrice, subtotal, discount, grossKnown = true)
                    return DetailParsed(looseQty, unitPrice, adjusted)
                }
            }
            // [harga, qty, subtotal]
            val firstAmount = parseRupiah(t[0])
            if (firstAmount != null && firstAmount >= 50L && isStrictQtyToken(t[1]) &&
                subtotal != null && subtotal >= 50L
            ) {
                val qty = parseQty(t[1]) ?: return null
                val adjusted = adjustSubtotal(qty, firstAmount, subtotal, discount, grossKnown = true)
                return DetailParsed(qty, firstAmount, adjusted)
            }
            // [harga, nominal lain, subtotal]: qty diturunkan dari subtotal / harga.
            if (firstAmount != null && firstAmount >= 50L && subtotal != null && subtotal >= 50L) {
                val qty = Math.round(subtotal.toDouble() / firstAmount * 1000.0) / 1000.0
                if (qty in 0.001..500.0) {
                    val adjusted = adjustSubtotal(qty, firstAmount, subtotal, discount, grossKnown = true)
                    return DetailParsed(qty, firstAmount, adjusted)
                }
            }
            return null
        }

        // Dua token.
        val a = t[0]
        val b = t[1]
        val qtyA = parseQty(a)
        val amountB = parseRupiah(b)
        // [qty, subtotal]
        if (isStrictQtyToken(a) && qtyA != null && qtyA <= 100.0 &&
            amountB != null && amountB >= 50L && isAmountToken(b)
        ) {
            val adjusted = adjustSubtotal(
                qtyA, (amountB / qtyA).roundToLong(), amountB, discount, grossKnown = false
            )
            val unitPrice = (adjusted / qtyA).roundToLong().coerceAtLeast(1L)
            return DetailParsed(qtyA, unitPrice, adjusted)
        }
        // [harga, qty]
        val amountA = parseRupiah(a)
        val qtyB = parseQty(b)
        if (amountA != null && amountA >= 50L && isAmountToken(a) &&
            isStrictQtyToken(b) && qtyB != null && qtyB <= 100.0
        ) {
            val subtotal = adjustSubtotal(qtyB, amountA, null, discount, grossKnown = true)
            return DetailParsed(qtyB, amountA, subtotal)
        }
        // [harga, subtotal]
        if (amountA != null && amountA >= 50L && amountB != null && amountB >= 50L) {
            val qty = Math.round(amountB.toDouble() / amountA * 1000.0) / 1000.0
            if (qty in 0.001..500.0) {
                val adjusted = adjustSubtotal(qty, amountA, amountB, discount, grossKnown = true)
                return DetailParsed(qty, amountA, adjusted)
            }
        }
        return null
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
     * Contoh: "Rp 2. 000, 00   Rp 12. 000, 00" -> "Rp 2.000,00 Rp 12.000,00",
     *         "5 .000" -> "5.000", pemisah kolom "|" menjadi spasi.
     */
    fun normalizeOcrNumberSpaces(text: String): String {
        return text
            .replace('|', ' ')
            .replace(Regex("""(\d)\s+([.,]\d{3}(?:[.,]\d{2})?\b)"""), "$1$2")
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

    private fun shouldSkipForItem(line: String, upper: String, normalizedMerchant: String): Boolean {
        if (normalizedMerchant.isNotBlank() && upper == normalizedMerchant) return true
        if (dateRegex.containsMatchIn(line) && timeRegex.containsMatchIn(line)) return true
        if (dateRegex.containsMatchIn(line) && line.count { it.isLetter() } < 4) return true
        if (tableHeaderRegex.containsMatchIn(line)) return true
        if (itemSkipRegexes.any { it.containsMatchIn(upper) }) return true
        // Kata diskon tidak membuang baris item: hanya baris diskon berdiri
        // sendiri (tanpa nama item di depannya) yang dilewati di sini.
        val discountMatch = discountKeywordRegex.find(line)
        if (discountMatch != null) {
            val amounts = extractAmounts(line)
            val lettersBefore = line.substring(0, discountMatch.range.first).count { it.isLetter() }
            val itemLike = amounts.size >= 2 || (amounts.size == 1 && lettersBefore >= 3)
            if (!itemLike) return true
        }
        // Nomor telepon hanya bila barisnya memang baris telepon; barcode yang
        // kebetulan memuat pola "62..." pada baris item tidak boleh membuang item.
        val compact = line.replace("-", "").replace(" ", "")
        if (phoneRegex.containsMatchIn(compact) && line.count { it.isLetter() } < 4) return true
        return false
    }

    private fun isSkuToken(token: String): Boolean {
        val t = token.trim(',', ':', ';')
        if (t.length < 6) return false
        if (!t.any { it.isDigit() }) return false
        if (t.matches(Regex("""\d{6,14}"""))) return true
        if (t.matches(Regex("""\d[\d-]{5,}\d"""))) return true
        // Ukuran kemasan bukan SKU: "1000ML", "250GR"
        if (t.matches(Regex("""(?i)\d+(?:ml|l|kg|gr|g|pcs|pc|pack|ons|ltr)"""))) return false
        if (t.matches(Regex("""(?i)[A-Za-z]{1,4}-?\d{3,}[\w-]*"""))) return true
        if (t.matches(Regex("""(?i)\d{3,}[A-Za-z]{1,4}"""))) return true
        return false
    }

    private fun cleanItemName(raw: String): String {
        var name = raw.trim()
            .replace(numberedPrefixRegex, "") // hapus "1. " atau "2) "
            .replace(Regex("""^[-•*]\s+"""), "") // hapus bullet
        // Hapus SKU/barcode di awal atau akhir nama ("8991234567890 INDOMIE ...")
        while (name.contains(' ')) {
            val first = name.substringBefore(' ')
            if (!isSkuToken(first)) break
            name = name.substringAfter(' ').trim()
        }
        while (name.contains(' ')) {
            val last = name.substringAfterLast(' ')
            if (!isSkuToken(last)) break
            name = name.substringBeforeLast(' ').trim()
        }
        return name
            .replace(Regex("""\s+(?:@|x|X)$"""), "")
            .replace(Regex("""\s*[-:•]+\s*$"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .take(64)
    }

    private fun isValidItemName(name: String): Boolean {
        if (name.length < 2) return false
        val stripped = name
            .replace(Regex("""\b(?:rp|idr)\b\.?\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[\s.,\d\-+/\\|:*]+"""), "")
        val coreLetters = stripped.count { it.isLetter() }
        if (coreLetters < 2) return false
        val allLetters = name.count { it.isLetter() }
        val nonSpaceLength = name.count { !it.isWhitespace() }
        return allLetters >= 2 && allLetters * 2 >= nonSpaceLength
    }

    private fun parseQty(token: String): Double? {
        val clean = token.trim()
            .replace('O', '0')
            .replace('o', '0')
            .replace('l', '1')
            .replace('I', '1')
        val q = if (clean.contains('/')) {
            val parts = clean.split('/')
            if (parts.size != 2) return null
            val numerator = parts[0].toDoubleOrNull() ?: return null
            val denominator = parts[1].toDoubleOrNull() ?: return null
            if (denominator == 0.0) return null
            numerator / denominator
        } else {
            clean.replace(",", ".").toDoubleOrNull() ?: return null
        }
        return if (q in 0.001..10_000.0) Math.round(q * 1000.0) / 1000.0 else null
    }

    private fun extractAmounts(line: String): List<Long> {
        val result = mutableListOf<Long>()
        val sanitized = normalizeOcrNumberSpaces(line)
            .replace(dateRegex, " ")
            .replace(timeRegex, " ")
            .replace(anyPercentRegex, " ")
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
                // Baris item ber-harga bukan nama toko; bila header terpotong OCR,
                // item pertama tidak boleh ikut ter-skip sebagai "nama toko".
                !containsPriceLikeAmount(normalizeSpaces(normalizeOcrNumberSpaces(line))) &&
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
