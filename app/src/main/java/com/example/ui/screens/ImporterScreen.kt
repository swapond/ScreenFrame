package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CanvasPreset
import com.example.ui.components.GlassSectionTitle
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPanel
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.StudioAtmosphereBackdrop
import com.example.ui.theme.GlassRimBright
import com.example.ui.theme.IceBlue
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.Obsidian
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.SurfaceElevated

@Composable
fun ImporterScreen(
    defaultPreset: CanvasPreset,
    useFullGlass: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreateProject: (uris: List<Uri>, preset: CanvasPreset, name: String?) -> Unit
) {
    val selectedUris = remember { mutableStateListOf<Uri>() }
    var selectedPreset by remember { mutableStateOf(defaultPreset) }
    var projectTitle by remember { mutableStateOf("") }

    val multiPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                if (!selectedUris.contains(uri) && selectedUris.size < 6) {
                    selectedUris.add(uri)
                }
            }
        }
    }

    StudioAtmosphereBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 700.dp)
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
                    testTag = "importer_back_button"
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(R.string.import_screenshots),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PlatinumWhite
                    )
                    Text(
                        text = "Zero-permission Android Photo Picker",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LiquidGlassPanel(
                    useFullGlass = useFullGlass,
                    accentRim = true,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        GlassSectionTitle(
                            title = "1. Select Screenshots",
                            subtitle = "Pick 1 to 6 screenshots for single or multi-device scenes"
                        )
                        Spacer(Modifier.height(14.dp))

                        if (selectedUris.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(SurfaceElevated.copy(alpha = 0.7f))
                                    .border(1.dp, GlassRimBright, RoundedCornerShape(18.dp))
                                    .clickable {
                                        multiPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .padding(28.dp)
                                    .testTag("importer_pick_box"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = "Choose screenshots",
                                        tint = IceBlue,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Tap to open Photo Picker",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PlatinumWhite
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Images stay 100% offline in app-private storage",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SilverText
                                    )
                                }
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(selectedUris, key = { it.toString() }) { uri ->
                                    Box(
                                        modifier = Modifier
                                            .width(108.dp)
                                            .aspectRatio(9f / 16f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Obsidian)
                                            .border(1.dp, IceBlue.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                    ) {
                                        AsyncImage(
                                            model = uri,
                                            contentDescription = "Selected screenshot",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        LiquidGlassIconButton(
                                            icon = Icons.Rounded.Close,
                                            contentDescription = "Remove screenshot",
                                            onClick = { selectedUris.remove(uri) },
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        )
                                    }
                                }
                                if (selectedUris.size < 6) {
                                    item {
                                        Box(
                                            modifier = Modifier
                                                .width(92.dp)
                                                .aspectRatio(9f / 16f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(SurfaceElevated)
                                                .border(1.dp, GlassRimBright, RoundedCornerShape(16.dp))
                                                .clickable {
                                                    multiPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                                contentDescription = "Add more screenshots",
                                                tint = IceBlue,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                LiquidGlassPanel(
                    useFullGlass = useFullGlass,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        GlassSectionTitle(
                            title = "2. Output Canvas Preset",
                            subtitle = "App Store & Play Store ratios featured first"
                        )
                        Spacer(Modifier.height(12.dp))
                        val orderedPresets = listOf(
                            CanvasPreset.APP_STORE_6_7,
                            CanvasPreset.PLAY_STORE_PORTRAIT,
                            CanvasPreset.PLAY_FEATURE_GRAPHIC,
                            CanvasPreset.SOCIAL_PORTRAIT_4_5,
                            CanvasPreset.SOCIAL_SQUARE,
                            CanvasPreset.SOCIAL_WIDE_16_9,
                            CanvasPreset.UHD_4K_PORTRAIT,
                            CanvasPreset.UHD_4K_LANDSCAPE
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(orderedPresets) { preset ->
                                LiquidGlassChip(
                                    label = "${preset.displayName} (${preset.width}×${preset.height})",
                                    selected = selectedPreset == preset,
                                    icon = if (selectedPreset == preset) Icons.Rounded.Check else null,
                                    onClick = { selectedPreset = preset }
                                )
                            }
                        }
                    }
                }

                LiquidGlassPanel(
                    useFullGlass = useFullGlass,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        GlassSectionTitle(title = "3. Project Title (Optional)")
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = projectTitle,
                            onValueChange = { projectTitle = it },
                            placeholder = { Text("e.g., Release v2.4 Promo") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = IceBlue, modifier = Modifier.size(28.dp))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassPillButton(
                        text = "Pick Photos",
                        icon = Icons.Rounded.PhotoLibrary,
                        isPrimary = false,
                        onClick = {
                            multiPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        testTag = "importer_pick_button",
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassPillButton(
                        text = if (selectedUris.isEmpty()) "Try Sample Shot" else "Open in Studio",
                        icon = Icons.Rounded.RocketLaunch,
                        isPrimary = true,
                        onClick = {
                            onCreateProject(
                                selectedUris.toList(),
                                selectedPreset,
                                projectTitle.trim().ifEmpty { null }
                            )
                        },
                        testTag = "importer_launch_button",
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}
