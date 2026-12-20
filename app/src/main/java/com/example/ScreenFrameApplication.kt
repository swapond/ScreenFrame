package com.example

import android.app.Application
import com.example.data.local.ScreenFrameDatabase
import com.example.data.media.LocalMediaManager
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.ProjectRepository
import com.example.engine.ExportEngine
import com.example.engine.SceneRenderer

class ScreenFrameApplication : Application() {
    val database by lazy { ScreenFrameDatabase.getInstance(this) }
    val settingsDataStore by lazy { SettingsDataStore(this) }
    val mediaManager by lazy { LocalMediaManager(this) }
    val sceneRenderer by lazy { SceneRenderer(this) }
    val exportEngine by lazy { ExportEngine(this, mediaManager, sceneRenderer) }
    val projectRepository by lazy { ProjectRepository(database.projectDao(), mediaManager) }
}
