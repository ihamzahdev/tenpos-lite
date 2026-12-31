package com.ihamzah.tenposlite

import com.ihamzah.tenposlite.data.CartItem
import com.ihamzah.tenposlite.data.ProductEntity
import com.ihamzah.tenposlite.util.CheckoutQtyInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Input qty langsung di checkout: pesanan besar (500 pcs) tanpa menekan
 * tombol + berulang, validasi bulat/desimal, nol/kosong, batas stok,
 * dan perhitungan total.
 */
class CheckoutQtyInputTest {

    private fun parsePcs(
        input: String,
        trackStock: Boolean = false,
        allowNegativeStock: Boolean = false,
        stock: Double = 0.0,
        sellPrice: Long = 3_000L
    ): CheckoutQtyInput.Result = CheckoutQtyInput.parse(
        input = input,
        allowsDecimal = false,
        unit = "pcs",
        trackStock = trackStock,
        allowNegativeStock = allowNegativeStock,
        stock = stock,
        sellPrice = sellPrice
    )

    private fun parseKg(
        input: String,
        trackStock: Boolean = false,
        stock: Double = 0.0,
        sellPrice: Long = 20_000L
    ): CheckoutQtyInput.Result = CheckoutQtyInput.parse(
        input = input,
        allowsDecimal = true,
        unit = "kg",
        trackStock = trackStock,
        allowNegativeStock = false,
        stock = stock,
        sellPrice = sellPrice
    )

    @Test
    fun qtyBesar500PcsValidDanTotalBenar() {
        val result = parsePcs("500")
        assertEquals(CheckoutQtyInput.Result.Valid(500.0), result)
        assertEquals(1_500_000L, CheckoutQtyInput.lineSubtotal(3_000L, 500.0))

        val item = CartItem(
            product = ProductEntity(name = "Tahu", categoryId = 1L, sellPrice = 3_000L),
            qty = 500.0
        )
        assertEquals(1_500_000L, item.subtotal)
    }

    @Test
    fun kosongBukanHapusItemDanNolStatusTersendiri() {
        assertEquals(CheckoutQtyInput.Result.Empty, parsePcs(""))
        assertEquals(CheckoutQtyInput.Result.Empty, parsePcs("   "))
        assertEquals(CheckoutQtyInput.Result.Zero, parsePcs("0"))
        assertEquals(CheckoutQtyInput.Result.Zero, parseKg("0,0"))
    }

    @Test
    fun pcsMenolakDesimalHurufDanNegatif() {
        assertTrue(parsePcs("1,5") is CheckoutQtyInput.Result.Invalid)
        assertTrue(parsePcs("1.5") is CheckoutQtyInput.Result.Invalid)
        assertTrue(parsePcs("abc") is CheckoutQtyInput.Result.Invalid)
        assertTrue(parsePcs("-5") is CheckoutQtyInput.Result.Invalid)
        assertTrue(parsePcs("5pcs") is CheckoutQtyInput.Result.Invalid)
    }

    @Test
    fun satuanDesimalMenerimaKomaDanTitik() {
        assertEquals(CheckoutQtyInput.Result.Valid(0.5), parseKg("0,5"))
        assertEquals(CheckoutQtyInput.Result.Valid(2.25), parseKg("2.25"))
        assertEquals(CheckoutQtyInput.Result.Valid(0.5), parseKg(",5"))
        assertEquals(CheckoutQtyInput.Result.Valid(12.0), parseKg("12"))
        assertTrue(parseKg("1,2345") is CheckoutQtyInput.Result.Invalid)
        assertTrue(parseKg("1,2,3") is CheckoutQtyInput.Result.Invalid)
        assertEquals(10_000L, CheckoutQtyInput.lineSubtotal(20_000L, 0.5))
    }

    @Test
    fun sanitizeMembuangHurufMinusDanPemisahKedua() {
        assertEquals("500", CheckoutQtyInput.sanitize("5a0-0", allowsDecimal = false))
        assertEquals("15", CheckoutQtyInput.sanitize("1,5", allowsDecimal = false))
        assertEquals("1,5", CheckoutQtyInput.sanitize("1.5", allowsDecimal = true))
        assertEquals("1,25", CheckoutQtyInput.sanitize("1,2,5", allowsDecimal = true))
        assertEquals("", CheckoutQtyInput.sanitize("-abc", allowsDecimal = true))
    }

    @Test
    fun qtyMelebihiStokDilacakDitolakDenganBatasnya() {
        val result = parsePcs("500", trackStock = true, stock = 30.0)
        assertTrue(result is CheckoutQtyInput.Result.ExceedsStock)
        result as CheckoutQtyInput.Result.ExceedsStock
        assertEquals(500.0, result.qty, 0.0)
        assertEquals(30.0, result.stock, 0.0)
        assertTrue(result.message.contains("30"))

        // Pas sebesar stok boleh; stok tidak dilacak boleh 500;
        // stok minus yang diizinkan owner juga boleh.
        assertEquals(
            CheckoutQtyInput.Result.Valid(30.0),
            parsePcs("30", trackStock = true, stock = 30.0)
        )
        assertEquals(
            CheckoutQtyInput.Result.Valid(500.0),
            parsePcs("500", trackStock = false, stock = 30.0)
        )
        assertEquals(
            CheckoutQtyInput.Result.Valid(500.0),
            parsePcs("500", trackStock = true, allowNegativeStock = true, stock = 30.0)
        )
        assertTrue(parseKg("2,5", trackStock = true, stock = 2.0)
            is CheckoutQtyInput.Result.ExceedsStock)
    }

    @Test
    fun qtyAbsurdDanOverflowHargaDitolak() {
        assertTrue(parsePcs("1000001") is CheckoutQtyInput.Result.Invalid)
        assertTrue(parsePcs("99999999999999999999") is CheckoutQtyInput.Result.Invalid)
        // Harga sangat besar: subtotal tidak boleh overflow Long.
        assertTrue(
            parsePcs("500", sellPrice = 10_000_000_000_000L)
                is CheckoutQtyInput.Result.Invalid
        )
        assertEquals(
            CheckoutQtyInput.Result.Valid(CheckoutQtyInput.MAX_QTY),
            parsePcs("1000000", sellPrice = 1_000L)
        )
    }

    @Test
    fun formatAwalFieldTanpaPemisahRibuan() {
        assertEquals("500", CheckoutQtyInput.formatForInput(500.0, allowsDecimal = false))
        assertEquals("1", CheckoutQtyInput.formatForInput(1.0, allowsDecimal = false))
        assertEquals("0,5", CheckoutQtyInput.formatForInput(0.5, allowsDecimal = true))
        assertEquals("1234,5", CheckoutQtyInput.formatForInput(1234.5, allowsDecimal = true))
        assertEquals("2", CheckoutQtyInput.formatForInput(2.0, allowsDecimal = true))
    }
}
