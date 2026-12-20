package com.example

import android.content.Context
import android.graphics.Color
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ScreenFrameDatabase
import com.example.data.media.LocalMediaManager
import com.example.data.repository.ProjectRepository
import com.example.data.templates.TemplateCatalog
import com.example.engine.ExportEngine
import com.example.engine.SceneRenderer
import com.example.model.BUNDLED_SAMPLE_SCREEN_KEY
import com.example.model.BackgroundType
import com.example.model.CanvasPreset
import com.example.model.DeviceFrameStyle
import com.example.model.NormalizedPoint
import com.example.model.RedactionItem
import com.example.model.RedactionMode
import com.example.model.RedactionShapeType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenFrameEngineTest {

    private lateinit var context: Context
    private lateinit var db: ScreenFrameDatabase
    private lateinit var mediaManager: LocalMediaManager
    private lateinit var repository: ProjectRepository
    private lateinit var renderer: SceneRenderer
    private lateinit var exportEngine: ExportEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ScreenFrameDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        mediaManager = LocalMediaManager(context)
        repository = ProjectRepository(db.projectDao(), mediaManager)
        renderer = SceneRenderer(context)
        exportEngine = ExportEngine(context, mediaManager, renderer)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `all templates produce valid scenes and round-trip through Moshi`() {
        assertTrue(TemplateCatalog.templates.isNotEmpty())
        TemplateCatalog.templates.forEach { template ->
            val scene = template.buildScene(listOf(BUNDLED_SAMPLE_SCREEN_KEY))
            assertTrue("Template ${template.id} has invalid width", scene.canvasWidth >= 500)
            assertTrue("Template ${template.id} has invalid height", scene.canvasHeight >= 500)
            assertTrue("Template ${template.id} should have layers", scene.layers.isNotEmpty())

            val json = repository.serializeScene(scene)
            val parsed = repository.parseScene(json)
            assertEquals(scene, parsed)
        }
    }

    @Test
    fun `room repository creates duplicates renames and deletes projects`() = runBlocking {
        val id = repository.createBlankProject(CanvasPreset.APP_STORE_6_7, "Launch Shot")
        val loaded = repository.getProject(id)
        assertNotNull(loaded)
        assertEquals("Launch Shot", loaded!!.first.name)
        assertEquals(CanvasPreset.APP_STORE_6_7.width, loaded.second.canvasWidth)

        repository.renameProject(id, "Renamed Launch")
        assertEquals("Renamed Launch", repository.getProject(id)!!.first.name)

        val dupId = repository.duplicateProject(id)
        assertNotNull(dupId)
        val all = repository.allProjectsFlow.first()
        assertEquals(2, all.size)

        repository.deleteProject(id)
        assertNull(repository.getProject(id))
        assertEquals(1, repository.allProjectsFlow.first().size)
    }

    @Test
    fun `export engine renders transparent PNG and solid redactions at target dimensions`() = runBlocking {
        val template = TemplateCatalog.getById("transparent_4k_sticker")!!
        val baseScene = template.buildScene(listOf(BUNDLED_SAMPLE_SCREEN_KEY))
        val redactedScene = baseScene.copy(
            layers = baseScene.layers.map { layer ->
                layer.deviceProps?.let { props ->
                    layer.copy(
                        deviceProps = props.copy(
                            frameStyle = DeviceFrameStyle.TITANIUM_BEZEL,
                            redactions = listOf(
                                RedactionItem(
                                    shapeType = RedactionShapeType.RECTANGLE,
                                    mode = RedactionMode.SOLID_MASK,
                                    rectLeft = 0.2f,
                                    rectTop = 0.2f,
                                    rectRight = 0.8f,
                                    rectBottom = 0.4f,
                                    maskColor = 0xFF00FF00
                                ),
                                RedactionItem(
                                    shapeType = RedactionShapeType.BRUSH,
                                    mode = RedactionMode.BLUR,
                                    brushPoints = listOf(
                                        NormalizedPoint(0.2f, 0.6f),
                                        NormalizedPoint(0.8f, 0.65f)
                                    )
                                )
                            )
                        )
                    )
                } ?: layer
            }
        )

        val bitmap = exportEngine.renderToBitmap(
            scene = redactedScene,
            targetWidth = 540,
            targetHeight = 960,
            forceTransparentBg = true
        )

        assertEquals(540, bitmap.width)
        assertEquals(960, bitmap.height)
        // Corner pixel on transparent background must remain transparent
        assertEquals(0, Color.alpha(bitmap.getPixel(4, 4)))
        // Center pixel inside framed device must be opaque
        assertEquals(255, Color.alpha(bitmap.getPixel(270, 480)))
        // Pixel inside solid green redaction region (~30% height of screen) must be green
        val redactedPixel = bitmap.getPixel(270, 315)
        assertTrue("Expected green solid redaction mask", Color.green(redactedPixel) > 220 && Color.red(redactedPixel) < 30)
        assertEquals(BackgroundType.TRANSPARENT, redactedScene.background.type)
        bitmap.recycle()
    }
}
