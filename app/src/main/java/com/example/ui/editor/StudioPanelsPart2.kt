package com.example.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.model.DeviceLayerProps
import com.example.model.FontStyleOption
import com.example.model.LayerKind
import com.example.model.PerspectiveSpec
import com.example.model.SceneLayer
import com.example.model.TextAlignOption
import com.example.model.TextLayerProps
import com.example.ui.components.GlassSectionTitle
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.StudioLabeledSlider
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.GlassRimBright
import com.example.ui.theme.GlassRimSubtle
import com.example.ui.theme.IceBlue
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.VioletAccent

@Composable
fun TypographyEditorPanel(
    selectedText: SceneLayer?,
    extractedPalette: List<Long>,
    onAddText: (Boolean) -> Unit,
    onUpdateText: ((TextLayerProps) -> TextLayerProps) -> Unit,
    onBeginSlider: () -> Unit,
    onUpdateTextTransient: ((TextLayerProps) -> TextLayerProps) -> Unit,
    onCommitSlider: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSectionTitle(
            title = "Typography Editor",
            subtitle = selectedText?.name ?: "Add or select a headline layer"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassPillButton(
                text = "Add Headline",
                icon = Icons.Rounded.Add,
                isPrimary = false,
                onClick = { onAddText(false) },
                modifier = Modifier.weight(1f)
            )
            LiquidGlassPillButton(
                text = "Add Subtitle",
                icon = Icons.Rounded.Add,
                isPrimary = false,
                onClick = { onAddText(true) },
                modifier = Modifier.weight(1f)
            )
        }

        val props = selectedText?.textProps
        if (props == null) {
            Text(
                text = "Tap an existing text block on the canvas or add a new headline above.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )
            return
        }

        OutlinedTextField(
            value = props.text,
            onValueChange = { value -> onUpdateText { it.copy(text = value) } },
            label = { Text("Headline or Subtitle Copy") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Font Family", style = MaterialTheme.typography.labelLarge, color = SilverText)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(FontStyleOption.entries) { font ->
                LiquidGlassChip(
                    label = font.label,
                    selected = props.fontStyle == font,
                    onClick = { onUpdateText { it.copy(fontStyle = font) } }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextAlignOption.entries.forEach { align ->
                val icon = when (align) {
                    TextAlignOption.LEFT -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                    TextAlignOption.CENTER -> Icons.Rounded.FormatAlignCenter
                    TextAlignOption.RIGHT -> Icons.AutoMirrored.Rounded.FormatAlignRight
                }
                LiquidGlassChip(
                    label = align.label,
                    icon = icon,
                    selected = props.alignment == align,
                    onClick = { onUpdateText { it.copy(alignment = align) } },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassChip(
                label = "Bold",
                icon = Icons.Rounded.FormatBold,
                selected = props.isBold,
                onClick = { onUpdateText { it.copy(isBold = !it.isBold) } },
                modifier = Modifier.weight(1f)
            )
            LiquidGlassChip(
                label = "Text Shadow",
                selected = props.shadowEnabled,
                onClick = { onUpdateText { it.copy(shadowEnabled = !it.shadowEnabled) } },
                modifier = Modifier.weight(1f)
            )
        }

        Text("Text Color", style = MaterialTheme.typography.labelLarge, color = SilverText)
        ColorSwatchRow(
            colors = listOf(0xFFF5F5F7, 0xFFB8BDC9, 0xFF7DD3FC, 0xFFA78BFA, 0xFF34D399, 0xFF08090D) + extractedPalette,
            selectedColor = props.textColor,
            onSelect = { c -> onUpdateText { it.copy(textColor = c) } }
        )

        StudioLabeledSlider(
            label = "Font Size",
            value = props.fontSizeSp,
            valueRange = 14f..86f,
            valueFormatter = { "${it.toInt()} sp" },
            onValueChange = { s ->
                onBeginSlider()
                onUpdateTextTransient { it.copy(fontSizeSp = s) }
            },
            onValueChangeFinished = onCommitSlider
        )

        StudioLabeledSlider(
            label = "Letter Spacing",
            value = props.letterSpacing,
            valueRange = -0.06f..0.25f,
            valueFormatter = { String.format("%.2f", it) },
            onValueChange = { ls ->
                onBeginSlider()
                onUpdateTextTransient { it.copy(letterSpacing = ls) }
            },
            onValueChangeFinished = onCommitSlider
        )
    }
}

@Composable
fun EffectsEditorPanel(
    selectedLayer: SceneLayer?,
    extractedPalette: List<Long>,
    onUpdateDevice: ((DeviceLayerProps) -> DeviceLayerProps) -> Unit,
    onBeginSlider: () -> Unit,
    onUpdateDeviceTransient: ((DeviceLayerProps) -> DeviceLayerProps) -> Unit,
    onUpdateLayerTransformTransient: (scale: Float, rotation: Float) -> Unit,
    onCommitSlider: () -> Unit
) {
    if (selectedLayer == null) {
        Text("Select a layer to adjust shadow, glow, or 3D perspective.", style = MaterialTheme.typography.bodyMedium, color = SilverText)
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSectionTitle(
            title = "Effects & Perspective",
            subtitle = selectedLayer.name
        )

        StudioLabeledSlider(
            label = "Layer Scale",
            value = selectedLayer.scale,
            valueRange = 0.2f..1.35f,
            valueFormatter = { "${(it * 100).toInt()}%" },
            onValueChange = { sc ->
                onBeginSlider()
                onUpdateLayerTransformTransient(sc, selectedLayer.rotationDeg)
            },
            onValueChangeFinished = onCommitSlider
        )

        StudioLabeledSlider(
            label = "2D Rotation",
            value = selectedLayer.rotationDeg,
            valueRange = -45f..45f,
            valueFormatter = { "${it.toInt()}°" },
            onValueChange = { rot ->
                onBeginSlider()
                onUpdateLayerTransformTransient(selectedLayer.scale, rot)
            },
            onValueChangeFinished = onCommitSlider
        )

        val devProps = selectedLayer.deviceProps
        if (devProps != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("3D Perspective Tilt", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                LiquidGlassChip(
                    label = "Reset 3D",
                    icon = Icons.Rounded.RestartAlt,
                    selected = false,
                    onClick = { onUpdateDevice { it.copy(perspective = PerspectiveSpec()) } }
                )
            }

            StudioLabeledSlider(
                label = "Horizontal Tilt (Y-Axis)",
                value = devProps.perspective.tiltY,
                valueRange = -32f..32f,
                valueFormatter = { "${it.toInt()}°" },
                onValueChange = { ty ->
                    onBeginSlider()
                    onUpdateDeviceTransient { it.copy(perspective = it.perspective.copy(tiltY = ty)) }
                },
                onValueChangeFinished = onCommitSlider
            )

            StudioLabeledSlider(
                label = "Vertical Tilt (X-Axis)",
                value = devProps.perspective.tiltX,
                valueRange = -28f..28f,
                valueFormatter = { "${it.toInt()}°" },
                onValueChange = { tx ->
                    onBeginSlider()
                    onUpdateDeviceTransient { it.copy(perspective = it.perspective.copy(tiltX = tx)) }
                },
                onValueChangeFinished = onCommitSlider
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Drop Shadow", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                Switch(
                    checked = devProps.shadow.enabled,
                    onCheckedChange = { on -> onUpdateDevice { it.copy(shadow = it.shadow.copy(enabled = on)) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeep, checkedTrackColor = IceBlue)
                )
            }

            if (devProps.shadow.enabled) {
                StudioLabeledSlider(
                    label = "Shadow Softness",
                    value = devProps.shadow.blurRadius,
                    valueRange = 8f..90f,
                    valueFormatter = { "${it.toInt()}" },
                    onValueChange = { b ->
                        onBeginSlider()
                        onUpdateDeviceTransient { it.copy(shadow = it.shadow.copy(blurRadius = b)) }
                    },
                    onValueChangeFinished = onCommitSlider
                )
                StudioLabeledSlider(
                    label = "Shadow Elevation Y",
                    value = devProps.shadow.offsetY,
                    valueRange = -20f..80f,
                    valueFormatter = { "${it.toInt()}" },
                    onValueChange = { oy ->
                        onBeginSlider()
                        onUpdateDeviceTransient { it.copy(shadow = it.shadow.copy(offsetY = oy)) }
                    },
                    onValueChangeFinished = onCommitSlider
                )
                StudioLabeledSlider(
                    label = "Shadow Opacity",
                    value = devProps.shadow.opacity,
                    valueRange = 0.05f..0.95f,
                    valueFormatter = { "${(it * 100).toInt()}%" },
                    onValueChange = { op ->
                        onBeginSlider()
                        onUpdateDeviceTransient { it.copy(shadow = it.shadow.copy(opacity = op)) }
                    },
                    onValueChangeFinished = onCommitSlider
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ambient Studio Glow", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                Switch(
                    checked = devProps.shadow.glowEnabled,
                    onCheckedChange = { on -> onUpdateDevice { it.copy(shadow = it.shadow.copy(glowEnabled = on)) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeep, checkedTrackColor = VioletAccent)
                )
            }

            if (devProps.shadow.glowEnabled) {
                ColorSwatchRow(
                    colors = listOf(0xFF7DD3FC, 0xFFA78BFA, 0xFF34D399, 0xFFF472B6, 0xFFFBBF24) + extractedPalette,
                    selectedColor = devProps.shadow.glowColor,
                    onSelect = { c -> onUpdateDevice { it.copy(shadow = it.shadow.copy(glowColor = c)) } }
                )
                StudioLabeledSlider(
                    label = "Glow Intensity",
                    value = devProps.shadow.glowOpacity,
                    valueRange = 0.08f..0.85f,
                    valueFormatter = { "${(it * 100).toInt()}%" },
                    onValueChange = { go ->
                        onBeginSlider()
                        onUpdateDeviceTransient { it.copy(shadow = it.shadow.copy(glowOpacity = go)) }
                    },
                    onValueChangeFinished = onCommitSlider
                )
            }
        }
    }
}

@Composable
fun LayerManagerPanel(
    layers: List<SceneLayer>,
    selectedLayerId: String?,
    onSelectLayer: (String) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onMoveOrder: (String, moveUp: Boolean) -> Unit,
    onDuplicateLayer: (String) -> Unit,
    onDeleteLayer: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassSectionTitle(
            title = "Layer Manager",
            subtitle = "Top layers appear in front (${layers.size} total)"
        )

        if (layers.isEmpty()) {
            Text(
                text = "No layers yet. Add a device screenshot or text block.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )
            return
        }

        // Display top-most layer first
        val reversed = layers.reversed()
        reversed.forEachIndexed { revIdx, layer ->
            val actualIdx = layers.lastIndex - revIdx
            val isSelected = layer.id == selectedLayerId
            val canMoveForward = actualIdx < layers.lastIndex
            val canMoveBackward = actualIdx > 0

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) IceBlue.copy(alpha = 0.14f) else SurfaceElevated.copy(alpha = 0.72f))
                    .border(
                        1.dp,
                        if (isSelected) IceBlue.copy(alpha = 0.55f) else GlassRimSubtle,
                        RoundedCornerShape(16.dp)
                    )
                    .clickable { onSelectLayer(layer.id) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (layer.kind == LayerKind.DEVICE) Icons.Rounded.PhoneAndroid else Icons.Rounded.TextFields,
                    contentDescription = null,
                    tint = if (isSelected) IceBlue else SilverText,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = layer.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (layer.visible) PlatinumWhite else MutedSlate
                    )
                    Text(
                        text = if (layer.kind == LayerKind.DEVICE) {
                            layer.deviceProps?.frameStyle?.label ?: "Device"
                        } else {
                            layer.textProps?.text?.replace("\n", " ")?.take(22) ?: "Text"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }

                LiquidGlassIconButton(
                    icon = Icons.Rounded.ArrowUpward,
                    contentDescription = "Bring forward",
                    enabled = canMoveForward,
                    onClick = { onMoveOrder(layer.id, true) }
                )
                LiquidGlassIconButton(
                    icon = Icons.Rounded.ArrowDownward,
                    contentDescription = "Send backward",
                    enabled = canMoveBackward,
                    onClick = { onMoveOrder(layer.id, false) }
                )
                LiquidGlassIconButton(
                    icon = if (layer.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (layer.visible) "Hide layer" else "Show layer",
                    selected = !layer.visible,
                    onClick = { onToggleVisibility(layer.id) }
                )
                LiquidGlassIconButton(
                    icon = if (layer.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = if (layer.locked) "Unlock layer" else "Lock layer",
                    selected = layer.locked,
                    onClick = { onToggleLock(layer.id) }
                )
                LiquidGlassIconButton(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = "Duplicate layer",
                    onClick = { onDuplicateLayer(layer.id) }
                )
                LiquidGlassIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete layer",
                    tint = DangerCoral,
                    onClick = { onDeleteLayer(layer.id) }
                )
            }
        }
    }
}
