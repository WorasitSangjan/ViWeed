package com.paperweed.weedscanner.ml

import android.content.Context
import com.paperweed.inference.InferenceBackend
import java.nio.ByteBuffer
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class WeedModel(
    context: Context,
    numThreads: Int? = null,
    useXnnpack: Boolean? = null,
    modelFile: File? = null,
    preferGpu: Boolean = true,
    gpuAssetPath: String? = null,
) : AutoCloseable {
    private val backend = InferenceBackend(context, numThreads, useXnnpack, modelFile, preferGpu, gpuAssetPath)

    val inputShape: IntArray
        get() = backend.inputShape

    val outputShape: IntArray
        get() = backend.outputShape

    val backendName: String get() = backend.backendName
    val fallbackReason: String get() = backend.fallbackReason

    val hasRawOneToOneOutput: Boolean
        get() = outputShape.contentEquals(intArrayOf(1, 18900, 6))

    fun run(input: ByteBuffer): Array<Array<FloatArray>> {
        return backend.run(input)
    }

    override fun close() {
        backend.close()
    }
}

data class ModelDetection(
    val classIndex: Int,
    val confidence: Float,
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
) {
    val left: Float
        get() = centerX - width / 2f

    val top: Float
        get() = centerY - height / 2f

    val right: Float
        get() = centerX + width / 2f

    val bottom: Float
        get() = centerY + height / 2f

    val area: Float
        get() = max(0f, width) * max(0f, height)

    companion object {
        fun fromCorners(
            classIndex: Int,
            confidence: Float,
            left: Float,
            top: Float,
            right: Float,
            bottom: Float,
        ): ModelDetection {
            return ModelDetection(
                classIndex = classIndex,
                confidence = confidence,
                centerX = (left + right) / 2f,
                centerY = (top + bottom) / 2f,
                width = max(0f, right - left),
                height = max(0f, bottom - top),
            )
        }
    }
}

fun ModelDetection.fromModelInputToSource(input: ModelInput): ModelDetection {
    return ModelDetection.fromCorners(
        classIndex = classIndex,
        confidence = confidence,
        left = ((left - input.padX) / input.scale).coerceIn(0f, input.sourceWidth.toFloat()),
        top = ((top - input.padY) / input.scale).coerceIn(0f, input.sourceHeight.toFloat()),
        right = ((right - input.padX) / input.scale).coerceIn(0f, input.sourceWidth.toFloat()),
        bottom = ((bottom - input.padY) / input.scale).coerceIn(0f, input.sourceHeight.toFloat()),
    )
}

fun Array<Array<FloatArray>>.toDetections(
    confidenceThreshold: Float,
    rawOneToOne: Boolean = false,
): List<ModelDetection> {
    val rows = firstOrNull() ?: return emptyList()
    if (rows.isEmpty()) return emptyList()
    val rawDetections = if (rawOneToOne) {
        rows.toRawOneToOneDetections(confidenceThreshold)
    } else if (rows.size <= 16 && rows.first().size > rows.size) {
        rows.toChannelFirstDetections(confidenceThreshold)
    } else {
        rows.toRowDetections(confidenceThreshold)
    }
    return rawDetections.nonMaxSuppression()
}

private fun Array<FloatArray>.toRawOneToOneDetections(threshold: Float): List<ModelDetection> {
    // Match the original head's two-stage top-k: anchors first, then class scores.
    return asSequence().filter { row ->
        row.size == 6 && row.all { it.isFinite() } && max(row[4], row[5]) >= threshold
    }.sortedByDescending { max(it[4], it[5]) }.take(300).flatMap { row ->
        (0..1).asSequence().filter { row[4 + it] >= threshold }.map { classIndex ->
            ModelDetection.fromCorners(classIndex, row[4 + classIndex], row[0], row[1], row[2], row[3])
        }
    }.sortedByDescending { it.confidence }.take(300).toList()
}

private fun Array<FloatArray>.toRowDetections(confidenceThreshold: Float): List<ModelDetection> {
    return mapNotNull { row ->
        if (row.size < 6) return@mapNotNull null
        val classScores = row.drop(5)
        val classIndex = if (row.size == 6) {
            row[5].roundToInt()
        } else {
            classScores.indices.maxByOrNull { classScores[it] } ?: return@mapNotNull null
        }
        val confidence = if (row.size == 6) row[4] else row[4] * classScores[classIndex]
        if (confidence < confidenceThreshold) return@mapNotNull null
        if (row.size == 6) {
            ModelDetection.fromCorners(
                classIndex = classIndex.coerceAtLeast(0),
                confidence = confidence,
                left = row[0],
                top = row[1],
                right = row[2],
                bottom = row[3],
            )
        } else {
            ModelDetection(
                classIndex = classIndex.coerceAtLeast(0),
                confidence = confidence,
                centerX = row[0],
                centerY = row[1],
                width = row[2],
                height = row[3],
            )
        }
    }
}

private fun Array<FloatArray>.toChannelFirstDetections(confidenceThreshold: Float): List<ModelDetection> {
    val channelCount = size
    val detectionCount = firstOrNull()?.size ?: return emptyList()
    if (channelCount < 6) return emptyList()
    return (0 until detectionCount).mapNotNull { index ->
        val classIndex = (4 until channelCount).maxByOrNull { classChannel ->
            this[classChannel][index]
        } ?: return@mapNotNull null
        val confidence = this[classIndex][index]
        if (confidence < confidenceThreshold) return@mapNotNull null
        ModelDetection(
            classIndex = classIndex - 4,
            confidence = confidence,
            centerX = this[0][index],
            centerY = this[1][index],
            width = this[2][index],
            height = this[3][index],
        )
    }
}

internal fun List<ModelDetection>.nonMaxSuppression(iouThreshold: Float = 0.45f): List<ModelDetection> {
    val selected = mutableListOf<ModelDetection>()
    val candidates = sortedByDescending { it.confidence }.toMutableList()
    while (candidates.isNotEmpty() && selected.size < 300) {
        val best = candidates.removeAt(0)
        selected += best
        candidates.removeAll { candidate ->
            val intersection = best.intersectionArea(candidate)
            val smallerBoxCoverage = intersection /
                min(best.area, candidate.area).coerceAtLeast(1f)
            best.iou(candidate) > iouThreshold || smallerBoxCoverage > 0.75f
        }
    }
    return selected
}

private fun ModelDetection.iou(other: ModelDetection): Float {
    val intersection = intersectionArea(other)
    val union = area + other.area - intersection
    return if (union <= 0f) 0f else intersection / union
}

private fun ModelDetection.intersectionArea(other: ModelDetection): Float {
    val left = max(left, other.left)
    val top = max(top, other.top)
    val right = min(right, other.right)
    val bottom = min(bottom, other.bottom)
    return max(0f, right - left) * max(0f, bottom - top)
}

