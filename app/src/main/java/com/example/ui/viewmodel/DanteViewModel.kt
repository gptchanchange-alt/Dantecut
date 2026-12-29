package com.example.ui.viewmodel

import android.app.Application
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DanteRepository
import com.example.data.SettingsStore
import com.example.engine.ConcatEngineHelpers
import com.example.engine.MediaExporter
import com.example.engine.TimelineEngine
import com.example.model.AppSettings
import com.example.model.ColorGrade
import com.example.model.CustomTemplateSummary
import com.example.model.DanteCatalogs
import com.example.model.DockCategoryId
import com.example.model.DrawingPoint
import com.example.model.DrawingStroke
import com.example.model.ExportOptions
import com.example.model.ExportUiState
import com.example.model.HomeTab
import com.example.model.MediaAsset
import com.example.model.MediaKind
import com.example.model.OfflineTemplate
import com.example.model.ProjectSummary
import com.example.model.SocialExportPreset
import com.example.model.StackedEffect
import com.example.model.TimelineClip
import com.example.model.TimelineDocument
import com.example.model.TrackKind
import com.example.model.TransitionSpec
import com.example.model.VoiceoverState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class DanteViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = DanteRepository(application)
    private val settingsStore = SettingsStore(application)
    private val exporter = MediaExporter(application)

    val projects: StateFlow<List<ProjectSummary>> = repository.projectsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaAssets: StateFlow<List<MediaAsset>> = repository.mediaFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customTemplates: StateFlow<List<CustomTemplateSummary>> = repository.customTemplatesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val exportState: StateFlow<ExportUiState> = exporter.state

    private val _clipboardClip = MutableStateFlow<TimelineClip?>(null)
    val clipboardClip: StateFlow<TimelineClip?> = _clipboardClip.asStateFlow()

    private val _homeTab = MutableStateFlow(HomeTab.EDIT)
    val homeTab: StateFlow<HomeTab> = _homeTab.asStateFlow()

    private val _inEditor = MutableStateFlow(false)
    val inEditor: StateFlow<Boolean> = _inEditor.asStateFlow()

    private val _activeProject = MutableStateFlow<ProjectSummary?>(null)
    val activeProject: StateFlow<ProjectSummary?> = _activeProject.asStateFlow()

    private val _timeline = MutableStateFlow(TimelineDocument())
    val timeline: StateFlow<TimelineDocument> = _timeline.asStateFlow()

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _activeDock = MutableStateFlow<DockCategoryId?>(null)
    val activeDock: StateFlow<DockCategoryId?> = _activeDock.asStateFlow()

    private val _exportSheetOpen = MutableStateFlow(false)
    val exportSheetOpen: StateFlow<Boolean> = _exportSheetOpen.asStateFlow()

    private val _drawMode = MutableStateFlow(false)
    val drawMode: StateFlow<Boolean> = _drawMode.asStateFlow()

    private val _drawColorHex = MutableStateFlow(0xFFFFFFFFL)
    val drawColorHex: StateFlow<Long> = _drawColorHex.asStateFlow()

    private val _drawWidthDp = MutableStateFlow(6f)
    val drawWidthDp: StateFlow<Float> = _drawWidthDp.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _voiceover = MutableStateFlow(VoiceoverState())
    val voiceover: StateFlow<VoiceoverState> = _voiceover.asStateFlow()

    private val undoStack = ArrayDeque<TimelineDocument>()
    private val redoStack = ArrayDeque<TimelineDocument>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private var lastCoalesceKey: String? = null
    private var lastCoalesceAtMs: Long = 0L

    private var autosaveJob: Job? = null
    private var voiceTimerJob: Job? = null
    private var countInJob: Job? = null
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null

    init {
        viewModelScope.launch {
            repository.ensureBundledSamplesSeeded()
            refreshCacheSize()
        }
    }

    fun selectHomeTab(tab: HomeTab) {
        _homeTab.value = tab
        if (tab == HomeTab.SETTINGS) refreshCacheSize()
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun setActiveDock(dock: DockCategoryId?) {
        _activeDock.value = if (_activeDock.value == dock) null else dock
        if (dock != DockCategoryId.STICKER) {
            _drawMode.value = false
        }
    }

    fun setDrawMode(enabled: Boolean) {
        _drawMode.value = enabled
    }

    fun setDrawColor(hex: Long) {
        _drawColorHex.value = hex
    }

    fun setDrawWidth(width: Float) {
        _drawWidthDp.value = width.coerceIn(2f, 20f)
    }

    fun openExportSheet(open: Boolean) {
        _exportSheetOpen.value = open
        if (!open) exporter.reset()
    }

    fun setPlaying(play: Boolean) {
        _playing.value = play
    }

    fun togglePlaying() {
        val doc = _timeline.value
        if (doc.durationMs <= 0L) {
            showToast("Tambahkan klip media terlebih dahulu")
            return
        }
        if (!_playing.value && doc.playheadMs >= doc.durationMs - 80L) {
            _timeline.value = doc.copy(playheadMs = 0L)
        }
        _playing.value = !_playing.value
    }

    fun seekTo(ms: Long) {
        val doc = _timeline.value
        val maxMs = doc.durationMs.coerceAtLeast(0L)
        _timeline.value = doc.copy(playheadMs = ms.coerceIn(0L, maxMs))
    }

    fun setZoom(dpPerSec: Float) {
        _timeline.value = _timeline.value.copy(zoomDpPerSec = dpPerSec.coerceIn(24f, 220f))
    }

    fun selectClip(clipId: String?) {
        _timeline.value = _timeline.value.copy(selectedClipId = clipId)
    }

    fun openProject(project: ProjectSummary, initialDock: DockCategoryId? = null) {
        autosaveJob?.cancel()
        _activeProject.value = project
        val doc = TimelineEngine.deserialize(project.timelineJson)
        _timeline.value = doc
        undoStack.clear()
        redoStack.clear()
        lastCoalesceKey = null
        updateHistoryFlags()
        _playing.value = false
        _activeDock.value = initialDock
        _drawMode.value = false
        _inEditor.value = true
    }

    fun closeEditor() {
        autosaveJob?.cancel()
        stopVoiceoverRecording(saveToTimeline = false)
        _playing.value = false
        _drawMode.value = false
        _activeDock.value = null
        persistNow()
        _inEditor.value = false
    }

    /**
     * Atomic project creation from picked gallery URIs to prevent race condition
     * between creating an empty project and importing media asynchronously.
     */
    fun createProjectFromUris(uris: List<Uri>, name: String = "Video Baru") {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val imported = uris.mapNotNull { repository.importContentUri(it) }
                if (imported.isEmpty()) {
                    showToast("Gagal mengimpor file media. Pastikan format didukung.")
                    return@launch
                }
                val firstVisual = imported.firstOrNull { it.width > 0 && it.height > 0 }
                val (aspectId, w, h) = if (firstVisual != null) {
                    TimelineEngine.aspectPresetForDimensions(firstVisual.width, firstVisual.height)
                } else {
                    val res = settings.value.defaultResolution
                    if (res == "720p") Triple("9:16", 720, 1280) else Triple("9:16", 1080, 1920)
                }
                var doc = TimelineDocument(aspectId = aspectId, width = w, height = h, fps = 30)
                imported.forEach { asset ->
                    doc = TimelineEngine.appendAsset(doc, asset)
                }
                val created = repository.createProject(name = name, timeline = doc)
                openProject(created)
                val skipped = uris.size - imported.size
                if (skipped > 0) {
                    showToast("${imported.size} media diimpor ($skipped dilewati)")
                } else {
                    showToast("${imported.size} media siap diedit")
                }
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun createNewProject(
        name: String = "Video Baru",
        initialAssets: List<MediaAsset> = emptyList(),
        initialDock: DockCategoryId? = null,
        pendingToolAction: String? = null,
    ) {
        viewModelScope.launch {
            val res = settings.value.defaultResolution
            val (w, h) = when (res) {
                "720p" -> 720 to 1280
                "4K" -> 2160 to 3840
                else -> 1080 to 1920
            }
            val firstVisual = initialAssets.firstOrNull { it.width > 0 && it.height > 0 }
            val (aspectId, finalW, finalH) = if (firstVisual != null) {
                TimelineEngine.aspectPresetForDimensions(firstVisual.width, firstVisual.height)
            } else Triple("9:16", w, h)

            var doc = TimelineDocument(aspectId = aspectId, width = finalW, height = finalH, fps = 30)
            initialAssets.forEach { asset ->
                doc = TimelineEngine.appendAsset(doc, asset)
            }
            if (pendingToolAction == "autocut" && doc.clips.isNotEmpty()) {
                doc = TimelineEngine.applyAutoCut(doc).first
            } else if (pendingToolAction == "silence" && doc.clips.isNotEmpty()) {
                doc = TimelineEngine.applySilenceCut(doc).first
            }
            val created = repository.createProject(name = name, timeline = doc)
            openProject(created, initialDock = initialDock)
        }
    }

    fun createProjectWithSamples(pendingToolId: String? = null) {
        viewModelScope.launch {
            repository.ensureBundledSamplesSeeded()
            val all = mediaAssets.value.ifEmpty { repository.mediaFlow.first() }
            val sampleVideo = all.firstOrNull { it.kind == MediaKind.VIDEO && it.name.contains("Pantai") }
                ?: all.firstOrNull { it.kind == MediaKind.VIDEO }
            val samplePhoto = all.firstOrNull { it.kind == MediaKind.IMAGE && it.name.contains("Kota") }
                ?: all.firstOrNull { it.kind == MediaKind.IMAGE }
            val sampleAudio = all.firstOrNull { it.kind == MediaKind.AUDIO }
            val selected = listOfNotNull(sampleVideo, samplePhoto, sampleAudio)
            val dock = when (pendingToolId) {
                "subtitle" -> DockCategoryId.CAPTIONS
                "lut" -> DockCategoryId.FILTER
                "splitAudio" -> DockCategoryId.AUDIO
                "cover" -> DockCategoryId.COVER
                "autocut", "stabilize", "silence", "cutout", "proxy" -> DockCategoryId.EDIT
                else -> null
            }
            createNewProject(
                name = when (pendingToolId) {
                    "autocut" -> "Proyek AutoCut"
                    "subtitle" -> "Proyek Subtitle"
                    "lut" -> "Proyek LUT"
                    "cutout" -> "Hapus Latar"
                    "stabilize" -> "Proyek Stabilkan"
                    "silence" -> "Potong Hening"
                    "cover" -> "Sampul Video"
                    "splitAudio" -> "Pisah Audio"
                    "proxy" -> "Proyek Proxy"
                    else -> "Demo Dante Cut"
                },
                initialAssets = selected,
                initialDock = dock,
                pendingToolAction = pendingToolId,
            )
            showToast(if (selected.isNotEmpty()) "Proyek siap diedit dengan media sampel offline" else "Proyek kosong dibuat")
        }
    }

    fun useTemplate(template: OfflineTemplate, pickedUris: List<Uri> = emptyList()) {
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val imported = pickedUris.mapNotNull { repository.importContentUri(it) }
                val fallbackSamples = if (imported.isNotEmpty()) emptyList() else {
                    repository.ensureBundledSamplesSeeded()
                    mediaAssets.value.ifEmpty { repository.mediaFlow.first() }.filter { it.kind != MediaKind.AUDIO }
                }
                val pool = if (imported.isNotEmpty()) imported else fallbackSamples
                val doc = TimelineEngine.instantiateTemplate(template, pool)
                val created = repository.createProject(name = template.name, timeline = doc)
                openProject(created)
                showToast("Template \"${template.name}\" diterapkan")
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun importMediaAndAppend(uris: List<Uri>, asOverlay: Boolean = false, forcedKind: MediaKind? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val added = uris.mapNotNull { repository.importContentUri(it, forcedKind) }
                if (added.isNotEmpty()) {
                    mutateTimeline { current ->
                        var next = current
                        added.forEach { asset ->
                            next = TimelineEngine.appendAsset(next, asset, asOverlay = asOverlay)
                        }
                        next
                    }
                    val skipped = uris.size - added.size
                    showToast(
                        if (skipped > 0) "${added.size} media ditambahkan ($skipped gagal)"
                        else "${added.size} media ditambahkan ke timeline"
                    )
                } else {
                    showToast("Gagal mengimpor media. Periksa izin/format file.")
                }
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun importMediaToLibrary(uris: List<Uri>, forcedKind: MediaKind? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val added = uris.mapNotNull { repository.importContentUri(it, forcedKind) }
                if (added.isNotEmpty()) {
                    showToast("${added.size} file disimpan ke Pustaka")
                } else {
                    showToast("Gagal mengimpor media ke Pustaka")
                }
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun importSrtFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (raw.isNotBlank()) {
                    val (updated, count) = TimelineEngine.importSubtitlesSrt(_timeline.value, raw)
                    if (count > 0) {
                        mutateTimeline { updated }
                        showToast("$count baris subtitle diimpor")
                    } else {
                        showToast("Format file subtitle .srt/.vtt tidak dikenali")
                    }
                } else {
                    showToast("File subtitle kosong")
                }
            }.onFailure {
                showToast("Gagal membaca file subtitle")
            }
        }
    }

    fun exportSrtText(): String = TimelineEngine.exportSubtitlesSrt(_timeline.value)

    fun addLibraryAssetToActiveTimeline(asset: MediaAsset, asOverlay: Boolean = false) {
        if (!_inEditor.value) {
            createNewProject(name = asset.name.substringBeforeLast('.'), initialAssets = listOf(asset))
            return
        }
        mutateTimeline { TimelineEngine.appendAsset(it, asset, asOverlay = asOverlay) }
        showToast("\"${asset.name}\" ditambahkan")
    }

    fun deleteMediaAsset(assetId: String) {
        viewModelScope.launch {
            repository.deleteMediaAsset(assetId)
            showToast("Media dihapus dari Pustaka")
        }
    }

    fun renameProject(projectId: String, name: String) {
        viewModelScope.launch {
            val clean = name.trim()
            if (clean.isEmpty()) return@launch
            repository.renameProject(projectId, clean)
            if (_activeProject.value?.id == projectId) {
                _activeProject.value = _activeProject.value?.copy(name = clean)
            }
            showToast("Nama proyek diperbarui")
        }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch {
            repository.duplicateProject(projectId)
            showToast("Proyek diduplikat")
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            if (_activeProject.value?.id == projectId) {
                autosaveJob?.cancel()
                _playing.value = false
                _activeProject.value = null
                _inEditor.value = false
            }
            showToast("Proyek dihapus")
        }
    }

    // Custom templates (Concat feature)
    fun saveProjectAsTemplate(project: ProjectSummary) {
        viewModelScope.launch {
            repository.saveCustomTemplate(project)
            showToast("Disimpan ke Template Saya")
        }
    }

    fun useCustomTemplate(template: CustomTemplateSummary) {
        viewModelScope.launch {
            val doc = TimelineEngine.deserialize(template.timelineJson)
            val created = repository.createProject(name = template.name, timeline = doc, thumbnailUri = template.thumbnailUri)
            openProject(created)
            showToast("Template \"${template.name}\" dibuka")
        }
    }

    fun deleteCustomTemplate(id: String) {
        viewModelScope.launch {
            repository.deleteCustomTemplate(id)
            showToast("Template kustom dihapus")
        }
    }

    fun mutateTimeline(coalesceKey: String? = null, transform: (TimelineDocument) -> TimelineDocument) {
        val current = _timeline.value
        val next = transform(current)
        if (next == current) return
        val now = System.currentTimeMillis()
        val shouldPushUndo = coalesceKey == null || coalesceKey != lastCoalesceKey || (now - lastCoalesceAtMs) > 650L
        if (shouldPushUndo) {
            undoStack.addLast(current)
            while (undoStack.size > 40) undoStack.removeFirst()
            redoStack.clear()
        }
        lastCoalesceKey = coalesceKey
        lastCoalesceAtMs = now
        _timeline.value = next
        updateHistoryFlags()
        scheduleAutosave()
    }

    fun moveClipDirect(clipId: String, posX: Float, posY: Float) {
        mutateTimeline(coalesceKey = "drag_$clipId") { doc ->
            TimelineEngine.updateClip(doc, clipId) { c ->
                c.copy(posX = posX.coerceIn(0.06f, 0.94f), posY = posY.coerceIn(0.06f, 0.94f))
            }
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(_timeline.value)
        _timeline.value = undoStack.removeLast()
        lastCoalesceKey = null
        updateHistoryFlags()
        scheduleAutosave()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(_timeline.value)
        _timeline.value = redoStack.removeLast()
        lastCoalesceKey = null
        updateHistoryFlags()
        scheduleAutosave()
    }

    // Editor quick actions with accurate feedback
    fun splitSelected() {
        val (next, ok) = TimelineEngine.splitAtPlayhead(_timeline.value)
        if (!ok) {
            showToast("Geser playhead ke dalam klip untuk membagi")
            return
        }
        mutateTimeline { next }
        showToast("Klip dibagi pada posisi playhead")
    }

    fun duplicateSelected() {
        val (next, ok) = TimelineEngine.duplicateSelected(_timeline.value)
        if (!ok) {
            showToast("Pilih klip terlebih dahulu")
            return
        }
        mutateTimeline { next }
        showToast("Klip diduplikat")
    }

    fun deleteSelected() {
        val (next, ok) = TimelineEngine.deleteSelected(_timeline.value)
        if (!ok) {
            showToast("Pilih klip yang akan dihapus")
            return
        }
        mutateTimeline { next }
        showToast("Klip dihapus")
    }

    fun moveSelectedOrder(direction: Int) {
        val id = _timeline.value.selectedClipId ?: run {
            showToast("Pilih klip terlebih dahulu")
            return
        }
        mutateTimeline { TimelineEngine.moveClipOrder(it, id, direction) }
    }

    fun trimSelected(startDeltaMs: Long, endDeltaMs: Long) {
        val doc = _timeline.value
        val id = doc.selectedClipId ?: run {
            showToast("Pilih klip terlebih dahulu")
            return
        }
        val target = doc.clips.firstOrNull { it.id == id } ?: return
        val isImage = TimelineEngine.isImageUri(target.mediaUri, mediaAssets.value, target.mediaId)
        mutateTimeline { TimelineEngine.trimClipEdge(it, id, startDeltaMs, endDeltaMs, isImageClip = isImage) }
    }

    fun updateSelectedClip(coalesceKey: String? = null, transform: (TimelineClip) -> TimelineClip) {
        val id = _timeline.value.selectedClipId ?: _timeline.value.clips.firstOrNull()?.id ?: return
        mutateTimeline(coalesceKey = coalesceKey) { TimelineEngine.updateClip(it, id, transform) }
    }

    fun applyColorGradeToSelected(grade: ColorGrade, coalesceKey: String? = null) {
        updateSelectedClip(coalesceKey = coalesceKey) { it.copy(colorGrade = grade.clamped()) }
    }

    fun toggleEffectOnSelected(kind: String, defaultIntensity: Float) {
        updateSelectedClip { clip ->
            val exists = clip.effects.any { it.kind == kind }
            val nextFx = if (exists) {
                clip.effects.filterNot { it.kind == kind }
            } else {
                clip.effects + StackedEffect(TimelineEngine.newId("fx"), kind, true, defaultIntensity)
            }
            clip.copy(effects = nextFx)
        }
    }

    fun updateEffectIntensity(kind: String, intensity: Float) {
        updateSelectedClip(coalesceKey = "fx_$kind") { clip ->
            clip.copy(
                effects = clip.effects.map {
                    if (it.kind == kind) it.copy(intensity = intensity.coerceIn(0f, 1f)) else it
                }
            )
        }
    }

    fun applyEffectPreset(effects: List<StackedEffect>) {
        updateSelectedClip { clip ->
            clip.copy(effects = effects.map { it.copy(id = TimelineEngine.newId("fx")) })
        }
        showToast("Preset efek diterapkan")
    }

    fun applyTransition(kind: String, durationMs: Long) {
        updateSelectedClip { clip ->
            clip.copy(transitionIn = if (kind == "none") null else TransitionSpec(kind, durationMs.coerceIn(150L, 1500L)))
        }
    }

    fun applySpeedCurve(presetId: String) {
        val preset = DanteCatalogs.SPEED_CURVE_PRESETS.firstOrNull { it.id == presetId } ?: return
        updateSelectedClip { clip ->
            clip.copy(speedCurveId = if (presetId == "normal") null else presetId, speedCurve = preset.points)
        }
    }

    fun extractAudio() {
        val (next, ok) = TimelineEngine.extractAudioFromSelected(_timeline.value)
        if (!ok) {
            showToast("Pilih klip video untuk mengekstrak audio")
            return
        }
        mutateTimeline { next }
        showToast("Audio diekstrak ke track Audio")
    }

    fun freezeFrame() {
        val (next, ok) = TimelineEngine.freezeSelectedAtPlayhead(_timeline.value)
        if (!ok) {
            showToast("Pilih klip video terlebih dahulu")
            return
        }
        mutateTimeline { next }
        showToast("Frame dibekukan (2 detik)")
    }

    fun autoCut() {
        val (next, ok) = TimelineEngine.applyAutoCut(_timeline.value)
        if (!ok) {
            showToast("Tambahkan klip video lebih panjang (>2d) untuk AutoCut")
            return
        }
        mutateTimeline { next }
        showToast("AutoCut diterapkan")
    }

    fun silenceCut() {
        val (next, ok) = TimelineEngine.applySilenceCut(_timeline.value)
        if (!ok) {
            showToast("Pilih klip video atau audio terlebih dahulu")
            return
        }
        mutateTimeline { next }
        showToast("Bagian hening dipotong & noise dikurangi")
    }

    fun addBeatMarkers(bpm: Int = 120) {
        val dur = _timeline.value.durationMs.coerceAtLeast(6000L)
        val beats = TimelineEngine.generateBeatMarkers(dur, bpm)
        updateSelectedClip { it.copy(beatMarkersMs = beats) }
        showToast("${beats.size} penanda ketukan ($bpm BPM) dibuat")
    }

    fun addText(
        text: String,
        asSubtitle: Boolean = false,
        colorHex: Long = 0xFFFFFFFF,
        bgHex: Long = if (asSubtitle) 0xBB0A0A0D else 0x00000000,
        fontId: String = "plus-jakarta-sans",
        fontSizeSp: Float = if (asSubtitle) 19f else 28f,
        animationIn: String = "pudar-halus",
    ) {
        mutateTimeline {
            TimelineEngine.addTextClip(
                doc = it,
                text = text,
                asSubtitle = asSubtitle,
                colorHex = colorHex,
                bgHex = bgHex,
                fontId = fontId,
                fontSizeSp = fontSizeSp,
                animationIn = animationIn,
            )
        }
    }

    fun addAutoSubtitleStarter() {
        val dur = _timeline.value.durationMs.coerceAtLeast(6000L)
        val cues = listOf(
            "Halo semuanya, selamat datang!" to 0L,
            "Ini diedit langsung di Dante Cut." to (dur / 3).coerceAtLeast(1500L),
            "100% offline tanpa watermark." to ((dur * 2) / 3).coerceAtLeast(3000L),
        )
        mutateTimeline { doc ->
            var next = doc
            cues.forEach { (line, start) ->
                next = TimelineEngine.addTextClip(next, line, asSubtitle = true, startMs = start, durationMs = 2000L)
            }
            next
        }
        showToast("Template keterangan dibuat — ketuk teks untuk mengedit")
    }

    fun addSticker(stickerId: String, name: String, glyph: String) {
        mutateTimeline { TimelineEngine.addStickerClip(it, stickerId, name, glyph) }
    }

    fun addShape(shapeKind: String, name: String, fillHex: Long = 0xFF06B6D4L) {
        mutateTimeline { ConcatEngineHelpers.addShapeClip(it, shapeKind, name, fillHex) }
        showToast("Bentuk \"$name\" ditambahkan")
    }

    // Concat timeline & clip enhancements
    fun copySelectedClip() {
        val id = _timeline.value.selectedClipId ?: run {
            showToast("Pilih klip untuk disalin")
            return
        }
        val clip = _timeline.value.clips.firstOrNull { it.id == id } ?: return
        _clipboardClip.value = clip
        showToast("Klip \"${clip.label}\" disalin")
    }

    fun pasteClipAtPlayhead() {
        val clip = _clipboardClip.value ?: run {
            showToast("Clipboard klip masih kosong")
            return
        }
        val (next, ok) = ConcatEngineHelpers.pasteClipAtPlayhead(_timeline.value, clip)
        if (ok) {
            mutateTimeline { next }
            showToast("Klip ditempel pada posisi playhead")
        }
    }

    fun mergeAdjacentClips() {
        val (next, ok) = ConcatEngineHelpers.mergeAdjacentClips(_timeline.value)
        if (!ok) {
            showToast("Pilih klip yang bersebelahan dengan sumber media sama")
            return
        }
        mutateTimeline { next }
        showToast("2 klip digabungkan")
    }

    fun toggleTrackMute(trackId: String) {
        mutateTimeline { ConcatEngineHelpers.toggleTrackMute(it, trackId) }
    }

    fun toggleTrackHidden(trackId: String) {
        mutateTimeline { ConcatEngineHelpers.toggleTrackHidden(it, trackId) }
    }

    fun toggleMagneticTimeline() {
        mutateTimeline { it.copy(magneticTimeline = !it.magneticTimeline) }
        val on = _timeline.value.magneticTimeline
        showToast(if (on) "Timeline Magnetik aktif" else "Timeline Magnetik nonaktif")
    }

    fun toggleRippleDelete() {
        mutateTimeline { it.copy(rippleDelete = !it.rippleDelete) }
        val on = _timeline.value.rippleDelete
        showToast(if (on) "Ripple Delete aktif" else "Ripple Delete nonaktif")
    }

    fun addOrUpdateKeyframeAtPlayhead() {
        val id = _timeline.value.selectedClipId ?: run {
            showToast("Pilih klip terlebih dahulu")
            return
        }
        val (next, ok) = ConcatEngineHelpers.addOrUpdateKeyframe(_timeline.value, id, _timeline.value.playheadMs)
        if (ok) {
            mutateTimeline { next }
            showToast("Keyframe disimpan di playhead")
        }
    }

    fun removeKeyframe(clipId: String, keyframeId: String) {
        mutateTimeline { ConcatEngineHelpers.removeKeyframe(it, clipId, keyframeId) }
        showToast("Keyframe dihapus")
    }

    fun applyCropPreset(cropMode: String) {
        updateSelectedClip { ConcatEngineHelpers.applyCropRatioPreset(it, cropMode) }
    }

    fun setCanvasBackground(mode: String, color1: Long = _timeline.value.canvasBgColorHex, color2: Long = _timeline.value.canvasBgColor2Hex) {
        mutateTimeline {
            it.copy(canvasBgMode = mode, canvasBgColorHex = color1, canvasBgColor2Hex = color2)
        }
    }

    fun captureCoverFromPlayhead() {
        val doc = _timeline.value
        val activeVideo = doc.clips
            .filter { it.kind == TrackKind.VIDEO && !it.mediaUri.isNullOrBlank() }
            .sortedBy { it.startMs }
            .let { list -> list.firstOrNull { doc.playheadMs >= it.startMs && doc.playheadMs < it.endMs } ?: list.firstOrNull() }
            ?: run {
                showToast("Tidak ada klip video/foto untuk sampul")
                return
            }
        viewModelScope.launch {
            val isImg = TimelineEngine.isImageUri(activeVideo.mediaUri, mediaAssets.value, activeVideo.mediaId)
            val coverUri = if (isImg) {
                activeVideo.mediaUri
            } else {
                val frameMs = ((doc.playheadMs - activeVideo.startMs) * activeVideo.speed + activeVideo.trimStartMs).toLong()
                repository.captureFrameAtMs(activeVideo.mediaUri!!, frameMs)
            }
            if (coverUri != null) {
                mutateTimeline { it.copy(coverImageUri = coverUri, coverTimeMs = doc.playheadMs) }
                showToast("Sampul diambil dari frame saat ini")
            } else {
                showToast("Gagal mengambil frame sampul")
            }
        }
    }

    fun setCoverFromGallery(uri: Uri) {
        viewModelScope.launch {
            val imported = repository.importContentUri(uri, MediaKind.IMAGE)
            if (imported != null) {
                mutateTimeline { it.copy(coverImageUri = imported.uri) }
                showToast("Sampul diganti dari galeri")
            } else {
                showToast("Gagal memuat gambar sampul")
            }
        }
    }

    fun resetCover() {
        mutateTimeline { it.copy(coverImageUri = null, coverTimeMs = 0L) }
        showToast("Sampul direset")
    }

    fun exportCoverToGallery() {
        val cover = _timeline.value.coverImageUri ?: _activeProject.value?.thumbnailUri ?: run {
            showToast("Pilih atau ambil sampul terlebih dahulu")
            return
        }
        val name = _activeProject.value?.name ?: "DanteCut"
        viewModelScope.launch {
            val saved = repository.saveCoverToGallery(cover, name)
            if (saved != null) showToast("Sampul disimpan ke Galeri (Pictures/DanteCut)")
            else showToast("Gagal menyimpan sampul ke Galeri")
        }
    }

    fun setAspectRatio(aspectId: String, width: Int, height: Int) {
        mutateTimeline { it.copy(aspectId = aspectId, width = width, height = height) }
        showToast("Rasio aspek diubah ke $aspectId")
    }

    fun appendDrawingStroke(points: List<DrawingPoint>) {
        if (points.size < 2) return
        val stroke = DrawingStroke(
            id = TimelineEngine.newId("str"),
            colorHex = _drawColorHex.value,
            widthDp = _drawWidthDp.value,
            points = points,
        )
        mutateTimeline { it.copy(strokes = it.strokes + stroke) }
    }

    fun undoDrawingStroke() {
        if (_timeline.value.strokes.isEmpty()) return
        mutateTimeline { it.copy(strokes = it.strokes.dropLast(1)) }
    }

    fun clearDrawingStrokes() {
        if (_timeline.value.strokes.isEmpty()) return
        mutateTimeline { it.copy(strokes = emptyList()) }
    }

    // Voiceover recording with 3-2-1 Count-In and live MediaRecorder amplitude level meter
    fun startVoiceoverWithCountIn() {
        if (_voiceover.value.recording || _voiceover.value.countInSeconds > 0) return
        countInJob?.cancel()
        countInJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _voiceover.value = VoiceoverState(countInSeconds = sec)
                delay(700L)
            }
            _voiceover.value = VoiceoverState()
            startVoiceoverRecording()
        }
    }

    @Suppress("DEPRECATION")
    fun startVoiceoverRecording() {
        if (_voiceover.value.recording) return
        val dir = File(getApplication<Application>().filesDir, "dante_media").apply { mkdirs() }
        val file = File(dir, "${TimelineEngine.newId("voice")}.m4a")
        recordingFile = file
        var recorder: MediaRecorder? = null
        try {
            recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(getApplication())
            } else {
                MediaRecorder()
            }
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(128_000)
            recorder.setAudioSamplingRate(44_100)
            recorder.setOutputFile(file.absolutePath)
            recorder.prepare()
            recorder.start()
            mediaRecorder = recorder
            _voiceover.value = VoiceoverState(recording = true, elapsedMs = 0L, level = 0f)
            voiceTimerJob?.cancel()
            voiceTimerJob = viewModelScope.launch {
                val started = System.currentTimeMillis()
                while (_voiceover.value.recording) {
                    val amp = runCatching { (mediaRecorder?.maxAmplitude ?: 0) / 32767f }.getOrDefault(0f)
                    _voiceover.value = _voiceover.value.copy(
                        elapsedMs = System.currentTimeMillis() - started,
                        level = amp.coerceIn(0f, 1f),
                    )
                    delay(80L)
                }
            }
        } catch (e: Exception) {
            runCatching { recorder?.release() }
            mediaRecorder = null
            recordingFile = null
            runCatching { file.delete() }
            _voiceover.value = VoiceoverState(recording = false, lastError = e.localizedMessage ?: "Gagal memulai perekaman")
        }
    }

    fun stopVoiceoverRecording(saveToTimeline: Boolean = true) {
        countInJob?.cancel()
        countInJob = null
        if (!_voiceover.value.recording && _voiceover.value.countInSeconds == 0 && mediaRecorder == null) return
        voiceTimerJob?.cancel()
        val file = recordingFile
        runCatching { mediaRecorder?.stop() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        recordingFile = null
        _voiceover.value = VoiceoverState(recording = false, countInSeconds = 0, elapsedMs = 0L, level = 0f)

        if (saveToTimeline && file != null && file.exists() && file.length() > 1024L) {
            viewModelScope.launch {
                val asset = repository.registerRecordedAudio(file, "Rekaman Suara")
                mutateTimeline { TimelineEngine.appendAsset(it, asset) }
                showToast("Rekaman suara ditambahkan ke track Audio")
            }
        } else {
            file?.delete()
        }
    }

    // Export
    fun startExport(preset: SocialExportPreset) {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            exporter.exportMp4(
                projectName = project.name,
                timeline = _timeline.value,
                mediaAssets = mediaAssets.value,
                preset = preset,
            )
        }
    }

    fun startExportOptions(options: ExportOptions) {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            exporter.exportMp4(
                projectName = project.name,
                timeline = _timeline.value,
                mediaAssets = mediaAssets.value,
                options = options,
            )
        }
    }

    fun cancelExport() {
        exporter.cancel()
    }

    // Settings
    fun updateAutosave(ms: Long) {
        viewModelScope.launch { settingsStore.setAutosave(ms) }
    }

    fun updateCacheLimit(bytes: Long) {
        viewModelScope.launch { settingsStore.setCacheLimit(bytes) }
    }

    fun updateDefaultResolution(res: String) {
        viewModelScope.launch { settingsStore.setDefaultResolution(res) }
    }

    fun updateAutoProxy(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoProxy(enabled) }
    }

    fun updateProxyHeight(height: Int) {
        viewModelScope.launch { settingsStore.setProxyHeight(height) }
    }

    fun refreshCacheSize() {
        _cacheSizeBytes.value = repository.getCacheSizeBytes()
    }

    fun clearCache() {
        viewModelScope.launch {
            _cacheSizeBytes.value = repository.clearCache()
            showToast("Cache dibersihkan")
        }
    }

    private fun updateHistoryFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(600L)
            persistNow()
        }
    }

    private fun persistNow() {
        val proj = _activeProject.value ?: return
        val doc = _timeline.value
        viewModelScope.launch {
            val saved = repository.saveProjectTimeline(proj, doc)
            if (_activeProject.value?.id == saved.id) {
                _activeProject.value = saved
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopVoiceoverRecording(saveToTimeline = false)
        exporter.cancel()
    }
}
