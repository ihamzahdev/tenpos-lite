package com.ihamzah.tenposlite.util

/**
 * Aturan PIN baru dan pembatas percobaan PIN.
 * PIN aplikasi 4-6 digit angka, bebas dipilih pengguna.
 */
object PinPolicy {
    const val PIN_MIN_LENGTH = 4
    const val PIN_MAX_LENGTH = 6

    /**
     * PIN bebas: 4-6 digit angka. Angka urut (1234), sama semua (1111),
     * atau pola berulang boleh dipakai sesuai pilihan pengguna; yang wajib
     * hanya konfirmasi PIN yang sama saat membuat/mengganti.
     * Mengembalikan pesan kesalahan, atau null bila PIN boleh dipakai.
     */
    fun validateNewPin(pin: String, label: String = "PIN"): String? {
        if (pin.length !in PIN_MIN_LENGTH..PIN_MAX_LENGTH || !pin.all { it.isDigit() }) {
            return "$label harus $PIN_MIN_LENGTH-$PIN_MAX_LENGTH digit angka."
        }
        return null
    }

    fun validatePinPair(ownerPin: String, cashierPin: String): String? {
        validateNewPin(ownerPin, "PIN Owner")?.let { return it }
        validateNewPin(cashierPin, "PIN Kasir")?.let { return it }
        // PIN sama membuat peran Owner/Kasir tidak bisa dibedakan saat login
        // dan elevasi Owner, jadi tetap ditolak khusus untuk mode tim.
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
