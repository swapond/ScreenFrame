package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.BackgroundSpec
import com.example.model.BackgroundType
import com.example.model.CutoutStyle
import com.example.model.DeviceFrameStyle
import com.example.model.DeviceLayerProps
import com.example.model.FontStyleOption
import com.example.model.LayerKind
import com.example.model.ProjectScene
import com.example.model.RedactionMode
import com.example.model.RedactionShapeType
import com.example.model.SceneLayer
import com.example.model.TextAlignOption
import com.example.model.TextLayerProps
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class RenderAssetBundle(
    val sourceBitmaps: Map<String, Bitmap> = emptyMap(),
    val blurredBitmaps: Map<String, Bitmap> = emptyMap(),
    val backgroundImage: Bitmap? = null,
    val blurredBackground: Bitmap? = null
)

/**
 * Unified pure Android Canvas scene renderer shared identically between live Editor Preview
 * (via nativeCanvas) and high-resolution 4K ExportEngine.
 * Never renders any editor selection handles, bounding boxes, or alignment guides.
 */
class SceneRenderer(private val context: Context) {

    private val typefaceCache = HashMap<FontStyleOption, Typeface>()

    fun getTypeface(option: FontStyleOption, bold: Boolean): Typeface {
        val base = typefaceCache.getOrPut(option) {
            val resId = when (option) {
                FontStyleOption.SPACE_GROTESK -> R.font.space_grotesk
                FontStyleOption.PLUS_JAKARTA -> R.font.plus_jakarta_sans
                FontStyleOption.PLAYFAIR -> R.font.playfair_display
                FontStyleOption.JETBRAINS_MONO -> R.font.jetbrains_mono
            }
            ResourcesCompat.getFont(context, resId) ?: Typeface.DEFAULT
        }
        return if (bold) Typeface.create(base, Typeface.BOLD) else Typeface.create(base, Typeface.NORMAL)
    }

    fun renderScene(
        canvas: Canvas,
        width: Float,
        height: Float,
        scene: ProjectScene,
        assets: RenderAssetBundle,
        isExport: Boolean = false
    ) {
        drawBackground(canvas, width, height, scene.background, assets)

        scene.layers.forEach { layer ->
            if (!layer.visible) return@forEach
            when (layer.kind) {
                LayerKind.DEVICE -> {
                    val props = layer.deviceProps ?: return@forEach
                    drawDeviceLayer(
                        canvas = canvas,
                        canvasWidth = width,
                        canvasHeight = height,
                        layer = layer,
                        props = props,
                        screenshot = assets.sourceBitmaps[props.imageUriOrRes],
                        blurredScreenshot = assets.blurredBitmaps[props.imageUriOrRes],
                        isExport = isExport
                    )
                }

                LayerKind.TEXT -> {
                    val props = layer.textProps ?: return@forEach
                    drawTextLayer(
                        canvas = canvas,
                        canvasWidth = width,
                        canvasHeight = height,
                        layer = layer,
                        props = props
                    )
                }
            }
        }
    }

