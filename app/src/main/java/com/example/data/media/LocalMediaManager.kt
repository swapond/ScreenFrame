package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import com.example.R
import com.example.model.BUNDLED_GLASS_HERO_KEY
import com.example.model.BUNDLED_SAMPLE_SCREEN_KEY
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class LocalMediaManager(private val context: Context) {

    private val projectsDir: File
        get() = File(context.filesDir, "projects").apply { if (!exists()) mkdirs() }

    private val previewCache = object : LruCache<String, Bitmap>(16) {}

    /**
     * Copies a Photo Picker URI into app-private storage so edits survive restarts
     * and temporary URI permission expiration.
     */
    suspend fun importUriToPrivateStorage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "img_${UUID.randomUUID()}.png"
            val destFile = File(projectsDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            destFile.absolutePath
        }.getOrNull()
    }

    suspend fun saveThumbnail(projectId: String, bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        runCatching {
            val thumbDir = File(projectsDir, "thumbnails").apply { if (!exists()) mkdirs() }
            val thumbFile = File(thumbDir, "thumb_$projectId.png")
            FileOutputStream(thumbFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            thumbFile.absolutePath
        }.getOrNull()
    }

    suspend fun deleteFileIfExists(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank() || path.startsWith("bundled://")) return@withContext
        runCatching {
            val f = File(path)
            if (f.exists()) f.delete()
        }
    }

    suspend fun loadBitmap(
        source: String,
        maxDimension: Int,
        useCache: Boolean = true
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "$source#$maxDimension"
        if (useCache) {
            previewCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return@withContext cached
            }
        }

        val decoded = when (source) {
            BUNDLED_SAMPLE_SCREEN_KEY -> decodeResourceSampled(R.drawable.img_sample_app_screen_1797778802023, maxDimension)
            BUNDLED_GLASS_HERO_KEY -> decodeResourceSampled(R.drawable.img_glass_hero_1797778802399, maxDimension)
            else -> decodeFileSampled(source, maxDimension)
        }

        if (decoded != null && useCache) {
            previewCache.put(cacheKey, decoded)
        }
        decoded
    }

    private fun decodeResourceSampled(resId: Int, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeResource(context.resources, resId, opts)?.let {
            scaleDownIfNeeded(it, maxDim)
        }
    }

    private fun decodeFileSampled(path: String, maxDim: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(path, opts) ?: return null
        val oriented = applyExifOrientation(path, raw)
        return scaleDownIfNeeded(oriented, maxDim)
    }

    private fun applyExifOrientation(path: String, bitmap: Bitmap): Bitmap {
        return runCatching {
            val exif = ExifInterface(path)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                else -> return bitmap
            }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) bitmap.recycle()
            rotated
        }.getOrDefault(bitmap)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (scaled != bitmap) bitmap.recycle()
        return scaled
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while ((width / inSampleSize) > maxDim * 2 || (height / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    /**
     * Extracts 5 harmonious ARGB palette swatches offline directly from a screenshot bitmap.
     */
    suspend fun extractSmartPalette(source: String): List<Long> = withContext(Dispatchers.Default) {
        val bmp = loadBitmap(source, maxDimension = 180, useCache = false)
            ?: return@withContext defaultPalette()

        val counts = HashMap<Int, Int>(512)
        val stepX = (bmp.width / 36).coerceAtLeast(1)
        val stepY = (bmp.height / 36).coerceAtLeast(1)
        val hsv = FloatArray(3)

        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val pixel = bmp.getPixel(x, y)
                if (Color.alpha(pixel) > 180) {
                    // Quantize RGB to 5-bit per channel buckets
                    val r = (Color.red(pixel) shr 3) shl 3
                    val g = (Color.green(pixel) shr 3) shl 3
                    val b = (Color.blue(pixel) shr 3) shl 3
                    val quantized = Color.rgb(r, g, b)
                    counts[quantized] = (counts[quantized] ?: 0) + 1
                }
                x += stepX
            }
            y += stepY
        }

        if (counts.isEmpty()) return@withContext defaultPalette()

        val sorted = counts.entries
            .sortedByDescending { entry ->
                Color.colorToHSV(entry.key, hsv)
                val saturationBoost = 1f + hsv[1] * 1.8f
                val midLuminanceBoost = if (hsv[2] in 0.18f..0.92f) 1.35f else 0.7f
                entry.value * saturationBoost * midLuminanceBoost
            }

        val picked = mutableListOf<Int>()
        for (entry in sorted) {
            val c = entry.key
            val tooSimilar = picked.any { existing -> colorDistance(existing, c) < 52f }
            if (!tooSimilar) {
                picked.add(c)
                if (picked.size >= 5) break
            }
        }

        val result = picked.map { (0xFF000000L or (it.toLong() and 0x00FFFFFFL)) }.toMutableList()
        val fallbacks = defaultPalette()
        var idx = 0
        while (result.size < 5 && idx < fallbacks.size) {
            result.add(fallbacks[idx++])
        }
        result
    }

    private fun colorDistance(c1: Int, c2: Int): Float {
        val dr = (Color.red(c1) - Color.red(c2)).toFloat()
        val dg = (Color.green(c1) - Color.green(c2)).toFloat()
        val db = (Color.blue(c1) - Color.blue(c2)).toFloat()
        return kotlin.math.sqrt(dr * dr + dg * dg + db * db)
    }

    private fun defaultPalette(): List<Long> = listOf(
        0xFF7DD3FC,
        0xFFA78BFA,
        0xFF1E293B,
        0xFF34D399,
        0xFFF5F5F7
    )

    suspend fun getCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        projectsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun clearOrphanedMedia(referencedStrings: Set<String>): Int = withContext(Dispatchers.IO) {
        var deletedCount = 0
        projectsDir.listFiles()?.forEach { file ->
            if (file.isFile && !referencedStrings.contains(file.absolutePath)) {
                if (file.delete()) deletedCount++
            }
        }
        previewCache.evictAll()
        deletedCount
    }
}
