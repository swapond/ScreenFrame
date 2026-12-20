package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.UserPreferences
import com.example.model.CanvasPreset
import com.example.model.ExportFormat
import com.example.ui.components.GlassSectionTitle
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPanel
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.StudioAtmosphereBackdrop
import com.example.ui.components.StudioLabeledSlider
import com.example.ui.theme.IceBlue
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.SuccessMint

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    cacheSizeBytes: Long,
    onBack: () -> Unit,
    onToggleFullGlass: (Boolean) -> Unit,
    onToggleSnapToGuides: (Boolean) -> Unit,
    onSelectDefaultFormat: (ExportFormat) -> Unit,
    onChangeDefaultQuality: (Int) -> Unit,
    onSelectDefaultPreset: (CanvasPreset) -> Unit,
    onReplayOnboarding: () -> Unit,
    onCleanUnusedCache: () -> Unit
) {
    StudioAtmosphereBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 720.dp)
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
                    testTag = "settings_back_button"
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(R.string.settings),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PlatinumWhite
                    )
                    Text(
                        text = "Studio preferences & offline storage",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LiquidGlassPanel(
                    useFullGlass = preferences.useFullGlassBlur,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        GlassSectionTitle(title = "Interface & Editor")

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Liquid Glass Depth", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                                Text(
                                    text = "Disable for lightweight opaque panels on battery saver",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSlate
                                )
                            }
                            Switch(
                                checked = preferences.useFullGlassBlur,
                                onCheckedChange = onToggleFullGlass,
                                colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeep, checkedTrackColor = IceBlue)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Alignment Snapping & Guides", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                                Text(
                                    text = "Snap layers magnetically to canvas center & siblings",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSlate
                                )
                            }
                            Switch(
                                checked = preferences.snapToGuidesEnabled,
                                onCheckedChange = onToggleSnapToGuides,
                                colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeep, checkedTrackColor = IceBlue)
                            )
                        }
                    }
                }

                LiquidGlassPanel(
                    useFullGlass = preferences.useFullGlassBlur,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassSectionTitle(title = "Export Defaults")

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExportFormat.entries.forEach { fmt ->
                                LiquidGlassChip(
                                    label = fmt.label,
                                    selected = preferences.defaultExportFormat == fmt,
                                    onClick = { onSelectDefaultFormat(fmt) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        StudioLabeledSlider(
                            label = "Default JPEG / WebP Quality",
                            value = preferences.defaultExportQuality.toFloat(),
                            valueRange = 50f..100f,
                            valueFormatter = { "${it.toInt()}%" },
                            onValueChange = { onChangeDefaultQuality(it.toInt()) }
                        )

                        Text("Default Canvas Preset", style = MaterialTheme.typography.labelLarge, color = SilverText)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CanvasPreset.entries.filter { it != CanvasPreset.CUSTOM }) { preset ->
                                LiquidGlassChip(
                                    label = preset.displayName,
                                    selected = preferences.defaultCanvasPreset == preset,
                                    onClick = { onSelectDefaultPreset(preset) }
                                )
                            }
                        }
                    }
                }

                LiquidGlassPanel(
                    useFullGlass = preferences.useFullGlassBlur,
                    accentRim = true,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VerifiedUser, null, tint = SuccessMint)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("100% Offline & Private", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                                Text(
                                    text = "No accounts, no cloud uploads, no analytics. All screenshots and projects stay on your device.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverText
                                )
                            }
                        }

                        val mb = cacheSizeBytes / (1024f * 1024f)
                        Text(
                            text = String.format("Local project media: %.2f MB", mb),
                            style = MaterialTheme.typography.labelMedium,
                            color = IceBlue
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassPillButton(
                                text = "Clean Cache",
                                icon = Icons.Rounded.CleaningServices,
                                isPrimary = false,
                                onClick = onCleanUnusedCache,
                                testTag = "settings_clean_cache_button",
                                modifier = Modifier.weight(1f)
                            )
                            LiquidGlassPillButton(
                                text = "Replay Intro",
                                icon = Icons.Rounded.Replay,
                                isPrimary = false,
                                onClick = onReplayOnboarding,
                                testTag = "settings_replay_onboarding_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
