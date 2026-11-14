package com.paperweed.weedscanner

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.provider.BaseColumns
import android.provider.MediaStore
import android.widget.RemoteViews
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.core.Camera
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.paperweed.weedscanner.ml.VideoFrameAnalyzer
import com.paperweed.weedscanner.ui.WeedScannerApp
import com.paperweed.weedscanner.ui.LocalMeasurementUnits
import com.paperweed.weedscanner.ui.LocalChangeMeasurementUnits
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.Executor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.atan

class MainActivity : ComponentActivity() {
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null
    private var activeRecordingMetadata: RowMetadata? = null
    private var activeRecordingStartedAt: Long? = null
    private var activeRecordingPausedAt: Long? = null
    private var activeTiltRecorder: PhoneTiltRecorder? = null
    private var pendingPhoneCameraStartedAt: Long? = null
    private var pendingPhoneCameraMetadata: RowMetadata? = null
    private var phoneCameraVideoObserver: ContentObserver? = null
    private var savedVideoNotificationPosted = false
    private lateinit var mainExecutor: Executor
    private lateinit var historyStore: VideoHistoryStore
    private lateinit var analysisHistoryStore: AnalysisHistoryStore
    private lateinit var underVineZoneStore: UnderVineZoneStore
    private lateinit var measurementUnitStore: MeasurementUnitStore
    private val measurementUnits = mutableStateOf(MeasurementUnits.US)

    private val cameraStatus = mutableStateOf(CameraStatus())
    private val recordingState = mutableStateOf(RecordingState())
    private val rowMetadata = mutableStateOf(RowMetadata())
    private val savedVideos = mutableStateOf(emptyList<SavedRowVideo>())
    private val savedAnalyses = mutableStateOf(emptyList<SavedAnalysisRecord>())
    private val analysisState = mutableStateOf(AnalysisState())
    private val historyNavigationRequest = mutableStateOf(0L)
    private var gpsRefreshListener: LocationListener? = null
    private var gpsRefreshTimeout: Job? = null
    private var gpsRefreshCompletion: ((GpsRefreshResult) -> Unit)? = null

