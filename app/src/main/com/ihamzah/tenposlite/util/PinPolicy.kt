package com.ihamzah.tenposlite.util

/**
 * Aturan PIN baru dan pembatas percobaan PIN.
 * PIN aplikasi selalu 6 digit angka.
 */
object PinPolicy {
    const val PIN_LENGTH = 6

    /** Mengembalikan pesan kesalahan, atau null bila PIN boleh dipakai. */
    fun validateNewPin(pin: String, label: String = "PIN"): String? {
        if (pin.length != PIN_LENGTH || !pin.all { it.isDigit() }) {
            return "$label harus $PIN_LENGTH digit angka."
        }
        if (pin.all { it == pin[0] }) {
            return "$label terlalu mudah ditebak. Hindari angka yang sama semua."
        }
        val digits = pin.map { it.digitToInt() }
        val ascending = digits.zipWithNext().all { (a, b) -> b == a + 1 }
        val descending = digits.zipWithNext().all { (a, b) -> b == a - 1 }
        if (ascending || descending) {
            return "$label terlalu mudah ditebak. Hindari angka berurutan."
        }
        val firstHalf = pin.substring(0, 3)
        if (firstHalf == pin.substring(3)) {
            return "$label terlalu mudah ditebak. Hindari pola berulang."
        }
        if (pin.substring(0, 2).repeat(3) == pin) {
            return "$label terlalu mudah ditebak. Hindari pola berulang."
        }
        return null
    }

    fun validatePinPair(ownerPin: String, cashierPin: String): String? {
        validateNewPin(ownerPin, "PIN Owner")?.let { return it }
        validateNewPin(cashierPin, "PIN Kasir")?.let { return it }
        if (ownerPin == cashierPin) {
            return "PIN Owner dan PIN Kasir tidak boleh sama."
        }
        return null
    }
}

/**
 * Lockout sederhana per titik verifikasi PIN.
 * Setelah [maxFailures] kali salah berturut-turut, verifikasi dikunci
 * selama [lockMillis]. Keberhasilan mereset hitungan.
 */
class PinAttemptLimiter(
    private val maxFailures: Int = 5,
    private val lockMillis: Long = 60_000L
) {
    private var failures: Int = 0
    private var lockedUntilMillis: Long = 0L

    fun remainingLockMillis(now: Long = System.currentTimeMillis()): Long =
        (lockedUntilMillis - now).coerceAtLeast(0L)

    fun isLocked(now: Long = System.currentTimeMillis()): Boolean = remainingLockMillis(now) > 0L

    /** Catat kegagalan. Mengembalikan sisa waktu kunci dalam milidetik (0 bila belum terkunci). */
    fun recordFailure(now: Long = System.currentTimeMillis()): Long {
        if (isLocked(now)) return remainingLockMillis(now)
        failures += 1
        if (failures >= maxFailures) {
            lockedUntilMillis = now + lockMillis
            failures = 0
            return lockMillis
        }
        return 0L
    }

    fun recordSuccess() {
        failures = 0
        lockedUntilMillis = 0L
    }

    fun failuresLeft(): Int = (maxFailures - failures).coerceAtLeast(0)

    fun failedAttempts(): Int = failures

    fun lockedUntilMillis(): Long = lockedUntilMillis

    fun restore(failedAttempts: Int, lockedUntilMillis: Long) {
        failures = failedAttempts.coerceIn(0, maxFailures)
        this.lockedUntilMillis = lockedUntilMillis.coerceAtLeast(0L)
    }
}
