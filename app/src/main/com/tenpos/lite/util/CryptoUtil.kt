package com.tenpos.lite.util

import android.util.Base64
import com.tenpos.lite.BuildConfig
import com.tenpos.lite.data.BackupHistoryEntity
import com.tenpos.lite.data.BackupPayloadData
import com.tenpos.lite.data.CategoryEntity
import com.tenpos.lite.data.CashEntryEntity
import com.tenpos.lite.data.CoaAccountEntity
import com.tenpos.lite.data.CustomerEntity
import com.tenpos.lite.data.ExpenseCategoryEntity
import com.tenpos.lite.data.ExpenseEntity
import com.tenpos.lite.data.ProductEntity
import com.tenpos.lite.data.ProductUnitEntity
import com.tenpos.lite.data.SalePaymentEntity
import com.tenpos.lite.data.PromoEntity
import com.tenpos.lite.data.SaleEntity
import com.tenpos.lite.data.SaleItemEntity
import com.tenpos.lite.data.StockMovementEntity
import com.tenpos.lite.data.StoreSettingsEntity
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class DecryptedBackupPreview(
    val backupDateMillis: Long,
    val appVersion: String,
    val checksumShort: String,
    val totalRecords: Int,
    val data: BackupPayloadData,
    /** true = file lama terenkripsi kata sandi; false = JSON polos baru. */
    val isEncrypted: Boolean = false,
    /** true = backup polos tanpa PIN; setelah restore wajib buat PIN baru. */
    val requiresNewPin: Boolean = false
)

/** File cadangan lama terenkripsi tetapi kata sandi belum dimasukkan. */
class BackupNeedsPassphraseException :
    IllegalStateException("File cadangan lama ini terenkripsi. Masukkan kata sandinya untuk membuka.")

object CryptoUtil {
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128


    // Batas keamanan file backup agar file rusak/berniat jahat tidak membuat
    // aplikasi membaca atau bekerja tanpa batas.
    const val MAX_BACKUP_FILE_BYTES = 64 * 1024 * 1024
    private const val MIN_PBKDF2_ITERATIONS = 10_000
    private const val MAX_PBKDF2_ITERATIONS = 600_000
    private const val PIN_PBKDF2_ITERATIONS = 60_000
    private const val PIN_HASH_PREFIX = "pbkdf2"

    // --- PIN Hashing (PBKDF2-HMAC-SHA256, format lama tetap bisa diverifikasi) ---
    fun generateSaltHex(bytes: Int = 16): String {
        val salt = ByteArray(bytes)
        SecureRandom().nextBytes(salt)
        return salt.toHex()
    }

    /**
     * Hash PIN baru memakai PBKDF2-HMAC-SHA256.
     * Format tersimpan: "pbkdf2$<iterasi>$<hex>".
     */
    fun hashPin(pin: String, saltHex: String): String {
        val salt = hexToBytes(saltHex)
        val hashHex = pbkdf2HmacSha256(pin, salt, PIN_PBKDF2_ITERATIONS, KEY_LENGTH_BITS / 8).toHex()
        return "$PIN_HASH_PREFIX\$$PIN_PBKDF2_ITERATIONS\$$hashHex"
    }

