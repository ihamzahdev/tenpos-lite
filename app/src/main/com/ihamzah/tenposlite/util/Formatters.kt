package com.ihamzah.tenposlite.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

object Formatters {
    private val idLocale = Locale.forLanguageTag("id-ID")

    private val rupiahSymbols = DecimalFormatSymbols(idLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val rupiahFormatter = DecimalFormat("#,##0", rupiahSymbols)
    private val qtyFormatter = DecimalFormat("#,##0.###", rupiahSymbols)

    fun formatRupiah(amount: Long, withPrefix: Boolean = true): String {
        val sign = if (amount < 0) "-" else ""
        val formatted = rupiahFormatter.format(abs(amount))
        return if (withPrefix) "${sign}Rp$formatted" else "$sign$formatted"
    }

    fun formatQty(qty: Double): String {
        val cleaned = if (abs(qty - qty.toLong()) < 1e-6) qty.toLong().toDouble() else qty
        return qtyFormatter.format(cleaned)
    }

    fun formatHeaderDate(timeMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("EEEE, d MMM yyyy", idLocale)
        return sdf.format(Date(timeMillis))
    }

    fun formatDateTime(timeMillis: Long): String {
        val sdf = SimpleDateFormat("d MMM yyyy, HH:mm", idLocale)
        return sdf.format(Date(timeMillis))
    }

    fun formatDateShort(timeMillis: Long): String {
        val sdf = SimpleDateFormat("d MMM yyyy", idLocale)
        return sdf.format(Date(timeMillis))
    }

    fun formatTimeOnly(timeMillis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", idLocale)
        return sdf.format(Date(timeMillis))
    }

    fun formatFileDate(timeMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(timeMillis))
    }

    fun buildInvoiceNumber(sequence: Int, timeMillis: Long = System.currentTimeMillis()): String {
        val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(timeMillis))
        val seqPart = sequence.toString().padStart(3, '0')
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val randPart = (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "INV-$datePart-$seqPart-$randPart"
    }

    fun dayBounds(
        timeMillis: Long = System.currentTimeMillis(),
        timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
    ): Pair<Long, Long> {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_MONTH, 1)
        return start to cal.timeInMillis
    }

    fun startOfDaysAgo(daysAgo: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, -daysAgo)
        }
        return cal.timeInMillis
    }

    fun endOfDay(timeMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun parseRupiahInput(input: String): Long? {
        val digitsOnly = input.filter { it.isDigit() }
        return if (digitsOnly.isEmpty()) null else digitsOnly.toLongOrNull()
    }

    fun parseDecimalInput(input: String): Double? {
        val normalized = input.trim().replace(",", ".")
        return normalized.toDoubleOrNull()
    }
}
