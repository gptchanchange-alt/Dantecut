package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.engine.TimelineEngine
import com.example.model.CustomTemplateSummary
import com.example.model.MediaAsset
import com.example.model.MediaKind
import com.example.model.ProjectSummary
import com.example.model.TimelineDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DanteRepository(private val context: Context) {
    private val db = DanteDatabase.getInstance(context)
    private val projectDao = db.projectDao()
    private val mediaDao = db.mediaAssetDao()
    private val customTemplateDao = db.customTemplateDao()
    private val samplesDir = File(context.filesDir, "dante_samples").apply { mkdirs() }
    private val thumbsDir = File(context.filesDir, "dante_thumbs").apply { mkdirs() }
    private val coversDir = File(context.filesDir, "dante_covers").apply { mkdirs() }
    private val cacheRoot = File(context.cacheDir, "dante_cache").apply { mkdirs() }

    val projectsFlow: Flow<List<ProjectSummary>> = projectDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    val mediaFlow: Flow<List<MediaAsset>> = mediaDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    val customTemplatesFlow: Flow<List<CustomTemplateSummary>> = customTemplateDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    suspend fun ensureBundledSamplesSeeded() = withContext(Dispatchers.IO) {
        if (mediaDao.count() > 0) return@withContext
        val sampleSpecs = listOf(
            Triple("pantai-senja.mp4", "Pantai Senja", MediaKind.VIDEO),
            Triple("studio-gerak.mp4", "Studio Gerak", MediaKind.VIDEO),
            Triple("pantai-senja.jpg", "Foto Pantai Senja", MediaKind.IMAGE),
            Triple("kota-malam.jpg", "Foto Kota Malam", MediaKind.IMAGE),
            Triple("studio-gerak.jpg", "Foto Studio Gerak", MediaKind.IMAGE),
            Triple("beat-demo.wav", "Beat Demo 120 BPM", MediaKind.AUDIO),
        )
        val seeded = mutableListOf<MediaAssetEntity>()
        val thumbMap = mutableMapOf<String, String>()

        sampleSpecs.forEach { (filename, _, _) ->
            val target = File(samplesDir, filename)
            if (!target.exists() || target.length() == 0L) {
                runCatching {
                    context.assets.open("samples/$filename").use { input ->
                        FileOutputStream(target).use { output -> input.copyTo(output) }
                    }
                }
            }
            if (filename.endsWith(".jpg") && target.exists() && target.length() > 0L) {
                thumbMap[filename.removeSuffix(".jpg")] = Uri.fromFile(target).toString()
            }
        }

        sampleSpecs.forEachIndexed { idx, (filename, label, kind) ->
            val file = File(samplesDir, filename)
            if (!file.exists() || file.length() == 0L) return@forEachIndexed
            val uri = Uri.fromFile(file).toString()
            val (durationMs, w, h) = probeFile(file, kind)
            val baseKey = filename.substringBeforeLast('.')
            val thumb = thumbMap[baseKey]
                ?: if (kind == MediaKind.IMAGE) uri
                else if (kind == MediaKind.VIDEO) extractVideoThumbnail(file)
                else null
            seeded.add(
                MediaAssetEntity(
                    id = "sample_$idx",
                    name = label,
                    kind = kind.name,
                    uri = uri,
                    thumbnailUri = thumb,
                    durationMs = durationMs,
                    width = w,
                    height = h,
                    sizeBytes = file.length(),
                    isSample = true,
                    addedAtMs = System.currentTimeMillis() - (idx * 1000L),
                )
            )
        }
        if (seeded.isNotEmpty()) mediaDao.upsertAll(seeded)
    }

    suspend fun createProject(
        name: String,
        timeline: TimelineDocument,
        thumbnailUri: String? = null,
    ): ProjectSummary = withContext(Dispatchers.IO) {
        val entity = ProjectEntity(
            id = TimelineEngine.newId("proj"),
            name = name.ifBlank { "Video Baru" },
            width = timeline.width,
            height = timeline.height,
            fps = timeline.fps,
            durationMs = timeline.durationMs,
            aspectId = timeline.aspectId,
            thumbnailUri = thumbnailUri ?: timeline.coverImageUri ?: timeline.clips.firstOrNull { !it.thumbnailUri.isNullOrBlank() }?.thumbnailUri,
            updatedAtMs = System.currentTimeMillis(),
            timelineJson = TimelineEngine.serialize(timeline),
        )
        projectDao.upsert(entity)
        entity.toModel()
    }

    suspend fun saveProjectTimeline(project: ProjectSummary, timeline: TimelineDocument): ProjectSummary =
        withContext(Dispatchers.IO) {
            val thumb = timeline.coverImageUri
                ?: timeline.clips.firstOrNull { !it.thumbnailUri.isNullOrBlank() }?.thumbnailUri
                ?: project.thumbnailUri
            val entity = ProjectEntity(
                id = project.id,
                name = project.name,
                width = timeline.width,
                height = timeline.height,
                fps = timeline.fps,
                durationMs = timeline.durationMs,
                aspectId = timeline.aspectId,
                thumbnailUri = thumb,
                updatedAtMs = System.currentTimeMillis(),
                timelineJson = TimelineEngine.serialize(timeline),
            )
            projectDao.upsert(entity)
            entity.toModel()
        }

    suspend fun saveCustomTemplate(project: ProjectSummary): CustomTemplateSummary = withContext(Dispatchers.IO) {
        val doc = TimelineEngine.deserialize(project.timelineJson)
        val entity = CustomTemplateEntity(
            id = TimelineEngine.newId("ctpl"),
            name = project.name,
            aspectId = doc.aspectId,
            width = doc.width,
            height = doc.height,
            durationMs = doc.durationMs,
            clipCount = doc.clips.size,
            thumbnailUri = doc.coverImageUri ?: project.thumbnailUri,
            timelineJson = project.timelineJson,
            createdAtMs = System.currentTimeMillis(),
        )
        customTemplateDao.upsert(entity)
        entity.toModel()
    }

    suspend fun deleteCustomTemplate(id: String) = withContext(Dispatchers.IO) {
        customTemplateDao.deleteById(id)
    }

    suspend fun captureFrameAtMs(videoUri: String, timeMs: Long): String? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            val parsed = Uri.parse(videoUri)
            if (parsed.scheme == "file" && !parsed.path.isNullOrBlank()) {
                retriever.setDataSource(parsed.path)
            } else {
                retriever.setDataSource(context, parsed)
            }
            val frame = retriever.getFrameAtTime(timeMs.coerceAtLeast(0L) * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
                ?: return@withContext null
            val outFile = File(coversDir, "${TimelineEngine.newId("cover")}.jpg")
            FileOutputStream(outFile).use { out ->
                frame.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            frame.recycle()
            Uri.fromFile(outFile).toString()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun saveCoverToGallery(coverUri: String, projectName: String): String? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var insertedUri: Uri? = null
        try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeName = projectName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "cover" }
            val fileName = "DanteCut_Sampul_${safeName}_$timestamp.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/DanteCut")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val parsed = Uri.parse(coverUri)
            val input = if (parsed.scheme == "file" && !parsed.path.isNullOrBlank()) {
                FileInputStream(File(parsed.path!!))
            } else {
                resolver.openInputStream(parsed)
            } ?: return@withContext null

            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: run {
                input.close()
                return@withContext null
            }
            insertedUri = itemUri
            val out = resolver.openOutputStream(itemUri) ?: run {
                input.close()
                throw IllegalStateException("Cannot open cover output stream")
            }
            input.use { inp -> out.use { stream -> inp.copyTo(stream) } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
            }
            itemUri.toString()
        } catch (_: Exception) {
            insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
            null
        }
    }

    suspend fun renameProject(id: String, newName: String) = withContext(Dispatchers.IO) {
        val existing = projectDao.getById(id) ?: return@withContext
        projectDao.upsert(existing.copy(name = newName.trim().ifBlank { existing.name }, updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun duplicateProject(id: String) = withContext(Dispatchers.IO) {
        val existing = projectDao.getById(id) ?: return@withContext
        projectDao.upsert(
            existing.copy(
                id = TimelineEngine.newId("proj"),
                name = "${existing.name} Salinan",
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        projectDao.deleteById(id)
    }

    suspend fun importContentUri(uri: Uri, forcedKind: MediaKind? = null): MediaAsset? = withContext(Dispatchers.IO) {
        var localFile: File? = null
        try {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri).orEmpty().lowercase(Locale.US)
            var displayName = "Media_${System.currentTimeMillis()}"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val queried = c.getString(idx)
                        if (!queried.isNullOrBlank()) displayName = queried
                    }
                }
            }
            val lowerName = displayName.lowercase(Locale.US)
            val kind = forcedKind ?: when {
                mime.startsWith("video") || lowerName.endsWith(".mp4") || lowerName.endsWith(".mov") || lowerName.endsWith(".mkv") || lowerName.endsWith(".webm") || lowerName.endsWith(".3gp") -> MediaKind.VIDEO
                mime.startsWith("audio") || lowerName.endsWith(".mp3") || lowerName.endsWith(".wav") || lowerName.endsWith(".m4a") || lowerName.endsWith(".aac") || lowerName.endsWith(".ogg") -> MediaKind.AUDIO
                else -> MediaKind.IMAGE
            }
            val defaultExt = when (kind) {
                MediaKind.VIDEO -> "mp4"
                MediaKind.AUDIO -> "m4a"
                MediaKind.IMAGE -> "jpg"
            }
            val ext = if (displayName.contains('.')) {
                displayName.substringAfterLast('.').lowercase(Locale.US).filter { it.isLetterOrDigit() }.ifBlank { defaultExt }
            } else {
                when {
                    mime.contains("png") -> "png"
                    mime.contains("webp") -> "webp"
                    mime.contains("webm") -> "webm"
                    mime.contains("quicktime") -> "mov"
                    mime.contains("mpeg") && kind == MediaKind.AUDIO -> "mp3"
                    mime.contains("wav") -> "wav"
                    else -> defaultExt
                }
            }
            val importedDir = File(context.filesDir, "dante_media").apply { mkdirs() }
            localFile = File(importedDir, "${TimelineEngine.newId("med")}.$ext")

            val inputStream = resolver.openInputStream(uri) ?: run {
                localFile.delete()
                return@withContext null
            }
            inputStream.use { input ->
                FileOutputStream(localFile).use { output -> input.copyTo(output) }
            }

            if (!localFile.exists() || localFile.length() == 0L) {
                localFile.delete()
                return@withContext null
            }

            val localUri = Uri.fromFile(localFile).toString()
            val (durationMs, w, h) = probeFile(localFile, kind)
            val thumbnailUri = when (kind) {
                MediaKind.IMAGE -> localUri
                MediaKind.VIDEO -> extractVideoThumbnail(localFile)
                MediaKind.AUDIO -> null
            }

            val entity = MediaAssetEntity(
                id = TimelineEngine.newId("asset"),
                name = displayName,
                kind = kind.name,
                uri = localUri,
                thumbnailUri = thumbnailUri,
                durationMs = durationMs,
                width = w,
                height = h,
                sizeBytes = localFile.length(),
                isSample = false,
                addedAtMs = System.currentTimeMillis(),
            )
            mediaDao.upsert(entity)
            entity.toModel()
        } catch (_: Exception) {
            localFile?.delete()
            null
        }
    }

    suspend fun registerRecordedAudio(file: File, label: String): MediaAsset = withContext(Dispatchers.IO) {
        val (durationMs, _, _) = probeFile(file, MediaKind.AUDIO)
        val entity = MediaAssetEntity(
            id = TimelineEngine.newId("vo"),
            name = label,
            kind = MediaKind.AUDIO.name,
            uri = Uri.fromFile(file).toString(),
            thumbnailUri = null,
            durationMs = durationMs.coerceAtLeast(1000L),
            width = 0,
            height = 0,
            sizeBytes = file.length(),
            isSample = false,
            addedAtMs = System.currentTimeMillis(),
        )
        mediaDao.upsert(entity)
        entity.toModel()
    }

    suspend fun deleteMediaAsset(id: String) = withContext(Dispatchers.IO) {
        mediaDao.deleteById(id)
    }

    fun getCacheSizeBytes(): Long =
        TimelineEngine.computeDirSizeBytes(cacheRoot) +
            TimelineEngine.computeDirSizeBytes(File(context.cacheDir, "dante_exports"))

    suspend fun clearCache(): Long = withContext(Dispatchers.IO) {
        cacheRoot.deleteRecursively()
        cacheRoot.mkdirs()
        File(context.cacheDir, "dante_exports").deleteRecursively()
        getCacheSizeBytes()
    }

    private fun extractVideoThumbnail(videoFile: File): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoFile.absolutePath)
            val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
                ?: return null
            val maxEdge = 360
            val scaled = if (frame.width > maxEdge || frame.height > maxEdge) {
                val ratio = minOf(maxEdge.toFloat() / frame.width, maxEdge.toFloat() / frame.height)
                Bitmap.createScaledBitmap(
                    frame,
                    (frame.width * ratio).toInt().coerceAtLeast(1),
                    (frame.height * ratio).toInt().coerceAtLeast(1),
                    true,
                ).also { if (it !== frame) frame.recycle() }
            } else frame
            val thumbFile = File(thumbsDir, "${videoFile.nameWithoutExtension}_thumb.jpg")
            FileOutputStream(thumbFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            scaled.recycle()
            Uri.fromFile(thumbFile).toString()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun probeFile(file: File, kind: MediaKind): Triple<Long, Int, Int> {
        if (kind == MediaKind.IMAGE) {
            return try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                val w = opts.outWidth.coerceAtLeast(0)
                val h = opts.outHeight.coerceAtLeast(0)
                Triple(3500L, w, h)
            } catch (_: Exception) {
                Triple(3500L, 1080, 1920)
            }
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 4000L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val (w, h) = if (rotation == 90 || rotation == 270) rawH to rawW else rawW to rawH
            Triple(dur.coerceAtLeast(1000L), w, h)
        } catch (_: Exception) {
            Triple(4000L, if (kind == MediaKind.VIDEO) 1280 else 0, if (kind == MediaKind.VIDEO) 720 else 0)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun ProjectEntity.toModel() = ProjectSummary(
        id = id,
        name = name,
        width = width,
        height = height,
        fps = fps,
        durationMs = durationMs,
        aspectId = aspectId,
        thumbnailUri = thumbnailUri,
        updatedAtMs = updatedAtMs,
        timelineJson = timelineJson,
    )

    private fun MediaAssetEntity.toModel() = MediaAsset(
        id = id,
        name = name,
        kind = runCatching { MediaKind.valueOf(kind) }.getOrDefault(MediaKind.VIDEO),
        uri = uri,
        thumbnailUri = thumbnailUri,
        durationMs = durationMs,
        width = width,
        height = height,
        sizeBytes = sizeBytes,
        isSample = isSample,
        addedAtMs = addedAtMs,
    )
    private fun CustomTemplateEntity.toModel() = CustomTemplateSummary(
        id = id,
        name = name,
        aspectId = aspectId,
        width = width,
        height = height,
        durationMs = durationMs,
        clipCount = clipCount,
        thumbnailUri = thumbnailUri,
        timelineJson = timelineJson,
        createdAtMs = createdAtMs,
    )
}
