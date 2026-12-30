package com.ihamzah.tenposlite.data

/**
 * Validasi murni checkout di lapisan data.
 * DAO tetap memeriksa produk/stok segar dari database di dalam transaksi.
 */
object CheckoutValidator {

    /** Gabungkan item produk yang sama sebelum cek dan pengurangan stok. */
    fun aggregateCart(cartItems: List<CartItem>): List<CartItem> {
        require(cartItems.isNotEmpty()) { "Keranjang masih kosong." }
        val byProduct = LinkedHashMap<Long, CartItem>()
        for (item in cartItems) {
            validateQty(item.qty)
            val existing = byProduct[item.product.id]
            byProduct[item.product.id] = if (existing == null) {
                item
            } else {
                existing.copy(qty = roundQty(existing.qty + item.qty))
            }
        }
        return byProduct.values.toList()
    }

    fun validateQty(qty: Double) {
        require(qty.isFinite() && qty > 0.0) { "Jumlah item harus lebih dari 0." }
    }

    fun validatePaymentMethod(paymentMethod: String) {
        require(
            paymentMethod == PaymentMethods.TUNAI ||
                paymentMethod == PaymentMethods.QRIS ||
                paymentMethod == PaymentMethods.TRANSFER
        ) { "Metode pembayaran tidak dikenal." }
    }

    /**
     * Hitung diskon yang sah. Diskon tidak boleh negatif dan tidak boleh
     * melebihi subtotal; nilai yang melebihi ditolak, bukan diam-diam dipotong,
     * kecuali persen di atas 100 yang juga ditolak.
     */
    fun discountAmount(subtotalAmount: Long, appliedDiscount: AppliedDiscount?): Long {
        require(subtotalAmount >= 0L) { "Subtotal tidak valid." }
        if (appliedDiscount == null) return 0L
        require(appliedDiscount.minPurchase >= 0L) { "Syarat minimum belanja diskon tidak valid." }
        require(subtotalAmount >= appliedDiscount.minPurchase) {
            "Belanja belum mencapai minimum untuk diskon ini."
        }
        val amount = when (appliedDiscount.type) {
            DiscountTypes.PERCENT -> {
                require(appliedDiscount.value in 0L..100L) { "Diskon persen harus 0 sampai 100." }
                Math.round(subtotalAmount * (appliedDiscount.value / 100.0))
            }
            DiscountTypes.FIXED -> {
                require(appliedDiscount.value >= 0L) { "Diskon tidak boleh negatif." }
                appliedDiscount.value
            }
            else -> throw IllegalArgumentException("Tipe diskon tidak dikenal.")
        }
        require(amount in 0L..subtotalAmount) { "Diskon tidak boleh melebihi subtotal." }
        return amount
    }

    fun validateCashPayment(paymentMethod: String, paidAmount: Long, totalAmount: Long) {
        require(totalAmount >= 0L) { "Total transaksi tidak valid." }
        if (paymentMethod == PaymentMethods.TUNAI) {
            require(paidAmount >= totalAmount) { "Uang tunai kurang dari total belanja." }
        }
    }

    fun roundQty(qty: Double): Double = Math.round(qty * 1000.0) / 1000.0
}
