package com.telefam.company.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

data class SanitizedAvatarOutput(
    val filePath: String,
    val originalSha256: String,
    val encodedSha256: String,
    val bytes: ByteArray,
    val mimeType: String = "image/jpeg"
)

/**
 * Mirrors the Ktor server image security pipeline on-device:
 * - Magic-byte MIME verification (JPEG/PNG/WebP only)
 * - Size cap (5 MB raw)
 * - Full decode & re-encode to 512x512 JPEG (strips EXIF/GPS/polyglot chunks)
 * - SHA-256 fingerprint hashing & random UUID rename inside app-private cache
 */
object AvatarPipeline {
    private const val MAX_RAW_BYTES = 5 * 1024 * 1024
    private const val OUTPUT_SIZE = 512

    fun decodeForCrop(context: Context, uri: Uri): Result<Bitmap> = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open image")
        require(raw.isNotEmpty() && raw.size <= MAX_RAW_BYTES) { "Image exceeds 5 MB limit" }
        require(TelefamCore.sniffImageMime(raw) != null) { "Unsupported image format" }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        require(bounds.outWidth in 32..8192 && bounds.outHeight in 32..8192) { "Invalid image size" }

        var sample = 1
        while (bounds.outWidth / sample > 1280 || bounds.outHeight / sample > 1280) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, decodeOpts)
            ?: error("Malformed image data")
    }

    fun cropReencodeAndSave(
        context: Context,
        source: Bitmap,
        scale: Float,
        offsetXNorm: Float,
        offsetYNorm: Float
    ): Result<SanitizedAvatarOutput> = runCatching {
        val originalStream = ByteArrayOutputStream()
        source.compress(Bitmap.CompressFormat.PNG, 100, originalStream)
        val originalHash = TelefamCore.sha256Hex(originalStream.toByteArray())

        val outBitmap = Bitmap.createBitmap(OUTPUT_SIZE, OUTPUT_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)
        val minDim = minOf(source.width, source.height).toFloat()
        val baseScale = OUTPUT_SIZE.toFloat() / minDim
        val finalScale = baseScale * scale.coerceIn(1f, 4f)

        val matrix = Matrix().apply {
            postTranslate(-source.width / 2f, -source.height / 2f)
            postScale(finalScale, finalScale)
            postTranslate(
                OUTPUT_SIZE / 2f + offsetXNorm * OUTPUT_SIZE * 0.5f,
                OUTPUT_SIZE / 2f + offsetYNorm * OUTPUT_SIZE * 0.5f
            )
        }
        canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        val encodedOut = ByteArrayOutputStream()
        outBitmap.compress(Bitmap.CompressFormat.JPEG, 85, encodedOut)
        val encodedBytes = encodedOut.toByteArray()
        val encodedHash = TelefamCore.sha256Hex(encodedBytes)

        val dir = File(context.filesDir, "avatars").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        file.writeBytes(encodedBytes)
        SanitizedAvatarOutput(file.absolutePath, originalHash, encodedHash, encodedBytes)
    }

    /**
     * Hardened panoramic background processor (max 1280x720, magic-byte check,
     * fresh JPEG re-encode stripping EXIF/GPS, SHA-256 hash, UUID rename).
     */
    fun processAndSaveBanner(context: Context, uri: Uri): Result<SanitizedAvatarOutput> = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open image")
        require(raw.isNotEmpty() && raw.size <= MAX_RAW_BYTES) { "Image exceeds 5 MB limit" }
        require(TelefamCore.sniffImageMime(raw) != null) { "Unsupported image format" }

        val originalHash = TelefamCore.sha256Hex(raw)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        require(bounds.outWidth in 64..8192 && bounds.outHeight in 64..8192) { "Invalid image size" }

        var sample = 1
        while (bounds.outWidth / sample > 1920 || bounds.outHeight / sample > 1080) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(
            raw, 0, raw.size,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        ) ?: error("Malformed image data")

        val scale = minOf(1f, minOf(1280f / decoded.width, 720f / decoded.height))
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(64)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(64)
        val scaled = if (targetW != decoded.width || targetH != decoded.height) {
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else decoded

        val encodedOut = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, encodedOut)
        scaled.recycle()
        val encodedBytes = encodedOut.toByteArray()
        val encodedHash = TelefamCore.sha256Hex(encodedBytes)

        val dir = File(context.filesDir, "backgrounds").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        file.writeBytes(encodedBytes)
        SanitizedAvatarOutput(file.absolutePath, originalHash, encodedHash, encodedBytes)
    }
}
