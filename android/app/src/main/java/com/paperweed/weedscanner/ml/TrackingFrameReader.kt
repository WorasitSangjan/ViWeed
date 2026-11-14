package com.paperweed.weedscanner.ml

import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.os.SystemClock
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** Decodes forward once, sharing the nearest output buffer between detection and motion samples. */
internal class TrackingFrameReader(videoPath: String, private val rotation: Int) : AutoCloseable {
    private val extractor = MediaExtractor()
    private var codec: MediaCodec? = null
    private var inputEnded = false
    private var outputEnded = false
    private var heldIndex = -1
    private var heldTimeUs = 0L
    private var lastRequestedUs = -1L
    private val info = MediaCodec.BufferInfo()
    private var sourceFormat: MediaFormat? = null
    private val colorConverter = lazy { VideoColorConverter() }

    init {
        try {
            extractor.setDataSource(videoPath)
            val track = (0 until extractor.trackCount).first {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true
            }
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            sourceFormat = format
            format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            format.setInteger(MediaFormat.KEY_ROTATION, 0)
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!).also {
                it.configure(format, null, null, 0)
                it.start()
            }
        } catch (error: Throwable) {
            try { close() } catch (closeError: Throwable) { error.addSuppressed(closeError) }
            throw error
        }
    }

    fun frameAt(timeUs: Long): Mat? = readAt(timeUs) { image, _ -> image.smallGrayFrame(rotation) }

    fun detectionFrameAt(timeUs: Long): DecodedVideoFrame? = readAt(timeUs) { image, actualTimeUs ->
        val format = checkNotNull(codec).outputFormat
        fun setting(key: String): Int? = when {
            format.containsKey(key) -> format.getInteger(key)
            sourceFormat?.containsKey(key) == true -> sourceFormat!!.getInteger(key)
            else -> null
        }
        check(image.format == ImageFormat.YUV_420_888) { "Unsupported detection decoder pixel format" }
        val standard = setting(MediaFormat.KEY_COLOR_STANDARD)
        val matrix = when (standard) {
            MediaFormat.COLOR_STANDARD_BT709 -> YuvMatrix.Bt709
            MediaFormat.COLOR_STANDARD_BT601_PAL, MediaFormat.COLOR_STANDARD_BT601_NTSC -> YuvMatrix.Bt601
            else -> error("Unknown or HDR video colour standard: $standard")
        }
        val transfer = setting(MediaFormat.KEY_COLOR_TRANSFER)
        check(transfer == null || transfer == MediaFormat.COLOR_TRANSFER_SDR_VIDEO) { "HDR video requires tone mapping" }
        val range = setting(MediaFormat.KEY_COLOR_RANGE)
        check(range == MediaFormat.COLOR_RANGE_FULL || range == MediaFormat.COLOR_RANGE_LIMITED) {
            "Unknown video colour range: $range"
        }
        val unrotated = colorConverter.value.bitmap(image, YuvColorTransform(matrix, range == MediaFormat.COLOR_RANGE_FULL))
        val bitmap = try {
            val degrees = (rotation % 360 + 360) % 360
            if (degrees == 0) unrotated else Bitmap.createBitmap(
                unrotated, 0, 0, unrotated.width, unrotated.height,
                Matrix().apply { postRotate(degrees.toFloat()) }, false,
            )
        } catch (error: Throwable) {
            unrotated.recycle()
            throw error
        }
        if (bitmap !== unrotated) unrotated.recycle()
        try {
            DecodedVideoFrame(bitmap, image.smallGrayFrame(rotation), actualTimeUs)
        } catch (error: Throwable) {
            bitmap.recycle()
            throw error
        }
    }

    internal fun <T> readAt(timeUs: Long, transform: (Image, Long) -> T): T? {
        require(timeUs >= lastRequestedUs) { "Tracking timestamps must be ordered" }
        if (lastRequestedUs < 0L) extractor.seekTo(timeUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        lastRequestedUs = timeUs
        val decoder = checkNotNull(codec)
        var beforeIndex = -1
        var beforeTimeUs = 0L
        val deadline = SystemClock.elapsedRealtime() + 15_000L
        try {
            while (true) {
                if (heldIndex >= 0) {
                    if (heldTimeUs >= timeUs || outputEnded) {
                        val selected = if (beforeIndex >= 0 &&
                            abs(timeUs - beforeTimeUs) <= abs(heldTimeUs - timeUs)
                        ) beforeIndex else heldIndex
                        return readImage(decoder, selected,
                            if (selected == beforeIndex) beforeTimeUs else heldTimeUs, transform)
                    }
                    if (beforeIndex >= 0) decoder.releaseOutputBuffer(beforeIndex, false)
                    beforeIndex = heldIndex
                    beforeTimeUs = heldTimeUs
                    heldIndex = -1
                }
                if (outputEnded) return if (beforeIndex >= 0) readImage(decoder, beforeIndex, beforeTimeUs, transform) else null
                check(SystemClock.elapsedRealtime() < deadline) { "Camera-motion decoder timed out" }
                feedInput(decoder)
                val index = decoder.dequeueOutputBuffer(info, 10_000L)
                if (index < 0) continue
                outputEnded = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                if (info.size == 0) {
                    decoder.releaseOutputBuffer(index, false)
                    continue
                }
                heldIndex = index
                heldTimeUs = info.presentationTimeUs
            }
        } finally {
            if (beforeIndex >= 0) decoder.releaseOutputBuffer(beforeIndex, false)
        }
    }

    private fun feedInput(decoder: MediaCodec) {
        if (inputEnded) return
        val index = decoder.dequeueInputBuffer(0L)
        if (index < 0) return
        val buffer = checkNotNull(decoder.getInputBuffer(index))
        buffer.clear()
        val size = extractor.readSampleData(buffer, 0)
        if (size < 0) {
            decoder.queueInputBuffer(index, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            inputEnded = true
        } else {
            decoder.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
            extractor.advance()
        }
    }

    private fun <T> readImage(decoder: MediaCodec, index: Int, timeUs: Long, transform: (Image, Long) -> T): T {
        val image = checkNotNull(decoder.getOutputImage(index)) { "Camera-motion decoder has no readable image" }
        try {
            return transform(image, timeUs)
        } finally {
            image.close()
        }
    }

    override fun close() {
        val decoder = codec
        codec = null
        try {
            if (decoder != null) {
                try {
                    if (heldIndex >= 0) decoder.releaseOutputBuffer(heldIndex, false)
                    decoder.stop()
                } finally {
                    heldIndex = -1
                    decoder.release()
                }
            }
        } finally {
            try {
                if (colorConverter.isInitialized()) colorConverter.value.close()
            } finally { extractor.release() }
        }
    }
}

internal data class DecodedVideoFrame(val bitmap: Bitmap, val gray: Mat, val presentationTimeUs: Long)

private fun Image.smallGrayFrame(rotation: Int): Mat {
    val crop = cropRect
    val scale = 480f / max(crop.width(), crop.height())
    val width = (crop.width() * scale).roundToInt().coerceAtLeast(1)
    val height = (crop.height() * scale).roundToInt().coerceAtLeast(1)
    val plane = planes[0]
    val buffer = plane.buffer.duplicate()
    val base = buffer.position()
    val pixels = ByteArray(width * height)
    for (y in 0 until height) {
        val sourceY = crop.top + ((y + 0.5) * crop.height() / height).toInt().coerceAtMost(crop.height() - 1)
        val row = base + sourceY * plane.rowStride
        for (x in 0 until width) {
            val sourceX = crop.left + ((x + 0.5) * crop.width() / width).toInt().coerceAtMost(crop.width() - 1)
            pixels[y * width + x] = buffer.get(row + sourceX * plane.pixelStride)
        }
    }
    val gray = Mat(height, width, CvType.CV_8UC1)
    try {
        gray.put(0, 0, pixels)
        val rotateCode = when ((rotation % 360 + 360) % 360) {
            90 -> Core.ROTATE_90_CLOCKWISE
            180 -> Core.ROTATE_180
            270 -> Core.ROTATE_90_COUNTERCLOCKWISE
            else -> return gray
        }
        Core.rotate(gray, gray, rotateCode)
        return gray
    } catch (error: Throwable) {
        gray.release()
        throw error
    }
}
