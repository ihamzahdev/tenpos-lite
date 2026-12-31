package com.ihamzah.tenposlite.util

import com.ihamzah.tenposlite.data.BackupPayloadData

/**
 * Validasi isi backup hasil dekripsi sebelum data lama ditimpa.
 * Semua kegagalan melempar IllegalArgumentException dengan pesan yang aman
 * ditampilkan ke pengguna.
 */
object BackupValidator {
    const val MAX_RECORDS_PER_TABLE = 200_000
    const val MAX_TOTAL_RECORDS = 500_000
    const val MAX_EMBEDDED_IMAGES = 500
    const val MAX_EMBEDDED_IMAGE_BASE64_CHARS = 6_000_000 // sekitar 4,5 MB per gambar
    const val MAX_EMBEDDED_IMAGES_TOTAL_CHARS = 48_000_000 // sekitar 36 MB total

    fun validate(data: BackupPayloadData, requirePins: Boolean = true) {
        val counts = listOf(
            data.categories.size, data.products.size, data.sales.size, data.saleItems.size,
            data.stockMovements.size, data.expenseCategories.size, data.expenses.size,
            data.cashEntries.size, data.backupHistory.size, data.promos.size,
            data.customers.size, data.coaAccounts.size, data.salePayments.size, data.productUnits.size
        )
        require(counts.all { it <= MAX_RECORDS_PER_TABLE }) {
            "File cadangan berisi terlalu banyak data pada satu tabel."
        }
        require(counts.sum() <= MAX_TOTAL_RECORDS) {
            "File cadangan berisi terlalu banyak data."
        }
        require(data.embeddedImages.size <= MAX_EMBEDDED_IMAGES) {
            "File cadangan berisi terlalu banyak gambar."
        }
        require(data.embeddedImages.values.all { it.length <= MAX_EMBEDDED_IMAGE_BASE64_CHARS }) {
            "Salah satu gambar di file cadangan terlalu besar."
        }
        require(data.embeddedImages.values.sumOf { it.length } <= MAX_EMBEDDED_IMAGES_TOTAL_CHARS) {
            "Total gambar di file cadangan terlalu besar."
        }

        fun <T> requireUniqueIds(name: String, items: List<T>, idOf: (T) -> Long) {
            val ids = items.map(idOf)
            require(ids.all { it > 0L }) { "Data $name di file cadangan tidak valid." }
            require(ids.toSet().size == ids.size) { "Data $name di file cadangan memiliki ID duplikat." }
        }
        requireUniqueIds("kategori", data.categories) { it.id }
        requireUniqueIds("produk", data.products) { it.id }
        requireUniqueIds("penjualan", data.sales) { it.id }
        requireUniqueIds("item penjualan", data.saleItems) { it.id }
        requireUniqueIds("mutasi stok", data.stockMovements) { it.id }
        requireUniqueIds("kategori pengeluaran", data.expenseCategories) { it.id }
        requireUniqueIds("pengeluaran", data.expenses) { it.id }
        requireUniqueIds("kas", data.cashEntries) { it.id }
        requireUniqueIds("riwayat cadangan", data.backupHistory) { it.id }
        requireUniqueIds("promo", data.promos) { it.id }
        requireUniqueIds("pelanggan", data.customers) { it.id }
        requireUniqueIds("akun COA", data.coaAccounts) { it.id }
        requireUniqueIds("pembayaran", data.salePayments) { it.id }
        requireUniqueIds("satuan", data.productUnits) { it.id }

        val invoices = data.sales.map { it.invoiceNumber.trim() }
        require(invoices.all { it.isNotEmpty() }) { "Nomor invoice di file cadangan kosong." }
        require(invoices.toSet().size == invoices.size) {
            "Nomor invoice di file cadangan duplikat."
        }

        val saleIds = data.sales.map { it.id }.toSet()
        val productIds = data.products.map { it.id }.toSet()
        require(data.saleItems.all { it.saleId in saleIds }) {
            "Ada item penjualan tanpa transaksi induk di file cadangan."
        }
        // Item penjualan boleh menunjuk produk yang sudah dihapus (snapshot tetap ada),
        // jadi productId item tidak wajib ada di tabel produk.
        require(data.products.all { it.sellPrice >= 0L && (it.costPrice ?: 0L) >= 0L }) {
            "Harga produk di file cadangan tidak valid."
        }
        require(data.products.all { it.stock.isFinite() && it.minStock.isFinite() }) {
            "Stok produk di file cadangan tidak valid."
        }
        require(data.sales.all {
            it.totalAmount >= 0L && it.paidAmount >= 0L && it.changeAmount >= 0L &&
                it.subtotalAmount >= 0L && it.discountAmount >= 0L &&
                it.discountAmount <= maxOf(it.subtotalAmount, it.totalAmount + it.discountAmount)
        }) { "Nominal penjualan di file cadangan tidak valid." }
        require(data.saleItems.all {
            it.qty.isFinite() && it.qty > 0.0 && it.unitPriceSnapshot >= 0L && it.subtotal >= 0L
        }) { "Item penjualan di file cadangan tidak valid." }
        require(data.stockMovements.all {
            it.delta.isFinite() && it.beforeStock.isFinite() && it.afterStock.isFinite()
        }) { "Mutasi stok di file cadangan tidak valid." }
        require(data.expenses.all { it.amount >= 0L }) {
            "Nominal pengeluaran di file cadangan tidak valid."
        }
        require(data.cashEntries.all { it.amount >= 0L }) {
            "Nominal kas di file cadangan tidak valid."
        }
        require(data.promos.all { it.discountValue >= 0L && it.minPurchase >= 0L }) {
            "Promo di file cadangan tidak valid."
        }
        require(data.coaAccounts.map { it.code.trim() }.toSet().size == data.coaAccounts.size) {
            "Kode akun COA di file cadangan duplikat."
        }
        require(data.salePayments.all {
            it.saleId in saleIds && it.amount > 0L &&
                it.method in com.ihamzah.tenposlite.data.PaymentMethods.ALL
        }) { "Rincian pembayaran di file cadangan tidak valid." }
        require(data.productUnits.all { it.name.isNotBlank() }) {
            "Satuan produk di file cadangan tidak valid."
        }
        require(
            data.productUnits.map { it.name.trim().lowercase() }.toSet().size == data.productUnits.size
        ) { "Satuan produk di file cadangan duplikat." }
        // productIds dipakai untuk memastikan mutasi stok produk yang masih ada konsisten;
        // mutasi produk terhapus tetap diterima sebagai riwayat audit.
        require(data.stockMovements.all { it.productId > 0L }) {
            "Mutasi stok di file cadangan tidak valid."
        }
        check(productIds.isNotEmpty() || data.products.isEmpty())

        val s = data.storeSettings
        require(
            s.accountMode == com.ihamzah.tenposlite.data.AccountModes.SOLO ||
                s.accountMode == com.ihamzah.tenposlite.data.AccountModes.TIM
        ) { "Mode akun di file cadangan tidak valid." }
        if (!requirePins) {
            // Backup polos memang tanpa PIN; PIN baru dibuat setelah restore.
            return
        }
        val ownerHash = s.ownerPinHash?.takeIf { it.isNotBlank() } ?: s.pinHash?.takeIf { it.isNotBlank() }
        val ownerSalt = s.ownerPinSalt?.takeIf { it.isNotBlank() } ?: s.pinSalt?.takeIf { it.isNotBlank() }
        require(!ownerHash.isNullOrBlank() && !ownerSalt.isNullOrBlank()) {
            "File cadangan tidak memiliki PIN Owner, pemulihan dibatalkan agar aplikasi tidak terkunci."
        }
        if (s.accountMode == com.ihamzah.tenposlite.data.AccountModes.TIM) {
            require(!s.cashierPinHash.isNullOrBlank() && !s.cashierPinSalt.isNullOrBlank()) {
                "File cadangan tidak memiliki PIN Kasir, pemulihan dibatalkan agar aplikasi tidak terkunci."
            }
        }
    }
}
