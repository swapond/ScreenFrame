package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ScreenFrameApplication
import com.example.engine.ExportRequest
import com.example.engine.ExportResult
import com.example.model.BackgroundType
import com.example.model.CanvasPreset
import com.example.model.ExportFormat
import com.example.model.ProjectScene
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ExportUiState(
    val isLoading: Boolean = true,
    val projectName: String = "ScreenFrame",
    val scene: ProjectScene = ProjectScene(),
    val selectedPreset: CanvasPreset = CanvasPreset.PLAY_STORE_PORTRAIT,
    val customWidthText: String = "1080",
    val customHeightText: String = "1920",
    val format: ExportFormat = ExportFormat.PNG,
    val quality: Int = 94,
    val transparentBackground: Boolean = false,
    val previewBitmap: Bitmap? = null,
    val isExporting: Boolean = false,
    val exportResult: ExportResult? = null,
    val errorMessage: String? = null
) {
    val resolvedWidth: Int
        get() = if (selectedPreset == CanvasPreset.CUSTOM) {
            (customWidthText.toIntOrNull() ?: 1080).coerceIn(256, 3840)
        } else {
            selectedPreset.width
        }

    val resolvedHeight: Int
        get() = if (selectedPreset == CanvasPreset.CUSTOM) {
            (customHeightText.toIntOrNull() ?: 1920).coerceIn(256, 3840)
        } else {
            selectedPreset.height
        }
}

class ExportViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ScreenFrameApplication
    private val repository = app.projectRepository
    private val exportEngine = app.exportEngine
    private val settings = app.settingsDataStore

    private val _uiState = MutableStateFlow(ExportUiState())
    val uiState: StateFlow<ExportUiState> = _uiState.asStateFlow()

    private var previewJob: Job? = null

    fun loadProject(projectId: String) {
        viewModelScope.launch {
            _uiState.value = ExportUiState(isLoading = true)
            val prefs = settings.preferencesFlow.first()
            val loaded = repository.getProject(projectId)
            if (loaded == null) {
                _uiState.value = ExportUiState(isLoading = false, errorMessage = "Project not found")
                return@launch
            }
            val (entity, scene) = loaded
            val matchingPreset = CanvasPreset.entries.firstOrNull {
                it.width == scene.canvasWidth && it.height == scene.canvasHeight && it != CanvasPreset.CUSTOM
            } ?: CanvasPreset.CUSTOM

            val isTransparent = scene.background.type == BackgroundType.TRANSPARENT

            _uiState.value = ExportUiState(
                isLoading = false,
                projectName = entity.name,
                scene = scene,
                selectedPreset = matchingPreset,
                customWidthText = scene.canvasWidth.toString(),
                customHeightText = scene.canvasHeight.toString(),
                format = if (isTransparent && prefs.defaultExportFormat == ExportFormat.JPEG) ExportFormat.PNG else prefs.defaultExportFormat,
                quality = prefs.defaultExportQuality,
                transparentBackground = isTransparent
            )
            refreshPreview()
        }
    }

    fun selectPreset(preset: CanvasPreset) {
        _uiState.value = _uiState.value.copy(
            selectedPreset = preset,
            customWidthText = if (preset == CanvasPreset.CUSTOM) _uiState.value.customWidthText else preset.width.toString(),
            customHeightText = if (preset == CanvasPreset.CUSTOM) _uiState.value.customHeightText else preset.height.toString(),
            exportResult = null
        )
        refreshPreview()
    }

    fun updateCustomDimensions(widthStr: String, heightStr: String) {
        _uiState.value = _uiState.value.copy(
            selectedPreset = CanvasPreset.CUSTOM,
            customWidthText = widthStr.filter { it.isDigit() }.take(4),
            customHeightText = heightStr.filter { it.isDigit() }.take(4),
            exportResult = null
        )
        refreshPreview()
    }

    fun selectFormat(format: ExportFormat) {
        val current = _uiState.value
        _uiState.value = current.copy(
            format = format,
            transparentBackground = if (format == ExportFormat.JPEG) false else current.transparentBackground,
            exportResult = null
        )
        refreshPreview()
    }

    fun setQuality(quality: Int) {
        _uiState.value = _uiState.value.copy(quality = quality.coerceIn(50, 100), exportResult = null)
    }

    fun setTransparentBackground(enabled: Boolean) {
        val current = _uiState.value
        val nextFormat = if (enabled && current.format == ExportFormat.JPEG) ExportFormat.PNG else current.format
        _uiState.value = current.copy(
            transparentBackground = enabled,
            format = nextFormat,
            exportResult = null
        )
        refreshPreview()
    }

    private fun refreshPreview() {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val state = _uiState.value
            val w = state.resolvedWidth
            val h = state.resolvedHeight
            val ratio = w.toFloat() / h.coerceAtLeast(1).toFloat()
            val prevH = 640
            val prevW = (prevH * ratio).toInt().coerceIn(220, 960)
            val bmp = runCatching {
                exportEngine.renderToBitmap(
                    scene = state.scene,
                    targetWidth = prevW,
                    targetHeight = prevH,
                    forceTransparentBg = state.transparentBackground && state.format != ExportFormat.JPEG
                )
            }.getOrNull()
            _uiState.value = _uiState.value.copy(previewBitmap = bmp)
        }
    }

    fun executeExport(onShareReady: ((Uri, String) -> Unit)? = null) {
        val state = _uiState.value
        if (state.isExporting || state.isLoading) return

        viewModelScope.launch {
            _uiState.value = state.copy(isExporting = true, errorMessage = null, exportResult = null)
            runCatching {
                exportEngine.exportToGalleryAndShareCache(
                    ExportRequest(
                        scene = state.scene,
                        outputWidth = state.resolvedWidth,
                        outputHeight = state.resolvedHeight,
                        format = state.format,
                        quality = state.quality,
                        transparentBackground = state.transparentBackground,
                        fileNamePrefix = state.projectName
                    )
                )
            }.onSuccess { result ->
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportResult = result,
                    errorMessage = if (result.galleryUri == null && onShareReady == null) {
                        "Saved to app cache; gallery permission or storage unavailable."
                    } else null
                )
                onShareReady?.invoke(result.shareUri, state.format.mimeType)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    errorMessage = err.localizedMessage ?: "Export failed due to memory or storage limits."
                )
            }
        }
    }
}
