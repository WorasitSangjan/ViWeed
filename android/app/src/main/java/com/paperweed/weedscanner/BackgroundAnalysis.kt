package com.paperweed.weedscanner

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.paperweed.weedscanner.data.ViWeedStorage
import com.paperweed.weedscanner.ml.VideoFrameAnalyzer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Runs weed detection on a video, one at a time, outside any screen: it keeps going when the screen closes,
 * the phone is locked or another app is open. [AnalysisService] keeps the app alive meanwhile and shows the
 * progress notification. Screens read [state]; every finished analysis is saved and published in [lastSaved].
 */
class AnalysisRunner private constructor(private val app: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val storage = ViWeedStorage.get(app)
    private val _state = MutableStateFlow(AnalysisState())
    private val _lastSaved = MutableStateFlow<SavedAnalysisRecord?>(null)
    private val _progress = MutableStateFlow<Int?>(null)
    private var job: Job? = null

    @Volatile private var stopRequested = false

    /** True while a ViWeed screen is visible; then no "finished" notification is posted. */
    @Volatile var appVisible = false

    val state: StateFlow<AnalysisState> = _state.asStateFlow()
    val lastSaved: StateFlow<SavedAnalysisRecord?> = _lastSaved.asStateFlow()

    /** Percent done of the running detection; null when none runs (whatever screen state is shown). */
    val progress: StateFlow<Int?> = _progress.asStateFlow()

    /** How the last detection ended (result, stopped or failed). */
    var lastOutcome: AnalysisState? = null
        private set

    /** Shows another state (e.g. a saved analysis). A running detection continues and shows its result when done. */
    fun show(state: AnalysisState) {
        _state.value = state
    }

    /** Starts detection; returns false when one is already running. */
    fun start(video: SavedRowVideo, quality: ScanQuality): Boolean {
        if (job?.isActive == true) return false
        stopRequested = false
        _state.value = AnalysisState(
            isRunning = true,
            selectedVideoId = video.id,
            message = "Detecting weeds: ${quality.displayLabel}",
            progressPercent = 0,
        )
        _progress.value = 0
        runCatching { ContextCompat.startForegroundService(app, Intent(app, AnalysisService::class.java)) }
            .onFailure { Log.w(Tag, "Detection runs without the background service", it) }
        job = scope.launch {
            val outcome = runCatching {
                val result = VideoFrameAnalyzer(app).analyzeVideo(
                    videoPath = video.filePath,
                    quality = quality,
                    metadata = video.metadata,
                    onProgress = { done, total -> publishProgress(video.id, done, total) },
                    isStopped = { stopRequested },
                )
                val record = SavedAnalysisRecord(
                    id = System.currentTimeMillis(),
                    sourceVideoId = video.id,
                    sourceVideoPath = video.filePath,
                    sourceVideoDurationSeconds = video.durationSeconds,
                    metadata = video.metadata,
                    result = result,
                )
                storage.saveDrive(record)
                _lastSaved.value = record
                AnalysisState(
                    selectedVideoId = video.id,
                    message = "Detection complete",
                    result = result,
                    selectedAnalysisId = record.id,
                )
            }.getOrElse { error ->
                if (error !is CancellationException) Log.e(Tag, "Detection failed", error)
                AnalysisState(
                    selectedVideoId = video.id,
                    message = if (error is CancellationException) {
                        "Detection stopped"
                    } else {
                        "Analysis failed: ${error.message ?: "unknown error"}"
                    },
                )
            }
            lastOutcome = outcome
            _state.value = outcome
            _progress.value = null
        }
        return true
    }

    /** Asks the running detection to stop before its next frame; its unfinished files are removed. */
    fun stop() {
        stopRequested = true
    }

    private fun publishProgress(videoId: Long, done: Int, total: Int) {
        val percent = if (total <= 0) 0 else (done * 100 / total).coerceIn(0, 100)
        _progress.value = percent
        _state.update { current ->
            if (current.isRunning && current.selectedVideoId == videoId && current.progressPercent != percent) {
                current.copy(progressPercent = percent)
            } else {
                current
            }
        }
    }

    companion object {
        private const val Tag = "AnalysisRunner"

        @Volatile private var instance: AnalysisRunner? = null

        fun get(context: Context): AnalysisRunner = instance ?: synchronized(this) {
            instance ?: AnalysisRunner(context.applicationContext).also { instance = it }
        }
    }
}

