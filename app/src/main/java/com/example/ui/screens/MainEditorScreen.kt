package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPanel
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.StudioAtmosphereBackdrop
import com.example.ui.editor.BackgroundStudioPanel
import com.example.ui.editor.DeviceFramePanel
import com.example.ui.editor.EffectsEditorPanel
import com.example.ui.editor.InteractiveEditorCanvas
import com.example.ui.editor.LayerManagerPanel
import com.example.ui.editor.PrivacyRedactionPanel
import com.example.ui.editor.TypographyEditorPanel
import com.example.ui.theme.IceBlue
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.SurfaceElevated
import com.example.ui.viewmodel.EditorPanel
import com.example.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.launch

@Composable
fun MainEditorScreen(
    projectId: String,
    viewModel: EditorViewModel,
    onNavigateBack: () -> Unit,
    onNavigateExport: (String) -> Unit
) {
    LaunchedEffect(projectId) {
        viewModel.loadProject(projectId)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var canvasZoom by remember { mutableFloatStateOf(1f) }
    var canvasPan by remember { mutableStateOf(Offset.Zero) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember { mutableStateOf("") }

    val addDevicePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.addDeviceLayerFromUri(uri)
    }

    val replaceDevicePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.replaceSelectedDeviceScreenshot(uri)
    }

    val customBgPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.setCustomBackgroundImage(uri)
    }

    fun saveAndExit() {
        scope.launch {
            viewModel.flushSaveNow()
            onNavigateBack()
        }
    }

    fun saveAndExport() {
        scope.launch {
            viewModel.flushSaveNow()
            onNavigateExport(projectId)
        }
    }

    BackHandler {
        if (uiState.activePanel != EditorPanel.NONE) {
            viewModel.setActivePanel(EditorPanel.NONE)
        } else {
            saveAndExit()
        }
    }

    StudioAtmosphereBackdrop {
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = IceBlue)
            }
            return@StudioAtmosphereBackdrop
        }

        if (uiState.errorMessage != null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(uiState.errorMessage ?: "Error", style = MaterialTheme.typography.titleLarge, color = PlatinumWhite)
                Spacer(Modifier.height(14.dp))
                LiquidGlassPillButton(text = stringResource(R.string.back), onClick = onNavigateBack)
            }
            return@StudioAtmosphereBackdrop
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. Full-bleed Interactive Canvas
            InteractiveEditorCanvas(
                scene = uiState.scene,
                assets = uiState.assets,
                renderer = viewModel.sceneRenderer,
                selectedLayerId = uiState.selectedLayerId,
                isPanMode = uiState.isCanvasPanMode,
                isRedactMode = uiState.activePanel == EditorPanel.REDACT,
                redactionShape = uiState.redactionShape,
                redactionMode = uiState.redactionMode,
                redactionColor = uiState.redactionColor,
                snapEnabled = prefs.snapToGuidesEnabled,
                canvasZoom = canvasZoom,
                canvasPan = canvasPan,
                onCanvasViewportChange = { z, p ->
                    canvasZoom = z
                    canvasPan = p
                },
                onSelectLayer = { viewModel.selectLayer(it) },
                onBeginLayerTransform = { viewModel.beginContinuousEdit() },
                onUpdateLayerTransform = { id, cx, cy, sc, rot ->
                    viewModel.updateSceneTransient { scene ->
                        scene.copy(
                            layers = scene.layers.map { l ->
                                if (l.id == id) l.copy(centerX = cx, centerY = cy, scale = sc, rotationDeg = rot)
                                else l
                            }
                        )
                    }
                },
                onCommitLayerTransform = { viewModel.commitContinuousEdit() },
                onAddRedaction = { item -> viewModel.addRedactionToSelectedDevice(item) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 68.dp, bottom = 92.dp)
            )

            // 2. Floating Top Liquid Glass Capsule Bar
            LiquidGlassPanel(
                useFullGlass = prefs.useFullGlassBlur,
                elevated = true,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        onClick = ::saveAndExit,
                        testTag = "editor_back_button"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                renameDraft = uiState.projectName
                                showRenameDialog = true
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = uiState.projectName,
                            style = MaterialTheme.typography.titleMedium,
                            color = PlatinumWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (uiState.isSaving) "Saving…" else "Auto-saved • ${uiState.scene.canvasWidth}×${uiState.scene.canvasHeight}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.isSaving) IceBlue else SuccessMint,
                            maxLines = 1
                        )
                    }

                    LiquidGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(R.string.undo),
                        enabled = uiState.canUndo,
                        onClick = { viewModel.undo() },
                        testTag = "editor_undo_button"
                    )
                    LiquidGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = stringResource(R.string.redo),
                        enabled = uiState.canRedo,
                        onClick = { viewModel.redo() },
                        testTag = "editor_redo_button"
                    )
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.PrivacyTip,
                        contentDescription = stringResource(R.string.redact),
                        selected = uiState.activePanel == EditorPanel.REDACT,
                        onClick = { viewModel.setActivePanel(EditorPanel.REDACT) },
                        testTag = "editor_redact_button"
                    )
                    Spacer(Modifier.width(4.dp))
                    LiquidGlassPillButton(
                        text = stringResource(R.string.export),
                        icon = Icons.Rounded.Share,
                        onClick = ::saveAndExport,
                        testTag = "editor_export_button"
                    )
                }
            }

            // 3. Floating Viewport Helper Pill (Pan Lock + Zoom Fit) when sheet is collapsed
            if (uiState.activePanel == EditorPanel.NONE) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPanel(
                        useFullGlass = prefs.useFullGlassBlur,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.OpenWith,
                                contentDescription = "Pan canvas mode",
                                selected = uiState.isCanvasPanMode,
                                onClick = { viewModel.toggleCanvasPanMode() }
                            )
                            Text(
                                text = "${(canvasZoom * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = SilverText,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.CenterFocusStrong,
                                contentDescription = "Reset zoom and pan",
                                onClick = {
                                    canvasZoom = 1f
                                    canvasPan = Offset.Zero
                                }
                            )
                        }
                    }
                }
            }

            // 4. Contextual Floating Liquid Glass Panel Sheet
            AnimatedVisibility(
                visible = uiState.activePanel != EditorPanel.NONE,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 12.dp, end = 12.dp, bottom = 84.dp)
                    .widthIn(max = 680.dp)
            ) {
                LiquidGlassPanel(
                    useFullGlass = prefs.useFullGlassBlur,
                    elevated = true,
                    accentRim = true,
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(end = 36.dp)) {
                            when (uiState.activePanel) {
                                EditorPanel.DEVICE_FRAME -> DeviceFramePanel(
                                    selectedDevice = uiState.selectedLayer?.takeIf { it.deviceProps != null },
                                    extractedPalette = uiState.scene.extractedPalette,
                                    onUpdateProps = { reload, fn -> viewModel.updateSelectedDeviceProps(reload, fn) },
                                    onBeginSlider = { viewModel.beginContinuousEdit() },
                                    onUpdatePropsTransient = { fn -> viewModel.updateSelectedDevicePropsTransient(fn) },
                                    onCommitSlider = { viewModel.commitContinuousEdit() },
                                    onReplaceScreenshot = {
                                        replaceDevicePhotoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onAddDevice = {
                                        addDevicePhotoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                )

                                EditorPanel.BACKGROUND -> BackgroundStudioPanel(
                                    background = uiState.scene.background,
                                    extractedPalette = uiState.scene.extractedPalette,
                                    onUpdateBackground = { reload, fn ->
                                        viewModel.mutateScene(reloadAssets = reload) { s ->
                                            s.copy(background = fn(s.background))
                                        }
                                    },
                                    onBeginSlider = { viewModel.beginContinuousEdit() },
                                    onUpdateBackgroundTransient = { fn ->
                                        viewModel.updateSceneTransient { s -> s.copy(background = fn(s.background)) }
                                    },
                                    onCommitSlider = {
                                        val needsReload = uiState.scene.background.type == com.example.model.BackgroundType.BLURRED_SCREENSHOT
                                        viewModel.commitContinuousEdit(reloadAssets = needsReload)
                                    },
                                    onPickCustomBackground = {
                                        customBgPhotoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onExtractPalette = { viewModel.extractPaletteFromSelectedDevice() }
                                )

                                EditorPanel.TYPOGRAPHY -> TypographyEditorPanel(
                                    selectedText = uiState.selectedLayer?.takeIf { it.textProps != null },
                                    extractedPalette = uiState.scene.extractedPalette,
                                    onAddText = { isSub -> viewModel.addTextLayer(isSub) },
                                    onUpdateText = { fn -> viewModel.updateSelectedTextProps(fn) },
                                    onBeginSlider = { viewModel.beginContinuousEdit() },
                                    onUpdateTextTransient = { fn -> viewModel.updateSelectedTextPropsTransient(fn) },
                                    onCommitSlider = { viewModel.commitContinuousEdit() }
                                )

                                EditorPanel.EFFECTS -> EffectsEditorPanel(
                                    selectedLayer = uiState.selectedLayer,
                                    extractedPalette = uiState.scene.extractedPalette,
                                    onUpdateDevice = { fn -> viewModel.updateSelectedDeviceProps(false, fn) },
                                    onBeginSlider = { viewModel.beginContinuousEdit() },
                                    onUpdateDeviceTransient = { fn -> viewModel.updateSelectedDevicePropsTransient(fn) },
                                    onUpdateLayerTransformTransient = { sc, rot ->
                                        val id = uiState.selectedLayerId ?: return@EffectsEditorPanel
                                        viewModel.updateSceneTransient { s ->
                                            s.copy(layers = s.layers.map { if (it.id == id) it.copy(scale = sc, rotationDeg = rot) else it })
                                        }
                                    },
                                    onCommitSlider = { viewModel.commitContinuousEdit() }
                                )

                                EditorPanel.LAYERS -> LayerManagerPanel(
                                    layers = uiState.scene.layers,
                                    selectedLayerId = uiState.selectedLayerId,
                                    onSelectLayer = { viewModel.selectLayer(it) },
                                    onToggleVisibility = { viewModel.toggleLayerVisibility(it) },
                                    onToggleLock = { viewModel.toggleLayerLock(it) },
                                    onMoveOrder = { id, up -> viewModel.moveLayerOrder(id, up) },
                                    onDuplicateLayer = { viewModel.duplicateLayer(it) },
                                    onDeleteLayer = { viewModel.deleteLayer(it) }
                                )

                                EditorPanel.REDACT -> PrivacyRedactionPanel(
                                    selectedDevice = uiState.selectedLayer?.takeIf { it.deviceProps != null },
                                    shape = uiState.redactionShape,
                                    mode = uiState.redactionMode,
                                    color = uiState.redactionColor,
                                    onSelectShape = { viewModel.setRedactionShape(it) },
                                    onSelectMode = { viewModel.setRedactionMode(it) },
                                    onSelectColor = { viewModel.setRedactionColor(it) },
                                    onUndoLast = { viewModel.removeLastRedactionOnSelectedDevice() },
                                    onClearAll = { viewModel.clearRedactionsOnSelectedDevice() }
                                )

                                EditorPanel.NONE -> Unit
                            }
                        }

                        LiquidGlassIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close tool panel",
                            onClick = { viewModel.setActivePanel(EditorPanel.NONE) },
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }
                }
            }

            // 5. Floating Bottom Liquid Glass Studio Dock
            LiquidGlassPanel(
                useFullGlass = prefs.useFullGlassBlur,
                elevated = true,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockToolItem(
                        icon = Icons.Rounded.PhoneAndroid,
                        label = "Frame",
                        selected = uiState.activePanel == EditorPanel.DEVICE_FRAME,
                        onClick = { viewModel.setActivePanel(EditorPanel.DEVICE_FRAME) },
                        testTag = "dock_frame"
                    )
                    DockToolItem(
                        icon = Icons.Rounded.Palette,
                        label = "Backdrop",
                        selected = uiState.activePanel == EditorPanel.BACKGROUND,
                        onClick = { viewModel.setActivePanel(EditorPanel.BACKGROUND) },
                        testTag = "dock_backdrop"
                    )
                    DockToolItem(
                        icon = Icons.Rounded.TextFields,
                        label = "Type",
                        selected = uiState.activePanel == EditorPanel.TYPOGRAPHY,
                        onClick = { viewModel.setActivePanel(EditorPanel.TYPOGRAPHY) },
                        testTag = "dock_type"
                    )
                    DockToolItem(
                        icon = Icons.Rounded.AutoFixHigh,
                        label = "Effects",
                        selected = uiState.activePanel == EditorPanel.EFFECTS,
                        onClick = { viewModel.setActivePanel(EditorPanel.EFFECTS) },
                        testTag = "dock_effects"
                    )
                    DockToolItem(
                        icon = Icons.Rounded.Layers,
                        label = "Layers",
                        selected = uiState.activePanel == EditorPanel.LAYERS,
                        onClick = { viewModel.setActivePanel(EditorPanel.LAYERS) },
                        testTag = "dock_layers"
                    )
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = SurfaceElevated,
            title = { Text("Rename project", color = PlatinumWhite) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Project name") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.renameProject(renameDraft)
                        showRenameDialog = false
                    }
                ) {
                    Text(stringResource(R.string.confirm), color = IceBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.cancel), color = SilverText)
                }
            }
        )
    }
}

@Composable
private fun DockToolItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) IceBlue.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) IceBlue else PlatinumWhite,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) IceBlue else MutedSlate
        )
    }
}