    fun drawBackground(
        canvas: Canvas,
        width: Float,
        height: Float,
        bg: BackgroundSpec,
        assets: RenderAssetBundle
    ) {
        val rect = RectF(0f, 0f, width, height)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (bg.type) {
            BackgroundType.TRANSPARENT -> {
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                return
            }

            BackgroundType.SOLID -> {
                paint.color = bg.primaryColor.toInt()
                canvas.drawRect(rect, paint)
            }

            BackgroundType.LINEAR_GRADIENT -> {
                val rad = (bg.gradientAngle * PI / 180.0).toFloat()
                val dx = cos(rad) * width * 0.5f
                val dy = sin(rad) * height * 0.5f
                val cx = width * 0.5f
                val cy = height * 0.5f
                paint.shader = LinearGradient(
                    cx - dx, cy - dy, cx + dx, cy + dy,
                    bg.primaryColor.toInt(),
                    bg.secondaryColor.toInt(),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(rect, paint)
            }

            BackgroundType.RADIAL_GRADIENT -> {
                paint.shader = RadialGradient(
                    width * 0.5f,
                    height * 0.42f,
                    max(width, height) * 0.72f,
                    intArrayOf(bg.primaryColor.toInt(), bg.secondaryColor.toInt()),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(rect, paint)
            }

            BackgroundType.MESH_GRADIENT -> {
                paint.color = bg.quaternaryColor.toInt()
                canvas.drawRect(rect, paint)

                val blobs = listOf(
                    Triple(width * 0.18f, height * 0.16f, bg.primaryColor.toInt()),
                    Triple(width * 0.85f, height * 0.24f, bg.secondaryColor.toInt()),
                    Triple(width * 0.76f, height * 0.82f, bg.tertiaryColor.toInt()),
                    Triple(width * 0.22f, height * 0.78f, bg.secondaryColor.toInt())
                )
                val blobRadius = max(width, height) * 0.72f
                blobs.forEach { (bx, by, color) ->
                    val blobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            bx, by, blobRadius,
                            intArrayOf(
                                withAlpha(color, 215),
                                withAlpha(color, 95),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.48f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(rect, blobPaint)
                }
            }

            BackgroundType.BLURRED_SCREENSHOT -> {
                val bmp = assets.blurredBackground ?: assets.backgroundImage
                if (bmp != null && !bmp.isRecycled) {
                    drawCenterCropBitmap(canvas, bmp, rect)
                } else {
                    paint.color = 0xFF10131C.toInt()
                    canvas.drawRect(rect, paint)
                }
                if (bg.darkenOverlay > 0.01f) {
                    paint.shader = null
                    paint.color = Color.argb((bg.darkenOverlay.coerceIn(0f, 0.85f) * 255).toInt(), 8, 9, 13)
                    canvas.drawRect(rect, paint)
                }
            }

            BackgroundType.CUSTOM_IMAGE -> {
                val bmp = assets.backgroundImage
                if (bmp != null && !bmp.isRecycled) {
                    drawCenterCropBitmap(canvas, bmp, rect)
                } else {
                    paint.color = bg.primaryColor.toInt()
                    canvas.drawRect(rect, paint)
                }
                if (bg.darkenOverlay > 0.01f) {
                    paint.shader = null
                    paint.color = Color.argb((bg.darkenOverlay.coerceIn(0f, 0.85f) * 255).toInt(), 8, 9, 13)
                    canvas.drawRect(rect, paint)
                }
            }
        }
    }

    /**
     * Computes outer bounding rectangle (in canvas pixel space) of a device layer before rotation/tilt.
     */
    fun computeDeviceBounds(
        canvasWidth: Float,
        canvasHeight: Float,
        layer: SceneLayer,
        props: DeviceLayerProps
    ): RectF {
        val baseDim = min(canvasWidth, canvasHeight)
        val deviceW = baseDim * layer.scale.coerceIn(0.15f, 1.4f)
        val deviceH = deviceW / props.category.aspectRatio
        val cx = canvasWidth * layer.centerX
        val cy = canvasHeight * layer.centerY
        return RectF(
            cx - deviceW * 0.5f,
            cy - deviceH * 0.5f,
            cx + deviceW * 0.5f,
            cy + deviceH * 0.5f
        )
    }

    fun computeScreenRect(deviceBounds: RectF, props: DeviceLayerProps): RectF {
        val bezelPx = if (props.frameStyle == DeviceFrameStyle.FRAMELESS) {
            0f
        } else {
            deviceBounds.width() * props.bezelWidthRatio.coerceIn(0.015f, 0.09f)
        }
        return RectF(
            deviceBounds.left + bezelPx,
            deviceBounds.top + bezelPx,
            deviceBounds.right - bezelPx,
            deviceBounds.bottom - bezelPx
        )
    }

    fun drawDeviceLayer(
        canvas: Canvas,
        canvasWidth: Float,
        canvasHeight: Float,
        layer: SceneLayer,
        props: DeviceLayerProps,
        screenshot: Bitmap?,
        blurredScreenshot: Bitmap?,
        isExport: Boolean
    ) {
        val bounds = computeDeviceBounds(canvasWidth, canvasHeight, layer, props)
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        val w = bounds.width()
        val h = bounds.height()
        val outerRadius = w * props.cornerRadiusRatio.coerceIn(0f, 0.22f)
        val bezelPx = if (props.frameStyle == DeviceFrameStyle.FRAMELESS) 0f else w * props.bezelWidthRatio.coerceIn(0.015f, 0.09f)
        val innerRadius = max(0f, outerRadius - bezelPx * 0.65f)

        val localOuter = RectF(-w * 0.5f, -h * 0.5f, w * 0.5f, h * 0.5f)
        val localInner = RectF(
            localOuter.left + bezelPx,
            localOuter.top + bezelPx,
            localOuter.right - bezelPx,
            localOuter.bottom - bezelPx
        )

        canvas.save()
        canvas.translate(cx, cy)

        // Apply 2D rotation + true 3D perspective camera transform
        if (layer.rotationDeg != 0f) {
            canvas.rotate(layer.rotationDeg)
        }
        if (props.perspective.tiltX != 0f || props.perspective.tiltY != 0f) {
            val matrix = buildPerspectiveMatrix(
                width = w,
                height = h,
                tiltXDeg = props.perspective.tiltX,
                tiltYDeg = props.perspective.tiltY
            )
            canvas.concat(matrix)
        }

        // Scale shadow/glow parameters relative to canvas resolution
        val resScale = min(canvasWidth, canvasHeight) / 1080f

        // 1. Ambient Outer Glow
        if (props.shadow.glowEnabled && props.shadow.glowOpacity > 0.01f) {
            val glowRadiusPx = (props.shadow.glowRadius * resScale).coerceAtLeast(4f)
            drawSoftGlowOrShadow(
                canvas = canvas,
                rect = localOuter,
                cornerRadius = outerRadius,
                color = props.shadow.glowColor.toInt(),
                alpha = props.shadow.glowOpacity,
                blurRadius = glowRadiusPx,
                offsetX = 0f,
                offsetY = 0f,
                isExport = isExport
            )
        }

        // 2. Drop Shadow
        if (props.shadow.enabled && props.shadow.opacity > 0.01f) {
            val blurPx = (props.shadow.blurRadius * resScale).coerceAtLeast(2f)
            val offX = props.shadow.offsetX * resScale
            val offY = props.shadow.offsetY * resScale
            drawSoftGlowOrShadow(
                canvas = canvas,
                rect = localOuter,
                cornerRadius = outerRadius,
                color = props.shadow.color.toInt(),
                alpha = props.shadow.opacity,
                blurRadius = blurPx,
                offsetX = offX,
                offsetY = offY,
                isExport = isExport
            )
        }

        // 3. Outer Device Chassis (Titanium, Studio Clay, Glass Rim, or Frameless)
        when (props.frameStyle) {
            DeviceFrameStyle.TITANIUM_BEZEL -> {
                val baseColor = props.frameColor.toInt()
                val lighter = blendColor(baseColor, Color.WHITE, 0.28f)
                val darker = blendColor(baseColor, Color.BLACK, 0.40f)
                val chassisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        localOuter.left, localOuter.top,
                        localOuter.right, localOuter.bottom,
                        intArrayOf(lighter, baseColor, darker, blendColor(baseColor, Color.WHITE, 0.14f)),
                        floatArrayOf(0f, 0.3f, 0.72f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(localOuter, outerRadius, outerRadius, chassisPaint)

                // Dark inner screen lip
                val innerLip = RectF(
                    localInner.left - bezelPx * 0.28f,
                    localInner.top - bezelPx * 0.28f,
                    localInner.right + bezelPx * 0.28f,
                    localInner.bottom + bezelPx * 0.28f
                )
                val lipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0B10.toInt() }
                canvas.drawRoundRect(innerLip, innerRadius + bezelPx * 0.15f, innerRadius + bezelPx * 0.15f, lipPaint)

                // Metallic specular rim stroke
                val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = max(1.5f, w * 0.0045f)
                    shader = LinearGradient(
                        localOuter.left, localOuter.top, localOuter.right, localOuter.bottom,
                        intArrayOf(0x88FFFFFF.toInt(), 0x22FFFFFF, 0x55FFFFFF),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(localOuter, outerRadius, outerRadius, rimPaint)
            }

            DeviceFrameStyle.STUDIO_CLAY -> {
                val clayColor = props.frameColor.toInt()
                val highlight = blendColor(clayColor, Color.WHITE, 0.14f)
                val shadowTint = blendColor(clayColor, Color.BLACK, 0.18f)
                val clayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        localOuter.left, localOuter.top, localOuter.right, localOuter.bottom,
                        highlight, shadowTint, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(localOuter, outerRadius, outerRadius, clayPaint)

                val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = max(1f, w * 0.003f)
                    color = withAlpha(Color.WHITE, 65)
                }
                canvas.drawRoundRect(localOuter, outerRadius, outerRadius, rimPaint)
            }

            DeviceFrameStyle.LIQUID_GLASS_FRAME -> {
                val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        localOuter.left, localOuter.top, localOuter.right, localOuter.bottom,
                        intArrayOf(
                            withAlpha(props.frameColor.toInt(), 140),
                            withAlpha(0xFF7DD3FC.toInt(), 65),
                            withAlpha(0xFFA78BFA.toInt(), 75)
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(localOuter, outerRadius, outerRadius, glassPaint)
                val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = max(1.5f, w * 0.005f)
                    shader = LinearGradient(
                        localOuter.left, localOuter.top, localOuter.right, localOuter.bottom,
                        intArrayOf(0xAAFFFFFF.toInt(), 0x337DD3FC, 0x99A78BFA.toInt()),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(localOuter, outerRadius, outerRadius, rimPaint)
            }

            DeviceFrameStyle.FRAMELESS -> {
                // No outer bezel; thin optical edge drawn after screenshot
            }
        }

        // 4. Screenshot Content + Permanent Privacy Redactions inside Screen Clip
        val screenPath = Path().apply {
            addRoundRect(localInner, innerRadius, innerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(screenPath)

        if (screenshot != null && !screenshot.isRecycled) {
            drawCenterCropBitmap(canvas, screenshot, localInner)

            // Apply permanent privacy redactions (Rectangle or Brush, Blur or Solid Mask)
            props.redactions.forEach { item ->
                when (item.shapeType) {
                    RedactionShapeType.RECTANGLE -> {
                        val rLeft = localInner.left + min(item.rectLeft, item.rectRight) * localInner.width()
                        val rTop = localInner.top + min(item.rectTop, item.rectBottom) * localInner.height()
                        val rRight = localInner.left + max(item.rectLeft, item.rectRight) * localInner.width()
                        val rBottom = localInner.top + max(item.rectTop, item.rectBottom) * localInner.height()
                        val redRect = RectF(rLeft, rTop, rRight, rBottom)
                        if (item.mode == RedactionMode.SOLID_MASK) {
                            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = item.maskColor.toInt()
                            }
                            canvas.drawRoundRect(redRect, localInner.width() * 0.015f, localInner.width() * 0.015f, maskPaint)
                        } else {
                            val blurred = blurredScreenshot
                            if (blurred != null && !blurred.isRecycled) {
                                canvas.save()
                                canvas.clipRect(redRect)
                                drawCenterCropBitmap(canvas, blurred, localInner)
                                canvas.restore()
                            } else {
                                val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = 0xE614151D.toInt()
                                }
                                canvas.drawRect(redRect, fallbackPaint)
                            }
                        }
                    }

                    RedactionShapeType.BRUSH -> {
                        if (item.brushPoints.size >= 2) {
                            val strokePath = Path()
                            item.brushPoints.forEachIndexed { idx, pt ->
                                val px = localInner.left + pt.x * localInner.width()
                                val py = localInner.top + pt.y * localInner.height()
                                if (idx == 0) strokePath.moveTo(px, py) else strokePath.lineTo(px, py)
                            }
                            val strokeWidthPx = localInner.width() * item.brushWidth.coerceIn(0.02f, 0.2f)
                            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                strokeCap = Paint.Cap.ROUND
                                strokeJoin = Paint.Join.ROUND
                                strokeWidth = strokeWidthPx
                            }
                            if (item.mode == RedactionMode.SOLID_MASK) {
                                strokePaint.color = item.maskColor.toInt()
                                canvas.drawPath(strokePath, strokePaint)
                            } else {
                                val blurred = blurredScreenshot
                                if (blurred != null && !blurred.isRecycled) {
                                    val fillPath = Path()
                                    strokePaint.getFillPath(strokePath, fillPath)
                                    canvas.save()
                                    canvas.clipPath(fillPath)
                                    drawCenterCropBitmap(canvas, blurred, localInner)
                                    canvas.restore()
                                } else {
                                    strokePaint.color = 0xE614151D.toInt()
                                    canvas.drawPath(strokePath, strokePaint)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    localInner.left, localInner.top, localInner.right, localInner.bottom,
                    0xFF141824.toInt(), 0xFF1E2235.toInt(), Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(localInner, placeholderPaint)
        }

        // 5. Cutout overlay (Dynamic Island / Center Punch) for framed phones
        if (props.frameStyle != DeviceFrameStyle.FRAMELESS) {
            when (props.cutoutStyle) {
                CutoutStyle.DYNAMIC_ISLAND -> {
                    val pillW = localInner.width() * 0.28f
                    val pillH = localInner.width() * 0.072f
                    val pillTop = localInner.top + localInner.width() * 0.026f
                    val pillRect = RectF(-pillW * 0.5f, pillTop, pillW * 0.5f, pillTop + pillH)
                    val cutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF06070A.toInt() }
                    canvas.drawRoundRect(pillRect, pillH * 0.5f, pillH * 0.5f, cutoutPaint)
                }

                CutoutStyle.CENTER_PUNCH -> {
                    val dotR = localInner.width() * 0.024f
                    val dotCy = localInner.top + localInner.width() * 0.048f
                    val cutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF06070A.toInt() }
                    canvas.drawCircle(0f, dotCy, dotR, cutoutPaint)
                    val lensPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF182238.toInt() }
                    canvas.drawCircle(0f, dotCy, dotR * 0.48f, lensPaint)
                }

                CutoutStyle.NONE -> Unit
            }
        }

        canvas.restore() // end screen clip

        // Frameless glass hairline border
        if (props.frameStyle == DeviceFrameStyle.FRAMELESS) {
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(1.2f, w * 0.004f)
                color = 0x44FFFFFF
            }
            canvas.drawRoundRect(localInner, innerRadius, innerRadius, rimPaint)
        }

        canvas.restore() // end transform
    }

    fun computeTextBounds(
        canvasWidth: Float,
        canvasHeight: Float,
        layer: SceneLayer,
        props: TextLayerProps
    ): RectF {
        val layout = buildStaticLayout(canvasWidth, canvasHeight, layer, props)
        val cx = canvasWidth * layer.centerX
        val cy = canvasHeight * layer.centerY
        val w = layout.width.toFloat()
        val h = layout.height.toFloat()
        return RectF(cx - w * 0.5f, cy - h * 0.5f, cx + w * 0.5f, cy + h * 0.5f)
    }

    fun drawTextLayer(
        canvas: Canvas,
        canvasWidth: Float,
        canvasHeight: Float,
        layer: SceneLayer,
        props: TextLayerProps
    ) {
        val layout = buildStaticLayout(canvasWidth, canvasHeight, layer, props)
        val cx = canvasWidth * layer.centerX
        val cy = canvasHeight * layer.centerY

        canvas.save()
        canvas.translate(cx, cy)
        if (layer.rotationDeg != 0f) {
            canvas.rotate(layer.rotationDeg)
        }
        canvas.translate(-layout.width * 0.5f, -layout.height * 0.5f)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun buildStaticLayout(
        canvasWidth: Float,
        canvasHeight: Float,
        layer: SceneLayer,
        props: TextLayerProps
    ): StaticLayout {
        val resScale = min(canvasWidth, canvasHeight) / 1080f
        val textSizePx = (props.fontSizeSp * 2.15f * resScale * layer.scale.coerceIn(0.4f, 2.5f)).coerceAtLeast(12f)
        val maxTextWidth = (canvasWidth * props.maxWidthFraction.coerceIn(0.25f, 0.96f)).toInt().coerceAtLeast(80)

        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = getTypeface(props.fontStyle, props.isBold)
            textSize = textSizePx
            color = props.textColor.toInt()
            letterSpacing = props.letterSpacing
            if (props.shadowEnabled) {
                setShadowLayer(
                    12f * resScale,
                    0f,
                    4f * resScale,
                    0x88000000.toInt()
                )
            }
        }
        val align = when (props.alignment) {
            TextAlignOption.LEFT -> Layout.Alignment.ALIGN_NORMAL
            TextAlignOption.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignOption.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }
        return StaticLayout.Builder
            .obtain(props.text.ifEmpty { " " }, 0, props.text.ifEmpty { " " }.length, paint, maxTextWidth)
            .setAlignment(align)
            .setLineSpacing(0f, props.lineHeightMultiplier.coerceIn(0.85f, 1.8f))
            .setIncludePad(false)
            .build()
    }

    private fun drawCenterCropBitmap(canvas: Canvas, bitmap: Bitmap, dest: RectF) {
        val bmpW = bitmap.width.toFloat()
        val bmpH = bitmap.height.toFloat()
        if (bmpW <= 0f || bmpH <= 0f || dest.width() <= 0f || dest.height() <= 0f) return

        val scale = max(dest.width() / bmpW, dest.height() / bmpH)
        val srcW = dest.width() / scale
        val srcH = dest.height() / scale
        val srcLeft = ((bmpW - srcW) * 0.5f).toInt().coerceAtLeast(0)
        val srcTop = ((bmpH - srcH) * 0.5f).toInt().coerceAtLeast(0)
        val srcRect = Rect(
            srcLeft,
            srcTop,
            (srcLeft + srcW).toInt().coerceAtMost(bitmap.width),
            (srcTop + srcH).toInt().coerceAtMost(bitmap.height)
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(bitmap, srcRect, dest, paint)
    }

    private fun drawSoftGlowOrShadow(
        canvas: Canvas,
        rect: RectF,
        cornerRadius: Float,
        color: Int,
        alpha: Float,
        blurRadius: Float,
        offsetX: Float,
        offsetY: Float,
        isExport: Boolean
    ) {
        val targetRect = RectF(
            rect.left + offsetX,
            rect.top + offsetY,
            rect.right + offsetX,
            rect.bottom + offsetY
        )
        val clampedAlpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
        if (isExport || Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = withAlpha(color, clampedAlpha)
                maskFilter = BlurMaskFilter(blurRadius.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawRoundRect(targetRect, cornerRadius, cornerRadius, paint)
        } else {
            // Multi-layer fallback for API < 28 hardware preview canvases
            val steps = 5
            for (s in 1..steps) {
                val expand = blurRadius * (s.toFloat() / steps) * 0.6f
                val stepAlpha = (clampedAlpha / (steps * 1.4f)).toInt().coerceIn(4, 255)
                val stepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = withAlpha(color, stepAlpha)
                }
                val r = RectF(
                    targetRect.left - expand,
                    targetRect.top - expand,
                    targetRect.right + expand,
                    targetRect.bottom + expand
                )
                canvas.drawRoundRect(r, cornerRadius + expand * 0.5f, cornerRadius + expand * 0.5f, stepPaint)
            }
        }
    }

    private fun buildPerspectiveMatrix(
        width: Float,
        height: Float,
        tiltXDeg: Float,
        tiltYDeg: Float
    ): Matrix {
        val hw = width * 0.5f
        val hh = height * 0.5f
        val rx = Math.toRadians(tiltXDeg.toDouble())
        val ry = Math.toRadians(tiltYDeg.toDouble())
        val cosX = cos(rx).toFloat()
        val sinX = sin(rx).toFloat()
        val cosY = cos(ry).toFloat()
        val sinY = sin(ry).toFloat()
        val dist = max(width, height) * 2.4f

        val src = floatArrayOf(
            -hw, -hh,
            hw, -hh,
            hw, hh,
            -hw, hh
        )
        val dst = FloatArray(8)
        for (i in 0 until 4) {
            val x = src[i * 2]
            val y = src[i * 2 + 1]
            val x1 = x * cosY
            val z1 = -x * sinY
            val y2 = y * cosX - z1 * sinX
            val z2 = y * sinX + z1 * cosX
            val factor = dist / (dist + z2).coerceAtLeast(dist * 0.35f)
            dst[i * 2] = x1 * factor
            dst[i * 2 + 1] = y2 * factor
        }
        return Matrix().apply {
            setPolyToPoly(src, 0, dst, 0, 4)
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)
    }

    private fun blendColor(c1: Int, c2: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (Color.red(c1) * inv + Color.red(c2) * ratio).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) * inv + Color.green(c2) * ratio).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) * inv + Color.blue(c2) * ratio).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(c1), r, g, b)
    }
}
