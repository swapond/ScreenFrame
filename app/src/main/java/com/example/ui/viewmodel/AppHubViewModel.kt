package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ScreenFrameApplication
import com.example.data.preferences.UserPreferences
import com.example.data.repository.ProjectSummary
import com.example.model.CanvasPreset
import com.example.model.ExportFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppHubViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ScreenFrameApplication
    private val repository = app.projectRepository
    private val settings = app.settingsDataStore

    val projects: StateFlow<List<ProjectSummary>> = repository.allProjectsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPreferences: StateFlow<UserPreferences> = settings.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val initialOnboardingDone: StateFlow<Boolean?> = settings.preferencesFlow
        .let { flow ->
            MutableStateFlow<Boolean?>(null).also { state ->
                viewModelScope.launch {
                    flow.collect { prefs ->
                        state.value = prefs.hasCompletedOnboarding
                    }
                }
            }
        }

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        refreshCacheSize()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settings.setOnboardingCompleted(true)
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            settings.setOnboardingCompleted(false)
        }
    }

    fun setFullGlassBlur(enabled: Boolean) {
        viewModelScope.launch { settings.setFullGlassBlur(enabled) }
    }

    fun setDefaultExportFormat(format: ExportFormat) {
        viewModelScope.launch { settings.setDefaultExportFormat(format) }
    }

    fun setDefaultExportQuality(quality: Int) {
        viewModelScope.launch { settings.setDefaultExportQuality(quality) }
    }

    fun setDefaultCanvasPreset(preset: CanvasPreset) {
        viewModelScope.launch { settings.setDefaultCanvasPreset(preset) }
    }

    fun setSnapToGuides(enabled: Boolean) {
        viewModelScope.launch { settings.setSnapToGuidesEnabled(enabled) }
    }

    fun createBlankProject(preset: CanvasPreset, onCreated: (String) -> Unit) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = repository.createBlankProject(preset = preset)
                onCreated(id)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun createFromImportedUris(
        uris: List<Uri>,
        preset: CanvasPreset,
        name: String?,
        onCreated: (String) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = repository.createFromImportedUris(uris, preset, name)
                onCreated(id)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun createFromTemplate(
        templateId: String,
        uris: List<Uri> = emptyList(),
        onCreated: (String) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = repository.createFromTemplate(templateId, uris)
                onCreated(id)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch {
            val newId = repository.duplicateProject(projectId)
            if (newId != null) {
                _statusMessage.value = "Project duplicated"
            }
        }
    }

    fun renameProject(projectId: String, newName: String) {
        viewModelScope.launch {
            repository.renameProject(projectId, newName)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            refreshCacheSize()
            _statusMessage.value = "Project deleted"
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheSizeBytes.value = repository.mediaManager.getCacheSizeBytes()
        }
    }

    fun clearUnusedCache() {
        viewModelScope.launch {
            val deleted = repository.cleanupUnusedMedia()
            refreshCacheSize()
            _statusMessage.value = if (deleted > 0) {
                "Cleaned $deleted unused media file(s)"
            } else {
                "Storage is already optimized"
            }
        }
    }
}
