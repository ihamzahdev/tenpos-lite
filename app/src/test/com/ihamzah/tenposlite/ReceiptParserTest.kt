package com.ihamzah.tenposlite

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
}
