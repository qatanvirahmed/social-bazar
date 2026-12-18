package com.socialbazar.app.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import kotlin.math.max

data class ProcessedProof(
    val bytes: ByteArray,
    val sizeKb: Int,
    val width: Int,
    val height: Int,
    val exifStripped: Boolean
)

/**
 * Decodes an image Uri into a clean Bitmap (naturally stripping EXIF/GPS metadata),
 * downscales safely, and compresses to private WebP bytes for proof upload.
 */
object WebpProofProcessor {
    private const val MAX_DIM = 1440
    private const val WEBP_QUALITY = 80

    fun process(context: Context, uri: Uri): Result<ProcessedProof> = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        val longest = max(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (longest / sample > MAX_DIM * 2) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            ?: error("Unable to read selected image.")

        val scale = if (max(raw.width, raw.height) > MAX_DIM) {
            MAX_DIM.toFloat() / max(raw.width, raw.height).toFloat()
        } else 1f

        val finalBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
        } else raw

        val out = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        finalBitmap.compress(format, WEBP_QUALITY, out)
        val bytes = out.toByteArray()

        ProcessedProof(
            bytes = bytes,
            sizeKb = (bytes.size / 1024).coerceAtLeast(1),
            width = finalBitmap.width,
            height = finalBitmap.height,
            exifStripped = true
        )
    }
}
