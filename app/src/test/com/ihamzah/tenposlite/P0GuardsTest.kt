package com.ihamzah.tenposlite

import com.ihamzah.tenposlite.data.AccountModes
import com.ihamzah.tenposlite.data.AppliedDiscount
import com.ihamzah.tenposlite.data.BackupPayloadData
import com.ihamzah.tenposlite.data.CartItem
import com.ihamzah.tenposlite.data.CheckoutValidator
import com.ihamzah.tenposlite.data.DiscountTypes
import com.ihamzah.tenposlite.data.PaymentMethods
import com.ihamzah.tenposlite.data.ProductEntity
import com.ihamzah.tenposlite.data.SaleEntity
import com.ihamzah.tenposlite.data.SaleItemEntity
import com.ihamzah.tenposlite.data.StoreSettingsEntity
import com.ihamzah.tenposlite.util.BackupValidator
import com.ihamzah.tenposlite.util.PinAttemptLimiter
import com.ihamzah.tenposlite.util.PinPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class P0GuardsTest {

    private fun product(id: Long, price: Long = 10_000L) = ProductEntity(
        id = id,
        name = "Produk $id",
        categoryId = 1L,
        sellPrice = price
    )

    // --- PIN policy ---
    @Test
    fun pinPolicy_acceptsEasyPinsAndRejectsInvalidShape() {
        // PIN bebas 4-6 digit: urut, sama semua, dan pola berulang boleh.
        assertNull(PinPolicy.validateNewPin("1234"))
        assertNull(PinPolicy.validateNewPin("1111"))
        assertNull(PinPolicy.validateNewPin("12345"))
        assertNull(PinPolicy.validateNewPin("123456"))
        assertNull(PinPolicy.validateNewPin("654321"))
        assertNull(PinPolicy.validateNewPin("121212"))
        assertNull(PinPolicy.validateNewPin("482916"))

        assertNotNull(PinPolicy.validateNewPin("123")) // terlalu pendek
        assertNotNull(PinPolicy.validateNewPin("1234567")) // terlalu panjang
        assertNotNull(PinPolicy.validateNewPin("12a4")) // bukan angka
        assertNotNull(PinPolicy.validateNewPin("")) // kosong
    }

    @Test
    fun pinPolicy_rejectsEqualOwnerCashierPairOnly() {
        assertNull(PinPolicy.validatePinPair("1234", "1111"))
        assertNull(PinPolicy.validatePinPair("482916", "730154"))
        // Sama persis tetap ditolak agar peran Owner/Kasir bisa dibedakan.
        assertNotNull(PinPolicy.validatePinPair("1234", "1234"))
        assertNotNull(PinPolicy.validatePinPair("482916", "482916"))
    }

    @Test
    fun pinLimiter_locksAfterFiveFailuresAndResetsOnSuccess() {
        val limiter = PinAttemptLimiter(maxFailures = 5, lockMillis = 60_000L)
        val now = 1_000_000L
        repeat(4) { assertEquals(0L, limiter.recordFailure(now)) }
        assertFalse(limiter.isLocked(now))
        assertEquals(60_000L, limiter.recordFailure(now))
        assertTrue(limiter.isLocked(now + 1_000L))
        assertFalse(limiter.isLocked(now + 61_000L))
        limiter.recordFailure(now + 61_000L)
        limiter.recordSuccess()
        assertEquals(5, limiter.failuresLeft())
    }

    // --- Checkout validator ---
    @Test
    fun checkout_aggregatesDuplicateProducts() {
        val aggregated = CheckoutValidator.aggregateCart(
            listOf(
                CartItem(product(1L), 4.0),
                CartItem(product(1L), 4.0),
                CartItem(product(2L), 1.0)
            )
        )
        assertEquals(2, aggregated.size)
        assertEquals(8.0, aggregated.first { it.product.id == 1L }.qty, 0.0)
    }

    @Test
    fun checkout_rejectsEmptyCartAndInvalidQty() {
        assertThrowsIllegalArgument { CheckoutValidator.aggregateCart(emptyList()) }
        assertThrowsIllegalArgument {
            CheckoutValidator.aggregateCart(listOf(CartItem(product(1L), 0.0)))
        }
        assertThrowsIllegalArgument {
            CheckoutValidator.aggregateCart(listOf(CartItem(product(1L), -1.0)))
        }
        assertThrowsIllegalArgument {
            CheckoutValidator.aggregateCart(listOf(CartItem(product(1L), Double.NaN)))
        }
        assertThrowsIllegalArgument {
            CheckoutValidator.aggregateCart(listOf(CartItem(product(1L), Double.POSITIVE_INFINITY)))
        }
    }

    @Test
    fun checkout_discountRules() {
        assertEquals(
            10_000L,
            CheckoutValidator.discountAmount(
                100_000L,
                AppliedDiscount("Promo", DiscountTypes.PERCENT, 10L, 10_000L)
            )
        )
        assertThrowsIllegalArgument {
            CheckoutValidator.discountAmount(
                100_000L,
                AppliedDiscount("Promo", DiscountTypes.PERCENT, 101L, 0L)
            )
        }
        assertThrowsIllegalArgument {
            CheckoutValidator.discountAmount(
                50_000L,
                AppliedDiscount("Promo", DiscountTypes.FIXED, 60_000L, 60_000L)
            )
        }
        assertThrowsIllegalArgument {
            CheckoutValidator.discountAmount(
                50_000L,
                AppliedDiscount("Promo", DiscountTypes.FIXED, 5_000L, 5_000L, minPurchase = 100_000L)
            )
        }
        assertThrowsIllegalArgument {
            CheckoutValidator.discountAmount(
                50_000L,
                AppliedDiscount("Promo", "TIPE_ASING", 5_000L, 5_000L)
            )
        }
    }

    @Test
    fun checkout_cashMustCoverTotal() {
        CheckoutValidator.validateCashPayment(PaymentMethods.TUNAI, 100_000L, 100_000L)
        assertThrowsIllegalArgument {
            CheckoutValidator.validateCashPayment(PaymentMethods.TUNAI, 99_000L, 100_000L)
        }
        // Non-tunai tidak memeriksa uang tunai.
        CheckoutValidator.validateCashPayment(PaymentMethods.QRIS, 0L, 100_000L)
        assertThrowsIllegalArgument { CheckoutValidator.validatePaymentMethod("BITCOIN") }
    }

    // --- Backup validator ---
    private fun validPayload(): BackupPayloadData = BackupPayloadData(
        categories = emptyList(),
        products = listOf(product(1L)),
        sales = listOf(
            SaleEntity(
                id = 1L,
                invoiceNumber = "INV-20261230-001-ABCD",
                totalAmount = 10_000L,
                paidAmount = 10_000L,
                changeAmount = 0L,
                paymentMethod = PaymentMethods.TUNAI,
                subtotalAmount = 10_000L
            )
        ),
        saleItems = listOf(
            SaleItemEntity(
                id = 1L,
                saleId = 1L,
                productId = 1L,
                productNameSnapshot = "Produk 1",
                unitSnapshot = "pcs",
                unitPriceSnapshot = 10_000L,
                unitCostSnapshot = null,
                qty = 1.0,
                subtotal = 10_000L
            )
        ),
        stockMovements = emptyList(),
        expenseCategories = emptyList(),
        expenses = emptyList(),
        cashEntries = emptyList(),
        storeSettings = StoreSettingsEntity(
            ownerPinHash = "hash-owner",
            ownerPinSalt = "salt-owner",
            cashierPinHash = "hash-kasir",
            cashierPinSalt = "salt-kasir",
            onboardingCompleted = true,
            pinChangeRequired = false,
            accountMode = AccountModes.TIM
        ),
        backupHistory = emptyList()
    )

    @Test
    fun backupValidator_acceptsValidPayload() {
        BackupValidator.validate(validPayload())
    }

    @Test
    fun backupValidator_rejectsDuplicateInvoiceAndOrphanItem() {
        val duplicate = validPayload().let { data ->
            data.copy(sales = data.sales + data.sales.first().copy(id = 2L))
        }
        assertThrowsIllegalArgument { BackupValidator.validate(duplicate) }

        val orphan = validPayload().let { data ->
            data.copy(saleItems = data.saleItems.map { it.copy(saleId = 999L) })
        }
        assertThrowsIllegalArgument { BackupValidator.validate(orphan) }
    }

    @Test
    fun backupValidator_rejectsMissingPinAndInvalidQty() {
        val noPin = validPayload().let { data ->
            data.copy(
                storeSettings = data.storeSettings.copy(
                    ownerPinHash = null,
                    ownerPinSalt = null,
                    pinHash = null,
                    pinSalt = null
                )
            )
        }
        assertThrowsIllegalArgument { BackupValidator.validate(noPin) }

        val badQty = validPayload().let { data ->
            data.copy(saleItems = data.saleItems.map { it.copy(qty = Double.NaN) })
        }
        assertThrowsIllegalArgument { BackupValidator.validate(badQty) }
    }

    private fun assertThrowsIllegalArgument(block: () -> Unit) {
        try {
            block()
            fail("Seharusnya melempar IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // diharapkan
        }
    }
}
