package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ScreenFrameApplication
import com.example.data.preferences.UserPreferences
import com.example.engine.RenderAssetBundle
import com.example.model.BUNDLED_SAMPLE_SCREEN_KEY
import com.example.model.BackgroundType
import com.example.model.CanvasPreset
import com.example.model.CutoutStyle
import com.example.model.DeviceCategory
import com.example.model.DeviceFrameStyle
import com.example.model.DeviceLayerProps
import com.example.model.FontStyleOption
import com.example.model.LayerKind
import com.example.model.NormalizedPoint
import com.example.model.ProjectScene
import com.example.model.RedactionItem
import com.example.model.RedactionMode
import com.example.model.RedactionShapeType
import com.example.model.SceneLayer
import com.example.model.TextAlignOption
import com.example.model.TextLayerProps
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class EditorPanel(val label: String) {
    NONE("Canvas"),
    DEVICE_FRAME("Frame"),
    BACKGROUND("Backdrop"),
    TYPOGRAPHY("Type"),
    EFFECTS("Effects"),
    LAYERS("Layers"),
    REDACT("Redact")
}

data class EditorUiState(
    val isLoading: Boolean = true,
    val projectId: String = "",
    val projectName: String = "Untitled",
    val scene: ProjectScene = ProjectScene(),
    val selectedLayerId: String? = null,
    val activePanel: EditorPanel = EditorPanel.NONE,
    val assets: RenderAssetBundle = RenderAssetBundle(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSaving: Boolean = false,
    val isCanvasPanMode: Boolean = false,
    val redactionShape: RedactionShapeType = RedactionShapeType.RECTANGLE,
    val redactionMode: RedactionMode = RedactionMode.BLUR,
    val redactionColor: Long = 0xFF08090D,
    val errorMessage: String? = null
) {
    val selectedLayer: SceneLayer?
        get() = scene.layers.firstOrNull { it.id == selectedLayerId }
}

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ScreenFrameApplication
    private val repository = app.projectRepository
    private val exportEngine = app.exportEngine
    val sceneRenderer = app.sceneRenderer

    val preferences: StateFlow<UserPreferences> = app.settingsDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<ProjectScene>()
    private val redoStack = ArrayDeque<ProjectScene>()
    private var continuousSnapshot: ProjectScene? = null
    private var autoSaveJob: Job? = null
    private var assetLoadJob: Job? = null
    private var loadedProjectId: String? = null

    fun loadProject(projectId: String) {
        if (loadedProjectId == projectId && !_uiState.value.isLoading) return
        loadedProjectId = projectId
        undoStack.clear()
        redoStack.clear()

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val loaded = repository.getProject(projectId)
            if (loaded == null) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Project could not be found."
                )
                return@launch
            }
            val (entity, scene) = loaded
            val initialSelection = scene.layers.lastOrNull { it.kind == LayerKind.DEVICE }?.id
                ?: scene.layers.lastOrNull()?.id

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                projectId = entity.id,
                projectName = entity.name,
                scene = scene,
                selectedLayerId = initialSelection,
                canUndo = false,
                canRedo = false
            )
            reloadPreviewAssets(scene)
        }
    }

    private fun reloadPreviewAssets(scene: ProjectScene) {
        assetLoadJob?.cancel()
        assetLoadJob = viewModelScope.launch {
            val bundle = exportEngine.loadAssetsForScene(
                scene = scene,
                maxSourceDim = 1280,
                useCache = true
            )
            _uiState.value = _uiState.value.copy(assets = bundle)
        }
    }

    private fun pushUndo(snapshot: ProjectScene) {
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(snapshot)
        redoStack.clear()
    }

    fun beginContinuousEdit() {
        if (continuousSnapshot == null) {
            continuousSnapshot = _uiState.value.scene
        }
    }

    fun updateSceneTransient(transform: (ProjectScene) -> ProjectScene) {
        val current = _uiState.value.scene
        val next = transform(current)
        if (next != current) {
            _uiState.value = _uiState.value.copy(scene = next)
        }
    }

    fun commitContinuousEdit(reloadAssets: Boolean = false) {
        val snap = continuousSnapshot ?: return
        continuousSnapshot = null
        val current = _uiState.value.scene
        if (snap != current) {
            pushUndo(snap)
            _uiState.value = _uiState.value.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
            if (reloadAssets) reloadPreviewAssets(current)
            scheduleAutoSave()
        }
    }

    fun mutateScene(reloadAssets: Boolean = false, transform: (ProjectScene) -> ProjectScene) {
        val current = _uiState.value.scene
        val next = transform(current)
        if (next == current) return
        pushUndo(current)
        _uiState.value = _uiState.value.copy(
            scene = next,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
        if (reloadAssets) reloadPreviewAssets(next)
        scheduleAutoSave()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _uiState.value.scene
        val prev = undoStack.removeLast()
        redoStack.addLast(current)
        val validSelection = prev.layers.firstOrNull { it.id == _uiState.value.selectedLayerId }?.id
            ?: prev.layers.lastOrNull()?.id
        _uiState.value = _uiState.value.copy(
            scene = prev,
            selectedLayerId = validSelection,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
        reloadPreviewAssets(prev)
        scheduleAutoSave()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value.scene
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        val validSelection = next.layers.firstOrNull { it.id == _uiState.value.selectedLayerId }?.id
            ?: next.layers.lastOrNull()?.id
        _uiState.value = _uiState.value.copy(
            scene = next,
            selectedLayerId = validSelection,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
        reloadPreviewAssets(next)
        scheduleAutoSave()
    }

    fun selectLayer(layerId: String?) {
        _uiState.value = _uiState.value.copy(selectedLayerId = layerId)
    }

    fun setActivePanel(panel: EditorPanel) {
        val toggled = if (_uiState.value.activePanel == panel && panel != EditorPanel.NONE) {
            EditorPanel.NONE
        } else {
            panel
        }
        // If switching to Redact or Frame, ensure a device layer is selected if available
        val state = _uiState.value
        val nextSelected = if ((toggled == EditorPanel.REDACT || toggled == EditorPanel.DEVICE_FRAME || toggled == EditorPanel.EFFECTS) &&
            state.selectedLayer?.kind != LayerKind.DEVICE
        ) {
            state.scene.layers.lastOrNull { it.kind == LayerKind.DEVICE }?.id ?: state.selectedLayerId
        } else if (toggled == EditorPanel.TYPOGRAPHY && state.selectedLayer?.kind != LayerKind.TEXT) {
            state.scene.layers.lastOrNull { it.kind == LayerKind.TEXT }?.id ?: state.selectedLayerId
        } else {
            state.selectedLayerId
        }
        _uiState.value = state.copy(activePanel = toggled, selectedLayerId = nextSelected)
    }

    fun toggleCanvasPanMode() {
        _uiState.value = _uiState.value.copy(isCanvasPanMode = !_uiState.value.isCanvasPanMode)
    }

    fun renameProject(newName: String) {
        val clean = newName.trim().ifEmpty { return }
        _uiState.value = _uiState.value.copy(projectName = clean)
        scheduleAutoSave()
    }

    fun setCanvasPreset(preset: CanvasPreset) {
        mutateScene { scene ->
            scene.copy(
                canvasWidth = preset.width,
                canvasHeight = preset.height,
                presetName = preset.displayName
            )
        }
    }

    // --- Device Layer Actions ---

    fun addDeviceLayerFromUri(uri: Uri?) {
        viewModelScope.launch {
            val path = if (uri != null) {
                repository.mediaManager.importUriToPrivateStorage(uri) ?: BUNDLED_SAMPLE_SCREEN_KEY
            } else {
                BUNDLED_SAMPLE_SCREEN_KEY
            }
            val palette = repository.mediaManager.extractSmartPalette(path)
            val newId = UUID.randomUUID().toString()
            mutateScene(reloadAssets = true) { scene ->
                val count = scene.layers.count { it.kind == LayerKind.DEVICE }
                val newLayer = SceneLayer(
                    id = newId,
                    name = "Device ${count + 1}",
                    kind = LayerKind.DEVICE,
                    centerX = (0.46f + (count % 3) * 0.06f).coerceIn(0.25f, 0.75f),
                    centerY = (0.52f + (count % 2) * 0.05f).coerceIn(0.25f, 0.75f),
                    scale = 0.56f,
                    deviceProps = DeviceLayerProps(imageUriOrRes = path)
                )
                scene.copy(
                    layers = scene.layers + newLayer,
                    extractedPalette = palette
                )
            }
            _uiState.value = _uiState.value.copy(selectedLayerId = newId, activePanel = EditorPanel.DEVICE_FRAME)
        }
    }

    fun replaceSelectedDeviceScreenshot(uri: Uri) {
        val layerId = _uiState.value.selectedLayerId ?: return
        viewModelScope.launch {
            val path = repository.mediaManager.importUriToPrivateStorage(uri) ?: return@launch
            val palette = repository.mediaManager.extractSmartPalette(path)
            mutateScene(reloadAssets = true) { scene ->
                scene.copy(
                    extractedPalette = palette,
                    layers = scene.layers.map { layer ->
                        if (layer.id == layerId && layer.deviceProps != null) {
                            layer.copy(deviceProps = layer.deviceProps.copy(imageUriOrRes = path, redactions = emptyList()))
                        } else layer
                    }
                )
            }
        }
    }

    fun updateSelectedDeviceProps(reloadAssets: Boolean = false, update: (DeviceLayerProps) -> DeviceLayerProps) {
        val layerId = _uiState.value.selectedLayerId ?: return
        mutateScene(reloadAssets = reloadAssets) { scene ->
            scene.copy(
                layers = scene.layers.map { layer ->
                    if (layer.id == layerId && layer.deviceProps != null) {
                        layer.copy(deviceProps = update(layer.deviceProps))
                    } else layer
                }
            )
        }
    }

    fun updateSelectedDevicePropsTransient(update: (DeviceLayerProps) -> DeviceLayerProps) {
        val layerId = _uiState.value.selectedLayerId ?: return
        updateSceneTransient { scene ->
            scene.copy(
                layers = scene.layers.map { layer ->
                    if (layer.id == layerId && layer.deviceProps != null) {
                        layer.copy(deviceProps = update(layer.deviceProps))
                    } else layer
                }
            )
        }
    }

    // --- Text Layer Actions ---

    fun addTextLayer(isSubtitle: Boolean = false) {
        val newId = UUID.randomUUID().toString()
        mutateScene { scene ->
            val count = scene.layers.count { it.kind == LayerKind.TEXT }
            val newLayer = SceneLayer(
                id = newId,
                name = if (isSubtitle) "Subtitle ${count + 1}" else "Headline ${count + 1}",
                kind = LayerKind.TEXT,
                centerX = 0.5f,
                centerY = if (isSubtitle) 0.24f else 0.14f,
                scale = 1f,
                textProps = TextLayerProps(
                    text = if (isSubtitle) "Crisp device presentation." else "Showcase Your App",
                    isSubtitle = isSubtitle,
                    fontStyle = if (isSubtitle) FontStyleOption.PLUS_JAKARTA else FontStyleOption.SPACE_GROTESK,
                    fontSizeSp = if (isSubtitle) 24f else 48f,
                    isBold = !isSubtitle,
                    textColor = if (isSubtitle) 0xFFB8BDC9 else 0xFFF5F5F7,
                    alignment = TextAlignOption.CENTER
                )
            )
            scene.copy(layers = scene.layers + newLayer)
        }
        _uiState.value = _uiState.value.copy(selectedLayerId = newId, activePanel = EditorPanel.TYPOGRAPHY)
    }

    fun updateSelectedTextProps(update: (TextLayerProps) -> TextLayerProps) {
        val layerId = _uiState.value.selectedLayerId ?: return
        mutateScene { scene ->
            scene.copy(
                layers = scene.layers.map { layer ->
                    if (layer.id == layerId && layer.textProps != null) {
                        layer.copy(textProps = update(layer.textProps))
                    } else layer
                }
            )
        }
    }

    fun updateSelectedTextPropsTransient(update: (TextLayerProps) -> TextLayerProps) {
        val layerId = _uiState.value.selectedLayerId ?: return
        updateSceneTransient { scene ->
            scene.copy(
                layers = scene.layers.map { layer ->
                    if (layer.id == layerId && layer.textProps != null) {
                        layer.copy(textProps = update(layer.textProps))
                    } else layer
                }
            )
        }
    }

    // --- Background Studio Actions ---

    fun setCustomBackgroundImage(uri: Uri) {
        viewModelScope.launch {
            val path = repository.mediaManager.importUriToPrivateStorage(uri) ?: return@launch
            mutateScene(reloadAssets = true) { scene ->
                scene.copy(
                    background = scene.background.copy(
                        type = BackgroundType.CUSTOM_IMAGE,
                        imagePath = path
                    )
                )
            }
        }
    }

    fun extractPaletteFromSelectedDevice() {
        val targetShot = _uiState.value.selectedLayer?.deviceProps?.imageUriOrRes
            ?: _uiState.value.scene.layers.firstOrNull { it.kind == LayerKind.DEVICE }?.deviceProps?.imageUriOrRes
            ?: return
        viewModelScope.launch {
            val palette = repository.mediaManager.extractSmartPalette(targetShot)
            mutateScene { scene -> scene.copy(extractedPalette = palette) }
        }
    }

    // --- Privacy Redaction Actions ---

    fun setRedactionShape(shape: RedactionShapeType) {
        _uiState.value = _uiState.value.copy(redactionShape = shape)
    }

    fun setRedactionMode(mode: RedactionMode) {
        _uiState.value = _uiState.value.copy(redactionMode = mode)
    }

    fun setRedactionColor(color: Long) {
        _uiState.value = _uiState.value.copy(redactionColor = color)
    }

    fun addRedactionToSelectedDevice(item: RedactionItem) {
        updateSelectedDeviceProps(reloadAssets = true) { props ->
            props.copy(redactions = props.redactions + item)
        }
    }

    fun removeLastRedactionOnSelectedDevice() {
        updateSelectedDeviceProps(reloadAssets = false) { props ->
            if (props.redactions.isEmpty()) props
            else props.copy(redactions = props.redactions.dropLast(1))
        }
    }

    fun clearRedactionsOnSelectedDevice() {
        updateSelectedDeviceProps(reloadAssets = false) { props ->
            props.copy(redactions = emptyList())
        }
    }

    // --- Layer Manager Actions ---

    fun toggleLayerVisibility(layerId: String) {
        mutateScene { scene ->
            scene.copy(layers = scene.layers.map { if (it.id == layerId) it.copy(visible = !it.visible) else it })
        }
    }

    fun toggleLayerLock(layerId: String) {
        mutateScene { scene ->
            scene.copy(layers = scene.layers.map { if (it.id == layerId) it.copy(locked = !it.locked) else it })
        }
    }

    fun moveLayerOrder(layerId: String, moveUp: Boolean) {
        mutateScene { scene ->
            val list = scene.layers.toMutableList()
            val idx = list.indexOfFirst { it.id == layerId }
            if (idx == -1) return@mutateScene scene
            val targetIdx = if (moveUp) idx + 1 else idx - 1
            if (targetIdx !in list.indices) return@mutateScene scene
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            scene.copy(layers = list)
        }
    }

    fun duplicateLayer(layerId: String) {
        val newId = UUID.randomUUID().toString()
        mutateScene(reloadAssets = true) { scene ->
            val original = scene.layers.firstOrNull { it.id == layerId } ?: return@mutateScene scene
            val copy = original.copy(
                id = newId,
                name = "${original.name} Copy",
                centerX = (original.centerX + 0.05f).coerceIn(0.1f, 0.9f),
                centerY = (original.centerY + 0.05f).coerceIn(0.1f, 0.9f)
            )
            scene.copy(layers = scene.layers + copy)
        }
        _uiState.value = _uiState.value.copy(selectedLayerId = newId)
    }

    fun deleteLayer(layerId: String) {
        mutateScene { scene ->
            val updated = scene.layers.filterNot { it.id == layerId }
            scene.copy(layers = updated)
        }
        val currentState = _uiState.value
        if (currentState.selectedLayerId == layerId) {
            _uiState.value = currentState.copy(selectedLayerId = currentState.scene.layers.lastOrNull()?.id)
        }
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            delay(350)
            persistNow()
        }
    }

    suspend fun flushSaveNow() {
        autoSaveJob?.cancel()
        persistNow()
    }

    private suspend fun persistNow() {
        val state = _uiState.value
        if (state.projectId.isBlank() || state.isLoading) return
        val thumbBmp = runCatching { exportEngine.renderThumbnail(state.scene) }.getOrNull()
        val thumbPath = if (thumbBmp != null) {
            val saved = repository.mediaManager.saveThumbnail(state.projectId, thumbBmp)
            if (!thumbBmp.isRecycled) thumbBmp.recycle()
            saved
        } else null
        repository.saveScene(state.projectId, state.projectName, state.scene, thumbPath)
        _uiState.value = _uiState.value.copy(isSaving = false)
    }

    override fun onCleared() {
        super.onCleared()
        // Best-effort save happens via flushSaveNow on exit/export as well
    }
}
