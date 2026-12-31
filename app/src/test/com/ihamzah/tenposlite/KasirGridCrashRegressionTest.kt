package com.ihamzah.tenposlite

import com.ihamzah.tenposlite.data.CategoryEntity
import com.ihamzah.tenposlite.data.ProductEntity
import com.ihamzah.tenposlite.ui.screens.KasirGridKeys
import com.ihamzah.tenposlite.ui.screens.dedupeCategoriesForDisplay
import com.ihamzah.tenposlite.ui.screens.dedupeProductsForDisplay
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regresi crash 1.1.5 di Samsung A04:
 * "Place was called on a node which was placed already" di LazyVerticalGrid
 * kasir. Item header kini ber-key stabil, produk/kategori dideduplikasi
 * per id untuk tampilan, dan komposisi grid dibuat ulang saat switch
 * grid/list.
 */
class KasirGridKeysTest {

    private fun product(id: Long, name: String, categoryId: Long = 2L) = ProductEntity(
        id = id,
        name = name,
        categoryId = categoryId,
        sellPrice = 3_000L,
        trackStock = false
    )

    @Test
    fun duplicateProductIdsAndNames_produceUniqueDisplayKeys() {
        val products = listOf(
            product(1L, "TAHU BAKSO"),
            product(2L, "TAHU ISI AYAM"),
            product(2L, "TAHU ISI AYAM"), // duplikat id dari data contoh/import
            product(3L, "TAHU BAKSO"), // nama sama, id beda: tetap tampil
            product(0L, "TAHU JANDO"),
            product(0L, "TAHU SUSUR") // id 0 kedua tidak boleh key sama
        )
        val display = dedupeProductsForDisplay(products)
        assertEquals(listOf(1L, 2L, 3L, 0L), display.map { it.id })
        val keys = display.map { KasirGridKeys.product(it.id) }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun duplicateCategories_dedupedAndNamespacedFromProducts() {
        val categories = listOf(
            CategoryEntity(id = 1L, name = "MINUMAN"),
            CategoryEntity(id = 2L, name = "VARIAN"),
            CategoryEntity(id = 2L, name = "VARIAN")
        )
        val display = dedupeCategoriesForDisplay(categories)
        assertEquals(2, display.size)
        // Namespace berbeda: kategori id 2 tidak bertabrakan produk id 2,
        // dan chip "Semua" tidak bertabrakan kategori mana pun.
        assertEquals("category-2", KasirGridKeys.category(2L))
        assertEquals("product-2", KasirGridKeys.product(2L))
        assertEquals("category-all", KasirGridKeys.CATEGORY_ALL)
    }

    @Test
    fun headerKeys_areStableAndDistinct() {
        val headers = listOf(
            KasirGridKeys.SUMMARY,
            KasirGridKeys.RECEIVABLE,
            KasirGridKeys.SEARCH,
            KasirGridKeys.CATEGORIES,
            KasirGridKeys.EMPTY
        )
        assertEquals(headers.size, headers.toSet().size)
    }
}
