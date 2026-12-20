package com.example.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.BackgroundSpec
import com.example.model.BackgroundType
import com.example.model.CutoutStyle
import com.example.model.DeviceCategory
import com.example.model.DeviceFrameStyle
import com.example.model.DeviceLayerProps
import com.example.model.RedactionMode
import com.example.model.RedactionShapeType
import com.example.model.SceneLayer
import com.example.ui.components.GlassSectionTitle
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.StudioLabeledSlider
import com.example.ui.theme.GlassRimBright
import com.example.ui.theme.IceBlue
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.Obsidian
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.VioletAccent

private val STUDIO_FRAME_COLORS = listOf(
    0xFF2B2F3C, // Natural Titanium Dark
    0xFFC5C9D3, // Natural Titanium Silver
    0xFF121318, // Obsidian Matte
    0xFFE8E6E1, // Studio Clay Chalk
    0xFF9FB7D0, // Ice Titanium
    0xFFB3A6DB, // Lavender Clay
    0xFF27394A, // Deep Slate
    0xFF5A4B41  // Warm Bronze
)

private val STUDIO_BG_SWATCHES = listOf(
    0xFF08090D,
    0xFF131B2E,
    0xFF271D46,
    0xFF0D2E35,
    0xFF3E1F3A,
    0xFF1F2937,
    0xFF7DD3FC,
    0xFFA78BFA,
    0xFF34D399,
    0xFFF5F5F7
)

@Composable
fun ColorSwatchRow(
    colors: List<Long>,
    selectedColor: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        items(colors.distinct()) { hex ->
            val isSelected = hex == selectedColor
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) IceBlue else GlassRimBright,
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) }
            )
        }
    }
}

