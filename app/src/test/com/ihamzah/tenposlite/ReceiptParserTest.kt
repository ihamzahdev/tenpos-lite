package com.ihamzah.tenposlite

import com.ihamzah.tenposlite.util.OcrTextLine
import com.ihamzah.tenposlite.util.ReceiptParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptParserTest {

    @Test
    fun parseRupiah_handlesOcrNoiseAndRejectsInvalidTokens() {
        assertEquals(18_000L, ReceiptParser.parseRupiah("18.OOO"))
        assertEquals(15_000L, ReceiptParser.parseRupiah("l5.000,-"))
        assertEquals(34_000L, ReceiptParser.parseRupiah("Rp 34.000,00"))
        assertEquals(12_500L, ReceiptParser.parseRupiah("I2,500.00"))
        assertNull(ReceiptParser.parseRupiah("-0 %"))
        assertNull(ReceiptParser.parseRupiah("10%"))
        assertNull(ReceiptParser.parseRupiah("081234567890"))
        assertNull(ReceiptParser.parseRupiah("6281234567890"))
        assertNull(ReceiptParser.parseRupiah("1234567890"))
        assertNull(ReceiptParser.parseRupiah("28/12/2026"))
        assertNull(ReceiptParser.parseRupiah("14:30"))
    }

    @Test
    fun parseReceiptText_handlesAllFourPatternsInOneReceipt() {
        val sample = """
            TOKO BAHAN KUE MAKMUR
            Jl. Merdeka No. 10 Bandung
            Telp: 0812-3456-7890
            28/12/2026 10:15
            ==============================
            Brg Qty @Harga
            ------------------------------
            COKLAT FILLING 250G/PCK
            2 x 9.000 -0 % 18.000
            Minyak Goreng 2L   1   34.000   34.000
            Indomie Goreng 5x 3.000 15.000
            Gula Pasir 1kg        17.500
            Plastik Kresek         2.000
            2 Kopi Susu Gula Aren 36.000
            ------------------------------
            Subtotal              122.500
            PPN 0%                      0
            TOTAL                 122.500
            Tunai                 150.000
            Kembali                27.500
            Terima Kasih!
        """.trimIndent()

        val result = ReceiptParser.parseReceiptText(sample)
        assertEquals(122_500L, result.totalNota)
        assertEquals(6, result.items.size)

        // Pola A: 2-baris
        assertEquals("COKLAT FILLING 250G/PCK", result.items[0].name)
        assertEquals(2.0, result.items[0].qty, 0.001)
        assertEquals(9_000L, result.items[0].unitPrice)
        assertEquals(18_000L, result.items[0].subtotal)

        // Pola B2: 1-baris lengkap spasi
        assertEquals("Minyak Goreng 2L", result.items[1].name)
        assertEquals(1.0, result.items[1].qty, 0.001)
        assertEquals(34_000L, result.items[1].unitPrice)
        assertEquals(34_000L, result.items[1].subtotal)

        // Pola B1: 1-baris lengkap dengan x
        assertEquals("Indomie Goreng", result.items[2].name)
        assertEquals(5.0, result.items[2].qty, 0.001)
        assertEquals(3_000L, result.items[2].unitPrice)
        assertEquals(15_000L, result.items[2].subtotal)

        // Pola C: 1-baris sederhana
        assertEquals("Gula Pasir 1kg", result.items[3].name)
        assertEquals(1.0, result.items[3].qty, 0.001)
        assertEquals(17_500L, result.items[3].subtotal)

        assertEquals("Plastik Kresek", result.items[4].name)
        assertEquals(1.0, result.items[4].qty, 0.001)
        assertEquals(2_000L, result.items[4].subtotal)

        // Pola D: Qty di awal baris
        assertEquals("Kopi Susu Gula Aren", result.items[5].name)
        assertEquals(2.0, result.items[5].qty, 0.001)
        assertEquals(18_000L, result.items[5].unitPrice)
        assertEquals(36_000L, result.items[5].subtotal)
    }

    @Test
    fun parseReceiptText_keepsTotalNotaWhenNoItemsMatch() {
        val sample = """
            WARUNG BAROKAH
            Telp: 081299998888
            Invoice #INV-20261228
            TOTAL Rp 45.OOO,-
            TUNAI Rp 50.000
            KEMBALI Rp 5.000
        """.trimIndent()

        val result = ReceiptParser.parseReceiptText(sample)
        assertTrue(result.items.isEmpty())
        assertEquals(45_000L, result.totalNota)
    }

    @Test
    fun parseRupiah_handlesSpacedAndDecimalRupiah() {
        assertEquals(2_000L, ReceiptParser.parseRupiah("Rp 2. 000, 00"))
        assertEquals(29_000L, ReceiptParser.parseRupiah("29. 000, 00"))
        assertEquals(12_000L, ReceiptParser.parseRupiah("Rp 12.000,00"))
        assertEquals(3_500L, ReceiptParser.parseRupiah("Rp 3.500,00"))
    }

    @Test
    fun parseReceiptText_risolSuperFormatExactFourItems() {
        val sample = """
            RISOL SUPER
            Jl. Melati No. 8
            15/12/2026 16:40
            ------------------------------
            LUMPIA BIHUN
            6x Rp 2. 000, 00   Rp 12. 000, 00
            Rp 12.000,00
            RISOL COKLAT PISANG
            2x Rp 3.500,00   Rp 7.000,00
            Rp
            Rp 3.
            TAHU JELETOT
            1x Rp 3.000,00   Rp 3.000,00
            Rp 0,00
            43.000
            RISOL MENTAI
            2x Rp 3.500,00   Rp 7.000,00
            ------------------------------
            TOTAL Rp 29. 000, 00
            TUNAI Rp 50.000,00
            KEMBALI Rp 21.000,00
            Terima Kasih
        """.trimIndent()

        val result = ReceiptParser.parseReceiptText(sample)
        assertEquals(4, result.items.size)

        assertEquals("LUMPIA BIHUN", result.items[0].name)
        assertEquals(6.0, result.items[0].qty, 0.001)
        assertEquals(2_000L, result.items[0].unitPrice)
        assertEquals(12_000L, result.items[0].subtotal)

        assertEquals("RISOL COKLAT PISANG", result.items[1].name)
        assertEquals(2.0, result.items[1].qty, 0.001)
        assertEquals(3_500L, result.items[1].unitPrice)
        assertEquals(7_000L, result.items[1].subtotal)

        assertEquals("TAHU JELETOT", result.items[2].name)
        assertEquals(1.0, result.items[2].qty, 0.001)
        assertEquals(3_000L, result.items[2].unitPrice)
        assertEquals(3_000L, result.items[2].subtotal)

        assertEquals("RISOL MENTAI", result.items[3].name)
        assertEquals(2.0, result.items[3].qty, 0.001)
        assertEquals(3_500L, result.items[3].unitPrice)
        assertEquals(7_000L, result.items[3].subtotal)

        assertEquals(29_000L, result.items.sumOf { it.subtotal })
        assertEquals(29_000L, result.totalNota)
    }

    @Test
    fun parseReceiptText_minimarketSevenItemsOneLineEach() {
        // Nota minimarket sintetis: 7 item, semuanya satu baris, dengan variasi
        // barcode/SKU di awal, qty desimal kg, koma ribuan, Rp menempel, diskon sebaris.
        val sample = """
            ALFAMART
            Jl. Kenanga No. 5
            31/12/2026 09:15
            ==============================
            8992696401234 INDOMIE GORENG 85G 2 x 3.500 7.000
            AQUA 600ML 1 4.500 4.500
            123456 SUSU UHT COKLAT 2 x Rp5.000 Rp10.000
            AYAM BROILER 0,75 kg x 32.000 24.000
            TELUR AYAM 1,5 KG 28.000 42.000
            ROTI TAWAR 1 15,000 15,000
            KOPI BUBUK 2 x 12.500 25.000 DISC -2.000
            ------------------------------
            TOTAL 125.500
            TUNAI 150.000
            KEMBALI 24.500
        """.trimIndent()

        val result = ReceiptParser.parseReceiptText(sample)
        assertEquals(7, result.items.size)
        assertEquals(125_500L, result.items.sumOf { it.subtotal })
        assertEquals(125_500L, result.totalNota)

        // Barcode di awal dibuang dari nama
        assertEquals("INDOMIE GORENG 85G", result.items[0].name)
        assertEquals(2.0, result.items[0].qty, 0.001)
        assertEquals(3_500L, result.items[0].unitPrice)
        assertEquals(7_000L, result.items[0].subtotal)

        assertEquals("AQUA 600ML", result.items[1].name)
        assertEquals(1.0, result.items[1].qty, 0.001)
        assertEquals(4_500L, result.items[1].subtotal)

        // SKU angka di awal dibuang, Rp menempel terbaca
        assertEquals("SUSU UHT COKLAT", result.items[2].name)
        assertEquals(2.0, result.items[2].qty, 0.001)
        assertEquals(5_000L, result.items[2].unitPrice)
        assertEquals(10_000L, result.items[2].subtotal)

        // Qty desimal kg dengan x
        assertEquals("AYAM BROILER", result.items[3].name)
        assertEquals(0.75, result.items[3].qty, 0.001)
        assertEquals(32_000L, result.items[3].unitPrice)
        assertEquals(24_000L, result.items[3].subtotal)

        // Qty desimal kg tanpa x (kolom spasi)
        assertEquals("TELUR AYAM", result.items[4].name)
        assertEquals(1.5, result.items[4].qty, 0.001)
        assertEquals(28_000L, result.items[4].unitPrice)
        assertEquals(42_000L, result.items[4].subtotal)

        // Koma sebagai pemisah ribuan
        assertEquals("ROTI TAWAR", result.items[5].name)
        assertEquals(15_000L, result.items[5].unitPrice)
        assertEquals(15_000L, result.items[5].subtotal)

        // Diskon sebaris mengurangi subtotal, barisnya tidak dibuang
        assertEquals("KOPI BUBUK", result.items[6].name)
        assertEquals(2.0, result.items[6].qty, 0.001)
        assertEquals(12_500L, result.items[6].unitPrice)
        assertEquals(23_000L, result.items[6].subtotal)
    }

    @Test
    fun parseReceiptText_twoLineMinimarketDiscountAndPromoSubtotal() {
        val sample = """
            TOKO MINIMARKET SEJAHTERA
            SABUN REFILL 400ML
            2 12.000 24.000
            Disc. -2.000
            OVOMALTINE 300G 1 45.000 40.000
            TEH BOTOL 450ML 3 x 5. 000 15. 000
            BERAS PREMIUM 5KG 65.000 65.000
            ES TEH MANIS 2 5.000 7.500
            KOPI SACHET 2 x 5.000 9.000 DISC 1.000
            TOTAL 158.500
        """.trimIndent()

        val result = ReceiptParser.parseReceiptText(sample)
        assertEquals(6, result.items.size)
        assertEquals(158_500L, result.items.sumOf { it.subtotal })
        assertEquals(158_500L, result.totalNota)

        // Nama dua baris + detail tanpa x, diskon di baris bawahnya diterapkan
        assertEquals("SABUN REFILL 400ML", result.items[0].name)
        assertEquals(2.0, result.items[0].qty, 0.001)
        assertEquals(12_000L, result.items[0].unitPrice)
        assertEquals(22_000L, result.items[0].subtotal)

        // Subtotal promo lebih kecil dari qty x harga tetap diterima
        assertEquals("OVOMALTINE 300G", result.items[1].name)
        assertEquals(40_000L, result.items[1].subtotal)

        // Spasi OCR di tengah angka ribuan
        assertEquals("TEH BOTOL 450ML", result.items[2].name)
        assertEquals(3.0, result.items[2].qty, 0.001)
        assertEquals(15_000L, result.items[2].subtotal)

        // Ukuran kemasan menempel bukan qty
        assertEquals("BERAS PREMIUM 5KG", result.items[3].name)
        assertEquals(1.0, result.items[3].qty, 0.001)
        assertEquals(65_000L, result.items[3].subtotal)

        assertEquals("ES TEH MANIS", result.items[4].name)
        assertEquals(2.0, result.items[4].qty, 0.001)
        assertEquals(7_500L, result.items[4].subtotal)

        // Subtotal tercetak sudah net (10.000 - 1.000), diskon tidak dikurangi dua kali
        assertEquals("KOPI SACHET", result.items[5].name)
        assertEquals(9_000L, result.items[5].subtotal)
    }

    @Test
    fun parseReceiptText_columnSplitBlocksArePairedBack() {
        // Bentuk teks bila blok nama dan blok angka terpisah (urutan blok ML Kit).
        val sample = """
            TOKO KELONTONG MAJU
            INDOMIE GORENG 85G
            AQUA 600ML
            GULA PASIR 1KG
            2 3.500 7.000
            1 4.500 4.500
            1 17.500 17.500
            TOTAL 29.500
        """.trimIndent()

        val result = ReceiptParser.parseReceiptText(sample)
        assertEquals(3, result.items.size)
        assertEquals("INDOMIE GORENG 85G", result.items[0].name)
        assertEquals(7_000L, result.items[0].subtotal)
        assertEquals("AQUA 600ML", result.items[1].name)
        assertEquals(4_500L, result.items[1].subtotal)
        assertEquals("GULA PASIR 1KG", result.items[2].name)
        assertEquals(17_500L, result.items[2].subtotal)
        assertEquals(29_500L, result.totalNota)
    }

    @Test
    fun mergeOcrLinesByRow_joinsNameAndNumberColumnsOnSameVisualRow() {
        // Blok nama datang duluan semua, blok angka menyusul; posisi Y yang sama
        // harus digabung kembali menjadi baris item utuh, urut kiri ke kanan.
        val merged = ReceiptParser.mergeOcrLinesByRow(
            listOf(
                OcrTextLine("INDOMIE GORENG 85G", left = 0, top = 0, right = 200, bottom = 20),
                OcrTextLine("AQUA 600ML", left = 0, top = 30, right = 200, bottom = 50),
                OcrTextLine("2 3.500 7.000", left = 220, top = 1, right = 400, bottom = 21),
                OcrTextLine("1 4.500 4.500", left = 220, top = 31, right = 400, bottom = 51)
            )
        )
        assertEquals(
            listOf(
                "INDOMIE GORENG 85G  2 3.500 7.000",
                "AQUA 600ML  1 4.500 4.500"
            ),
            merged
        )
    }

    @Test
    fun parseReceiptText_moreOneLineVariations() {
        val sample = """
            WARUNG MAKAN SEDERHANA
            1/2 AYAM KAMPUNG 40.000
            NASI BOX @15.000 x 2 30.000
            KERUPUK UDANG 3 9.000
            SAMBAL BOTOL 2 x Rp 8.500,00 Rp 17.000,00
            ABC12345 MINYAK GORENG 1 34.000 34.000 -4.000
            TOTAL 126.000
        """.trimIndent()

        val result = ReceiptParser.parseReceiptText(sample)
        assertEquals(5, result.items.size)
        assertEquals(126_000L, result.items.sumOf { it.subtotal })
        assertEquals(126_000L, result.totalNota)

        // Qty pecahan di awal baris
        assertEquals("AYAM KAMPUNG", result.items[0].name)
        assertEquals(0.5, result.items[0].qty, 0.001)
        assertEquals(40_000L, result.items[0].subtotal)

        // Harga satuan dulu, baru qty
        assertEquals("NASI BOX", result.items[1].name)
        assertEquals(2.0, result.items[1].qty, 0.001)
        assertEquals(15_000L, result.items[1].unitPrice)
        assertEquals(30_000L, result.items[1].subtotal)

        // Qty + subtotal tanpa harga satuan
        assertEquals("KERUPUK UDANG", result.items[2].name)
        assertEquals(3.0, result.items[2].qty, 0.001)
        assertEquals(3_000L, result.items[2].unitPrice)
        assertEquals(9_000L, result.items[2].subtotal)

        // Rp dengan desimal ,00
        assertEquals("SAMBAL BOTOL", result.items[3].name)
        assertEquals(8_500L, result.items[3].unitPrice)
        assertEquals(17_000L, result.items[3].subtotal)

        // SKU alfanumerik di awal + diskon minus di ujung baris
        assertEquals("MINYAK GORENG", result.items[4].name)
        assertEquals(30_000L, result.items[4].subtotal)
    }
}
