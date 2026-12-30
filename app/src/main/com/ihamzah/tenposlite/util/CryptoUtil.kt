package com.ihamzah.tenposlite.util

import android.util.Base64
import com.ihamzah.tenposlite.data.BackupHistoryEntity
import com.ihamzah.tenposlite.data.BackupPayloadData
import com.ihamzah.tenposlite.data.CategoryEntity
import com.ihamzah.tenposlite.data.CashEntryEntity
import com.ihamzah.tenposlite.data.CoaAccountEntity
import com.ihamzah.tenposlite.data.CustomerEntity
import com.ihamzah.tenposlite.data.ExpenseCategoryEntity
import com.ihamzah.tenposlite.data.ExpenseEntity
import com.ihamzah.tenposlite.data.ProductEntity
import com.ihamzah.tenposlite.data.PromoEntity
import com.ihamzah.tenposlite.data.SaleEntity
import com.ihamzah.tenposlite.data.SaleItemEntity
import com.ihamzah.tenposlite.data.StockMovementEntity
import com.ihamzah.tenposlite.data.StoreSettingsEntity
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class DecryptedBackupPreview(
    val backupDateMillis: Long,
    val appVersion: String,
    val checksumShort: String,
    val totalRecords: Int,
    val data: BackupPayloadData
)

object CryptoUtil {
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    const val DEFAULT_OWNER_PIN = "123456"
    const val DEFAULT_CASHIER_PIN = "111111"

    // --- PIN Hashing (Salted SHA-256) ---
    fun generateSaltHex(bytes: Int = 16): String {
        val salt = ByteArray(bytes)
        SecureRandom().nextBytes(salt)
        return salt.toHex()
    }

    fun hashPin(pin: String, saltHex: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val input = "$saltHex:$pin".toByteArray(Charsets.UTF_8)
        return md.digest(input).toHex()
    }

    fun verifyPin(pin: String, expectedHash: String?, saltHex: String?): Boolean {
        if (expectedHash.isNullOrBlank() || saltHex.isNullOrBlank()) return true
        val actual = hashPin(pin, saltHex)
        return MessageDigest.isEqual(actual.toByteArray(Charsets.UTF_8), expectedHash.toByteArray(Charsets.UTF_8))
    }

    /** Strictly verifies a PIN, returning false if hash/salt is missing or mismatched. */
    fun verifyPinStrict(pin: String, expectedHash: String?, saltHex: String?): Boolean {
        if (pin.isBlank() || expectedHash.isNullOrBlank() || saltHex.isNullOrBlank()) return false
        val actual = hashPin(pin, saltHex)
        return MessageDigest.isEqual(actual.toByteArray(Charsets.UTF_8), expectedHash.toByteArray(Charsets.UTF_8))
    }

    fun sha256Hex(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(text.toByteArray(Charsets.UTF_8)).toHex()
    }

    // --- Encrypted Backup (.posbackup) using PBKDF2 + AES-256-GCM ---
    fun encryptBackup(data: BackupPayloadData, passphrase: String): Pair<ByteArray, String> {
        val dataJson = serializeData(data)
        val dataStr = dataJson.toString()
        val checksum = sha256Hex(dataStr)
        val createdAt = System.currentTimeMillis()

        val manifest = JSONObject().apply {
            put("app", "TenPOS")
            put("formatVersion", 1)
            put("appVersion", "1.0")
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
            put("version", 1)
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
        val raw = String(fileBytes, Charsets.UTF_8)
        val envelope = JSONObject(raw)
        val format = envelope.optString("format")
        require(format == "TENPOS_ENCRYPTED_BACKUP") { "Format file backup tidak dikenali." }

        val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
        val ciphertext = Base64.decode(envelope.getString("ciphertext"), Base64.NO_WRAP)
        val iterations = envelope.optInt("iterations", PBKDF2_ITERATIONS)

        val secretKey = deriveAesKey(passphrase, salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plainBytes = cipher.doFinal(ciphertext)

        val inner = JSONObject(String(plainBytes, Charsets.UTF_8))
        val manifest = inner.getJSONObject("manifest")
        val expectedChecksum = inner.getString("checksumSha256")
        val dataJson = inner.getJSONObject("data")
        val actualChecksum = sha256Hex(dataJson.toString())

        require(expectedChecksum == actualChecksum) { "Checksum tidak cocok! File backup kemungkinan rusak." }

        val payload = deserializeData(dataJson)
        return DecryptedBackupPreview(
            backupDateMillis = manifest.optLong("createdAt", System.currentTimeMillis()),
            appVersion = manifest.optString("appVersion", "1.0"),
            checksumShort = actualChecksum.take(12).uppercase(),
            totalRecords = payload.totalRecordCount(),
            data = payload
        )
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray, iterations: Int = PBKDF2_ITERATIONS): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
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
            storeName = s.optString("storeName", "TenPOS Store"),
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
            requirePinLoginOnLaunch = s.optBoolean("requirePinLoginOnLaunch", true)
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
            coaAccounts = coaAccounts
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
