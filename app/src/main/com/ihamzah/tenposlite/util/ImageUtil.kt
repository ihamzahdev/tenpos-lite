package com.ihamzah.tenposlite.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object ImageUtil {
    fun createTempCameraUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "receipt_captures").apply { mkdirs() }
        val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    /**
     * Membaca tag orientasi EXIF dari URI gambar (menggunakan android.media.ExifInterface bawaan API 24+).
     * Mengembalikan Matrix yang menegakkan orientasi piksel 100% sesuai kamera HP.
     */
    private fun readExifMatrix(context: Context, sourceUri: Uri): Matrix {
        val matrix = Matrix()
        try {
            val orientation = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
            }
        } catch (_: Exception) {
            // Jika metadata EXIF tidak tersedia / rusak, biarkan orientasi asli.
        }
        return matrix
    }

    /**
     * Memuat gambar, menegakkan orientasi EXIF ke piksel bitmap (setara createImageBitmap from-image + canvas),
     * mengecilkan ukuran agar hemat memori, lalu menyimpan JPEG tegak ke penyimpanan lokal aplikasi.
     */
    suspend fun compressAndSaveImage(
        context: Context,
        sourceUri: Uri,
        subFolder: String,
        maxDimension: Int = 1280,
        quality: Int = 78,
        maxBytes: Int = 200_000
    ): String? = withContext(Dispatchers.IO) {
        try {
            val exifMatrix = readExifMatrix(context, sourceUri)

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return@withContext null

            var sampleSize = 1
            while (max(origW / sampleSize, origH / sampleSize) > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null

            val oriented = if (!exifMatrix.isIdentity) {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, exifMatrix, true)
            } else {
                decoded
            }

            val ratio = max(oriented.width, oriented.height).toFloat() / maxDimension.toFloat()
            val finalBitmap = if (ratio > 1f) {
                Bitmap.createScaledBitmap(
                    oriented,
                    (oriented.width / ratio).toInt().coerceAtLeast(1),
                    (oriented.height / ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                oriented
            }

            // Kompres terukur: turunkan kualitas bertahap, lalu dimensi,
            // sampai file <= maxBytes agar penyimpanan & backup tidak
            // membengkak. File asli besar tidak pernah disalin.
            var bitmapToEncode = finalBitmap
            var encoded = encodeJpeg(bitmapToEncode, quality)
            var currentQuality = quality
            while (encoded.size > maxBytes && currentQuality > 45) {
                currentQuality -= 10
                encoded = encodeJpeg(bitmapToEncode, currentQuality)
            }
            while (encoded.size > maxBytes &&
                max(bitmapToEncode.width, bitmapToEncode.height) > 256
            ) {
                val smaller = Bitmap.createScaledBitmap(
                    bitmapToEncode,
                    (bitmapToEncode.width * 3 / 4).coerceAtLeast(1),
                    (bitmapToEncode.height * 3 / 4).coerceAtLeast(1),
                    true
                )
                if (bitmapToEncode != finalBitmap) bitmapToEncode.recycle()
                bitmapToEncode = smaller
                encoded = encodeJpeg(bitmapToEncode, currentQuality)
            }

            val outDir = File(context.filesDir, subFolder).apply { mkdirs() }
            val outFile = File(outDir, "${subFolder}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos -> fos.write(encoded) }
            if (bitmapToEncode != finalBitmap) bitmapToEncode.recycle()
            if (oriented != decoded) decoded.recycle()
            if (finalBitmap != oriented) oriented.recycle()
            finalBitmap.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), stream)
        return stream.toByteArray()
    }

    /**
     * Memutar file foto nota yang sudah tersimpan sebesar 90° searah jarum jam
     * dan menyimpannya ke file baru agar preview & OCR langsung diperbarui tanpa cache lama.
     */
    suspend fun rotateSavedImage90(
        context: Context,
        imagePath: String,
        subFolder: String = "receipts",
        quality: Int = 85
    ): String? = withContext(Dispatchers.IO) {
        try {
            val oldFile = File(imagePath)
            if (!oldFile.exists()) return@withContext null
            val decoded = BitmapFactory.decodeFile(oldFile.absolutePath) ?: return@withContext null
            val matrix = Matrix().apply { postRotate(90f) }
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)

            val outDir = File(context.filesDir, subFolder).apply { mkdirs() }
            val outFile = File(outDir, "${subFolder}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                rotated.compress(Bitmap.CompressFormat.JPEG, quality, fos)
            }
            if (rotated != decoded) decoded.recycle()
            rotated.recycle()
            try {
                if (oldFile.absolutePath != outFile.absolutePath) oldFile.delete()
            } catch (_: Exception) {
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
