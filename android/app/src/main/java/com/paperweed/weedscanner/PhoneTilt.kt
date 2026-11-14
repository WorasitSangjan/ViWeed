package com.paperweed.weedscanner

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import java.io.File
import java.util.Locale
import kotlin.math.asin
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val SensorTiltPrefix = "sensor"
private const val SourceSeparator = "|"
private const val MinimumTiltSamples = 20
private const val MinimumValidFraction = 0.8
private const val MaximumStoredSamples = 200_000

/**
 * Downward angle of the rear camera's viewing direction below horizontal, in degrees
 * (0 = level, 90 = straight down, negative = pointing up).
 *
 * Android reports gravity as the reaction vector: a phone lying screen-up reads about +9.8 on z.
 * The rear camera looks along the phone's -z axis, so sin(tilt) = z / |g|. Phone roll and
 * portrait/landscape orientation do not change this angle.
 */
internal fun rearCameraDownwardTiltDegrees(x: Float, y: Float, z: Float): Double? {
    val magnitude = sqrt(x.toDouble() * x + y.toDouble() * y + z.toDouble() * z)
    if (!magnitude.isFinite() || magnitude < 1.0) return null
    return Math.toDegrees(asin((z / magnitude).coerceIn(-1.0, 1.0)))
}

internal data class TiltSummary(
    val medianDegrees: Double,
    val lowDegrees: Double,
    val highDegrees: Double,
    val sampleCount: Int,
    val sensorLabel: String,
)

/** Median and 10th-90th percentile spread of readings in the valid 0-90 degree range. */
internal fun summarizeTiltSamples(
    samples: List<Double>,
    sensorLabel: String,
    minimumSamples: Int = MinimumTiltSamples,
): TiltSummary? {
    val valid = samples.filter { it.isFinite() && it in 0.0..90.0 }.sorted()
    if (valid.size < minimumSamples || valid.size < samples.size * MinimumValidFraction) return null
    fun quantile(p: Double): Double {
        val position = (valid.size - 1) * p
        val lower = position.toInt()
        val upper = (lower + 1).coerceAtMost(valid.size - 1)
        return valid[lower] + (valid[upper] - valid[lower]) * (position - lower)
    }
    return TiltSummary(quantile(0.5), quantile(0.1), quantile(0.9), valid.size, sensorLabel)
}

internal data class SensorTiltInfo(
    val measuredDegrees: String,
    val lowDegrees: String,
    val highDegrees: String,
    val sampleCount: Int,
    val sensorLabel: String,
    val typedDegrees: String,
)

private fun Double.oneDecimal(): String = String.format(Locale.US, "%.1f", this)

/** Uses the measured median tilt for this video; keeps the typed value in the source record. */
internal fun RowMetadata.withSensorTilt(summary: TiltSummary?): RowMetadata {
    if (summary == null) return copy(tiltSource = "")
    val measured = summary.medianDegrees.oneDecimal()
    val source = listOf(
        SensorTiltPrefix,
        measured,
        summary.lowDegrees.oneDecimal(),
        summary.highDegrees.oneDecimal(),
        summary.sampleCount.toString(),
        summary.sensorLabel,
        tiltDegrees.trim().replace(SourceSeparator, ""),
    ).joinToString(SourceSeparator)
    return copy(tiltDegrees = measured, tiltSource = source)
}

/** Present only while the video's tilt is still the sensor-measured value (not edited since). */
internal fun RowMetadata.sensorTiltInfo(): SensorTiltInfo? {
    val parts = tiltSource.split(SourceSeparator)
    if (parts.size != 7 || parts[0] != SensorTiltPrefix) return null
    if (parts[1] != tiltDegrees.trim()) return null
    return SensorTiltInfo(parts[1], parts[2], parts[3], parts[4].toIntOrNull() ?: 0, parts[5], parts[6])
}

internal fun tiltSamplesFile(videoPath: String): File = File("$videoPath.tilt.csv")

