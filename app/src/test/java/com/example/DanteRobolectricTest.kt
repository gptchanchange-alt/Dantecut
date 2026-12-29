package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CustomTemplateEntity
import com.example.data.DanteDatabase
import com.example.data.DanteRepository
import com.example.data.ProjectEntity
import com.example.engine.ConcatEngineHelpers
import com.example.engine.MediaExporter
import com.example.engine.TimelineEngine
import com.example.model.AppSettings
import com.example.model.DanteCatalogs
import com.example.model.ExportOptions
import com.example.model.ExportUiState
import com.example.model.HomeTab
import com.example.model.MediaAsset
import com.example.model.MediaKind
import com.example.model.ProjectSummary
import com.example.model.TimelineDocument
import com.example.model.TrackKind
import com.example.ui.screens.HomeShellScreen
import com.example.ui.theme.DanteCutTheme
import com.example.ui.viewmodel.DanteViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class DanteRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: DanteDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DanteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun roomV2_projectAndCustomTemplateCrud_works() = runBlocking {
        val projectDao = db.projectDao()
        val tplDao = db.customTemplateDao()

        val project = ProjectEntity(
            id = "p1",
            name = "Proyek Uji",
            width = 1080,
            height = 1920,
            fps = 30,
            durationMs = 5000L,
            aspectId = "9:16",
            thumbnailUri = null,
            updatedAtMs = 1000L,
            timelineJson = "{}",
        )
        projectDao.upsert(project)
        assertEquals("Proyek Uji", projectDao.getById("p1")?.name)

        val tpl = CustomTemplateEntity(
            id = "ct1",
            name = "Template Uji",
            aspectId = "9:16",
            width = 1080,
            height = 1920,
            durationMs = 5000L,
            clipCount = 2,
            thumbnailUri = null,
            timelineJson = "{}",
            createdAtMs = 2000L,
        )
        tplDao.upsert(tpl)
        val templates = tplDao.observeAll().first()
        assertEquals(1, templates.size)
        assertEquals("Template Uji", templates.first().name)

        tplDao.deleteById("ct1")
        assertTrue(tplDao.observeAll().first().isEmpty())
    }

    @Test
    fun repository_seedsSamplesAndClearsCache() = runBlocking {
        val repo = DanteRepository(context)
        repo.ensureBundledSamplesSeeded()
        val media = repo.mediaFlow.first()
        assertTrue("Expected bundled sample media to be seeded", media.isNotEmpty())
        val sizeAfterClear = repo.clearCache()
        assertEquals(0L, sizeAfterClear)
    }

    @Test
    fun mediaExporter_guardsEmptyTimelineAndHiddenVideoTrack() = runBlocking {
        val exporter = MediaExporter(context)
        exporter.exportMp4("Kosong", TimelineDocument(), emptyList(), ExportOptions())
        assertTrue(exporter.state.value is ExportUiState.Error)

        val asset = MediaAsset("m1", "clip.mp4", MediaKind.VIDEO, "file:///tmp/clip.mp4", null, 3000L, 1080, 1920, 1024L)
        var doc = TimelineEngine.appendAsset(TimelineDocument(), asset)
        doc = doc.copy(tracks = doc.tracks.map { if (it.kind == TrackKind.VIDEO) it.copy(hidden = true) else it })
        exporter.exportMp4("Tersembunyi", doc, listOf(asset), ExportOptions())
        val state = exporter.state.value
        assertTrue(state is ExportUiState.Error)
        assertTrue((state as ExportUiState.Error).message.contains("disembunyikan"))
    }

    @Test
    fun bundledLuts_areReadable() {
        assertTrue(DanteCatalogs.BUNDLED_LUTS.isNotEmpty())
        DanteCatalogs.BUNDLED_LUTS.forEach { lut ->
            val info = TimelineEngine.inspectCubeLutInfo(context, lut.file)
            assertTrue("Expected LUT info for ${lut.file}, got: $info", info.contains("LUT 3D"))
        }
    }

    @Test
    fun serialization_roundTripsAllConcatFieldsAndLoadsLegacyJson() {
        var doc = TimelineDocument(
            canvasBgMode = "gradient",
            canvasBgColorHex = 0xFF0B2538L,
            canvasBgColor2Hex = 0xFF06B6D4L,
            coverImageUri = "file:///tmp/cover.jpg",
            coverTimeMs = 1234L,
            magneticTimeline = false,
            rippleDelete = false,
        )
        doc = ConcatEngineHelpers.toggleTrackMute(doc, "track_audio")
        doc = ConcatEngineHelpers.addShapeClip(doc, "heart", "Hati", fillHex = 0xFFFF375FL, strokeHex = 0xFFFFFFFFL, strokeWidth = 4f)
        val shapeId = doc.selectedClipId!!
        doc = TimelineEngine.updateClip(doc, shapeId) {
            it.copy(
                flipH = true,
                flipV = true,
                cropMode = "1:1",
                cropLeft = 0.08f,
                animationOut = "zoom-out",
                animationLoop = "pulse",
                textOutlineColorHex = 0xFF000000L,
                textOutlineWidth = 5f,
                textShadowEnabled = true,
                textGlowEnabled = true,
                textAlign = "right",
                loudnessNormalized = true,
                voiceEnhance = true,
            )
        }
        doc = ConcatEngineHelpers.addOrUpdateKeyframe(doc, shapeId, 500L).first

        val json = TimelineEngine.serialize(doc)
        val restored = TimelineEngine.deserialize(json)

        assertEquals("gradient", restored.canvasBgMode)
        assertEquals(0xFF0B2538L, restored.canvasBgColorHex)
        assertEquals("file:///tmp/cover.jpg", restored.coverImageUri)
        assertEquals(1234L, restored.coverTimeMs)
        assertFalse(restored.magneticTimeline)
        assertFalse(restored.rippleDelete)
        assertTrue(ConcatEngineHelpers.isTrackMuted(restored, "track_audio"))

        val rShape = restored.clips.first()
        assertEquals("heart", rShape.shapeKind)
        assertEquals(4f, rShape.shapeStrokeWidth, 0.01f)
        assertTrue(rShape.flipH && rShape.flipV)
        assertEquals("1:1", rShape.cropMode)
        assertEquals("zoom-out", rShape.animationOut)
        assertEquals("pulse", rShape.animationLoop)
        assertEquals(5f, rShape.textOutlineWidth, 0.01f)
        assertTrue(rShape.textShadowEnabled && rShape.textGlowEnabled)
        assertEquals("right", rShape.textAlign)
        assertTrue(rShape.loudnessNormalized && rShape.voiceEnhance)
        assertEquals(1, rShape.keyframes.size)

        val legacyJson = """{"playheadMs":0,"aspectId":"9:16","width":1080,"height":1920,"fps":30,"selectedClipId":"nonexistent_id","clips":[{"id":"old1","trackId":"track_video","kind":"VIDEO","label":"Old","startMs":0,"durationMs":3000}]}"""
        val fromLegacy = TimelineEngine.deserialize(legacyJson)
        assertEquals(1, fromLegacy.clips.size)
        assertEquals("old1", fromLegacy.selectedClipId)
        assertNotNull(fromLegacy.tracks.firstOrNull { it.kind == TrackKind.SHAPE })
        assertTrue(fromLegacy.magneticTimeline)
        assertTrue(fromLegacy.rippleDelete)
    }

    @Test
    fun roomMigration_1_to_2_createsCustomTemplatesTable() {
        val sqlDb = db.openHelper.writableDatabase
        sqlDb.execSQL("DROP TABLE IF EXISTS `custom_templates`")
        DanteDatabase.MIGRATION_1_2.migrate(sqlDb)
        sqlDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='custom_templates'").use { c ->
            assertTrue("Expected custom_templates table after MIGRATION_1_2", c.moveToFirst())
        }
    }

    @Test
    fun homeScreen_rendersPrimaryControlsAndFiltersProjects() {
        val vm = DanteViewModel(ApplicationProvider.getApplicationContext())
        val sampleProjects = listOf(
            ProjectSummary("p1", "Liburan Bali", 1080, 1920, 30, 8000L, "9:16", null, 2000L, "{}"),
            ProjectSummary("p2", "Vlog Kopi", 1080, 1920, 30, 5000L, "9:16", null, 1000L, "{}"),
        )
        composeTestRule.setContent {
            DanteCutTheme {
                HomeShellScreen(
                    viewModel = vm,
                    activeTab = HomeTab.EDIT,
                    projects = sampleProjects,
                    customTemplates = emptyList(),
                    mediaAssets = emptyList(),
                    cacheSizeBytes = 0L,
                    settings = AppSettings(),
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("new_video_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("project_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithText("Liburan Bali").assertIsDisplayed()
        composeTestRule.onNodeWithTag("project_menu_p1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("project_search_input").performTextInput("Kopi")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Vlog Kopi").assertIsDisplayed()
        composeTestRule.onNodeWithText("Liburan Bali").assertDoesNotExist()
    }
}
