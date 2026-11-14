package com.paperweed.weedscanner.ml

import kotlin.math.abs
import kotlin.math.hypot

internal data class MotionPoint(val x: Float, val y: Float, val nextX: Float, val nextY: Float)

internal data class MotionPrediction(
    val detection: ModelDetection,
    val uncertainty: Float,
)

// Coordinates are normalized so small tracking frames and full-resolution detections agree.
internal data class FrameMotion(
    val xx: Float,
    val xy: Float,
    val tx: Float,
    val yx: Float,
    val yy: Float,
    val ty: Float,
    val points: List<MotionPoint> = emptyList(),
    val uncertainty: Float = 0.005f,
    val globalReliable: Boolean = true,
) {
    fun predict(box: ModelDetection, frameWidth: Int, frameHeight: Int): MotionPrediction? {
        if (frameWidth <= 0 || frameHeight <= 0) return null
        val x = box.centerX / frameWidth
        val y = box.centerY / frameHeight
        val width = box.width / frameWidth
        val height = box.height / frameHeight
        val local = points.filter {
            abs(it.x - x) <= width * 0.65f && abs(it.y - y) <= height * 0.65f
        }
        if (local.size >= 3) {
            val dx = local.map { it.nextX - it.x }.median()
            val dy = local.map { it.nextY - it.y }.median()
            val consistent = local.filter {
                hypot((it.nextX - it.x - dx).toDouble(), (it.nextY - it.y - dy).toDouble()) <= 0.025
            }
            if (consistent.size >= 3 && consistent.size * 2 >= local.size) {
                val localDx = consistent.map { it.nextX - it.x }.median()
                val localDy = consistent.map { it.nextY - it.y }.median()
                val residual = consistent.map {
                    hypot(it.nextX - it.x - localDx, it.nextY - it.y - localDy)
                }.median().coerceAtLeast(0.001f)
                return MotionPrediction(
                    box.copy(centerX = (x + localDx) * frameWidth, centerY = (y + localDy) * frameHeight),
                    uncertainty = residual,
                )
            }
        }
        if (!globalReliable) return null
        val corners = listOf(
            transform(x - width / 2f, y - height / 2f),
            transform(x + width / 2f, y - height / 2f),
            transform(x - width / 2f, y + height / 2f),
            transform(x + width / 2f, y + height / 2f),
        )
        val left = corners.minOf { it.first }
        val right = corners.maxOf { it.first }
        val top = corners.minOf { it.second }
        val bottom = corners.maxOf { it.second }
        return MotionPrediction(
            box.copy(
                centerX = (left + right) * frameWidth / 2f,
                centerY = (top + bottom) * frameHeight / 2f,
                width = (right - left) * frameWidth,
                height = (bottom - top) * frameHeight,
            ),
            uncertainty = uncertainty,
        )
    }

    private fun transform(x: Float, y: Float) = Pair(xx * x + xy * y + tx, yx * x + yy * y + ty)
}

internal fun List<Float>.median(): Float {
    val sorted = sorted()
    val middle = size / 2
    return if (size % 2 == 0) (sorted[middle - 1] + sorted[middle]) / 2f else sorted[middle]
}
