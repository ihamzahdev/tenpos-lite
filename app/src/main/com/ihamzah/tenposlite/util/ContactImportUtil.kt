package com.ihamzah.tenposlite.util

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import com.ihamzah.tenposlite.data.DiscountTypes
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.roundToLong

object ContactImportUtil {

    /**
     * Normalizes Indonesian / international phone numbers to WhatsApp wa.me format
     * e.g. "0812-3456-7890" -> "6281234567890"
     *      "+62 812 3456 7890" -> "6281234567890"
     *      "006281234567890" -> "6281234567890"
     *      "81234567890" -> "6281234567890"
     */
    fun normalizeWaPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.startsWith("0062") -> "62" + digits.removePrefix("0062")
            digits.startsWith("620") -> "62" + digits.removePrefix("620")
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62" + digits.removePrefix("0")
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
    }

    fun formatWaDisplay(phone: String): String {
        val norm = normalizeWaPhone(phone)
        return if (norm.isBlank()) "" else "+$norm"
    }

    fun calculateDiscountAmount(subtotal: Long, discountType: String?, discountValue: Long): Long {
        if (subtotal <= 0L || discountValue <= 0L) return 0L
        return when (discountType) {
            DiscountTypes.PERCENT -> {
                val pct = discountValue.coerceIn(0L, 100L)
                ((subtotal * pct) / 100.0).roundToLong().coerceIn(0L, subtotal)
            }
            DiscountTypes.FIXED -> discountValue.coerceIn(0L, subtotal)
            else -> 0L
        }
    }

    /**
     * Extracts (name, normalizedWaPhone) from the zero-permission Android system
     * ContactsContract.CommonDataKinds.Phone ACTION_PICK result URI.
     */
    fun extractPickedPhoneContact(context: Context, contactUri: Uri): Pair<String, String>? {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        return try {
            context.contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                    val rawNumber = if (numIdx >= 0) cursor.getString(numIdx)?.trim().orEmpty() else ""
                    val normalized = normalizeWaPhone(rawNumber)
                    if (normalized.isBlank()) return null
                    (name.ifBlank { "Pelanggan" }) to normalized
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Reads a .vcf or .csv document URI picked via SAF (OpenDocument) and parses contacts.
     */
    fun parseContactsFile(context: Context, uri: Uri, displayName: String? = null): List<Pair<String, String>> {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
        }.orEmpty()
        if (text.isBlank()) return emptyList()

        val cleaned = text.removePrefix("\uFEFF")
        val lowerName = displayName?.lowercase().orEmpty()
        return if (lowerName.endsWith(".vcf") || cleaned.contains("BEGIN:VCARD", ignoreCase = true)) {
            parseVCardContacts(cleaned)
        } else {
            parseCsvContacts(cleaned)
        }
    }

    fun parseVCardContacts(content: String): List<Pair<String, String>> {
        val results = mutableListOf<Pair<String, String>>()
        // Unfold RFC 2426 / 6350 folded lines
        val unfolded = content
            .replace("\r\n ", "")
            .replace("\r\n\t", "")
            .replace("\n ", "")
            .replace("\n\t", "")
            .replace("\r\n", "\n")
            .replace("\r", "\n")

        val cards = unfolded.split(Regex("(?i)BEGIN:VCARD"))
        for (card in cards) {
            if (!card.contains("END:VCARD", ignoreCase = true)) continue
            var fullName = ""
            var structuredName = ""
            val phones = mutableListOf<String>()

            card.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                when {
                    line.startsWith("FN", ignoreCase = true) && line.contains(":") -> {
                        val value = decodeVCardValue(line.substringBefore(":"), line.substringAfter(":"))
                        if (value.isNotBlank() && fullName.isBlank()) fullName = value
                    }
                    line.startsWith("N", ignoreCase = true) &&
                        (line.startsWith("N:", ignoreCase = true) || line.startsWith("N;", ignoreCase = true)) &&
                        line.contains(":") -> {
                        val value = decodeVCardValue(line.substringBefore(":"), line.substringAfter(":"))
                        val parts = value.split(";").map { it.trim() }.filter { it.isNotBlank() }
                        if (parts.isNotEmpty() && structuredName.isBlank()) {
                            // N:Last;First;Middle;Prefix;Suffix
                            structuredName = if (parts.size >= 2) "${parts[1]} ${parts[0]}".trim() else parts[0]
                        }
                    }
                    line.startsWith("TEL", ignoreCase = true) && line.contains(":") -> {
                        val rawPhone = line.substringAfter(":").trim()
                        val normalized = normalizeWaPhone(rawPhone)
                        if (normalized.length >= 8) {
                            phones.add(normalized)
                        }
                    }
                }
            }

            val finalName = fullName.ifBlank { structuredName }.ifBlank { "Pelanggan" }
            if (phones.isNotEmpty()) {
                results.add(finalName to phones.first())
            }
        }
        return results
    }

    private fun decodeVCardValue(meta: String, value: String): String {
        val raw = if (meta.contains("QUOTED-PRINTABLE", ignoreCase = true)) {
            decodeQuotedPrintableUtf8(value)
        } else {
            value
        }
        return raw.replace("\\,", ",").replace("\\;", ";").replace("\\n", " ").trim()
    }

    private fun decodeQuotedPrintableUtf8(input: String): String {
        val cleaned = input.replace("=", "%")
        return try {
            val out = mutableListOf<Byte>()
            var i = 0
            while (i < input.length) {
                if (input[i] == '=' && i + 2 < input.length) {
                    val hex = input.substring(i + 1, i + 3)
                    val b = hex.toIntOrNull(16)
                    if (b != null) {
                        out.add(b.toByte())
                        i += 3
                        continue
                    }
                }
                out.add(input[i].code.toByte())
                i++
            }
            String(out.toByteArray(), Charsets.UTF_8)
        } catch (_: Exception) {
            cleaned
        }
    }

    fun parseCsvContacts(content: String): List<Pair<String, String>> {
        val lines = content
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val delimiter = if (lines.first().count { it == ';' } > lines.first().count { it == ',' }) ';' else ','
        val firstRow = splitCsvLine(lines.first(), delimiter).map { it.trim().lowercase() }

        val nameIdx = firstRow.indexOfFirst {
            it == "name" || it == "nama" || it == "nama lengkap" || it == "full name" || it == "display name"
        }
        val firstNameIdx = firstRow.indexOfFirst { it == "first name" || it == "nama depan" || it == "given name" }
        val middleNameIdx = firstRow.indexOfFirst { it == "middle name" || it == "additional name" }
        val lastNameIdx = firstRow.indexOfFirst { it == "last name" || it == "nama belakang" || it == "family name" }
        val phoneIdx = firstRow.indexOfFirst {
            it.contains("phone") || it.contains("tel") || it.contains("hp") ||
                it.contains("wa") || it.contains("whatsapp") || it.contains("nomor") ||
                it.contains("mobile") || it.contains("cell")
        }

        val hasHeader = nameIdx >= 0 || firstNameIdx >= 0 || phoneIdx >= 0
        val startIndex = if (hasHeader) 1 else 0
        val results = mutableListOf<Pair<String, String>>()

        for (i in startIndex until lines.size) {
            val cols = splitCsvLine(lines[i], delimiter)
            if (cols.isEmpty()) continue

            val rawName = if (hasHeader) {
                when {
                    nameIdx >= 0 && cols.getOrNull(nameIdx)?.isNotBlank() == true -> cols[nameIdx].trim()
                    firstNameIdx >= 0 || lastNameIdx >= 0 -> listOfNotNull(
                        cols.getOrNull(firstNameIdx)?.trim()?.takeIf { it.isNotBlank() },
                        cols.getOrNull(middleNameIdx)?.trim()?.takeIf { it.isNotBlank() },
                        cols.getOrNull(lastNameIdx)?.trim()?.takeIf { it.isNotBlank() }
                    ).joinToString(" ")
                    else -> cols.firstOrNull()?.trim().orEmpty()
                }
            } else {
                cols.firstOrNull()?.trim().orEmpty()
            }

            val rawPhoneField = if (hasHeader && phoneIdx >= 0) {
                cols.getOrNull(phoneIdx).orEmpty()
            } else {
                cols.getOrNull(1).orEmpty()
            }
            // Google Contacts CSV sometimes packs multiple numbers separated by ":::"
            val firstPhone = rawPhoneField.split(":::").firstOrNull { it.any(Char::isDigit) }.orEmpty()
            val normalized = normalizeWaPhone(firstPhone)
            if (normalized.length >= 8) {
                results.add((rawName.ifBlank { "Pelanggan" }) to normalized)
            }
        }
        return results
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        result.add(sb.toString())
        return result
    }
}
