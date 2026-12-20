package com.example.ui.editor

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.engine.RenderAssetBundle
import com.example.engine.SceneRenderer
import com.example.model.BackgroundType
import com.example.model.LayerKind
import com.example.model.NormalizedPoint
import com.example.model.ProjectScene
import com.example.model.RedactionItem
import com.example.model.RedactionMode
import com.example.model.RedactionShapeType
import com.example.model.SceneLayer
import com.example.ui.components.CheckerboardBackground
import com.example.ui.theme.GlassRimBright
import com.example.ui.theme.IceBlue
import com.example.ui.theme.VioletAccent
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Interactive design canvas with strict separation between:
 *  1. Canvas Viewport Navigation (pan & zoom)
 *  2. Selected Layer Transformation (drag, pinch-scale, two-finger rotate, magnetic snapping)
 *  3. Privacy Redaction Drawing (box or brush over selected device screen)
 */
@Composable
fun InteractiveEditorCanvas(
    scene: ProjectScene,
    assets: RenderAssetBundle,
    renderer: SceneRenderer,
    selectedLayerId: String?,
    isPanMode: Boolean,
    isRedactMode: Boolean,
    redactionShape: RedactionShapeType,
    redactionMode: RedactionMode,
    redactionColor: Long,
    snapEnabled: Boolean,
    canvasZoom: Float,
    canvasPan: Offset,
    onCanvasViewportChange: (zoom: Float, pan: Offset) -> Unit,
    onSelectLayer: (String?) -> Unit,
    onBeginLayerTransform: () -> Unit,
    onUpdateLayerTransform: (layerId: String, centerX: Float, centerY: Float, scale: Float, rotationDeg: Float) -> Unit,
    onCommitLayerTransform: () -> Unit,
    onAddRedaction: (RedactionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var guideVerticalX by remember { mutableStateOf<Float?>(null) }
    var guideHorizontalY by remember { mutableStateOf<Float?>(null) }
    var wasSnappedX by remember { mutableStateOf(false) }
    var wasSnappedY by remember { mutableStateOf(false) }

    // Live in-progress redaction preview coordinates (normalized 0..1 on target screen)
    var draftRectStart by remember { mutableStateOf<NormalizedPoint?>(null) }
    var draftRectEnd by remember { mutableStateOf<NormalizedPoint?>(null) }
    val draftBrushPoints = remember { mutableStateListOf<NormalizedPoint>() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        val availW = with(density) { maxWidth.toPx() }.coerceAtLeast(100f)
        val availH = with(density) { maxHeight.toPx() }.coerceAtLeast(100f)
        val paddingPx = with(density) { 28.dp.toPx() }
        val usableW = (availW - paddingPx * 2).coerceAtLeast(80f)
        val usableH = (availH - paddingPx * 2).coerceAtLeast(80f)

        val sceneAspect = scene.canvasWidth.toFloat() / scene.canvasHeight.coerceAtLeast(1).toFloat()
        val fitScale = min(usableW / scene.canvasWidth.toFloat(), usableH / scene.canvasHeight.toFloat())
        val baseArtboardW = scene.canvasWidth * fitScale
        val baseArtboardH = scene.canvasHeight * fitScale

        val artboardW = baseArtboardW * canvasZoom
        val artboardH = baseArtboardH * canvasZoom

        val artboardLeft = (availW - artboardW) * 0.5f + canvasPan.x
        val artboardTop = (availH - artboardH) * 0.5f + canvasPan.y

        // Helper: compute layer bounding box in artboard pixel space
        fun layerBoundsInArtboard(layer: SceneLayer, w: Float, h: Float): RectF? {
            if (!layer.visible) return null
            return when (layer.kind) {
                LayerKind.DEVICE -> layer.deviceProps?.let {
                    renderer.computeDeviceBounds(w, h, layer, it)
                }

                LayerKind.TEXT -> layer.textProps?.let {
                    renderer.computeTextBounds(w, h, layer, it)
                }
            }
        }

        fun hitTestLayer(artX: Float, artY: Float): SceneLayer? {
            // Top-most visible layer first
            for (i in scene.layers.indices.reversed()) {
                val layer = scene.layers[i]
                val rect = layerBoundsInArtboard(layer, artboardW, artboardH) ?: continue
                // Pad hit area slightly for comfortable touch selection
                val pad = 22f
                if (artX in (rect.left - pad)..(rect.right + pad) &&
                    artY in (rect.top - pad)..(rect.bottom + pad)
                ) {
                    return layer
                }
            }
            return null
        }

        // Gesture Coordinator covering entire viewport
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(
                    selectedLayerId,
                    isPanMode,
                    isRedactMode,
                    redactionShape,
                    redactionMode,
                    redactionColor,
                    snapEnabled,
                    scene.layers.size,
                    artboardW,
                    artboardH,
                    artboardLeft,
                    artboardTop,
                    canvasZoom,
                    canvasPan
                ) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val startArtX = firstDown.position.x - artboardLeft
                        val startArtY = firstDown.position.y - artboardTop

                        // Mode A: Privacy Redaction Drawing on selected Device Layer
                        val selectedDevice = scene.layers.firstOrNull {
                            it.id == selectedLayerId && it.kind == LayerKind.DEVICE && it.visible
                        }
                        if (isRedactMode && selectedDevice?.deviceProps != null) {
                            val devBounds = renderer.computeDeviceBounds(artboardW, artboardH, selectedDevice, selectedDevice.deviceProps)
                            val scrRect = renderer.computeScreenRect(devBounds, selectedDevice.deviceProps)

                            fun toNormScreen(pos: Offset): NormalizedPoint {
                                val ax = pos.x - artboardLeft
                                val ay = pos.y - artboardTop
                                return NormalizedPoint(
                                    x = ((ax - scrRect.left) / scrRect.width().coerceAtLeast(1f)).coerceIn(0f, 1f),
                                    y = ((ay - scrRect.top) / scrRect.height().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                )
                            }

                            var isMultiTouch = false
                            val startNorm = toNormScreen(firstDown.position)
                            if (redactionShape == RedactionShapeType.RECTANGLE) {
                                draftRectStart = startNorm
                                draftRectEnd = startNorm
                            } else {
                                draftBrushPoints.clear()
                                draftBrushPoints.add(startNorm)
                            }

                            var localZoom = canvasZoom
                            var localPan = canvasPan

                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount > 1) {
                                    isMultiTouch = true
                                    draftRectStart = null
                                    draftRectEnd = null
                                    draftBrushPoints.clear()

                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    localZoom = (localZoom * zoomChange).coerceIn(0.45f, 4.0f)
                                    localPan += panChange
                                    onCanvasViewportChange(localZoom, localPan)
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                } else if (!isMultiTouch && pressedCount == 1) {
                                    val ch = event.changes.first()
                                    val np = toNormScreen(ch.position)
                                    if (redactionShape == RedactionShapeType.RECTANGLE) {
                                        draftRectEnd = np
                                    } else {
                                        val last = draftBrushPoints.lastOrNull()
                                        if (last == null || hypot((np.x - last.x).toDouble(), (np.y - last.y).toDouble()) > 0.012) {
                                            draftBrushPoints.add(np)
                                        }
                                    }
                                    ch.consume()
                                }
                            } while (event.changes.any { it.pressed })

                            if (!isMultiTouch) {
                                if (redactionShape == RedactionShapeType.RECTANGLE) {
                                    val s = draftRectStart
                                    val e = draftRectEnd
                                    if (s != null && e != null && abs(s.x - e.x) > 0.02f && abs(s.y - e.y) > 0.02f) {
                                        onAddRedaction(
                                            RedactionItem(
                                                shapeType = RedactionShapeType.RECTANGLE,
                                                mode = redactionMode,
                                                rectLeft = min(s.x, e.x),
                                                rectTop = min(s.y, e.y),
                                                rectRight = max(s.x, e.x),
                                                rectBottom = max(s.y, e.y),
                                                maskColor = redactionColor
                                            )
                                        )
                                    }
                                } else if (draftBrushPoints.size >= 2) {
                                    onAddRedaction(
                                        RedactionItem(
                                            shapeType = RedactionShapeType.BRUSH,
                                            mode = redactionMode,
                                            brushPoints = draftBrushPoints.toList(),
                                            maskColor = redactionColor
                                        )
                                    )
                                }
                            }
                            draftRectStart = null
                            draftRectEnd = null
                            draftBrushPoints.clear()
                            return@awaitEachGesture
                        }

                        // Mode B: Normal Studio Interaction (Isolated Canvas Nav vs. Layer Transform)
                        val hit = hitTestLayer(startArtX, startArtY)
                        val activeSelected = scene.layers.firstOrNull { it.id == selectedLayerId }
                        val gestureTargetsSelectedLayer = !isPanMode &&
                            hit != null &&
                            hit.id == selectedLayerId &&
                            !hit.locked

                        var totalMovePx = 0f
                        var didBeginTransform = false
                        var curCenterX = activeSelected?.centerX ?: 0.5f
                        var curCenterY = activeSelected?.centerY ?: 0.5f
                        var curScale = activeSelected?.scale ?: 0.6f
                        var curRot = activeSelected?.rotationDeg ?: 0f

                        var localZoom = canvasZoom
                        var localPan = canvasPan
                        var usedMultiTouch = false

                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            val panDelta = event.calculatePan()
                            val zoomDelta = event.calculateZoom()
                            val rotDelta = event.calculateRotation()
                            totalMovePx += hypot(panDelta.x.toDouble(), panDelta.y.toDouble()).toFloat()
                            if (pressedCount > 1) usedMultiTouch = true

                            val centroidArt = event.calculateCentroid(useCurrent = false)
                            val centroidInSelected = if (activeSelected != null && !activeSelected.locked && !isPanMode) {
                                val r = layerBoundsInArtboard(activeSelected, artboardW, artboardH)
                                val pad = 64f
                                r != null &&
                                    (centroidArt.x - artboardLeft) in (r.left - pad)..(r.right + pad) &&
                                    (centroidArt.y - artboardTop) in (r.top - pad)..(r.bottom + pad)
                            } else false

                            val shouldTransformLayer = if (pressedCount > 1) {
                                centroidInSelected && !isPanMode
                            } else {
                                gestureTargetsSelectedLayer && totalMovePx > 4f
                            }

                            if (shouldTransformLayer && activeSelected != null) {
                                if (!didBeginTransform) {
                                    didBeginTransform = true
                                    onBeginLayerTransform()
                                }
                                var nextX = (curCenterX + panDelta.x / artboardW).coerceIn(-0.2f, 1.2f)
                                var nextY = (curCenterY + panDelta.y / artboardH).coerceIn(-0.2f, 1.2f)
                                val nextScale = (curScale * zoomDelta).coerceIn(0.18f, 1.5f)
                                var nextRot = curRot + rotDelta

                                // Magnetic Alignment Snapping
                                if (snapEnabled) {
                                    val snapThreshold = 0.016f
                                    var snappedX: Float? = null
                                    var snappedY: Float? = null

                                    if (abs(nextX - 0.5f) < snapThreshold) {
                                        nextX = 0.5f
                                        snappedX = 0.5f
                                    }
                                    if (abs(nextY - 0.5f) < snapThreshold) {
                                        nextY = 0.5f
                                        snappedY = 0.5f
                                    }

                                    // Snap to other visible layers' centers
                                    if (snappedX == null) {
                                        for (other in scene.layers) {
                                            if (other.id != activeSelected.id && other.visible && abs(nextX - other.centerX) < snapThreshold) {
                                                nextX = other.centerX
                                                snappedX = other.centerX
                                                break
                                            }
                                        }
                                    }
                                    if (snappedY == null) {
                                        for (other in scene.layers) {
                                            if (other.id != activeSelected.id && other.visible && abs(nextY - other.centerY) < snapThreshold) {
                                                nextY = other.centerY
                                                snappedY = other.centerY
                                                break
                                            }
                                        }
                                    }

                                    if (snappedX != null && !wasSnappedX) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    if (snappedY != null && !wasSnappedY) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    wasSnappedX = snappedX != null
                                    wasSnappedY = snappedY != null
                                    guideVerticalX = snappedX
                                    guideHorizontalY = snappedY
                                }

                                // Soft snap rotation near 0° / ±90°
                                if (abs(nextRot % 90f) < 1.8f && pressedCount > 1) {
                                    nextRot = (nextRot / 90f).roundToInt() * 90f
                                }

                                curCenterX = nextX
                                curCenterY = nextY
                                curScale = nextScale
                                curRot = nextRot
                                onUpdateLayerTransform(activeSelected.id, nextX, nextY, nextScale, nextRot)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (pressedCount > 1 || (!gestureTargetsSelectedLayer && totalMovePx > 4f)) {
                                // Canvas Navigation (Pan & Pinch Zoom)
                                localZoom = (localZoom * zoomDelta).coerceIn(0.45f, 4.0f)
                                localPan += panDelta
                                onCanvasViewportChange(localZoom, localPan)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } while (event.changes.any { it.pressed })

                        guideVerticalX = null
                        guideHorizontalY = null
                        wasSnappedX = false
                        wasSnappedY = false

                        if (didBeginTransform) {
                            onCommitLayerTransform()
                        } else if (!usedMultiTouch && totalMovePx <= 10f) {
                            // Single tap: select hit layer or deselect if tapped empty artboard
                            onSelectLayer(hit?.id)
                        }
                    }
                }
        ) {
            // Artboard Container
            val artboardWidthDp = with(density) { artboardW.toDp() }
            val artboardHeightDp = with(density) { artboardH.toDp() }

            Box(
                modifier = Modifier
                    .offset { IntOffset(artboardLeft.roundToInt(), artboardTop.roundToInt()) }
                    .size(artboardWidthDp, artboardHeightDp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, GlassRimBright, RoundedCornerShape(8.dp))
            ) {
                if (scene.background.type == BackgroundType.TRANSPARENT) {
                    CheckerboardBackground(modifier = Modifier.fillMaxSize())
                }

                // Pure Scene Rendering Canvas (Identical to 4K Export!)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { canvas ->
                        renderer.renderScene(
                            canvas = canvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            scene = scene,
                            assets = assets,
                            isExport = false
                        )
                    }

                    // Editor-Only Overlay: Center / Alignment Guides
                    val guideStroke = 1.5.dp.toPx()
                    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    guideVerticalX?.let { gx ->
                        drawLine(
                            color = IceBlue,
                            start = Offset(size.width * gx, 0f),
                            end = Offset(size.width * gx, size.height),
                            strokeWidth = guideStroke,
                            pathEffect = dash
                        )
                    }
                    guideHorizontalY?.let { gy ->
                        drawLine(
                            color = IceBlue,
                            start = Offset(0f, size.height * gy),
                            end = Offset(size.width, size.height * gy),
                            strokeWidth = guideStroke,
                            pathEffect = dash
                        )
                    }

                    // Editor-Only Overlay: Selection Bounding Frame
                    val selLayer = scene.layers.firstOrNull { it.id == selectedLayerId && it.visible }
                    if (selLayer != null) {
                        val selBounds = layerBoundsInArtboard(selLayer, size.width, size.height)
                        if (selBounds != null) {
                            val boxColor = if (selLayer.locked) VioletAccent else IceBlue
                            drawRoundRect(
                                color = boxColor,
                                topLeft = Offset(selBounds.left, selBounds.top),
                                size = Size(selBounds.width(), selBounds.height()),
                                cornerRadius = CornerRadius(12f, 12f),
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    pathEffect = if (selLayer.locked) dash else null
                                )
                            )
                            // Corner anchor indicators
                            val handleR = 5.dp.toPx()
                            listOf(
                                Offset(selBounds.left, selBounds.top),
                                Offset(selBounds.right, selBounds.top),
                                Offset(selBounds.left, selBounds.bottom),
                                Offset(selBounds.right, selBounds.bottom)
                            ).forEach { corner ->
                                drawCircle(color = Color.White, radius = handleR, center = corner)
                                drawCircle(color = boxColor, radius = handleR * 0.65f, center = corner)
                            }
                        }

                        // Live Redaction Draft Overlay
                        if (isRedactMode && selLayer.kind == LayerKind.DEVICE && selLayer.deviceProps != null) {
                            val devBounds = renderer.computeDeviceBounds(size.width, size.height, selLayer, selLayer.deviceProps)
                            val scrRect = renderer.computeScreenRect(devBounds, selLayer.deviceProps)

                            val s = draftRectStart
                            val e = draftRectEnd
                            if (s != null && e != null) {
                                val l = scrRect.left + min(s.x, e.x) * scrRect.width()
                                val t = scrRect.top + min(s.y, e.y) * scrRect.height()
                                val r = scrRect.left + max(s.x, e.x) * scrRect.width()
                                val b = scrRect.top + max(s.y, e.y) * scrRect.height()
                                drawRect(
                                    color = IceBlue.copy(alpha = 0.28f),
                                    topLeft = Offset(l, t),
                                    size = Size(r - l, b - t)
                                )
                                drawRect(
                                    color = IceBlue,
                                    topLeft = Offset(l, t),
                                    size = Size(r - l, b - t),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }

                            if (draftBrushPoints.size >= 2) {
                                val path = Path()
                                draftBrushPoints.forEachIndexed { idx, pt ->
                                    val px = scrRect.left + pt.x * scrRect.width()
                                    val py = scrRect.top + pt.y * scrRect.height()
                                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                }
                                drawPath(
                                    path = path,
                                    color = IceBlue.copy(alpha = 0.65f),
                                    style = Stroke(
                                        width = scrRect.width() * 0.055f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
