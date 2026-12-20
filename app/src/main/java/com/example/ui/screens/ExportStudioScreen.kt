package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.CanvasPreset
import com.example.model.ExportFormat
import com.example.ui.components.CheckerboardBackground
import com.example.ui.components.GlassSectionTitle
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPanel
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.StudioAtmosphereBackdrop
import com.example.ui.components.StudioLabeledSlider
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.GlassRimBright
import com.example.ui.theme.IceBlue
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.SuccessMint
import com.example.ui.viewmodel.ExportViewModel

@Composable
fun ExportStudioScreen(
    projectId: String,
    useFullGlass: Boolean,
    viewModel: ExportViewModel,
    onBack: () -> Unit
) {
    LaunchedEffect(projectId) {
        viewModel.loadProject(projectId)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val legacyWritePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.executeExport()
        } else {
            // Even if legacy gallery permission is denied, share cache still works
            viewModel.executeExport { uri, mime ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share ScreenFrame Visual"))
            }
        }
    }

    fun triggerSaveToGallery() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            val perm = Manifest.permission.WRITE_EXTERNAL_STORAGE
            val granted = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                legacyWritePermissionLauncher.launch(perm)
                return
            }
        }
        viewModel.executeExport()
    }

    fun triggerShare() {
        viewModel.executeExport { uri, mime ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share ScreenFrame Visual"))
        }
    }

    StudioAtmosphereBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 740.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    onClick = onBack,
                    testTag = "export_back_button"
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Export Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PlatinumWhite
                    )
                    Text(
                        text = "${uiState.resolvedWidth} × ${uiState.resolvedHeight} px • ${uiState.format.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = IceBlue
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = IceBlue)
                }
                return@StudioAtmosphereBackdrop
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Independent Offscreen Preview Card (no handles or UI controls!)
                LiquidGlassPanel(
                    useFullGlass = useFullGlass,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        val aspect = (uiState.resolvedWidth.toFloat() / uiState.resolvedHeight.coerceAtLeast(1).toFloat())
                            .coerceIn(0.45f, 2.2f)
                        Box(
                            modifier = Modifier
                                .height(220.dp)
                                .aspectRatio(aspect)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, GlassRimBright, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.transparentBackground && uiState.format != ExportFormat.JPEG) {
                                CheckerboardBackground(modifier = Modifier.fillMaxSize())
                            }
                            val bmp = uiState.previewBitmap
                            if (bmp != null && !bmp.isRecycled) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Independent export preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                CircularProgressIndicator(color = IceBlue, modifier = Modifier.size(28.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Independent full-resolution render preview (zero handles)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }
                }

                // Success or Error Feedback Banner
                uiState.exportResult?.let { result ->
                    LiquidGlassPanel(
                        useFullGlass = useFullGlass,
                        accentRim = true,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = SuccessMint, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (result.galleryUri != null) "Saved to Pictures/ScreenFrame" else "Ready to Share",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SuccessMint
                                )
                                val kb = (result.fileSizeBytes / 1024).coerceAtLeast(1)
                                Text(
                                    text = "${result.width}×${result.height} px • ${kb} KB",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SilverText
                                )
                            }
                        }
                    }
                }

                uiState.errorMessage?.let { err ->
                    LiquidGlassPanel(
                        useFullGlass = useFullGlass,
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = err, style = MaterialTheme.typography.bodyMedium, color = DangerCoral)
                    }
                }

                // Resolution Presets (App Store & Play Store + 4K + Custom)
                LiquidGlassPanel(
                    useFullGlass = useFullGlass,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassSectionTitle(
                            title = "Resolution Preset",
                            subtitle = "Store promos, social & 4K UHD"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CanvasPreset.entries) { preset ->
                                LiquidGlassChip(
                                    label = if (preset == CanvasPreset.CUSTOM) "Custom" else "${preset.displayName} (${preset.width}×${preset.height})",
                                    selected = uiState.selectedPreset == preset,
                                    onClick = { viewModel.selectPreset(preset) }
                                )
                            }
                        }

                        if (uiState.selectedPreset == CanvasPreset.CUSTOM) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = uiState.customWidthText,
                                    onValueChange = { viewModel.updateCustomDimensions(it, uiState.customHeightText) },
                                    label = { Text("Width (px)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = uiState.customHeightText,
                                    onValueChange = { viewModel.updateCustomDimensions(uiState.customWidthText, it) },
                                    label = { Text("Height (px)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Format, Transparency & Quality
                LiquidGlassPanel(
                    useFullGlass = useFullGlass,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassSectionTitle(title = "Format & Quality")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExportFormat.entries.forEach { fmt ->
                                LiquidGlassChip(
                                    label = fmt.label,
                                    selected = uiState.format == fmt,
                                    onClick = { viewModel.selectFormat(fmt) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Transparent Background", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                                Text(
                                    text = if (uiState.format == ExportFormat.JPEG) "Unavailable in JPEG (auto-switches to PNG)" else "Preserves alpha channel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSlate
                                )
                            }
                            Switch(
                                checked = uiState.transparentBackground,
                                onCheckedChange = { viewModel.setTransparentBackground(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeep, checkedTrackColor = IceBlue)
                            )
                        }

                        if (uiState.format != ExportFormat.PNG) {
                            StudioLabeledSlider(
                                label = "${uiState.format.label} Compression Quality",
                                value = uiState.quality.toFloat(),
                                valueRange = 50f..100f,
                                valueFormatter = { "${it.toInt()}%" },
                                onValueChange = { viewModel.setQuality(it.toInt()) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (uiState.isExporting) {
                LiquidGlassPanel(
                    useFullGlass = useFullGlass,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = IceBlue, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Rendering ${uiState.resolvedWidth}×${uiState.resolvedHeight}…",
                            style = MaterialTheme.typography.titleMedium,
                            color = PlatinumWhite
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassPillButton(
                        text = stringResource(R.string.share_export),
                        icon = Icons.Rounded.Share,
                        isPrimary = false,
                        onClick = ::triggerShare,
                        testTag = "export_share_button",
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassPillButton(
                        text = stringResource(R.string.save_to_gallery),
                        icon = Icons.Rounded.Download,
                        isPrimary = true,
                        onClick = ::triggerSaveToGallery,
                        testTag = "export_save_button",
                        modifier = Modifier.weight(1.25f)
                    )
                }
            }
        }
    }
}
