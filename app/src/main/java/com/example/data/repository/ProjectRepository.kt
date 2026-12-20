package com.example.data.repository

import android.net.Uri
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.data.media.LocalMediaManager
import com.example.data.templates.TemplateCatalog
import com.example.model.BUNDLED_SAMPLE_SCREEN_KEY
import com.example.model.BackgroundSpec
import com.example.model.CanvasPreset
import com.example.model.DeviceFrameStyle
import com.example.model.DeviceLayerProps
import com.example.model.LayerKind
import com.example.model.ProjectScene
import com.example.model.SceneLayer
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

data class ProjectSummary(
    val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val thumbnailPath: String?,
    val layerCount: Int
)

class ProjectRepository(
    private val dao: ProjectDao,
    val mediaManager: LocalMediaManager
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val sceneAdapter = moshi.adapter(ProjectScene::class.java)

    val allProjectsFlow: Flow<List<ProjectSummary>> = dao.observeAllProjects().map { list ->
        list.map { entity ->
            val parsed = parseScene(entity.sceneJson)
            ProjectSummary(
                id = entity.id,
                name = entity.name,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt,
                canvasWidth = entity.canvasWidth,
                canvasHeight = entity.canvasHeight,
                thumbnailPath = entity.thumbnailPath,
                layerCount = parsed?.layers?.size ?: 0
            )
        }
    }

    fun parseScene(json: String): ProjectScene? = runCatching {
        sceneAdapter.fromJson(json)
    }.getOrNull()

    fun serializeScene(scene: ProjectScene): String = sceneAdapter.toJson(scene)

    suspend fun getProject(id: String): Pair<ProjectEntity, ProjectScene>? = withContext(Dispatchers.IO) {
        val entity = dao.getProjectById(id) ?: return@withContext null
        val scene = parseScene(entity.sceneJson) ?: ProjectScene()
        entity to scene
    }

    suspend fun createBlankProject(
        preset: CanvasPreset = CanvasPreset.PLAY_STORE_PORTRAIT,
        name: String = "Untitled Mockup"
    ): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val scene = ProjectScene(
            canvasWidth = preset.width,
            canvasHeight = preset.height,
            presetName = preset.displayName,
            background = BackgroundSpec(),
            layers = listOf(
                SceneLayer(
                    name = "Device 1",
                    kind = LayerKind.DEVICE,
                    centerX = 0.5f,
                    centerY = 0.53f,
                    scale = 0.64f,
                    deviceProps = DeviceLayerProps(
                        imageUriOrRes = BUNDLED_SAMPLE_SCREEN_KEY,
                        frameStyle = DeviceFrameStyle.TITANIUM_BEZEL
                    )
                )
            ),
            extractedPalette = mediaManager.extractSmartPalette(BUNDLED_SAMPLE_SCREEN_KEY)
        )
        val entity = ProjectEntity(
            id = id,
            name = name,
            createdAt = now,
            updatedAt = now,
            canvasWidth = scene.canvasWidth,
            canvasHeight = scene.canvasHeight,
            thumbnailPath = null,
            sceneJson = serializeScene(scene)
        )
        dao.upsertProject(entity)
        return id
    }

    suspend fun createFromImportedUris(
        uris: List<Uri>,
        preset: CanvasPreset = CanvasPreset.PLAY_STORE_PORTRAIT,
        projectName: String? = null
    ): String {
        val importedPaths = uris.mapNotNull { mediaManager.importUriToPrivateStorage(it) }
        val resolvedPaths = if (importedPaths.isEmpty()) listOf(BUNDLED_SAMPLE_SCREEN_KEY) else importedPaths

        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val count = resolvedPaths.size
        val layers = resolvedPaths.mapIndexed { idx, path ->
            val offsetX = if (count == 1) 0.5f else (0.36f + idx * (0.28f / (count - 1).coerceAtLeast(1))).coerceIn(0.25f, 0.75f)
            val offsetY = if (count == 1) 0.53f else 0.52f + (idx % 2) * 0.04f
            val scale = if (count == 1) 0.65f else 0.50f
            val rotation = if (count == 1) 0f else (-6f + idx * 12f).coerceIn(-12f, 12f)
            SceneLayer(
                name = "Screen ${idx + 1}",
                kind = LayerKind.DEVICE,
                centerX = offsetX,
                centerY = offsetY,
                scale = scale,
                rotationDeg = rotation,
                deviceProps = DeviceLayerProps(
                    imageUriOrRes = path,
                    frameStyle = DeviceFrameStyle.TITANIUM_BEZEL
                )
            )
        }
        val palette = mediaManager.extractSmartPalette(resolvedPaths.first())
        val scene = ProjectScene(
            canvasWidth = preset.width,
            canvasHeight = preset.height,
            presetName = preset.displayName,
            background = BackgroundSpec(
                primaryColor = palette.getOrElse(2) { 0xFF0A0F1D },
                secondaryColor = palette.getOrElse(0) { 0xFF1E2B4E },
                tertiaryColor = palette.getOrElse(1) { 0xFF3A245C },
                quaternaryColor = 0xFF08090D
            ),
            layers = layers,
            extractedPalette = palette
        )

        val finalName = projectName ?: if (count > 1) "Multi-Device (${count})" else "Screenshot Mockup"
        val entity = ProjectEntity(
            id = id,
            name = finalName,
            createdAt = now,
            updatedAt = now,
            canvasWidth = scene.canvasWidth,
            canvasHeight = scene.canvasHeight,
            thumbnailPath = null,
            sceneJson = serializeScene(scene)
        )
        dao.upsertProject(entity)
        return id
    }

    suspend fun createFromTemplate(
        templateId: String,
        importedUris: List<Uri> = emptyList()
    ): String {
        val template = TemplateCatalog.getById(templateId) ?: TemplateCatalog.templates.first()
        val importedPaths = importedUris.mapNotNull { mediaManager.importUriToPrivateStorage(it) }
        val baseScene = template.buildScene(importedPaths)
        val firstShot = baseScene.layers.firstOrNull { it.kind == LayerKind.DEVICE }?.deviceProps?.imageUriOrRes
            ?: BUNDLED_SAMPLE_SCREEN_KEY
        val palette = mediaManager.extractSmartPalette(firstShot)
        val finalScene = baseScene.copy(extractedPalette = palette)

        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val entity = ProjectEntity(
            id = id,
            name = template.title,
            createdAt = now,
            updatedAt = now,
            canvasWidth = finalScene.canvasWidth,
            canvasHeight = finalScene.canvasHeight,
            thumbnailPath = null,
            sceneJson = serializeScene(finalScene)
        )
        dao.upsertProject(entity)
        return id
    }

    suspend fun saveScene(
        projectId: String,
        name: String,
        scene: ProjectScene,
        thumbnailPath: String? = null
    ) {
        val existing = dao.getProjectById(projectId) ?: return
        val updated = existing.copy(
            name = name,
            updatedAt = System.currentTimeMillis(),
            canvasWidth = scene.canvasWidth,
            canvasHeight = scene.canvasHeight,
            thumbnailPath = thumbnailPath ?: existing.thumbnailPath,
            sceneJson = serializeScene(scene)
        )
        dao.upsertProject(updated)
    }

    suspend fun renameProject(projectId: String, newName: String) {
        val existing = dao.getProjectById(projectId) ?: return
        dao.upsertProject(
            existing.copy(
                name = newName.trim().ifEmpty { existing.name },
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun duplicateProject(projectId: String): String? {
        val existing = dao.getProjectById(projectId) ?: return null
        val newId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val copy = existing.copy(
            id = newId,
            name = "${existing.name} Copy",
            createdAt = now,
            updatedAt = now,
            thumbnailPath = null
        )
        dao.upsertProject(copy)
        return newId
    }

    suspend fun deleteProject(projectId: String) {
        val existing = dao.getProjectById(projectId)
        mediaManager.deleteFileIfExists(existing?.thumbnailPath)
        dao.deleteProjectById(projectId)
    }

    suspend fun cleanupUnusedMedia(): Int {
        val jsons = dao.getAllSceneJsons()
        val thumbs = dao.getAllThumbnailPaths().filterNotNull()
        val referenced = HashSet<String>(thumbs)
        jsons.forEach { json ->
            parseScene(json)?.let { scene ->
                scene.background.imagePath?.let { referenced.add(it) }
                scene.layers.forEach { layer ->
                    layer.deviceProps?.imageUriOrRes?.let { referenced.add(it) }
                }
            }
        }
        return mediaManager.clearOrphanedMedia(referenced)
    }
}