    @androidx.camera.camera2.interop.ExperimentalCamera2Interop
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = android.graphics.Color.rgb(246, 250, 241),
                darkScrim = android.graphics.Color.rgb(246, 250, 241),
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = android.graphics.Color.rgb(246, 250, 241),
                darkScrim = android.graphics.Color.rgb(246, 250, 241),
            ),
        )
        mainExecutor = ContextCompat.getMainExecutor(this)
        historyStore = VideoHistoryStore(this)
        analysisHistoryStore = AnalysisHistoryStore(this)
        savedVideos.value = historyStore.load()
        savedAnalyses.value = analysisHistoryStore.load()
        measurementUnitStore = MeasurementUnitStore(this)
        measurementUnits.value = measurementUnitStore.load()
        // Under-vine zone lines belong to the mount: kept between app starts, copied into every new video's details.
        underVineZoneStore = UnderVineZoneStore(this)
        rowMetadata.value = rowMetadata.value.copy(underVineZone = underVineZoneStore.load()?.encode().orEmpty())

        setContent {
            CompositionLocalProvider(
                LocalMeasurementUnits provides measurementUnits.value,
                LocalChangeMeasurementUnits provides { units ->
                    measurementUnits.value = units
                    measurementUnitStore.save(units)
                },
            ) {
            WeedScannerTheme {
                WeedScannerApp(
                    cameraStatus = cameraStatus.value,
                    recordingState = recordingState.value,
                    rowMetadata = rowMetadata.value,
                    savedVideos = savedVideos.value,
                    savedAnalyses = savedAnalyses.value,
                    analysisState = analysisState.value,
                    historyNavigationRequest = historyNavigationRequest.value,
                    onCameraReady = { boundCamera, boundVideoCapture ->
                        videoCapture = boundVideoCapture
                        checkCameraCapabilities(boundCamera)
                    },
                    onRowMetadataChange = { rowMetadata.value = it },
                    onUnderVineZoneChange = { zone ->
                        underVineZoneStore.save(zone)
                        rowMetadata.value = rowMetadata.value.copy(underVineZone = zone?.encode().orEmpty())
                    },
                    onCheckPhoneCamera = { metadata, onChecked -> checkPhoneCameraSpecs(metadata, onChecked) },
                    onRefreshGps = { completion -> refreshGpsLocation(completion) },
                    onRecordToggle = { toggleRecording() },
                    onPauseToggle = { toggleRecordingPause() },
                    onOpenPhoneCamera = { openPhoneCamera() },
                    onOpenVideo = { openVideo(it) },
                    onShareVideo = { shareVideo(it) },
                    onOpenDetectedVideo = { openVideoFile(it, "Open detected video") },
                    onShareDetectedVideo = { shareVideoFile(it, "Share detected video", "Detected weed video") },
                    onDeleteDetectedVideo = { deleteDetectedVideo(it) },
                    onOpenAnalysisRecord = { openAnalysisRecord(it) },
                    onDeleteAnalysisRecord = { deleteAnalysisRecord(it) },
                    onAnalyzeVideo = { video, quality -> analyzeVideo(video, quality) },
                    onSaveVideoSetup = { video -> saveVideoSetup(video) },
                    onDeleteVideo = { deleteVideo(it) },
                    onImportVideo = { importVideo(it) },
                    onSaveGrowerContext = { record, context -> saveGrowerContext(record.id, context) },
                    onSaveCoverTarget = { record, target -> saveCoverTarget(record.id, target) },
                )
            }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        attachPendingPhoneCameraVideo()
    }

    override fun onStop() {
        completeGpsRefresh(GpsRefreshResult.Error("GPS refresh stopped. Try again before recording."))
        super.onStop()
    }

    override fun onDestroy() {
        stopWatchingForSavedPhoneCameraVideo()
        activeTiltRecorder?.stop()
        activeTiltRecorder = null
        super.onDestroy()
    }

    private fun openPhoneCamera() {
        if (!rowMetadata.value.hasFreshGps(maxAgeMillis = FreshGpsMaxAgeMillis, maxAccuracyMeters = MaxGpsAccuracyMeters)) {
            recordingState.value = recordingState.value.copy(
                message = "GPS required. Tap Update GPS and Open Camera again.",
            )
            Toast.makeText(this, recordingState.value.message, Toast.LENGTH_LONG).show()
            return
        }

        runCatching {
            val startedAtMillis = System.currentTimeMillis()
            pendingPhoneCameraStartedAt = startedAtMillis
            pendingPhoneCameraMetadata = rowMetadata.value
            watchForSavedPhoneCameraVideo(
                metadata = rowMetadata.value,
                startedAtMillis = startedAtMillis,
            )
            startActivity(Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA))
            recordingState.value = recordingState.value.copy(
                message = "Record with Super Steady, then return to ViWeed.",
            )
        }.onFailure {
            pendingPhoneCameraStartedAt = null
            pendingPhoneCameraMetadata = null
            stopWatchingForSavedPhoneCameraVideo()
            hideReturnToScannerNotification()
            recordingState.value = recordingState.value.copy(
                message = "Phone camera app is not available",
            )
            Toast.makeText(this, recordingState.value.message, Toast.LENGTH_LONG).show()
        }
    }

    private fun attachPendingPhoneCameraVideo() {
        val startedAt = pendingPhoneCameraStartedAt ?: return
        val metadata = pendingPhoneCameraMetadata ?: rowMetadata.value
        if (System.currentTimeMillis() - startedAt < 1500L) return

        lifecycleScope.launch {
            val latestVideoUri = withContext(Dispatchers.IO) {
                findLatestCameraVideoUri(startedAt)
            }

            if (latestVideoUri != null) {
                pendingPhoneCameraStartedAt = null
                pendingPhoneCameraMetadata = null
                hideReturnToScannerNotification()
                importVideo(latestVideoUri, metadata, openHistoryAfterImport = true)
            } else {
                recordingState.value = recordingState.value.copy(
                    message = "Waiting for saved camera video. If it is already saved, tap Import Video.",
                )
            }
        }
    }

    private fun watchForSavedPhoneCameraVideo(metadata: RowMetadata, startedAtMillis: Long) {
        stopWatchingForSavedPhoneCameraVideo()
        savedVideoNotificationPosted = false
        phoneCameraVideoObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                if (savedVideoNotificationPosted) return
                lifecycleScope.launch {
                    val latestVideoUri = withContext(Dispatchers.IO) {
                        findLatestCameraVideoUri(startedAtMillis)
                    }
                    if (latestVideoUri != null && !savedVideoNotificationPosted) {
                        savedVideoNotificationPosted = true
                        showSavedVideoNotification(metadata)
                    }
                }
            }
        }
        contentResolver.registerContentObserver(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            true,
            phoneCameraVideoObserver as ContentObserver,
        )
    }

    private fun hideReturnToScannerNotification() {
        stopWatchingForSavedPhoneCameraVideo()
        getSystemService(NotificationManager::class.java).cancel(ReturnNotificationId)
        savedVideoNotificationPosted = false
    }

    private fun stopWatchingForSavedPhoneCameraVideo() {
        phoneCameraVideoObserver?.let { observer ->
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
        phoneCameraVideoObserver = null
    }

    private fun showSavedVideoNotification(metadata: RowMetadata) {
        createSavedVideoNotificationChannel()
        val returnIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            returnIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val compactView = RemoteViews(packageName, R.layout.notification_return_compact).apply {
            setTextViewText(R.id.notification_title, "Return to ViWeed")
            setTextViewText(R.id.notification_message, "When done, tap here or press Back.")
            setOnClickPendingIntent(R.id.notification_root, pendingIntent)
        }
        val bigView = RemoteViews(packageName, R.layout.notification_return_big).apply {
            setTextViewText(R.id.notification_title, "Return to ViWeed")
            setTextViewText(R.id.notification_message, "When done, tap here or press Back.")
            setOnClickPendingIntent(R.id.notification_root, pendingIntent)
        }
        val notification = NotificationCompat.Builder(this, SavedVideoChannelId)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("Return to ViWeed")
            .setContentText("When done, tap here or press Back.")
            .setCustomContentView(compactView)
            .setCustomBigContentView(bigView)
            .setCustomHeadsUpContentView(bigView)
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_menu_upload,
                "Open ViWeed",
                pendingIntent,
            )
            .setOngoing(true)
            .setAutoCancel(false)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(false)
            .setDefaults(android.app.Notification.DEFAULT_ALL)
            .setVibrate(longArrayOf(0L, 250L, 150L, 250L))
            .setColor(android.graphics.Color.rgb(46, 145, 87))
            .setColorized(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        getSystemService(NotificationManager::class.java).notify(ReturnNotificationId, notification)
    }

    private fun createSavedVideoNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            SavedVideoChannelId,
            "Return after camera video",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Return to ViWeed after a row video is saved."
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 250L, 150L, 250L)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun findLatestCameraVideoUri(startedAtMillis: Long): Uri? {
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            BaseColumns._ID,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_TAKEN,
        )
        val startedAtSeconds = (startedAtMillis / 1000L) - 2L
        val selection = "${MediaStore.Video.Media.DATE_ADDED} >= ?"
        val selectionArgs = arrayOf(startedAtSeconds.toString())
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        return runCatching {
            contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(BaseColumns._ID)
                val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val dateTakenColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_TAKEN)

                generateSequence { if (cursor.moveToNext()) cursor else null }
                    .mapNotNull {
                        val id = it.getLong(idColumn)
                        val dateAddedMillis = it.getLong(dateAddedColumn) * 1000L
                        val dateTakenMillis = it.getLong(dateTakenColumn)
                        val capturedAt = maxOf(dateAddedMillis, dateTakenMillis)
                        if (capturedAt >= startedAtMillis - 2000L) {
                            ContentUris.withAppendedId(collection, id)
                        } else {
                            null
                        }
                    }
                    .firstOrNull()
            }
        }.getOrNull()
    }

    @androidx.camera.camera2.interop.ExperimentalCamera2Interop
    private fun checkCameraCapabilities(boundCamera: Camera) {
        val zoomState = boundCamera.cameraInfo.zoomState.value
        val supportsOneX = zoomState != null &&
            zoomState.minZoomRatio <= 1.0f &&
            zoomState.maxZoomRatio >= 1.0f
        val stabilizationLabel = detectStabilizationSupport(boundCamera)

        if (supportsOneX) {
            boundCamera.cameraControl.setZoomRatio(1.0f)
            cameraStatus.value = cameraStatus.value.copy(
                rearCamera = CheckState.Confirmed,
                zoom = "1x set",
                stabilization = stabilizationLabel,
                metadata = "Camera metadata available",
            )
        } else {
            cameraStatus.value = cameraStatus.value.copy(
                rearCamera = CheckState.Confirmed,
                zoom = "1x not exposed",
                stabilization = stabilizationLabel,
                metadata = "Limited camera metadata",
            )
        }
    }

    private fun checkPhoneCameraSpecs(metadata: RowMetadata, onChecked: (RowMetadata) -> Unit) {
        val phoneModel = listOf(Build.MANUFACTURER, Build.MODEL)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }

        val profiles = runCatching {
            val manager = getSystemService(CameraManager::class.java)
            manager.cameraIdList.mapNotNull { cameraId ->
                val characteristics = manager.getCameraCharacteristics(cameraId)
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                if (facing != CameraCharacteristics.LENS_FACING_BACK) return@mapNotNull null

                val sensorSize = characteristics.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
                    ?: return@mapNotNull null
                val focalLengths = characteristics.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                    ?: return@mapNotNull null
                val focalLength = focalLengths.minOrNull() ?: return@mapNotNull null
                val horizontalFov = sensorSize.width.toFovDegrees(focalLength)
                val verticalFov = sensorSize.height.toFovDegrees(focalLength)
                val lensLabel = when {
                    horizontalFov >= 95f -> "Rear ultra-wide"
                    horizontalFov >= 55f -> "Rear wide 1x"
                    else -> "Rear telephoto"
                }

                LensProfile(
                    label = lensLabel,
                    cameraId = cameraId,
                    focalLengthMm = focalLength,
                    horizontalFovDeg = horizontalFov,
                    verticalFovDeg = verticalFov,
                )
            }.sortedWith(compareBy<LensProfile> { it.label != "Rear wide 1x" }
                .thenBy { kotlin.math.abs(it.horizontalFovDeg - 75f) })
        }.getOrElse {
            emptyList()
        }

        val recommended = selectStandardRearLens(profiles)

        cameraStatus.value = cameraStatus.value.copy(
            phoneModel = phoneModel,
            lensProfiles = profiles,
            metadata = if (recommended != null) {
                "Phone camera checked"
            } else {
                "Standard rear camera FOV not available"
            },
        )

        onChecked(metadata.withAutoCheckedCamera(cameraStatus.value))
    }

    @androidx.camera.camera2.interop.ExperimentalCamera2Interop
    private fun detectStabilizationSupport(boundCamera: Camera): String {
        return runCatching {
            val camera2Info = Camera2CameraInfo.from(boundCamera.cameraInfo)
            val videoModes = camera2Info.getCameraCharacteristic(
                CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES
            ) ?: intArrayOf()
            val opticalModes = camera2Info.getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION
            ) ?: intArrayOf()
            val hasVideoStabilization = videoModes.any { it != 0 }
            val hasOpticalStabilization = opticalModes.any { it != 0 }

            when {
                hasVideoStabilization -> "Steady: supported"
                hasOpticalStabilization -> "OIS: supported"
                else -> "Steady: unavailable"
            }
        }.getOrElse {
            "Steady: not confirmed"
        }
    }

    @SuppressLint("MissingPermission")
    private fun toggleRecording() {
        val capture = videoCapture ?: run {
            recordingState.value = recordingState.value.copy(message = "Camera is still starting")
            return
        }
        val currentRecording = activeRecording

        if (currentRecording != null) {
            val pausedAt = activeRecordingPausedAt
            if (recordingState.value.isPaused && pausedAt != null) {
                val pausedDuration = System.currentTimeMillis() - pausedAt
                activeRecordingStartedAt = (activeRecordingStartedAt ?: System.currentTimeMillis()) + pausedDuration
            }
            currentRecording.stop()
            activeRecording = null
            activeRecordingPausedAt = null
            recordingState.value = recordingState.value.copy(
                isRecording = false,
                isPaused = false,
                message = "Saving row video",
            )
            return
        }

        if (!rowMetadata.value.hasFreshGps(maxAgeMillis = FreshGpsMaxAgeMillis, maxAccuracyMeters = MaxGpsAccuracyMeters)) {
            recordingState.value = recordingState.value.copy(
                message = "GPS required. Refresh GPS in Setup before recording.",
            )
            return
        }

        val outputFile = createVideoFile()
        val outputOptions = FileOutputOptions.Builder(outputFile).build()
        activeRecordingMetadata = rowMetadata.value
        activeRecordingStartedAt = System.currentTimeMillis()
        activeTiltRecorder?.stop()
        activeTiltRecorder = PhoneTiltRecorder(this).also { it.start() }
        activeRecording = capture.output
            .prepareRecording(this, outputOptions)
            .start(mainExecutor) { event ->
                when (event) {
                    is VideoRecordEvent.Start -> {
                        val startedAt = activeRecordingStartedAt ?: System.currentTimeMillis()
                        recordingState.value = RecordingState(
                            isRecording = true,
                            isPaused = false,
                            startedAtMillis = startedAt,
                            message = "Recording row video",
                        )
                    }

                    is VideoRecordEvent.Finalize -> {
                        val error = event.error
                        val startedAt = activeRecordingStartedAt ?: System.currentTimeMillis()
                        val durationSeconds = ((System.currentTimeMillis() - startedAt) / 1000).coerceAtLeast(0)
                        val (tiltSummary, tiltSamples) = activeTiltRecorder?.stop() ?: (null to emptyList())
                        activeTiltRecorder = null
                        val savedVideo = if (error == VideoRecordEvent.Finalize.ERROR_NONE) {
                            writeTiltSamples(outputFile.absolutePath, tiltSamples, tiltSummary)
                            val metadata = (activeRecordingMetadata ?: rowMetadata.value).withSensorTilt(tiltSummary)
                            addSavedVideo(outputFile, metadata, durationSeconds)
                        } else null
                        activeRecordingMetadata = null
                        activeRecordingStartedAt = null
                        activeRecordingPausedAt = null
                        recordingState.value = RecordingState(
                            isRecording = false,
                            isPaused = false,
                            lastSavedPath = outputFile.absolutePath,
                            message = if (error == VideoRecordEvent.Finalize.ERROR_NONE) {
                                "Saved ${savedVideo?.title}"
                            } else {
                                "Recording finished with camera error $error"
                            },
                        )
                    }
                }
            }
    }

    private fun toggleRecordingPause() {
        val currentRecording = activeRecording ?: return
        if (recordingState.value.isPaused) {
            val pausedAt = activeRecordingPausedAt
            if (pausedAt != null) {
                val pausedDuration = System.currentTimeMillis() - pausedAt
                activeRecordingStartedAt = (activeRecordingStartedAt ?: System.currentTimeMillis()) + pausedDuration
            }
            activeRecordingPausedAt = null
            currentRecording.resume()
            activeTiltRecorder?.resume()
            recordingState.value = recordingState.value.copy(
                isPaused = false,
                startedAtMillis = activeRecordingStartedAt,
                message = "Recording row video",
            )
        } else {
            activeRecordingPausedAt = System.currentTimeMillis()
            currentRecording.pause()
            activeTiltRecorder?.pause()
            recordingState.value = recordingState.value.copy(
                isPaused = true,
                message = "Recording paused",
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun refreshGpsLocation(completion: (GpsRefreshResult) -> Unit) {
        completeGpsRefresh(GpsRefreshResult.Error("GPS refresh replaced. Try again."))
        if (ContextCompat.checkSelfPermission(this, FineLocationPermission) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            completion(GpsRefreshResult.Error("Allow precise location in app settings, then try again.", needsAppSettings = true))
            return
        }
        val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val requestElapsedNanos = SystemClock.elapsedRealtimeNanos()
        var receivedInaccurateFix = false
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (gpsRefreshListener !== this) return
                val accuracy = location.accuracyMetersOrNull()
                if (!isRecordingGpsFixUsable(location.elapsedRealtimeNanos, requestElapsedNanos,
                        SystemClock.elapsedRealtimeNanos(), accuracy)) {
                    if (location.elapsedRealtimeNanos >= requestElapsedNanos) receivedInaccurateFix = true
                    return
                }
                rowMetadata.value = rowMetadata.value.copy(
                    gpsLocation = location.gpsLabel(),
                    gpsUpdatedAtMillis = location.time,
                    gpsAccuracyMeters = accuracy,
                )
                completeGpsRefresh(GpsRefreshResult.Ready)
            }
        }
        gpsRefreshCompletion = completion
        gpsRefreshListener = listener
        var requested = false
        // Register both providers; any() used to stop after GPS and never try network.
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
            val registered = runCatching {
                if (locationManager.isProviderEnabled(provider)) {
                    locationManager.requestLocationUpdates(provider, 1_000L, 0f, listener, Looper.getMainLooper())
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            requested = requested || registered
        }
        if (!requested) {
            completeGpsRefresh(GpsRefreshResult.Error("Turn on Location on your phone, then try again."))
            return
        }
        gpsRefreshTimeout = lifecycleScope.launch {
            delay(30_000L)
            completeGpsRefresh(GpsRefreshResult.Error(if (receivedInaccurateFix)
                "GPS accuracy is low. Move outdoors and try again."
            else "No fresh GPS fix. Move outdoors and try again."))
        }
    }

    private fun completeGpsRefresh(result: GpsRefreshResult) {
        val completion = gpsRefreshCompletion
        gpsRefreshCompletion = null
        gpsRefreshTimeout?.cancel()
        gpsRefreshTimeout = null
        gpsRefreshListener?.let { listener ->
            val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            runCatching { manager.removeUpdates(listener) }
        }
        gpsRefreshListener = null
        completion?.invoke(result)
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, FineLocationPermission)
        val coarse = ContextCompat.checkSelfPermission(this, CoarseLocationPermission)
        return fine == android.content.pm.PackageManager.PERMISSION_GRANTED ||
            coarse == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    private fun Location.gpsLabel(): String {
        return "%.6f, %.6f".format(Locale.US, latitude, longitude)
    }

    private fun Location.accuracyMetersOrNull(): Float? {
        return if (hasAccuracy()) accuracy else null
    }

    private fun createVideoFile(): File {
        val directory = File(getExternalFilesDir(null), "row_videos").apply {
            mkdirs()
        }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis())
        return File(directory, "row_$timestamp.mp4")
    }

    private fun createImportedVideoFile(): File {
        val directory = File(getExternalFilesDir(null), "row_videos").apply {
            mkdirs()
        }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis())
        return File(directory, "import_$timestamp.mp4")
    }

    private fun addSavedVideo(
        outputFile: File,
        metadata: RowMetadata,
        durationSeconds: Long,
    ): SavedRowVideo {
        val savedVideo = SavedRowVideo(
            id = System.currentTimeMillis(),
            filePath = outputFile.absolutePath,
            metadata = metadata,
            durationSeconds = durationSeconds,
        )
        val nextVideos = listOf(
            savedVideo
        ) + savedVideos.value
        savedVideos.value = nextVideos
        historyStore.save(nextVideos)
        return savedVideo
    }

    private fun importVideo(
        sourceUri: Uri,
        metadata: RowMetadata = rowMetadata.value,
        openHistoryAfterImport: Boolean = false,
    ) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val outputFile = createImportedVideoFile()
                    contentResolver.openInputStream(sourceUri).use { input ->
                        requireNotNull(input) { "Unable to open selected video" }
                        FileOutputStream(outputFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    outputFile to readVideoDurationSeconds(outputFile.absolutePath)
                }
            }

            result
                .onSuccess { (file, durationSeconds) ->
                    val savedVideo = addSavedVideo(file, metadata, durationSeconds)
                    recordingState.value = recordingState.value.copy(
                        lastSavedPath = file.absolutePath,
                        message = "Imported ${savedVideo.title}",
                    )
                    if (openHistoryAfterImport) {
                        historyNavigationRequest.value = System.currentTimeMillis()
                    }
                }
                .onFailure { error ->
                    recordingState.value = recordingState.value.copy(
                        message = "Import failed: ${error.message ?: "unknown error"}",
                    )
                }
        }
    }

    private fun readVideoDurationSeconds(filePath: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            val durationMillis = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            durationMillis / 1000
        } finally {
            retriever.release()
        }
    }

    private fun openVideo(video: SavedRowVideo) {
        openVideoFile(video.filePath, "Open row video")
    }

    private fun openVideoFile(filePath: String, chooserTitle: String) {
        val uri = filePath.contentUri() ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun shareVideo(video: SavedRowVideo) {
        shareVideoFile(
            filePath = video.filePath,
            chooserTitle = "Share row video",
            subject = video.title,
            text = "${video.title}\n${video.metadata.cameraLine}",
        )
    }

    private fun shareVideoFile(
        filePath: String,
        chooserTitle: String,
        subject: String,
        text: String = subject,
    ) {
        val uri = filePath.contentUri() ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun deleteVideo(video: SavedRowVideo) {
        runCatching {
            File(video.filePath).takeIf { it.exists() }?.delete()
            tiltSamplesFile(video.filePath).takeIf { it.exists() }?.delete()
        }
        val nextVideos = savedVideos.value.filterNot { it.id == video.id }
        savedVideos.value = nextVideos
        historyStore.save(nextVideos)
        recordingState.value = recordingState.value.copy(
            message = "Deleted ${video.title}",
        )
    }

    private fun deleteDetectedVideo(filePath: String) {
        runCatching {
            val video = File(filePath)
            video.takeIf { it.exists() }?.delete()
            File(video.parentFile, video.nameWithoutExtension + "_tracking.jsonl").delete()
        }
        val current = analysisState.value
        val result = current.result
        if (result?.annotatedVideoPath == filePath) {
            analysisState.value = current.copy(
                message = "Detected video deleted",
                result = result.copy(annotatedVideoPath = null),
            )
        }
    }

    private fun openAnalysisRecord(record: SavedAnalysisRecord) {
        analysisState.value = AnalysisState(
            isRunning = false,
            selectedVideoId = record.sourceVideoId,
            message = "Loaded saved analysis",
            result = record.result,
            selectedAnalysisId = record.id,
        )
    }

    private fun deleteAnalysisRecord(record: SavedAnalysisRecord) {
        runCatching {
            record.result.annotatedVideoPath?.let { path ->
                val video = File(path)
                video.takeIf { it.exists() }?.delete()
                File(video.parentFile, video.nameWithoutExtension + "_tracking.jsonl").delete()
            }
        }
        val nextRecords = savedAnalyses.value.filterNot { it.id == record.id }
        savedAnalyses.value = nextRecords
        analysisHistoryStore.save(nextRecords)
        if (analysisState.value.selectedAnalysisId == record.id ||
            (analysisState.value.selectedAnalysisId == null &&
            analysisState.value.selectedVideoId == record.sourceVideoId &&
            analysisState.value.result?.annotatedVideoPath == record.result.annotatedVideoPath
            )) {
            analysisState.value = AnalysisState(message = "Analysis deleted")
        }
    }

    private fun String.contentUri(): Uri? {
        val file = File(this)
        if (!file.exists()) return null
        return FileProvider.getUriForFile(
            this@MainActivity,
            "${packageName}.fileprovider",
            file,
        )
    }

    private fun saveVideoSetup(video: SavedRowVideo) {
        val videos = savedVideos.value.map { saved ->
            if (saved.id == video.id) saved.copy(metadata = video.metadata) else saved
        }
        historyStore.save(videos)
        savedVideos.value = videos
    }

    private fun saveGrowerContext(recordId: Long, context: GrowerContext): Boolean {
        return runCatching {
            val records = analysisHistoryStore.saveGrowerContext(recordId, context) ?: return false
            savedAnalyses.value = records
            true
        }.getOrDefault(false)
    }

    private fun saveCoverTarget(recordId: Long, target: Double?): Boolean = runCatching {
        val records = analysisHistoryStore.saveCoverTarget(recordId, target) ?: return false
        savedAnalyses.value = records
        true
    }.getOrDefault(false)

    private fun analyzeVideo(video: SavedRowVideo, quality: ScanQuality = ScanQuality.Standard) {
        analysisState.value = AnalysisState(
            isRunning = true,
            selectedVideoId = video.id,
            message = "Detecting weeds: ${quality.displayLabel}",
        )

        lifecycleScope.launch {
            val nextState = withContext(Dispatchers.Default) {
                runCatching {
                    val result = VideoFrameAnalyzer(this@MainActivity).analyzeVideo(
                        videoPath = video.filePath,
                        quality = quality,
                        metadata = video.metadata,
                    )
                    val record = withContext(Dispatchers.Main) { saveAnalysisRecord(video, result) }
                    AnalysisState(
                        isRunning = false,
                        selectedVideoId = video.id,
                        message = "Detection complete",
                        result = result,
                        selectedAnalysisId = record.id,
                    )
                }.getOrElse { error ->
                    AnalysisState(
                        isRunning = false,
                        selectedVideoId = video.id,
                        message = "Analysis failed: ${error.message ?: "unknown error"}",
                    )
                }
            }
            analysisState.value = nextState
        }
    }

    private fun saveAnalysisRecord(video: SavedRowVideo, result: AnalysisResult): SavedAnalysisRecord {
        val record = SavedAnalysisRecord(
            id = System.currentTimeMillis(),
            sourceVideoId = video.id,
            sourceVideoPath = video.filePath,
            sourceVideoDurationSeconds = video.durationSeconds,
            metadata = video.metadata,
            result = result,
        )
        val nextRecords = (listOf(record) + savedAnalyses.value).distinctBy { it.id }
        savedAnalyses.value = nextRecords
        analysisHistoryStore.save(nextRecords)
        return record
    }
}

const val CameraPermission = Manifest.permission.CAMERA
const val FineLocationPermission = Manifest.permission.ACCESS_FINE_LOCATION
const val CoarseLocationPermission = Manifest.permission.ACCESS_COARSE_LOCATION
const val PostNotificationsPermission = Manifest.permission.POST_NOTIFICATIONS
const val ReadMediaVideoPermission = Manifest.permission.READ_MEDIA_VIDEO
const val ReadExternalStoragePermission = Manifest.permission.READ_EXTERNAL_STORAGE
private const val FreshGpsMaxAgeMillis = 100 * 1000L
private const val MaxGpsAccuracyMeters = 20f
private const val ReturnNotificationId = 4104
private const val SavedVideoChannelId = "row_scanning_video_saved_v9"

private fun Float.toFovDegrees(focalLengthMm: Float): Float {
    if (focalLengthMm <= 0f) return 0f
    return Math.toDegrees((2.0 * atan(this / (2.0 * focalLengthMm))).toDouble()).toFloat()
}
