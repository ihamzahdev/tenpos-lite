package com.ihamzah.tenposlite

import com.ihamzah.tenposlite.data.CashChannels
import com.ihamzah.tenposlite.data.CashEntryEntity
import com.ihamzah.tenposlite.data.CashEntryTypes
import com.ihamzah.tenposlite.data.CoaAccountEntity
import com.ihamzah.tenposlite.data.CoaGroups
import com.ihamzah.tenposlite.data.ExpenseEntity
import com.ihamzah.tenposlite.data.ExpenseItem
import com.ihamzah.tenposlite.data.ExpenseItemCodec
import com.ihamzah.tenposlite.data.SaleEntity
import com.ihamzah.tenposlite.data.SaleItemEntity
import com.ihamzah.tenposlite.data.SaleStatuses
import com.ihamzah.tenposlite.util.PrintExportUtil
import com.ihamzah.tenposlite.viewmodel.ProfitLossMode
import com.ihamzah.tenposlite.viewmodel.computeProfitLossReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProfitLossReportTest {

    private val now = 1_767_000_000_000L
    private val coaAccounts = listOf(
        CoaAccountEntity(id = 1L, code = "5-101", name = "Bahan Baku & Persediaan", group = CoaGroups.COGS),
        CoaAccountEntity(id = 2L, code = "6-102", name = "Listrik, Air & Internet", group = CoaGroups.OPEX)
    )

    private val sampleSales = listOf(
        SaleEntity(
            id = 10L,
            invoiceNumber = "INV-001",
            totalAmount = 90_000L,
            paidAmount = 100_000L,
            changeAmount = 10_000L,
            paymentMethod = "TUNAI",
            status = SaleStatuses.PAID,
            createdAt = now,
            subtotalAmount = 100_000L,
            discountAmount = 10_000L
        ),
        SaleEntity(
            id = 11L,
            invoiceNumber = "INV-002",
            totalAmount = 50_000L,
            paidAmount = 50_000L,
            changeAmount = 0L,
            paymentMethod = "TUNAI",
            status = SaleStatuses.VOID,
            createdAt = now,
            subtotalAmount = 50_000L,
            discountAmount = 0L
        )
    )

    private val sampleExpenses = listOf(
        ExpenseEntity(
            id = 1L,
            amount = 40_000L,
            categoryId = 1L,
            categoryNameSnapshot = "Bahan Baku",
            channel = CashChannels.TUNAI,
            merchantName = "Pasar Induk",
            note = "",
            receiptImagePath = null,
            rawOcrText = null,
            createdAt = now,
            itemsJson = ExpenseItemCodec.encode(
                listOf(
                    ExpenseItem(
                        name = "Tepung",
                        qty = 2.0,
                        unitPrice = 20_000L,
                        subtotal = 40_000L,
                        coaId = 1L,
                        coaCode = "5-101",
                        coaName = "Bahan Baku & Persediaan"
                    )
                )
            )
        ),
        ExpenseEntity(
            id = 2L,
            amount = 15_000L,
            categoryId = 2L,
            categoryNameSnapshot = "Operasional",
            channel = CashChannels.TUNAI,
            merchantName = "PLN",
            note = "",
            receiptImagePath = null,
            rawOcrText = null,
            createdAt = now,
            itemsJson = ExpenseItemCodec.encode(
                listOf(
                    ExpenseItem(
                        name = "Token Listrik",
                        qty = 1.0,
                        unitPrice = 15_000L,
                        subtotal = 15_000L,
                        coaId = 2L,
                        coaCode = "6-102",
                        coaName = "Listrik, Air & Internet"
                    )
                )
            )
        )
    )

    private val sampleCashEntries = listOf(
        CashEntryEntity(
            id = 1L,
            type = CashEntryTypes.PEMASUKAN_LAIN,
            direction = "IN",
            amount = 20_000L,
            channel = CashChannels.TUNAI,
            referenceId = "INC-1",
            description = "Pemasukan lain",
            createdAt = now
        )
    )

    @Test
    fun cashCoaMode_usesOnlyCoa5xxxAndNeverDoubleCountsProductHpp() {
        val saleItems = listOf(
            SaleItemEntity(
                id = 1L,
                saleId = 10L,
                productId = 1L,
                productNameSnapshot = "Risol",
                unitSnapshot = "pcs",
                unitPriceSnapshot = 50_000L,
                unitCostSnapshot = 12_000L,
                qty = 2.0,
                subtotal = 100_000L
            )
        )

        val report = computeProfitLossReport(
            periodLabel = "Hari Ini",
            mode = ProfitLossMode.CASH_COA,
            sales = sampleSales,
            saleItems = saleItems,
            expenses = sampleExpenses,
            cashEntries = sampleCashEntries,
            coaAccounts = coaAccounts,
            startMillis = now - 1_000L,
            endMillis = now + 1_000L
        )

        // Net Revenue = (100.000 - 10.000) + 20.000 = 110.000
        assertEquals(100_000L, report.grossSales)
        assertEquals(10_000L, report.totalDiscounts)
        assertEquals(20_000L, report.otherIncome)
        assertEquals(110_000L, report.netRevenue)

        // COGS in CASH_COA mode = 40.000 (5-101 only), product HPP 24.000 is reference only
        assertEquals(40_000L, report.coaCogsTotal)
        assertEquals(24_000L, report.productCogsTotal)
        assertEquals(40_000L, report.totalCogs)
        assertEquals(24_000L, report.productCostReference)
        assertFalse(report.hasIncompleteProductCost)

        // Gross Profit = 110.000 - 40.000 = 70.000; Net Profit = 70.000 - 15.000 = 55.000
        assertEquals(70_000L, report.grossProfit)
        assertEquals(15_000L, report.totalOpex)
        assertEquals(55_000L, report.netProfit)

        val csv = PrintExportUtil.generateProfitLossCsvUtf8(report).toString(Charsets.UTF_8)
        assertTrue(csv.contains("Mode Perhitungan: Mode Kas (Belanja Bahan)"))
        assertTrue(csv.contains("tidak ikut dikurangkan"))
    }

    @Test
    fun productHppMode_usesUnitCostSnapshotAndFlagsMissingHpp() {
        val saleItems = listOf(
            SaleItemEntity(
                id = 1L,
                saleId = 10L,
                productId = 1L,
                productNameSnapshot = "Risol",
                unitSnapshot = "pcs",
                unitPriceSnapshot = 25_000L,
                unitCostSnapshot = 10_000L,
                qty = 3.0,
                subtotal = 75_000L
            ),
            SaleItemEntity(
                id = 2L,
                saleId = 10L,
                productId = 2L,
                productNameSnapshot = "Lumpia Tanpa HPP",
                unitSnapshot = "pcs",
                unitPriceSnapshot = 25_000L,
                unitCostSnapshot = null,
                qty = 1.0,
                subtotal = 25_000L
            )
        )

        val report = computeProfitLossReport(
            periodLabel = "Hari Ini",
            mode = ProfitLossMode.PRODUCT_HPP_ACCRUAL,
            sales = sampleSales,
            saleItems = saleItems,
            expenses = sampleExpenses,
            cashEntries = sampleCashEntries,
            coaAccounts = coaAccounts,
            startMillis = now - 1_000L,
            endMillis = now + 1_000L
        )

        // COGS in PRODUCT_HPP_ACCRUAL mode = 3 * 10.000 = 30.000 (COA 5-xxx 40.000 NOT subtracted)
        assertEquals(110_000L, report.netRevenue)
        assertEquals(40_000L, report.coaCogsTotal)
        assertEquals(30_000L, report.productCogsTotal)
        assertEquals(30_000L, report.totalCogs)
        assertTrue(report.hasIncompleteProductCost)
        assertEquals(1, report.missingHppItemCount)

        // Gross Profit = 110.000 - 30.000 = 80.000; Net Profit = 80.000 - 15.000 = 65.000
        assertEquals(80_000L, report.grossProfit)
        assertEquals(15_000L, report.totalOpex)
        assertEquals(65_000L, report.netProfit)

        val csv = PrintExportUtil.generateProfitLossCsvUtf8(report).toString(Charsets.UTF_8)
        assertTrue(csv.contains("Mode Perhitungan: Mode HPP Produk (Modal Terjual)"))
        assertTrue(csv.contains("tidak mengurangi laba periode ini"))
        assertTrue(csv.contains("Beberapa produk belum ada HPP"))
    }
}