/**
 * Foreground service for a running detection: keeps the app and the processor awake, shows the progress
 * notification with a Stop button, and tells the grower when the detection is done.
 */
class AnalysisService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var wakeLock: PowerManager.WakeLock? = null
    private var watching: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val runner = AnalysisRunner.get(this)
        createChannels()
        val type = if (Build.VERSION.SDK_INT >= 35) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING
        } else {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        }
        val notification = progressNotification(runner.progress.value ?: 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(ProgressId, notification, type)
        } else {
            startForeground(ProgressId, notification)
        }
        if (intent?.action == ActionStop) {
            runner.stop()
            return START_NOT_STICKY
        }
        if (wakeLock == null) {
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ViWeed:detection")
                .apply { acquire(WakeLockLimitMs) }
        }
        if (watching == null) {
            watching = scope.launch {
                runner.progress.collect { percent ->
                    if (percent != null) {
                        notificationManager().notify(ProgressId, progressNotification(percent))
                    } else {
                        val outcome = runner.lastOutcome
                        if (outcome != null && !runner.appVisible) {
                            notificationManager().notify(FinishedId, finishedNotification(outcome))
                        }
                        finish()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    /** Android's daily limit for this kind of work was reached: stop the detection cleanly. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        AnalysisRunner.get(this).stop()
    }

    override fun onDestroy() {
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        scope.coroutineContext[Job]?.cancel()
        super.onDestroy()
    }

    private fun finish() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** Opens ViWeed; with [analysisId], on that analysis's result page. */
    private fun openAppIntent(analysisId: Long? = null): PendingIntent = PendingIntent.getActivity(
        this,
        if (analysisId == null) 0 else 2,
        Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .apply { if (analysisId != null) putExtra(MainActivity.ExtraOpenAnalysisId, analysisId) },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun progressNotification(percent: Int): Notification {
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, AnalysisService::class.java).setAction(ActionStop),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, ProgressChannel)
            .setSmallIcon(android.R.drawable.ic_menu_search)
            .setContentTitle("Detecting weeds")
            .setContentText("$percent% done. You can lock the phone.")
            .setProgress(100, percent, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openAppIntent())
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stop)
            .setColor(android.graphics.Color.rgb(46, 145, 87))
            .build()
    }

    private fun finishedNotification(state: AnalysisState): Notification {
        val result = state.result
        val (title, text) = when {
            result != null -> "Detection finished" to "${result.weedCount} weeds found. Tap to see the results."
            state.message == "Detection stopped" -> "Detection stopped" to "Nothing was saved."
            else -> "Detection did not finish" to state.message
        }
        return NotificationCompat.Builder(this, FinishedChannel)
            .setSmallIcon(android.R.drawable.ic_menu_search)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(state.selectedAnalysisId))
            .setColor(android.graphics.Color.rgb(46, 145, 87))
            .build()
    }

    private fun createChannels() {
        notificationManager().createNotificationChannels(
            listOf(
                NotificationChannel(ProgressChannel, "Detection progress", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Shows how far weed detection is." },
                NotificationChannel(FinishedChannel, "Detection finished", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Tells you when weed detection is done." },
            ),
        )
    }

    private fun notificationManager() = getSystemService(NotificationManager::class.java)

    companion object {
        private const val ActionStop = "com.paperweed.weedscanner.STOP_DETECTION"
        private const val ProgressChannel = "detection_progress"
        private const val FinishedChannel = "detection_finished"
        private const val ProgressId = 4201
        private const val FinishedId = 4202

        /** Upper bound only; the lock is released as soon as the detection ends. */
        private const val WakeLockLimitMs = 3 * 60 * 60 * 1000L
    }
}