    /**
     * PBKDF2-HMAC-SHA256 manual memakai Mac, karena SecretKeyFactory
     * "PBKDF2WithHmacSHA256" baru tersedia di API 26 sedangkan minSdk aplikasi 24.
     * Kata sandi diubah per karakter ke byte rendah, sama seperti PBEKeySpec,
     * agar file backup lama tetap bisa dibuka.
     */
    private fun pbkdf2HmacSha256(
        password: String,
        salt: ByteArray,
        iterations: Int,
        keyLengthBytes: Int
    ): ByteArray {
        val passwordBytes = ByteArray(password.length) { i -> (password[i].code and 0xFF).toByte() }
        val mac = javax.crypto.Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(passwordBytes, "HmacSHA256"))
        val hashLength = mac.macLength
        val blockCount = (keyLengthBytes + hashLength - 1) / hashLength
        val derived = ByteArray(blockCount * hashLength)
        for (block in 1..blockCount) {
            mac.update(salt)
            mac.update(byteArrayOf(
                (block ushr 24).toByte(), (block ushr 16).toByte(),
                (block ushr 8).toByte(), block.toByte()
            ))
            var u = mac.doFinal()
            val t = u.copyOf()
            for (i in 1 until iterations) {
                u = mac.doFinal(u)
                for (j in t.indices) {
                    t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
                }
            }
            System.arraycopy(t, 0, derived, (block - 1) * hashLength, hashLength)
        }
        return derived.copyOf(keyLengthBytes)
    }

    /** True bila hash tersimpan masih format lama (SHA-256 satu putaran). */
    fun pinHashNeedsUpgrade(expectedHash: String?): Boolean =
        !expectedHash.isNullOrBlank() && !expectedHash.startsWith("$PIN_HASH_PREFIX$")

    /**
     * Verifikasi PIN secara strict: hash/salt kosong selalu false.
     * Mendukung format baru PBKDF2 dan format lama SHA-256 agar instalasi
     * lama dan backup lama tetap bisa login, lalu hash di-upgrade saat
     * login berhasil.
     */
    fun verifyPinStrict(pin: String, expectedHash: String?, saltHex: String?): Boolean {
        if (pin.isBlank() || expectedHash.isNullOrBlank() || saltHex.isNullOrBlank()) return false
        val actual = if (expectedHash.startsWith("$PIN_HASH_PREFIX$")) {
            val parts = expectedHash.split("$")
            if (parts.size != 3) return false
            val iterations = parts[1].toIntOrNull() ?: return false
            if (iterations !in 1_000..MAX_PBKDF2_ITERATIONS) return false
            "$PIN_HASH_PREFIX\$$iterations\$" +
                pbkdf2HmacSha256(pin, hexToBytes(saltHex), iterations, KEY_LENGTH_BITS / 8).toHex()
        } else {
            // Format lama: SHA-256("$saltHex:$pin").
            val md = MessageDigest.getInstance("SHA-256")
            md.digest("$saltHex:$pin".toByteArray(Charsets.UTF_8)).toHex()
        }
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        require(clean.length % 2 == 0) { "Salt tidak valid." }
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    fun sha256Hex(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(text.toByteArray(Charsets.UTF_8)).toHex()
    }

    // --- Backup: JSON polos baru + backup lama terenkripsi (.posbackup) ---
    fun encryptBackup(data: BackupPayloadData, passphrase: String): Pair<ByteArray, String> {
        val dataJson = serializeData(data)
        val dataStr = dataJson.toString()
        val checksum = sha256Hex(dataStr)
        val createdAt = System.currentTimeMillis()

        val manifest = JSONObject().apply {
            put("app", "TenPOS")
            put("formatVersion", 2)
            put("appVersion", BuildConfig.VERSION_NAME)
            put("createdAt", createdAt)
            put("totalRecords", data.totalRecordCount())
            put("productsCount", data.products.size)
            put("salesCount", data.sales.size)
            put("expensesCount", data.expenses.size)
        }

        val inner = JSONObject().apply {
            put("manifest", manifest)
            put("checksumSha256", checksum)
            put("data", dataJson)
        }

        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        val secretKey = deriveAesKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(inner.toString().toByteArray(Charsets.UTF_8))

        val envelope = JSONObject().apply {
            put("format", "TENPOS_ENCRYPTED_BACKUP")
            put("version", 2)
            put("kdf", "PBKDF2WithHmacSHA256")
            put("iterations", PBKDF2_ITERATIONS)
            put("cipher", "AES-256-GCM")
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("ciphertext", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        }

        return envelope.toString().toByteArray(Charsets.UTF_8) to checksum.take(12).uppercase()
    }

    fun decryptBackup(fileBytes: ByteArray, passphrase: String): DecryptedBackupPreview {
        require(fileBytes.isNotEmpty()) { "File cadangan kosong." }
        require(fileBytes.size <= MAX_BACKUP_FILE_BYTES) {
            "File cadangan terlalu besar (maksimal ${MAX_BACKUP_FILE_BYTES / (1024 * 1024)} MB)."
        }
        val raw = String(fileBytes, Charsets.UTF_8)
        val envelope = JSONObject(raw)
        val format = envelope.optString("format")
        require(format == "TENPOS_ENCRYPTED_BACKUP") { "Format file backup tidak dikenali." }
        val version = envelope.optInt("version", 1)
        require(version in 1..2) { "Versi file cadangan tidak didukung." }
        require(envelope.optString("kdf", "PBKDF2WithHmacSHA256") == "PBKDF2WithHmacSHA256") {
            "Metode kunci file cadangan tidak didukung."
        }
        require(envelope.optString("cipher", "AES-256-GCM") == "AES-256-GCM") {
            "Metode enkripsi file cadangan tidak didukung."
        }
        val iterations = envelope.optInt("iterations", PBKDF2_ITERATIONS)
        require(iterations in MIN_PBKDF2_ITERATIONS..MAX_PBKDF2_ITERATIONS) {
            "Parameter keamanan file cadangan tidak wajar."
        }
        val saltText = envelope.getString("salt")
        val ivText = envelope.getString("iv")
        val ciphertextText = envelope.getString("ciphertext")
        require(saltText.length <= 128 && ivText.length <= 64) {
            "Parameter keamanan file cadangan tidak wajar."
        }
        require(ciphertextText.length <= MAX_BACKUP_FILE_BYTES) {
            "File cadangan terlalu besar."
        }
        val salt = Base64.decode(saltText, Base64.NO_WRAP)
        val iv = Base64.decode(ivText, Base64.NO_WRAP)
        require(salt.size in 16..64) { "Parameter keamanan file cadangan tidak wajar." }
        require(iv.size in 12..16) { "Parameter keamanan file cadangan tidak wajar." }
        val ciphertext = Base64.decode(ciphertextText, Base64.NO_WRAP)

        val secretKey = deriveAesKey(passphrase, salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plainBytes = cipher.doFinal(ciphertext)

        val inner = JSONObject(String(plainBytes, Charsets.UTF_8))
        val manifest = inner.getJSONObject("manifest")
        require(manifest.optInt("formatVersion", 1) in 1..2) {
            "Versi isi file cadangan tidak didukung."
        }
        val expectedChecksum = inner.getString("checksumSha256")
        val dataJson = inner.getJSONObject("data")
        val actualChecksum = sha256Hex(dataJson.toString())

        require(expectedChecksum == actualChecksum) { "Checksum tidak cocok! File backup kemungkinan rusak." }

        val payload = deserializeData(dataJson)
        BackupValidator.validate(payload)
        return DecryptedBackupPreview(
            backupDateMillis = manifest.optLong("createdAt", System.currentTimeMillis()),
            appVersion = manifest.optString("appVersion", ""),
            checksumShort = actualChecksum.take(12).uppercase(),
            totalRecords = payload.totalRecordCount(),
            data = payload,
            isEncrypted = true,
            requiresNewPin = false
        )
    }

    /**
     * Backup baru tanpa kata sandi: JSON polos yang disimpan pengguna ke
     * Google Drive pribadinya lewat file picker. PIN/hash TIDAK ikut —
     * hash PIN 4-6 digit di file polos praktis bisa ditebak offline —
     * jadi setelah restore pengguna wajib membuat PIN baru.
     */
    fun encodePlainBackup(data: BackupPayloadData): Pair<ByteArray, String> {
        val sanitized = data.copy(
            storeSettings = data.storeSettings.copy(
                pinHash = null,
                pinSalt = null,
                ownerPinHash = null,
                ownerPinSalt = null,
                cashierPinHash = null,
                cashierPinSalt = null,
                ownerPinFailedAttempts = 0,
                ownerPinLockedUntilMs = 0L,
                cashierPinFailedAttempts = 0,
                cashierPinLockedUntilMs = 0L,
                onboardingCompleted = true,
                pinChangeRequired = true
            )
        )
        val dataJson = serializeData(sanitized)
        val checksum = sha256Hex(dataJson.toString())
        val manifest = JSONObject().apply {
            put("app", "TenPOS")
            put("formatVersion", 3)
            put("appVersion", BuildConfig.VERSION_NAME)
            put("createdAt", System.currentTimeMillis())
            put("totalRecords", sanitized.totalRecordCount())
            put("productsCount", sanitized.products.size)
            put("salesCount", sanitized.sales.size)
            put("expensesCount", sanitized.expenses.size)
        }
        val envelope = JSONObject().apply {
            put("format", "TENPOS_PLAIN_BACKUP")
            put("version", 3)
            put("manifest", manifest)
            put("checksumSha256", checksum)
            put("data", dataJson)
        }
        return envelope.toString().toByteArray(Charsets.UTF_8) to checksum.take(12).uppercase()
    }

    fun isEncryptedBackup(fileBytes: ByteArray): Boolean {
        return runCatching {
            JSONObject(String(fileBytes, Charsets.UTF_8)).optString("format") ==
                "TENPOS_ENCRYPTED_BACKUP"
        }.getOrDefault(false)
    }

    /**
     * Buka backup polos baru maupun backup lama terenkripsi.
     * File terenkripsi tanpa kata sandi melempar [BackupNeedsPassphraseException].
     */
    fun decodeBackup(fileBytes: ByteArray, passphrase: String?): DecryptedBackupPreview {
        require(fileBytes.isNotEmpty()) { "File cadangan kosong." }
        require(fileBytes.size <= MAX_BACKUP_FILE_BYTES) {
            "File cadangan terlalu besar (maksimal ${MAX_BACKUP_FILE_BYTES / (1024 * 1024)} MB)."
        }
        val envelope = JSONObject(String(fileBytes, Charsets.UTF_8))
        return when (envelope.optString("format")) {
            "TENPOS_PLAIN_BACKUP" -> {
                require(envelope.optInt("version", 3) in 3..3) {
                    "Versi file cadangan tidak didukung."
                }
                val manifest = envelope.getJSONObject("manifest")
                val dataJson = envelope.getJSONObject("data")
                val actualChecksum = sha256Hex(dataJson.toString())
                require(envelope.getString("checksumSha256") == actualChecksum) {
                    "Checksum tidak cocok! File backup kemungkinan rusak."
                }
                val raw = deserializeData(dataJson)
                // Defensif: file polos tidak boleh membawa PIN/hash.
                val payload = raw.copy(
                    storeSettings = raw.storeSettings.copy(
                        pinHash = null,
                        pinSalt = null,
                        ownerPinHash = null,
                        ownerPinSalt = null,
                        cashierPinHash = null,
                        cashierPinSalt = null,
                        onboardingCompleted = true,
                        pinChangeRequired = true
                    )
                )
                BackupValidator.validate(payload, requirePins = false)
                DecryptedBackupPreview(
                    backupDateMillis = manifest.optLong("createdAt", System.currentTimeMillis()),
                    appVersion = manifest.optString("appVersion", ""),
                    checksumShort = actualChecksum.take(12).uppercase(),
                    totalRecords = payload.totalRecordCount(),
                    data = payload,
                    isEncrypted = false,
                    requiresNewPin = true
                )
            }
            "TENPOS_ENCRYPTED_BACKUP" -> {
                if (passphrase.isNullOrEmpty()) throw BackupNeedsPassphraseException()
                decryptBackup(fileBytes, passphrase)
            }
            else -> throw IllegalArgumentException("Format file backup tidak dikenali.")
        }
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray, iterations: Int = PBKDF2_ITERATIONS): SecretKeySpec {
        val keyBytes = pbkdf2HmacSha256(passphrase, salt, iterations, KEY_LENGTH_BITS / 8)
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    // --- JSON Serialization for all 10 entities ---
    private fun serializeData(d: BackupPayloadData): JSONObject = JSONObject().apply {
        put("categories", JSONArray().apply {
            d.categories.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("createdAt", it.createdAt)
                })
            }
        })
        put("products", JSONArray().apply {
            d.products.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("sku", it.sku)
                    put("categoryId", it.categoryId); put("sellPrice", it.sellPrice)
                    if (it.costPrice != null) put("costPrice", it.costPrice) else put("costPrice", JSONObject.NULL)
                    put("unit", it.unit); put("trackStock", it.trackStock)
                    put("stock", it.stock); put("minStock", it.minStock)
                    put("imageKey", it.imageKey); put("isActive", it.isActive)
                    put("createdAt", it.createdAt); put("updatedAt", it.updatedAt)
                })
            }
        })
        put("sales", JSONArray().apply {
            d.sales.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("invoiceNumber", it.invoiceNumber)
                    put("totalAmount", it.totalAmount); put("paidAmount", it.paidAmount)
                    put("changeAmount", it.changeAmount); put("paymentMethod", it.paymentMethod)
                    put("status", it.status)
                    put("voidReason", it.voidReason ?: JSONObject.NULL)
                    put("voidedAt", it.voidedAt ?: JSONObject.NULL)
                    put("note", it.note); put("createdAt", it.createdAt)
                    put("subtotalAmount", it.subtotalAmount)
                    put("discountName", it.discountName ?: JSONObject.NULL)
                    put("discountType", it.discountType ?: JSONObject.NULL)
                    put("discountValue", it.discountValue)
                    put("discountAmount", it.discountAmount)
                    put("customerName", it.customerName ?: JSONObject.NULL)
                    put("customerPhone", it.customerPhone ?: JSONObject.NULL)
                    put("voidApprovedBy", it.voidApprovedBy ?: JSONObject.NULL)
                })
            }
        })
        put("sale_items", JSONArray().apply {
            d.saleItems.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("saleId", it.saleId); put("productId", it.productId)
                    put("productNameSnapshot", it.productNameSnapshot)
                    put("unitSnapshot", it.unitSnapshot)
                    put("unitPriceSnapshot", it.unitPriceSnapshot)
                    put("unitCostSnapshot", it.unitCostSnapshot ?: JSONObject.NULL)
                    put("qty", it.qty); put("subtotal", it.subtotal)
                })
            }
        })
        put("stock_movements", JSONArray().apply {
            d.stockMovements.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("productId", it.productId)
                    put("productNameSnapshot", it.productNameSnapshot)
                    put("type", it.type); put("delta", it.delta)
                    put("beforeStock", it.beforeStock); put("afterStock", it.afterStock)
                    put("reason", it.reason); put("referenceId", it.referenceId ?: JSONObject.NULL)
                    put("createdAt", it.createdAt)
                })
            }
        })
        put("expense_categories", JSONArray().apply {
            d.expenseCategories.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("createdAt", it.createdAt)
                })
            }
        })
        put("expenses", JSONArray().apply {
            d.expenses.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("amount", it.amount)
                    put("categoryId", it.categoryId)
                    put("categoryNameSnapshot", it.categoryNameSnapshot)
                    put("channel", it.channel); put("merchantName", it.merchantName)
                    put("note", it.note)
                    put("receiptImagePath", it.receiptImagePath ?: JSONObject.NULL)
                    put("rawOcrText", it.rawOcrText ?: JSONObject.NULL)
                    put("createdAt", it.createdAt)
                    put("itemsJson", it.itemsJson ?: JSONObject.NULL)
                })
            }
        })
        put("cash_entries", JSONArray().apply {
            d.cashEntries.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("type", it.type); put("direction", it.direction)
                    put("channel", it.channel); put("amount", it.amount)
                    put("description", it.description)
                    put("referenceId", it.referenceId ?: JSONObject.NULL)
                    put("createdAt", it.createdAt)
                })
            }
        })
        put("store_settings", JSONObject().apply {
            val s = d.storeSettings
            put("id", 1); put("storeName", s.storeName); put("storeAddress", s.storeAddress)
            put("storePhone", s.storePhone)
            put("receiptFooter", s.receiptFooter)
            put("showLogoOnReceipt", s.showLogoOnReceipt)
            put("autoPrintReceipt", s.autoPrintReceipt)
            put("qrisImagePath", s.qrisImagePath ?: JSONObject.NULL)
            put("bankName", s.bankName); put("bankAccountNumber", s.bankAccountNumber)
            put("bankAccountHolder", s.bankAccountHolder)
            put("allowNegativeStock", s.allowNegativeStock)
            put("paperWidthMm", s.paperWidthMm)
            put("pinHash", s.pinHash ?: JSONObject.NULL)
            put("pinSalt", s.pinSalt ?: JSONObject.NULL)
            put("cashReconciledDiff", s.cashReconciledDiff)
            put("autoOpenWhatsAppAfterSale", s.autoOpenWhatsAppAfterSale)
            put("storeLogoPath", s.storeLogoPath ?: JSONObject.NULL)
            put("printMethod", s.printMethod)
            put("lastPrinterName", s.lastPrinterName ?: JSONObject.NULL)
            put("lastPrinterAddress", s.lastPrinterAddress ?: JSONObject.NULL)
            put("ownerPinHash", s.ownerPinHash ?: JSONObject.NULL)
            put("ownerPinSalt", s.ownerPinSalt ?: JSONObject.NULL)
            put("cashierPinHash", s.cashierPinHash ?: JSONObject.NULL)
            put("cashierPinSalt", s.cashierPinSalt ?: JSONObject.NULL)
            put("requirePinLoginOnLaunch", s.requirePinLoginOnLaunch)
            put("onboardingCompleted", s.onboardingCompleted)
            put("pinChangeRequired", s.pinChangeRequired)
            put("accountMode", s.accountMode)
            put("termsVersion", s.termsVersion)
            put("privacyVersion", s.privacyVersion)
            put("legalConsentAcceptedAtMs", s.legalConsentAcceptedAtMs)
            put("bugReportsEnabled", s.bugReportsEnabled)
        })
        put("embedded_images", JSONObject().apply {
            d.embeddedImages.forEach { (path, base64) -> put(path, base64) }
        })
        put("backup_history", JSONArray().apply {
            d.backupHistory.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("fileName", it.fileName)
                    put("action", it.action); put("recordCount", it.recordCount)
                    put("checksumShort", it.checksumShort); put("createdAt", it.createdAt)
                })
            }
        })
        put("promos", JSONArray().apply {
            d.promos.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("code", it.code)
                    put("discountType", it.discountType); put("discountValue", it.discountValue)
                    put("minPurchase", it.minPurchase); put("isActive", it.isActive)
                    put("createdAt", it.createdAt)
                })
            }
        })
        put("customers", JSONArray().apply {
            d.customers.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("phone", it.phone)
                    put("createdAt", it.createdAt)
                })
            }
        })
        put("sale_payments", JSONArray().apply {
            d.salePayments.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("saleId", it.saleId); put("method", it.method)
                    put("amount", it.amount); put("kind", it.kind); put("createdAt", it.createdAt)
                })
            }
        })
        put("product_units", JSONArray().apply {
            d.productUnits.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name)
                    put("allowsDecimal", it.allowsDecimal); put("isDefault", it.isDefault)
                    put("createdAt", it.createdAt)
                })
            }
        })
        put("coa_accounts", JSONArray().apply {
            d.coaAccounts.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("code", it.code); put("name", it.name)
                    put("group", it.group); put("isActive", it.isActive)
                    put("createdAt", it.createdAt)
                })
            }
        })
    }

    private fun deserializeData(json: JSONObject): BackupPayloadData {
        val categories = json.getJSONArray("categories").mapObj {
            CategoryEntity(it.getLong("id"), it.getString("name"), it.optLong("createdAt"))
        }
        val products = json.getJSONArray("products").mapObj {
            ProductEntity(
                id = it.getLong("id"),
                name = it.getString("name"),
                sku = it.optString("sku"),
                categoryId = it.getLong("categoryId"),
                sellPrice = it.getLong("sellPrice"),
                costPrice = if (it.isNull("costPrice")) null else it.getLong("costPrice"),
                unit = it.optString("unit", "pcs"),
                trackStock = it.optBoolean("trackStock", true),
                stock = it.optDouble("stock", 0.0),
                minStock = it.optDouble("minStock", 5.0),
                imageKey = it.optString("imageKey"),
                isActive = it.optBoolean("isActive", true),
                createdAt = it.optLong("createdAt"),
                updatedAt = it.optLong("updatedAt")
            )
        }
        val sales = json.getJSONArray("sales").mapObj {
            SaleEntity(
                id = it.getLong("id"),
                invoiceNumber = it.getString("invoiceNumber"),
                totalAmount = it.getLong("totalAmount"),
                paidAmount = it.getLong("paidAmount"),
                changeAmount = it.getLong("changeAmount"),
                paymentMethod = it.getString("paymentMethod"),
                status = it.optString("status", "PAID"),
                voidReason = if (it.isNull("voidReason")) null else it.getString("voidReason"),
                voidedAt = if (it.isNull("voidedAt")) null else it.getLong("voidedAt"),
                note = it.optString("note"),
                createdAt = it.optLong("createdAt"),
                subtotalAmount = it.optLong("subtotalAmount", 0L),
                discountName = if (!it.has("discountName") || it.isNull("discountName")) null else it.getString("discountName"),
                discountType = if (!it.has("discountType") || it.isNull("discountType")) null else it.getString("discountType"),
                discountValue = it.optLong("discountValue", 0L),
                discountAmount = it.optLong("discountAmount", 0L),
                customerName = if (!it.has("customerName") || it.isNull("customerName")) null else it.getString("customerName"),
                customerPhone = if (!it.has("customerPhone") || it.isNull("customerPhone")) null else it.getString("customerPhone"),
                voidApprovedBy = if (!it.has("voidApprovedBy") || it.isNull("voidApprovedBy")) null else it.getString("voidApprovedBy")
            )
        }
        val saleItems = json.getJSONArray("sale_items").mapObj {
            SaleItemEntity(
                id = it.getLong("id"),
                saleId = it.getLong("saleId"),
                productId = it.getLong("productId"),
                productNameSnapshot = it.getString("productNameSnapshot"),
                unitSnapshot = it.optString("unitSnapshot", "pcs"),
                unitPriceSnapshot = it.getLong("unitPriceSnapshot"),
                unitCostSnapshot = if (it.isNull("unitCostSnapshot")) null else it.getLong("unitCostSnapshot"),
                qty = it.getDouble("qty"),
                subtotal = it.getLong("subtotal")
            )
        }
        val stockMovements = json.getJSONArray("stock_movements").mapObj {
            StockMovementEntity(
                id = it.getLong("id"),
                productId = it.getLong("productId"),
                productNameSnapshot = it.getString("productNameSnapshot"),
                type = it.getString("type"),
                delta = it.getDouble("delta"),
                beforeStock = it.getDouble("beforeStock"),
                afterStock = it.getDouble("afterStock"),
                reason = it.optString("reason"),
                referenceId = if (it.isNull("referenceId")) null else it.getString("referenceId"),
                createdAt = it.optLong("createdAt")
            )
        }
        val expenseCategories = json.getJSONArray("expense_categories").mapObj {
            ExpenseCategoryEntity(it.getLong("id"), it.getString("name"), it.optLong("createdAt"))
        }
        val expenses = json.getJSONArray("expenses").mapObj {
            ExpenseEntity(
                id = it.getLong("id"),
                amount = it.getLong("amount"),
                categoryId = it.getLong("categoryId"),
                categoryNameSnapshot = it.getString("categoryNameSnapshot"),
                channel = it.optString("channel", "TUNAI"),
                merchantName = it.optString("merchantName"),
                note = it.optString("note"),
                receiptImagePath = if (it.isNull("receiptImagePath")) null else it.getString("receiptImagePath"),
                rawOcrText = if (it.isNull("rawOcrText")) null else it.getString("rawOcrText"),
                createdAt = it.optLong("createdAt"),
                itemsJson = if (!it.has("itemsJson") || it.isNull("itemsJson")) null else it.getString("itemsJson")
            )
        }
        val cashEntries = json.getJSONArray("cash_entries").mapObj {
            CashEntryEntity(
                id = it.getLong("id"),
                type = it.getString("type"),
                direction = it.getString("direction"),
                channel = it.getString("channel"),
                amount = it.getLong("amount"),
                description = it.optString("description"),
                referenceId = if (it.isNull("referenceId")) null else it.getString("referenceId"),
                createdAt = it.optLong("createdAt")
            )
        }
        val s = json.getJSONObject("store_settings")
        val settings = StoreSettingsEntity(
            id = 1,
            storeName = s.optString("storeName", ""),
            storeAddress = s.optString("storeAddress"),
            storePhone = s.optString("storePhone"),
            receiptFooter = s.optString("receiptFooter", "Terima kasih sudah berbelanja!"),
            showLogoOnReceipt = s.optBoolean("showLogoOnReceipt", true),
            autoPrintReceipt = s.optBoolean("autoPrintReceipt", false),
            qrisImagePath = if (s.isNull("qrisImagePath")) null else s.getString("qrisImagePath"),
            bankName = s.optString("bankName"),
            bankAccountNumber = s.optString("bankAccountNumber"),
            bankAccountHolder = s.optString("bankAccountHolder"),
            allowNegativeStock = s.optBoolean("allowNegativeStock", false),
            paperWidthMm = s.optInt("paperWidthMm", 58),
            pinHash = if (s.isNull("pinHash")) null else s.getString("pinHash"),
            pinSalt = if (s.isNull("pinSalt")) null else s.getString("pinSalt"),
            cashReconciledDiff = s.optLong("cashReconciledDiff", 0L),
            autoOpenWhatsAppAfterSale = s.optBoolean("autoOpenWhatsAppAfterSale", false),
            storeLogoPath = if (!s.has("storeLogoPath") || s.isNull("storeLogoPath")) null else s.getString("storeLogoPath"),
            printMethod = s.optString("printMethod", "SYSTEM_PRINT"),
            lastPrinterName = if (!s.has("lastPrinterName") || s.isNull("lastPrinterName")) null else s.getString("lastPrinterName"),
            lastPrinterAddress = if (!s.has("lastPrinterAddress") || s.isNull("lastPrinterAddress")) null else s.getString("lastPrinterAddress"),
            ownerPinHash = if (!s.has("ownerPinHash") || s.isNull("ownerPinHash")) null else s.getString("ownerPinHash"),
            ownerPinSalt = if (!s.has("ownerPinSalt") || s.isNull("ownerPinSalt")) null else s.getString("ownerPinSalt"),
            cashierPinHash = if (!s.has("cashierPinHash") || s.isNull("cashierPinHash")) null else s.getString("cashierPinHash"),
            cashierPinSalt = if (!s.has("cashierPinSalt") || s.isNull("cashierPinSalt")) null else s.getString("cashierPinSalt"),
            requirePinLoginOnLaunch = s.optBoolean("requirePinLoginOnLaunch", true),
            // Backup lama dibuat dari aplikasi yang sudah terpasang, jadi
            // onboarding dianggap selesai; PIN lama wajib diganti sekali.
            onboardingCompleted = s.optBoolean("onboardingCompleted", true),
            pinChangeRequired = s.optBoolean("pinChangeRequired", true),
            // Backup lama belum punya accountMode: turunkan dari ada/tidaknya
            // PIN Kasir agar mode solo/tim tetap masuk akal setelah restore.
            accountMode = s.optString("accountMode").takeIf {
                it == com.tenpos.lite.data.AccountModes.SOLO ||
                    it == com.tenpos.lite.data.AccountModes.TIM
            } ?: if (s.isNull("cashierPinHash") || s.optString("cashierPinHash").isBlank()) {
                com.tenpos.lite.data.AccountModes.SOLO
            } else {
                com.tenpos.lite.data.AccountModes.TIM
            },
            termsVersion = s.optString("termsVersion", ""),
            privacyVersion = s.optString("privacyVersion", ""),
            legalConsentAcceptedAtMs = s.optLong("legalConsentAcceptedAtMs", 0L),
            bugReportsEnabled = s.optBoolean("bugReportsEnabled", false)
        )
        val backupHistory = json.getJSONArray("backup_history").mapObj {
            BackupHistoryEntity(
                id = it.getLong("id"),
                fileName = it.getString("fileName"),
                action = it.getString("action"),
                recordCount = it.getInt("recordCount"),
                checksumShort = it.optString("checksumShort"),
                createdAt = it.optLong("createdAt")
            )
        }
        val promos = json.optJSONArray("promos")?.mapObj {
            PromoEntity(
                id = it.getLong("id"),
                name = it.getString("name"),
                code = it.optString("code"),
                discountType = it.optString("discountType", "PERCENT"),
                discountValue = it.optLong("discountValue", 0L),
                minPurchase = it.optLong("minPurchase", 0L),
                isActive = it.optBoolean("isActive", true),
                createdAt = it.optLong("createdAt")
            )
        } ?: emptyList()
        val customers = json.optJSONArray("customers")?.mapObj {
            CustomerEntity(
                id = it.getLong("id"),
                name = it.getString("name"),
                phone = it.optString("phone"),
                createdAt = it.optLong("createdAt")
            )
        } ?: emptyList()
        val coaAccounts = json.optJSONArray("coa_accounts")?.mapObj {
            CoaAccountEntity(
                id = it.getLong("id"),
                code = it.getString("code"),
                name = it.getString("name"),
                group = it.optString("group", "OPEX"),
                isActive = it.optBoolean("isActive", true),
                createdAt = it.optLong("createdAt")
            )
        } ?: emptyList()
        val salePayments = json.optJSONArray("sale_payments")?.mapObj {
            SalePaymentEntity(
                id = it.getLong("id"),
                saleId = it.getLong("saleId"),
                method = it.getString("method"),
                amount = it.getLong("amount"),
                kind = it.optString("kind", "FULL"),
                createdAt = it.optLong("createdAt")
            )
        } ?: emptyList()
        val productUnits = json.optJSONArray("product_units")?.mapObj {
            ProductUnitEntity(
                id = it.getLong("id"),
                name = it.getString("name"),
                allowsDecimal = it.optBoolean("allowsDecimal", false),
                isDefault = it.optBoolean("isDefault", false),
                createdAt = it.optLong("createdAt")
            )
        } ?: emptyList()
        val embeddedImages = json.optJSONObject("embedded_images")?.let { obj ->
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = obj.optString(key)
            }
            map
        } ?: emptyMap()
        return BackupPayloadData(
            categories = categories,
            products = products,
            sales = sales,
            saleItems = saleItems,
            stockMovements = stockMovements,
            expenseCategories = expenseCategories,
            expenses = expenses,
            cashEntries = cashEntries,
            storeSettings = settings,
            backupHistory = backupHistory,
            promos = promos,
            customers = customers,
            coaAccounts = coaAccounts,
            salePayments = salePayments,
            productUnits = productUnits,
            embeddedImages = embeddedImages
        )
    }

    private fun <T> JSONArray.mapObj(transform: (JSONObject) -> T): List<T> {
        val list = mutableListOf<T>()
        for (i in 0 until length()) {
            list.add(transform(getJSONObject(i)))
        }
        return list
    }
}