@Composable
fun DeviceFramePanel(
    selectedDevice: SceneLayer?,
    extractedPalette: List<Long>,
    onUpdateProps: (Boolean, (DeviceLayerProps) -> DeviceLayerProps) -> Unit,
    onBeginSlider: () -> Unit,
    onUpdatePropsTransient: ((DeviceLayerProps) -> DeviceLayerProps) -> Unit,
    onCommitSlider: () -> Unit,
    onReplaceScreenshot: () -> Unit,
    onAddDevice: () -> Unit
) {
    val props = selectedDevice?.deviceProps
    if (props == null) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No device frame selected", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
            Spacer(Modifier.height(6.dp))
            Text("Select a device layer or add a new screenshot.", style = MaterialTheme.typography.bodyMedium, color = SilverText)
            Spacer(Modifier.height(12.dp))
            LiquidGlassPillButton(
                text = "Add Device Screenshot",
                icon = Icons.Rounded.Add,
                onClick = onAddDevice
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSectionTitle(
            title = "Device Frame Selector",
            subtitle = selectedDevice.name
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassPillButton(
                text = "Swap Photo",
                icon = Icons.Rounded.SwapHoriz,
                isPrimary = false,
                onClick = onReplaceScreenshot,
                modifier = Modifier.weight(1f)
            )
            LiquidGlassPillButton(
                text = "Add Device",
                icon = Icons.Rounded.Add,
                isPrimary = false,
                onClick = onAddDevice,
                modifier = Modifier.weight(1f)
            )
        }

        Text("Frame Style", style = MaterialTheme.typography.labelLarge, color = SilverText)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DeviceFrameStyle.entries) { style ->
                LiquidGlassChip(
                    label = style.label,
                    selected = props.frameStyle == style,
                    onClick = {
                        onUpdateProps(false) { it.copy(frameStyle = style) }
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DeviceCategory.entries.forEach { cat ->
                LiquidGlassChip(
                    label = cat.label,
                    icon = if (cat == DeviceCategory.SMARTPHONE) Icons.Rounded.PhoneAndroid else Icons.Rounded.TabletAndroid,
                    selected = props.category == cat,
                    onClick = {
                        onUpdateProps(false) {
                            it.copy(
                                category = cat,
                                cornerRadiusRatio = if (cat == DeviceCategory.TABLET) 0.06f else 0.11f,
                                cutoutStyle = if (cat == DeviceCategory.TABLET) CutoutStyle.NONE else it.cutoutStyle
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (props.frameStyle != DeviceFrameStyle.FRAMELESS && props.category == DeviceCategory.SMARTPHONE) {
            Text("Display Cutout", style = MaterialTheme.typography.labelLarge, color = SilverText)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CutoutStyle.entries.forEach { cut ->
                    LiquidGlassChip(
                        label = cut.label,
                        selected = props.cutoutStyle == cut,
                        onClick = { onUpdateProps(false) { it.copy(cutoutStyle = cut) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (props.frameStyle != DeviceFrameStyle.FRAMELESS) {
            Text("Frame Finish Color", style = MaterialTheme.typography.labelLarge, color = SilverText)
            ColorSwatchRow(
                colors = STUDIO_FRAME_COLORS + extractedPalette,
                selectedColor = props.frameColor,
                onSelect = { color -> onUpdateProps(false) { it.copy(frameColor = color) } }
            )
        }

        StudioLabeledSlider(
            label = "Corner Radius",
            value = props.cornerRadiusRatio,
            valueRange = 0f..0.20f,
            valueFormatter = { "${(it * 100).toInt()}%" },
            onValueChange = { v ->
                onBeginSlider()
                onUpdatePropsTransient { it.copy(cornerRadiusRatio = v) }
            },
            onValueChangeFinished = onCommitSlider
        )

        if (props.frameStyle != DeviceFrameStyle.FRAMELESS) {
            StudioLabeledSlider(
                label = "Bezel Thickness",
                value = props.bezelWidthRatio,
                valueRange = 0.015f..0.085f,
                valueFormatter = { "${(it * 1000).toInt()}" },
                onValueChange = { v ->
                    onBeginSlider()
                    onUpdatePropsTransient { it.copy(bezelWidthRatio = v) }
                },
                onValueChangeFinished = onCommitSlider
            )
        }
    }
}

@Composable
fun BackgroundStudioPanel(
    background: BackgroundSpec,
    extractedPalette: List<Long>,
    onUpdateBackground: (Boolean, (BackgroundSpec) -> BackgroundSpec) -> Unit,
    onBeginSlider: () -> Unit,
    onUpdateBackgroundTransient: ((BackgroundSpec) -> BackgroundSpec) -> Unit,
    onCommitSlider: () -> Unit,
    onPickCustomBackground: () -> Unit,
    onExtractPalette: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSectionTitle(
            title = "Background Studio",
            subtitle = "Mesh gradients, blurred shots & smart palette",
            trailing = {
                LiquidGlassChip(
                    label = "Extract",
                    icon = Icons.Rounded.AutoFixHigh,
                    selected = false,
                    onClick = onExtractPalette
                )
            }
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BackgroundType.entries) { type ->
                LiquidGlassChip(
                    label = type.label,
                    selected = background.type == type,
                    onClick = {
                        if (type == BackgroundType.CUSTOM_IMAGE && background.imagePath == null) {
                            onPickCustomBackground()
                        } else {
                            onUpdateBackground(type == BackgroundType.BLURRED_SCREENSHOT || type == BackgroundType.CUSTOM_IMAGE) {
                                it.copy(type = type)
                            }
                        }
                    }
                )
            }
        }

        if (extractedPalette.isNotEmpty() && background.type != BackgroundType.TRANSPARENT) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Palette, null, tint = IceBlue, modifier = Modifier.size(16.dp))
                Text("Smart Screenshot Palette", style = MaterialTheme.typography.labelLarge, color = IceBlue)
            }
            ColorSwatchRow(
                colors = extractedPalette,
                selectedColor = background.primaryColor,
                onSelect = { color ->
                    onUpdateBackground(false) { bg ->
                        bg.copy(
                            primaryColor = color,
                            secondaryColor = extractedPalette.getOrElse(1) { bg.secondaryColor },
                            tertiaryColor = extractedPalette.getOrElse(2) { bg.tertiaryColor }
                        )
                    }
                }
            )
        }

        when (background.type) {
            BackgroundType.SOLID -> {
                Text("Solid Color", style = MaterialTheme.typography.labelLarge, color = SilverText)
                ColorSwatchRow(
                    colors = STUDIO_BG_SWATCHES + extractedPalette,
                    selectedColor = background.primaryColor,
                    onSelect = { c -> onUpdateBackground(false) { it.copy(primaryColor = c) } }
                )
            }

            BackgroundType.LINEAR_GRADIENT, BackgroundType.RADIAL_GRADIENT -> {
                Text("Primary Stop", style = MaterialTheme.typography.labelLarge, color = SilverText)
                ColorSwatchRow(
                    colors = STUDIO_BG_SWATCHES + extractedPalette,
                    selectedColor = background.primaryColor,
                    onSelect = { c -> onUpdateBackground(false) { it.copy(primaryColor = c) } }
                )
                Text("Secondary Stop", style = MaterialTheme.typography.labelLarge, color = SilverText)
                ColorSwatchRow(
                    colors = STUDIO_BG_SWATCHES + extractedPalette,
                    selectedColor = background.secondaryColor,
                    onSelect = { c -> onUpdateBackground(false) { it.copy(secondaryColor = c) } }
                )
                if (background.type == BackgroundType.LINEAR_GRADIENT) {
                    StudioLabeledSlider(
                        label = "Gradient Angle",
                        value = background.gradientAngle,
                        valueRange = 0f..360f,
                        valueFormatter = { "${it.toInt()}°" },
                        onValueChange = { deg ->
                            onBeginSlider()
                            onUpdateBackgroundTransient { it.copy(gradientAngle = deg) }
                        },
                        onValueChangeFinished = onCommitSlider
                    )
                }
            }

            BackgroundType.MESH_GRADIENT -> {
                Text("Mesh Anchor 1", style = MaterialTheme.typography.labelLarge, color = SilverText)
                ColorSwatchRow(
                    colors = STUDIO_BG_SWATCHES + extractedPalette,
                    selectedColor = background.primaryColor,
                    onSelect = { c -> onUpdateBackground(false) { it.copy(primaryColor = c) } }
                )
                Text("Mesh Anchor 2", style = MaterialTheme.typography.labelLarge, color = SilverText)
                ColorSwatchRow(
                    colors = STUDIO_BG_SWATCHES + extractedPalette,
                    selectedColor = background.secondaryColor,
                    onSelect = { c -> onUpdateBackground(false) { it.copy(secondaryColor = c) } }
                )
                Text("Mesh Anchor 3", style = MaterialTheme.typography.labelLarge, color = SilverText)
                ColorSwatchRow(
                    colors = STUDIO_BG_SWATCHES + extractedPalette,
                    selectedColor = background.tertiaryColor,
                    onSelect = { c -> onUpdateBackground(false) { it.copy(tertiaryColor = c) } }
                )
            }

            BackgroundType.BLURRED_SCREENSHOT -> {
                StudioLabeledSlider(
                    label = "Blur Radius",
                    value = background.blurRadius,
                    valueRange = 8f..60f,
                    valueFormatter = { "${it.toInt()} px" },
                    onValueChange = { v ->
                        onBeginSlider()
                        onUpdateBackgroundTransient { it.copy(blurRadius = v) }
                    },
                    onValueChangeFinished = onCommitSlider
                )
                StudioLabeledSlider(
                    label = "Dim Overlay",
                    value = background.darkenOverlay,
                    valueRange = 0f..0.75f,
                    valueFormatter = { "${(it * 100).toInt()}%" },
                    onValueChange = { v ->
                        onBeginSlider()
                        onUpdateBackgroundTransient { it.copy(darkenOverlay = v) }
                    },
                    onValueChangeFinished = onCommitSlider
                )
            }

            BackgroundType.CUSTOM_IMAGE -> {
                LiquidGlassPillButton(
                    text = "Choose Background Image",
                    icon = Icons.Rounded.Image,
                    isPrimary = false,
                    onClick = onPickCustomBackground,
                    modifier = Modifier.fillMaxWidth()
                )
                StudioLabeledSlider(
                    label = "Dim Overlay",
                    value = background.darkenOverlay,
                    valueRange = 0f..0.75f,
                    valueFormatter = { "${(it * 100).toInt()}%" },
                    onValueChange = { v ->
                        onBeginSlider()
                        onUpdateBackgroundTransient { it.copy(darkenOverlay = v) }
                    },
                    onValueChangeFinished = onCommitSlider
                )
            }

            BackgroundType.TRANSPARENT -> {
                Text(
                    text = "Transparent canvas active. Export as PNG or WebP to preserve alpha channel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IceBlue
                )
            }
        }
    }
}

@Composable
fun PrivacyRedactionPanel(
    selectedDevice: SceneLayer?,
    shape: RedactionShapeType,
    mode: RedactionMode,
    color: Long,
    onSelectShape: (RedactionShapeType) -> Unit,
    onSelectMode: (RedactionMode) -> Unit,
    onSelectColor: (Long) -> Unit,
    onUndoLast: () -> Unit,
    onClearAll: () -> Unit
) {
    val props = selectedDevice?.deviceProps
    if (props == null) {
        Text(
            text = "Select a device screenshot layer to draw privacy redactions.",
            style = MaterialTheme.typography.bodyMedium,
            color = SilverText
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSectionTitle(
            title = "Privacy Redaction",
            subtitle = "Draw directly on the screenshot (${props.redactions.size} active)"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassChip(
                label = "Rectangle Box",
                icon = Icons.Rounded.CropSquare,
                selected = shape == RedactionShapeType.RECTANGLE,
                onClick = { onSelectShape(RedactionShapeType.RECTANGLE) },
                modifier = Modifier.weight(1f)
            )
            LiquidGlassChip(
                label = "Freehand Brush",
                icon = Icons.Rounded.Brush,
                selected = shape == RedactionShapeType.BRUSH,
                onClick = { onSelectShape(RedactionShapeType.BRUSH) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassChip(
                label = "Pixel Blur",
                icon = Icons.Rounded.BlurOn,
                selected = mode == RedactionMode.BLUR,
                onClick = { onSelectMode(RedactionMode.BLUR) },
                modifier = Modifier.weight(1f)
            )
            LiquidGlassChip(
                label = "Solid Mask",
                selected = mode == RedactionMode.SOLID_MASK,
                onClick = { onSelectMode(RedactionMode.SOLID_MASK) },
                modifier = Modifier.weight(1f)
            )
        }

        if (mode == RedactionMode.SOLID_MASK) {
            Text("Mask Color", style = MaterialTheme.typography.labelLarge, color = SilverText)
            ColorSwatchRow(
                colors = listOf(0xFF08090D, 0xFF1F2430, 0xFFF5F5F7, 0xFF7DD3FC, 0xFFA78BFA),
                selectedColor = color,
                onSelect = onSelectColor
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassPillButton(
                text = "Undo Stroke",
                icon = Icons.Rounded.Undo,
                isPrimary = false,
                enabled = props.redactions.isNotEmpty(),
                onClick = onUndoLast,
                modifier = Modifier.weight(1f)
            )
            LiquidGlassPillButton(
                text = "Clear All",
                icon = Icons.Rounded.DeleteSweep,
                isPrimary = false,
                enabled = props.redactions.isNotEmpty(),
                onClick = onClearAll,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = "Pinch with two fingers to zoom in for precise redaction; redactions bake permanently into exported pixels.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate
        )
    }
}
