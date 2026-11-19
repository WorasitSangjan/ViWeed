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
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.BaseColumns
import android.provider.MediaStore
import android.widget.RemoteViews
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.paperweed.weedscanner.capture.*
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.ui.LocalChangeMeasurementUnits
import com.paperweed.weedscanner.ui.LocalMeasurementUnits
import com.paperweed.weedscanner.ui.WeedScannerApp
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import java.io.File
import java.util.Locale
import kotlin.math.atan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    companion object {
        const val ExtraOpenAnalysisId = "open_analysis_id"
    }

    private var pendingPhoneCameraStartedAt: Long? = null
    private var pendingPhoneCameraMetadata: RowMetadata? = null
    private var phoneCameraVideoObserver: ContentObserver? = null
    private var savedVideoNotificationPosted = false
    private val model: AppViewModel by viewModels()
    private var gpsRefreshListener: LocationListener? = null
    private var gpsRefreshTimeout: Job? = null
    private var gpsRefreshCompletion: ((GpsRefreshResult) -> Unit)? = null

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
        openResultFrom(intent)
        setContent {
            CompositionLocalProvider(
                LocalMeasurementUnits provides model.measurementUnits,
                LocalChangeMeasurementUnits provides model::changeMeasurementUnits,
            ) {
                WeedScannerTheme {
                    WeedScannerApp(
                        cameraStatus = model.cameraStatus,
                        rowMetadata = model.rowMetadata,
                        savedVideos = model.savedVideos,
                        savedAnalyses = model.savedAnalyses,
                        analysisState = model.analysisState,
                        historyNavigationRequest = model.historyNavigationRequest,
                        resultNavigationRequest = model.resultNavigationRequest,
                        onRowMetadataChange = { model.rowMetadata = it },
                        onUnderVineZoneChange = model::changeUnderVineZone,
                        onCheckPhoneCamera = { metadata, onChecked -> checkPhoneCameraSpecs(metadata, onChecked) },
                        onRefreshGps = { completion -> refreshGpsLocation(completion) },
                        onOpenPhoneCamera = { openPhoneCamera() },
                        onOpenVideo = { openVideo(it) },
                        onShareVideo = { shareVideo(it) },
                        onOpenDetectedVideo = { openVideoFile(it, "Open detected video") },
                        onShareDetectedVideo = { shareVideoFile(it, "Share detected video", "Detected weed video") },
                        onDeleteDetectedVideo = model::deleteDetectedVideo,
                        onOpenAnalysisRecord = model::openAnalysisRecord,
                        onDeleteAnalysisRecord = model::deleteAnalysisRecord,
                        onAnalyzeVideo = model::analyzeVideo,
                        onStopAnalysis = model::stopAnalysis,
                        onSaveVideoSetup = model::saveVideoSetup,
                        onDeleteVideo = model::deleteVideo,
                        onImportVideo = { model.importVideo(it) },
                        onSaveGrowerContext = { record, context -> model.saveGrowerContext(record.id, context) },
                        onSaveCoverTarget = { record, target -> model.saveCoverTarget(record.id, target) },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openResultFrom(intent)
    }

    /** A tapped "Detection finished" notice carries the analysis to show. */
    private fun openResultFrom(intent: Intent?) {
        val id = intent?.getLongExtra(ExtraOpenAnalysisId, -1L)?.takeIf { it > 0 } ?: return
        intent.removeExtra(ExtraOpenAnalysisId)
        model.openResult(id)
    }

    override fun onStart() {
        super.onStart()
        AnalysisRunner.get(this).appVisible = true
    }

    override fun onResume() {
        super.onResume()
        attachPendingPhoneCameraVideo()
    }

    override fun onStop() {
        completeGpsRefresh(GpsRefreshResult.Error("GPS refresh stopped. Try again before recording."))
        AnalysisRunner.get(this).appVisible = false
        super.onStop()
    }

    override fun onDestroy() {
        stopWatchingForSavedPhoneCameraVideo()
        super.onDestroy()
    }

    private fun openPhoneCamera() {
        if (!model.rowMetadata.hasFreshGps(maxAgeMillis = FreshGpsMaxAgeMillis, maxAccuracyMeters = MaxGpsAccuracyMeters)) {
            model.recordingState = model.recordingState.copy(
                message = "GPS required. Tap Update GPS and Open Camera again.",
            )
            Toast.makeText(this, model.recordingState.message, Toast.LENGTH_LONG).show()
            return
        }

        runCatching {
            val startedAtMillis = System.currentTimeMillis()
            pendingPhoneCameraStartedAt = startedAtMillis
            pendingPhoneCameraMetadata = model.rowMetadata
            watchForSavedPhoneCameraVideo(
                metadata = model.rowMetadata,
                startedAtMillis = startedAtMillis,
            )
            startActivity(Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA))
            model.recordingState = model.recordingState.copy(
                message = "Record with Super Steady, then return to ViWeed.",
            )
        }.onFailure {
            pendingPhoneCameraStartedAt = null
            pendingPhoneCameraMetadata = null
            stopWatchingForSavedPhoneCameraVideo()
            hideReturnToScannerNotification()
            model.recordingState = model.recordingState.copy(
                message = "Phone camera app is not available",
            )
            Toast.makeText(this, model.recordingState.message, Toast.LENGTH_LONG).show()
        }
    }

    private fun attachPendingPhoneCameraVideo() {
        val startedAt = pendingPhoneCameraStartedAt ?: return
        val metadata = pendingPhoneCameraMetadata ?: model.rowMetadata
        if (System.currentTimeMillis() - startedAt < 1500L) return

        lifecycleScope.launch {
            val latestVideoUri = withContext(Dispatchers.IO) {
                findLatestCameraVideoUri(startedAt)
            }

            if (latestVideoUri != null) {
                pendingPhoneCameraStartedAt = null
                pendingPhoneCameraMetadata = null
                hideReturnToScannerNotification()
                model.importVideo(latestVideoUri, metadata, openHistoryAfterImport = true)
            } else {
                model.recordingState = model.recordingState.copy(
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

        model.cameraStatus = model.cameraStatus.copy(
            phoneModel = phoneModel,
            lensProfiles = profiles,
            metadata = if (recommended != null) {
                "Phone camera checked"
            } else {
                "Standard rear camera FOV not available"
            },
        )

        onChecked(metadata.withAutoCheckedCamera(model.cameraStatus))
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
                model.rowMetadata = model.rowMetadata.copy(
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

    private fun String.contentUri(): Uri? {
        val file = File(this)
        if (!file.exists()) return null
        return FileProvider.getUriForFile(
            this@MainActivity,
            "$packageName.fileprovider",
            file,
        )
    }
}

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
