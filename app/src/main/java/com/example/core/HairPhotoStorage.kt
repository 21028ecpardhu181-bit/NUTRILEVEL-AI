package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Result of validating and decoding a user-supplied image upload.
 */
sealed interface PhotoUploadValidationResult {
    data class Success(val bitmap: Bitmap, val byteSize: Int, val mimeType: String) : PhotoUploadValidationResult
    data class Rejected(val reason: String) : PhotoUploadValidationResult
}

object HairPhotoStorage {

    const val MAX_UPLOAD_BYTES: Int = 10 * 1024 * 1024 // 10 MB maximum file upload size
    const val MAX_IMAGE_DIMENSION_PX: Int = 1024 // Downscale dimension for low-memory device safety
    const val JPEG_COMPRESSION_QUALITY: Int = 85

    val ALLOWED_IMAGE_MIME_TYPES: Set<String> = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp"
    )

    /**
     * Validates that the declared MIME type (if present) is an allowed raster image format.
     */
    fun isAllowedImageMimeType(mimeType: String?): Boolean {
        if (mimeType.isNullOrBlank()) return false
        return mimeType.trim().lowercase() in ALLOWED_IMAGE_MIME_TYPES
    }

    /**
     * Validates file magic bytes (file signature) against JPEG, PNG, and WEBP headers
     * so non-image or executable files disguised with an image extension are rejected.
     */
    fun isAllowedImageMagicBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        // JPEG: FF D8 FF
        val isJpeg = (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte())
        if (isJpeg) return true

        // PNG: 89 50 4E 47 0D 0A 1A 0A
        val isPng = (
            bytes[0] == 0x89.toByte() &&
                bytes[1] == 0x50.toByte() &&
                bytes[2] == 0x4E.toByte() &&
                bytes[3] == 0x47.toByte()
            )
        if (isPng) return true

        // WEBP: "RIFF" .... "WEBP"
        val isWebp = (
            bytes[0] == 'R'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() &&
                bytes[9] == 'E'.code.toByte() &&
                bytes[10] == 'B'.code.toByte() &&
                bytes[11] == 'P'.code.toByte()
            )
        return isWebp
    }

    /**
     * Validates that a file byte size is positive and within [MAX_UPLOAD_BYTES].
     */
    fun isWithinSizeLimit(byteSize: Int, maxBytes: Int = MAX_UPLOAD_BYTES): Boolean {
        return byteSize in 12..maxBytes
    }

    /**
     * Verifies that a local photo reference path stays strictly inside the app-private
     * `hair_photos` directory and blocks any `..` path traversal sequences.
     */
    fun isSafeAppPrivatePhotoPath(baseDirPath: String, candidatePath: String): Boolean {
        if (candidatePath.isBlank() || candidatePath.contains("..")) return false
        return try {
            val baseCanonical = File(baseDirPath).canonicalPath
            val candidateCanonical = File(candidatePath).canonicalPath
            candidateCanonical.startsWith(baseCanonical + File.separator)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Downscales a [Bitmap] so neither width nor height exceeds [maxDimensionPx].
     * Prevents OutOfMemoryError on low-performance Android devices and reduces upload payload size.
     */
    fun downscaleBitmap(source: Bitmap, maxDimensionPx: Int = MAX_IMAGE_DIMENSION_PX): Bitmap {
        val width = source.width
        val height = source.height
        val largestSide = max(width, height)
        if (largestSide <= maxDimensionPx || largestSide <= 0) {
            return source
        }
        val scale = maxDimensionPx.toFloat() / largestSide.toFloat()
        val targetW = (width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    /**
     * Reads at most [maxBytes] + 1 from [input] to prevent unbounded memory allocation.
     */
    internal fun readBoundedBytes(input: InputStream, maxBytes: Int = MAX_UPLOAD_BYTES): ByteArray? {
        val buffer = ByteArray(8192)
        val output = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                return null
            }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    /**
     * Validates, decodes, and downscales an image chosen from the Android Photo Picker.
     * Enforces MIME type allowlist, 10 MB file size cap, magic-byte signature verification,
     * and 1024px max dimension downscaling.
     */
    fun validateAndDecodeUri(context: Context, sourceUri: Uri): PhotoUploadValidationResult {
        return try {
            val mimeType = context.contentResolver.getType(sourceUri)?.lowercase()?.trim()
            if (mimeType != null && !isAllowedImageMimeType(mimeType)) {
                return PhotoUploadValidationResult.Rejected(
                    "Unsupported file format ($mimeType). Only JPEG, PNG, and WebP photographs are allowed."
                )
            }

            val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                readBoundedBytes(stream, MAX_UPLOAD_BYTES)
            } ?: return PhotoUploadValidationResult.Rejected(
                "Photograph exceeds the 10 MB security limit or could not be opened."
            )

            if (!isWithinSizeLimit(rawBytes.size)) {
                return PhotoUploadValidationResult.Rejected(
                    "Photograph file size must be between 12 bytes and 10 MB."
                )
            }

            if (!isAllowedImageMagicBytes(rawBytes)) {
                return PhotoUploadValidationResult.Rejected(
                    "Invalid image file signature. Only authentic JPEG, PNG, or WebP images are accepted."
                )
            }

            // First decode bounds only to compute an efficient inSampleSize for low-RAM devices
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return PhotoUploadValidationResult.Rejected("Corrupted or unreadable image dimensions.")
            }

            var sampleSize = 1
            while (max(boundsOptions.outWidth / sampleSize, boundsOptions.outHeight / sampleSize) > MAX_IMAGE_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
                ?: return PhotoUploadValidationResult.Rejected("Could not decode photograph bitmap.")

            val compressedBitmap = downscaleBitmap(decoded, MAX_IMAGE_DIMENSION_PX)
            PhotoUploadValidationResult.Success(
                bitmap = compressedBitmap,
                byteSize = rawBytes.size,
                mimeType = mimeType ?: "image/jpeg"
            )
        } catch (e: Exception) {
            PhotoUploadValidationResult.Rejected("Image validation failed: ${e.localizedMessage ?: "invalid file"}")
        }
    }

    /**
     * Copies a zero-permission Photo Picker URI into app-private storage (`filesDir/hair_photos`)
     * after enforcing format/size restrictions, downscaling to <= 1024px, and re-encoding as JPEG
     * (which strips embedded EXIF GPS location and device metadata for user privacy).
     */
    fun persistFromUri(context: Context, sourceUri: Uri, prefix: String = "hair"): String? {
        val validation = validateAndDecodeUri(context, sourceUri)
        if (validation !is PhotoUploadValidationResult.Success) {
            return null
        }
        return try {
            val dir = File(context.filesDir, "hair_photos").apply { mkdirs() }
            val safePrefix = prefix.lowercase().replace(Regex("[^a-z0-9_]"), "").ifEmpty { "hair" }
            val dest = File(dir, "${safePrefix}_${UUID.randomUUID().toString().take(12)}.jpg")
            if (!isSafeAppPrivatePhotoPath(dir.absolutePath, dest.absolutePath)) {
                return null
            }
            dest.outputStream().use { output ->
                validation.bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_COMPRESSION_QUALITY, output)
            }
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Generates a standardized visual reference photograph in app-private storage for a specific
     * angle (`FRONTAL`, `CROWN`, `TOP_OF_HEAD`) and date label so users on the cloud emulator can
     * test photo uploads, crop/zoom controls, and side-by-side chronological comparisons.
     */
    fun createReferenceAnglePhoto(
        context: Context,
        angleCode: String,
        dateKey: String,
        progressionStage: Int = 1
    ): String? {
        return try {
            val dir = File(context.filesDir, "hair_photos").apply { mkdirs() }
            val safeAngle = angleCode.lowercase().replace(Regex("[^a-z0-9_]"), "").ifEmpty { "frontal" }
            val safeDate = dateKey.replace(Regex("[^0-9\\-]"), "").take(10)
            val dest = File(
                dir,
                "ref_${safeAngle}_${safeDate}_${UUID.randomUUID().toString().take(8)}.jpg"
            )
            if (!isSafeAppPrivatePhotoPath(dir.absolutePath, dest.absolutePath)) {
                return null
            }
            val bitmap = renderReferenceBitmap(angleCode, dateKey, progressionStage)
            dest.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    internal fun renderReferenceBitmap(
        angleCode: String,
        dateKey: String,
        progressionStage: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Deep studio backdrop
        canvas.drawColor(Color.rgb(16, 22, 36))

        // Alignment grid lines for consistent framing
        paint.color = Color.argb(55, 0, 229, 255)
        paint.strokeWidth = 2f
        for (pos in listOf(150f, 300f, 450f)) {
            canvas.drawLine(pos, 0f, pos, 600f, paint)
            canvas.drawLine(0f, pos, 600f, pos, paint)
        }

        // Scalp silhouette
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(198, 156, 125)
        canvas.drawOval(RectF(130f, 110f, 470f, 510f), paint)

        // Hair visual coverage region (varies slightly by progressionStage 1..3 for side-by-side comparison testing)
        val coverageDelta = (progressionStage.coerceIn(1, 3) - 1) * 14f
        paint.color = Color.rgb(34, 38, 46)

        when (angleCode.uppercase()) {
            "FRONTAL" -> {
                val templeDepth = 230f - coverageDelta
                canvas.drawArc(RectF(125f, 95f, 475f, 360f), 180f, 180f, true, paint)
                paint.color = Color.rgb(198, 156, 125)
                canvas.drawCircle(210f, templeDepth, 38f - coverageDelta * 0.4f, paint)
                canvas.drawCircle(390f, templeDepth, 38f - coverageDelta * 0.4f, paint)
            }
            "CROWN" -> {
                canvas.drawOval(RectF(130f, 110f, 470f, 510f), paint)
                paint.color = Color.rgb(172, 134, 106)
                val crownRadius = (58f - coverageDelta).coerceAtLeast(24f)
                canvas.drawCircle(300f, 290f, crownRadius, paint)
            }
            else -> {
                canvas.drawOval(RectF(130f, 110f, 470f, 510f), paint)
                paint.color = Color.rgb(178, 140, 112)
                val partHalfWidth = (18f - coverageDelta * 0.35f).coerceAtLeast(6f)
                canvas.drawRoundRect(
                    RectF(300f - partHalfWidth, 150f, 300f + partHalfWidth, 430f),
                    8f,
                    8f,
                    paint
                )
            }
        }

        // HUD Framing Reticle
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(0, 229, 255)
        paint.strokeWidth = 3f
        canvas.drawRoundRect(RectF(70f, 70f, 530f, 530f), 24f, 24f, paint)

        // Header & Footer metadata banner
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(210, 10, 14, 24)
        canvas.drawRect(0f, 0f, 600f, 58f, paint)
        canvas.drawRect(0f, 540f, 600f, 600f, paint)

        paint.color = Color.WHITE
        paint.textSize = 22f
        paint.isFakeBoldText = true
        canvas.drawText("ANGLE: ${angleCode.uppercase()} • DATE: $dateKey", 24f, 36f, paint)

        paint.color = Color.rgb(0, 229, 255)
        paint.textSize = 18f
        canvas.drawText("VISUAL DOCUMENTATION ONLY • NOT DIAGNOSTIC", 24f, 576f, paint)

        return bmp
    }
}
