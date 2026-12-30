package com.ihamzah.tenposlite.data

/**
 * Data contoh opsional. Hanya dimuat bila pengguna memilihnya di onboarding
 * atau pengaturan. Semua nama berlabel [Contoh] dan mutasi stok awalnya
 * bertanda [SAMPLE_REFERENCE] agar bisa dihapus sekaligus.
 */
object SampleSeed {
    const val SAMPLE_REFERENCE = "SAMPLE_SEED"
    const val LEGACY_SAMPLE_REASON = "Stok awal produk contoh"

    data class SampleProduct(
        val name: String,
        val sku: String,
        val categoryName: String,
        val sellPrice: Long,
        val costPrice: Long,
        val stock: Double,
        val minStock: Double,
        val imageKey: String
    )

    val products: List<SampleProduct> = listOf(
        SampleProduct("[Contoh] Kopi", "CONTOH-MN-001", "[Contoh] Minuman", 8_000L, 3_500L, 40.0, 10.0, "img_prod_kopi"),
        SampleProduct("[Contoh] Roti", "CONTOH-SN-001", "[Contoh] Snack & Roti", 5_000L, 2_500L, 25.0, 6.0, "img_prod_roti"),
        SampleProduct("[Contoh] Teh", "CONTOH-MN-002", "[Contoh] Minuman", 4_000L, 1_500L, 50.0, 10.0, "img_prod_teh"),
        SampleProduct("[Contoh] Air Mineral", "CONTOH-MN-003", "[Contoh] Minuman", 3_000L, 1_800L, 60.0, 12.0, ""),
        SampleProduct("[Contoh] Nasi", "CONTOH-MK-001", "[Contoh] Makanan", 12_000L, 6_000L, 30.0, 8.0, "img_prod_nasi")
    )

    fun isSampleProduct(product: ProductEntity, movements: List<StockMovementEntity>): Boolean {
        if (product.sku.startsWith("CONTOH-")) return true
        return movements.any {
            it.productId == product.id &&
                (it.referenceId == SAMPLE_REFERENCE || it.reason == LEGACY_SAMPLE_REASON)
        }
    }
}