/** Reads the phone's gravity sensor (or accelerometer) while a video records. */
internal class PhoneTiltRecorder(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val sensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val sensorLabel = when (sensor?.type) {
        Sensor.TYPE_GRAVITY -> "gravity"
        Sensor.TYPE_ACCELEROMETER -> "accelerometer"
        else -> "none"
    }
    private val lock = Any()
    private val timesMillis = ArrayList<Long>()
    private val tilts = ArrayList<Double>()
    private var startNanos = 0L
    private var pausedAtNanos: Long? = null
    private var pausedTotalNanos = 0L
    private var running = false

    fun start(): Boolean {
        val manager = sensorManager ?: return false
        val activeSensor = sensor ?: return false
        synchronized(lock) {
            timesMillis.clear()
            tilts.clear()
            startNanos = SystemClock.elapsedRealtimeNanos()
            pausedAtNanos = null
            pausedTotalNanos = 0L
            running = manager.registerListener(this, activeSensor, SensorManager.SENSOR_DELAY_GAME)
            return running
        }
    }

    fun pause() = synchronized(lock) {
        if (pausedAtNanos == null) pausedAtNanos = SystemClock.elapsedRealtimeNanos()
    }

    fun resume() = synchronized(lock) {
        pausedAtNanos?.let { pausedTotalNanos += SystemClock.elapsedRealtimeNanos() - it }
        pausedAtNanos = null
    }

    /** Stops listening and returns the summary, or null when there were too few valid readings. */
    fun stop(): Pair<TiltSummary?, List<Pair<Long, Double>>> {
        sensorManager?.unregisterListener(this)
        synchronized(lock) {
            running = false
            val summary = summarizeTiltSamples(tilts.toList(), sensorLabel)
            return summary to timesMillis.zip(tilts)
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        val tilt = rearCameraDownwardTiltDegrees(event.values[0], event.values[1], event.values[2]) ?: return
        synchronized(lock) {
            if (!running || pausedAtNanos != null || tilts.size >= MaximumStoredSamples) return
            val videoNanos = event.timestamp - startNanos - pausedTotalNanos
            timesMillis += (videoNanos / 1_000_000L).coerceAtLeast(0L)
            tilts += tilt
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

/** Keeps every reading next to the video for later per-frame use. Times are approximate video times. */
internal fun writeTiltSamples(videoPath: String, samples: List<Pair<Long, Double>>, summary: TiltSummary?) {
    if (samples.isEmpty()) return
    runCatching {
        tiltSamplesFile(videoPath).bufferedWriter().use { out ->
            out.write("# downward rear-camera tilt in degrees; sensor=${summary?.sensorLabel ?: "unknown"}\n")
            out.write("video_time_ms,tilt_deg\n")
            samples.forEach { (time, tilt) -> out.write("$time,${(tilt * 100).roundToInt() / 100.0}\n") }
        }
    }
}

/** The tilt recorded with the video, even if the setup tilt was changed afterwards. */
internal fun RowMetadata.recordedSensorTilt(): SensorTiltInfo? {
    val parts = tiltSource.split(SourceSeparator)
    if (parts.size != 7 || parts[0] != SensorTiltPrefix) return null
    return SensorTiltInfo(parts[1], parts[2], parts[3], parts[4].toIntOrNull() ?: 0, parts[5], parts[6])
}

/** Median sensor tilt within half a second of a video time, from the readings saved with the video. */
internal fun sensorTiltNear(videoPath: String, videoTimeMillis: Long, windowMillis: Long = 500L): Double? = runCatching {
    val file = tiltSamplesFile(videoPath)
    if (!file.exists()) return null
    val nearby = file.useLines { lines ->
        lines.filter { it.isNotBlank() && it[0].isDigit() }
            .mapNotNull { line ->
                val comma = line.indexOf(',')
                if (comma <= 0) return@mapNotNull null
                val time = line.substring(0, comma).toLongOrNull() ?: return@mapNotNull null
                val tilt = line.substring(comma + 1).toDoubleOrNull() ?: return@mapNotNull null
                if (kotlin.math.abs(time - videoTimeMillis) <= windowMillis) tilt else null
            }
            .toList()
    }
    summarizeTiltSamples(nearby, "", minimumSamples = 5)?.medianDegrees
}.getOrNull()

private const val FrameTiltWindowMillis = 250L
private const val MaxFrameTiltChangeDegrees = 15.0

/** All tilt readings saved with a video, in time order, for looking up the tilt at a frame. */
internal class TiltTimeline(private val timesMillis: LongArray, private val tilts: DoubleArray) {
    val wholeMedian: Double? = summarizeTiltSamples(tilts.toList(), "", minimumSamples = 5)?.medianDegrees

    /** Median reading within a quarter second of the time; null when too few readings are near. */
    fun tiltAt(videoTimeMillis: Long, windowMillis: Long = FrameTiltWindowMillis): Double? {
        val from = lowerBound(videoTimeMillis - windowMillis)
        val nearby = ArrayList<Double>()
        var i = from
        while (i < timesMillis.size && timesMillis[i] <= videoTimeMillis + windowMillis) {
            tilts[i].takeIf { it.isFinite() && it in 0.0..90.0 }?.let { nearby += it }
            i++
        }
        if (nearby.size < 3) return null
        nearby.sort()
        val mid = nearby.size / 2
        return if (nearby.size % 2 == 1) nearby[mid] else (nearby[mid - 1] + nearby[mid]) / 2.0
    }

    private fun lowerBound(time: Long): Int {
        var lo = 0
        var hi = timesMillis.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (timesMillis[mid] < time) lo = mid + 1 else hi = mid
        }
        return lo
    }

    companion object {
        fun load(videoPath: String): TiltTimeline? = runCatching {
            val file = tiltSamplesFile(videoPath)
            if (!file.exists()) return null
            val pairs = file.useLines { lines ->
                lines.filter { it.isNotBlank() && it[0].isDigit() }.mapNotNull { line ->
                    val comma = line.indexOf(',')
                    if (comma <= 0) return@mapNotNull null
                    val time = line.substring(0, comma).toLongOrNull() ?: return@mapNotNull null
                    val tilt = line.substring(comma + 1).toDoubleOrNull() ?: return@mapNotNull null
                    time to tilt
                }.toList()
            }.sortedBy { it.first }
            if (pairs.size < 5) return null
            TiltTimeline(LongArray(pairs.size) { pairs[it].first }, DoubleArray(pairs.size) { pairs[it].second })
        }.getOrNull()
    }
}

/**
 * Tilt for each frame: the video's setup tilt, moved by how much the phone sensor's reading at
 * that frame differs from the reading the setup tilt stands for. A sensor-measured or paper (with
 * sensor) tilt therefore follows the sensor directly; a typed tilt keeps its value as the average.
 * Frames without nearby readings, or with an implausible change (> 15 deg), use the setup tilt.
 * Returns null when the video has no saved readings or no valid setup tilt.
 */
internal fun frameTiltProvider(metadata: RowMetadata?, timeline: TiltTimeline?): ((Long) -> Double)? {
    val setupTilt = metadata?.tiltDegrees?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..90.0 } ?: return null
    val readings = timeline ?: return null
    val paper = metadata.paperReference()?.takeIf { metadata.usesPaperReference() }
    val anchor = when {
        paper != null && paper.tiltFromSensor -> readings.tiltAt(paper.frameTimeMillis, windowMillis = 500L) ?: setupTilt
        paper != null -> return null // tilt measured from the paper only: no sensor link to follow
        metadata.sensorTiltInfo() != null -> setupTilt // the setup tilt is the sensor's own value
        else -> readings.wholeMedian ?: return null
    }
    val offset = setupTilt - anchor
    return { videoTimeMillis ->
        readings.tiltAt(videoTimeMillis)?.plus(offset)
            ?.takeIf { it.isFinite() && it in 1.0..90.0 && kotlin.math.abs(it - setupTilt) <= MaxFrameTiltChangeDegrees }
            ?: setupTilt
    }
}
