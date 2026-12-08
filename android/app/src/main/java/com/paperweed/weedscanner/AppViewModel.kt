package com.paperweed.weedscanner

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.paperweed.weedscanner.data.AppSettings
import com.paperweed.weedscanner.data.ViWeedStorage
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * What the screens show and every change to saved data. Lives while the app is open, so nothing is lost when the
 * phone is rotated or the app goes to the background. MainActivity keeps only what needs the screen itself
 * (camera app, GPS, opening and sharing files). Saves go through ViWeedStorage, settings through AppSettings,
 * weed detection through AnalysisRunner.
 */
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val storage = ViWeedStorage.get(app)
    private val settings = AppSettings(app)
    private val runner = AnalysisRunner.get(app)

    var measurementUnits by mutableStateOf(settings.measurementUnits)
        private set
    var cameraStatus by mutableStateOf(CameraStatus())
    var recordingState by mutableStateOf(RecordingState())

    // Setup fields and under-vine zone lines belong to the mount: kept between app starts.
    var rowMetadata by mutableStateOf(settings.loadSetupMetadata())
    var pendingPhoneCameraStartedAt: Long? = null
    var pendingPhoneCameraMetadata: RowMetadata? = null
    var savedVideos by mutableStateOf(emptyList<SavedRowVideo>())
        private set
    var savedAnalyses by mutableStateOf(emptyList<SavedAnalysisRecord>())
        private set
    var analysisState by mutableStateOf(runner.state.value)
        private set
    var historyNavigationRequest by mutableStateOf(0L)
        private set
    var resultNavigationRequest by mutableStateOf<ResultNavigationRequest?>(null)
        private set

    init {
        viewModelScope.launch {
            val videos = storage.loadVideos()
            val drives = storage.loadDrives()
            // Keep anything added while loading (e.g. a video returned from the camera app).
            savedVideos = (savedVideos + videos).distinctBy { it.id }.sortedByDescending { it.id }
            savedAnalyses = (savedAnalyses + drives).distinctBy { it.id }.sortedByDescending { it.id }
        }
        viewModelScope.launch { runner.state.collect { analysisState = it } }
        viewModelScope.launch {
            runner.lastSaved.collect { record ->
                if (record != null) savedAnalyses = (listOf(record) + savedAnalyses).distinctBy { it.id }
            }
        }
    }

    fun changeMeasurementUnits(units: MeasurementUnits) {
        measurementUnits = units
        settings.measurementUnits = units
    }

    fun updateRowMetadata(metadata: RowMetadata) {
        rowMetadata = metadata
        settings.saveSetupMetadata(metadata)
    }

    fun changeUnderVineZone(zone: UnderVineZone?) {
        settings.saveUnderVineZone(zone)
        rowMetadata = rowMetadata.copy(underVineZone = zone?.encode().orEmpty())
    }

    // ---- Videos ----

    /** Copies a picked or camera video into app storage and saves it with [metadata]. */
    fun importVideo(sourceUri: Uri, metadata: RowMetadata = rowMetadata, openHistoryAfterImport: Boolean = false) {
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    val outputFile = newImportedVideoFile()
                    app.contentResolver.openInputStream(sourceUri).use { input ->
                        requireNotNull(input) { "Unable to open selected video" }
                        FileOutputStream(outputFile).use { output -> input.copyTo(output) }
                    }
                    outputFile to readVideoDurationSeconds(outputFile.absolutePath)
                }
            }
            copied
                .onSuccess { (file, durationSeconds) ->
                    val video = SavedRowVideo(System.currentTimeMillis(), file.absolutePath, metadata, durationSeconds)
                    savedVideos = listOf(video) + savedVideos
                    storage.saveVideo(video)
                    recordingState = recordingState.copy(lastSavedPath = file.absolutePath, message = "Imported ${video.title}")
                    if (openHistoryAfterImport) historyNavigationRequest = System.currentTimeMillis()
                }
                .onFailure { error ->
                    recordingState = recordingState.copy(message = "Import failed: ${error.message ?: "unknown error"}")
                }
        }
    }

    fun saveVideoSetup(video: SavedRowVideo) {
        savedVideos = savedVideos.map { saved -> if (saved.id == video.id) saved.copy(metadata = video.metadata) else saved }
        savedVideos.firstOrNull { it.id == video.id }?.let(storage::saveVideo)
    }

    fun deleteVideo(video: SavedRowVideo) {
        runCatching {
            File(video.filePath).takeIf { it.exists() }?.delete()
            tiltSamplesFile(video.filePath).takeIf { it.exists() }?.delete()
        }
        savedVideos = savedVideos.filterNot { it.id == video.id }
        storage.deleteVideo(video.id)
        recordingState = recordingState.copy(message = "Deleted ${video.title}")
    }

    // ---- Detection and saved analyses ----

    fun analyzeVideo(video: SavedRowVideo, quality: ScanQuality = ScanQuality.Standard) {
        runner.start(video, quality)
    }

    fun stopAnalysis() = runner.stop()

    /** The "Detection finished" notice was tapped: show that result. */
    fun openResult(analysisId: Long) {
        resultNavigationRequest = ResultNavigationRequest(analysisId)
    }

    fun openAnalysisRecord(record: SavedAnalysisRecord) {
        runner.show(
            AnalysisState(
                selectedVideoId = record.sourceVideoId,
                message = "Loaded saved analysis",
                result = record.result,
                selectedAnalysisId = record.id,
            ),
        )
        if (record.result.weeds.isEmpty() && record.result.weedCount > 0) {
            viewModelScope.launch {
                val loadedWeeds = runCatching { storage.loadWeeds(record.id) }.getOrDefault(emptyList())
                if (loadedWeeds.isNotEmpty()) {
                    val current = analysisState
                    val currentResult = current.result
                    if (current.selectedAnalysisId == record.id && currentResult != null && currentResult.weeds.isEmpty()) {
                        runner.show(current.copy(result = currentResult.copy(weeds = loadedWeeds)))
                    }
                }
            }
        }
    }

    fun deleteDetectedVideo(filePath: String) {
        deleteDetectedFiles(filePath)
        val current = analysisState
        val result = current.result
        if (result?.annotatedVideoPath == filePath) {
            runner.show(current.copy(message = "Detected video deleted", result = result.copy(annotatedVideoPath = null)))
        }
    }

    fun deleteAnalysisRecord(record: SavedAnalysisRecord) {
        record.result.annotatedVideoPath?.let(::deleteDetectedFiles)
        savedAnalyses = savedAnalyses.filterNot { it.id == record.id }
        storage.deleteDrive(record.id)
        val shown = analysisState
        if (shown.selectedAnalysisId == record.id ||
            (
                shown.selectedAnalysisId == null &&
                    shown.selectedVideoId == record.sourceVideoId &&
                    shown.result?.annotatedVideoPath == record.result.annotatedVideoPath
                )
        ) {
            runner.show(AnalysisState(message = "Analysis deleted"))
        }
    }

    fun saveGrowerContext(recordId: Long, context: GrowerContext): Boolean {
        if (savedAnalyses.none { it.id == recordId }) return false
        savedAnalyses = savedAnalyses.map { if (it.id == recordId) it.copy(growerContext = context) else it }
        storage.saveGrowerContext(recordId, context)
        return true
    }

    fun saveCoverTarget(recordId: Long, target: Double?): Boolean {
        if (target != null && !target.isValidCoverTarget()) return false
        if (savedAnalyses.none { it.id == recordId }) return false
        savedAnalyses = savedAnalyses.map { if (it.id == recordId) it.copy(personalCoverTargetPercent = target) else it }
        storage.saveCoverTarget(recordId, target)
        return true
    }

    // ---- Files ----

    private fun deleteDetectedFiles(filePath: String) {
        runCatching {
            val video = File(filePath)
            video.takeIf { it.exists() }?.delete()
            File(video.parentFile, video.nameWithoutExtension + "_tracking.jsonl").delete()
        }
    }

    private fun newImportedVideoFile(): File {
        val directory = File(app.getExternalFilesDir(null), "row_videos").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis())
        return File(directory, "import_$timestamp.mp4")
    }

    private fun readVideoDurationSeconds(filePath: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000
        } finally {
            retriever.release()
        }
    }
}
