package com.socialbazar.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

data class ProcessedProofImage(
    val webpBytes: ByteArray,
    val sha256Hex: String,
    val sizeKb: Int
)

/**
 * Processes private review proof screenshots entirely client-side:
 * 1. Corrects rotation from EXIF before discarding all EXIF metadata (privacy/GPS strip).
 * 2. Downscales to max 1280px edge.
 * 3. Compresses iteratively to WebP targeting < 150–300 KB.
 * 4. Computes SHA-256 hex digest for server-side duplicate proof detection (`proof_hashes`).
 */
object ImageProofProcessor {

    private const val MAX_DIMENSION_PX = 1280
    private const val TARGET_MAX_BYTES = 280 * 1024 // < 300 KB budget

    suspend fun processProof(context: Context, uri: Uri): ProcessedProofImage = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalArgumentException("Unable to read selected image.")

        val rotationDegrees = context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f

        val decoded = decodeSampledBitmap(rawBytes, MAX_DIMENSION_PX)
        val oriented = if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        // Re-encoding bitmap into WebP strips all original EXIF/GPS metadata automatically.
        val webpBytes = compressToTargetWebP(oriented)
        oriented.recycle()

        val hash = sha256Hex(webpBytes)
        ProcessedProofImage(
            webpBytes = webpBytes,
            sha256Hex = hash,
            sizeKb = (webpBytes.size / 1024).coerceAtLeast(1)
        )
    }

    private fun decodeSampledBitmap(bytes: ByteArray, maxEdge: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxEdge || bounds.outHeight / sampleSize > maxEdge) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw IllegalStateException("Failed to decode image bitmap.")
    }

    private fun compressToTargetWebP(bitmap: Bitmap): ByteArray {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

        var quality = 80
        var result: ByteArray
        do {
            val stream = ByteArrayOutputStream()
            bitmap.compress(format, quality, stream)
            result = stream.toByteArray()
            quality -= 10
        } while (result.size > TARGET_MAX_BYTES && quality >= 30)

        return result
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
