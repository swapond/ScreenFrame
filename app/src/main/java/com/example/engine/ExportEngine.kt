package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.media.LocalMediaManager
import com.example.model.BackgroundType
import com.example.model.ExportFormat
import com.example.model.LayerKind
import com.example.model.ProjectScene
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ExportRequest(
    val scene: ProjectScene,
    val outputWidth: Int,
    val outputHeight: Int,
    val format: ExportFormat,
    val quality: Int,
    val transparentBackground: Boolean,
    val fileNamePrefix: String
)

data class ExportResult(
    val galleryUri: Uri?,
    val shareUri: Uri,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long
)

class ExportEngine(
    private val context: Context,
    private val mediaManager: LocalMediaManager,
    private val renderer: SceneRenderer
) {
    /**
     * Loads all assets needed for a scene at either preview resolution or full export resolution.
     */
    suspend fun loadAssetsForScene(
        scene: ProjectScene,
        maxSourceDim: Int,
        useCache: Boolean
    ): RenderAssetBundle = withContext(Dispatchers.IO) {
        val sourceMap = HashMap<String, Bitmap>()
        val blurredMap = HashMap<String, Bitmap>()

        val deviceLayers = scene.layers.filter { it.kind == LayerKind.DEVICE && it.deviceProps != null }
        deviceLayers.forEach { layer ->
            val props = layer.deviceProps ?: return@forEach
            val key = props.imageUriOrRes
            if (!sourceMap.containsKey(key)) {
                mediaManager.loadBitmap(key, maxSourceDim, useCache)?.let { bmp ->
                    sourceMap[key] = bmp
                    val needsBlur = props.redactions.any { it.mode == com.example.model.RedactionMode.BLUR }
                    if (needsBlur) {
                        blurredMap[key] = BitmapBlur.createBlurredCopy(bmp, radius = 26, downsampleFactor = 0.25f)
                    }
                }
            }
        }

        var bgBmp: Bitmap? = null
        var blurredBg: Bitmap? = null
        when (scene.background.type) {
            BackgroundType.CUSTOM_IMAGE -> {
                scene.background.imagePath?.let { path ->
                    bgBmp = mediaManager.loadBitmap(path, maxSourceDim, useCache)
                }
            }

            BackgroundType.BLURRED_SCREENSHOT -> {
                val firstShotKey = deviceLayers.firstOrNull()?.deviceProps?.imageUriOrRes
                val baseShot = firstShotKey?.let { sourceMap[it] }
                if (baseShot != null) {
                    blurredBg = BitmapBlur.createBlurredCopy(
                        baseShot,
                        radius = scene.background.blurRadius.toInt().coerceIn(8, 60),
                        downsampleFactor = 0.22f
                    )
                }
            }

            else -> Unit
        }

        RenderAssetBundle(
            sourceBitmaps = sourceMap,
            blurredBitmaps = blurredMap,
            backgroundImage = bgBmp,
            blurredBackground = blurredBg
        )
    }

    /**
     * Renders an independent offscreen Bitmap at exact output dimensions (up to 4K)
     * without any UI chrome, selection boxes, or alignment guides.
     */
    suspend fun renderToBitmap(
        scene: ProjectScene,
        targetWidth: Int,
        targetHeight: Int,
        forceTransparentBg: Boolean = false
    ): Bitmap = withContext(Dispatchers.Default) {
        // Clamp to safe max 4K pixel budget (3840x2160 or 2160x3840) to prevent OOM
        val maxSide = maxOf(targetWidth, targetHeight)
        val scaleGuard = if (maxSide > 3840) 3840f / maxSide else 1f
        val safeW = (targetWidth * scaleGuard).toInt().coerceAtLeast(64)
        val safeH = (targetHeight * scaleGuard).toInt().coerceAtLeast(64)

        val effectiveScene = if (forceTransparentBg) {
            scene.copy(background = scene.background.copy(type = BackgroundType.TRANSPARENT))
        } else {
            scene
        }

        val maxAssetDim = maxOf(safeW, safeH).coerceIn(1080, 3840)
        val assets = loadAssetsForScene(effectiveScene, maxSourceDim = maxAssetDim, useCache = false)

        val outBitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)
        renderer.renderScene(
            canvas = canvas,
            width = safeW.toFloat(),
            height = safeH.toFloat(),
            scene = effectiveScene,
            assets = assets,
            isExport = true
        )

        // Recycle temporary high-res decoded bitmaps right away to keep memory clean
        assets.blurredBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
        assets.blurredBackground?.let { if (!it.isRecycled) it.recycle() }
        assets.sourceBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
        assets.backgroundImage?.let { if (!it.isRecycled) it.recycle() }

        outBitmap
    }

    /**
     * Generates a lightweight thumbnail bitmap for the Home screen project cards.
     */
    suspend fun renderThumbnail(scene: ProjectScene): Bitmap {
        val ratio = scene.canvasWidth.toFloat() / scene.canvasHeight.coerceAtLeast(1).toFloat()
        val thumbH = 420
        val thumbW = (thumbH * ratio).toInt().coerceIn(200, 640)
        return renderToBitmap(scene, thumbW, thumbH, forceTransparentBg = false)
    }

    suspend fun exportToGalleryAndShareCache(request: ExportRequest): ExportResult = withContext(Dispatchers.IO) {
        val bitmap = renderToBitmap(
            scene = request.scene,
            targetWidth = request.outputWidth,
            targetHeight = request.outputHeight,
            forceTransparentBg = request.transparentBackground && request.format != ExportFormat.JPEG
        )

        try {
            val cleanPrefix = request.fileNamePrefix
                .replace(Regex("[^A-Za-z0-9_-]"), "_")
                .take(28)
                .ifEmpty { "ScreenFrame" }
            val fileName = "${cleanPrefix}_${System.currentTimeMillis()}.${request.format.extension}"

            // 1. Write to share cache dir first (used for FileProvider native share + byte count)
            val exportsCacheDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
            // Keep cache tidy by removing older shared exports
            exportsCacheDir.listFiles()?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 3600_000L) old.delete()
            }
            val shareFile = File(exportsCacheDir, fileName)
            FileOutputStream(shareFile).use { out ->
                compressBitmap(bitmap, request.format, request.quality, out)
            }

            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                shareFile
            )

            // 2. Save directly to Android Gallery via MediaStore
            val galleryUri = saveFileToGallery(shareFile, fileName, request.format.mimeType)

            ExportResult(
                galleryUri = galleryUri,
                shareUri = shareUri,
                width = bitmap.width,
                height = bitmap.height,
                fileSizeBytes = shareFile.length()
            )
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    @Suppress("DEPRECATION")
    private fun compressBitmap(
        bitmap: Bitmap,
        format: ExportFormat,
        quality: Int,
        out: java.io.OutputStream
    ) {
        val compressFormat = when (format) {
            ExportFormat.PNG -> Bitmap.CompressFormat.PNG
            ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.WEBP
            }
        }
        val q = if (format == ExportFormat.PNG) 100 else quality.coerceIn(50, 100)
        bitmap.compress(compressFormat, q, out)
    }

    private fun saveFileToGallery(
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ScreenFrame")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            runCatching {
                resolver.openOutputStream(uri)?.use { dest ->
                    sourceFile.inputStream().use { src -> src.copyTo(dest) }
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            }.getOrElse {
                resolver.delete(uri, null, null)
                null
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "ScreenFrame"
            ).apply { if (!exists()) mkdirs() }
            val destFile = File(dir, displayName)
            runCatching {
                sourceFile.copyTo(destFile, overwrite = true)
                MediaScannerConnection.scanFile(context, arrayOf(destFile.absolutePath), arrayOf(mimeType), null)
                Uri.fromFile(destFile)
            }.getOrNull()
        }
    }
}
