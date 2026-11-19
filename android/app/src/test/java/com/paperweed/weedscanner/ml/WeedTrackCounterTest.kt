package com.paperweed.weedscanner.ml

import com.paperweed.weedscanner.measure.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeedTrackCounterTest {
    @Test fun totalAreaEqualsBothClassAreasAfterRepeatedViewsAndClassRevisions() {
        for (fps in listOf(3, 5, 8)) {
            val tracker = WeedTrackCounter()
            for (frame in 1..8) {
                val changingClass = if (frame < 3) 0 else 1
                val counts = tracker.update(listOf(
                    detection(x = 250f, y = 500f, classIndex = changingClass, confidence = 0.9f),
                    detection(x = 750f, y = 500f, classIndex = 0, confidence = 0.9f)),
                    frame, 1000, 1000, sampleTimeMillis = (frame - 1) * 1000L / fps,
                    estimateSize = { box, _ -> WeedSizeEstimate(if (box.left < 500) 0.001 else 0.632) })
                assertEquals(2, counts.weedCount)
                assertEquals(counts.areaM2!!, counts.monocotAreaM2!! + counts.dicotAreaM2!!, 1e-12)
            }
        }
    }

    @Test
    fun brokenMotionAcrossMissedSampleCannotReuseIdAtAnyQualityInterval() {
        for (interval in listOf(200L, 333L, 500L)) {
            val tracker = WeedTrackCounter()
            val appearance = appearance(0.8f, 0.1f, 0.7f, 0.2f)
            tracker.update(listOf(detection(x = 500f, y = 560f)), 1, 1000, 1000, 0L,
                listOf(appearance))
            val first = tracker.lastFrameDetections.single().trackId
            tracker.advanceMotion(null, 1000, 1000)
            tracker.update(emptyList(), 2, 1000, 1000, interval)
            val counts = tracker.update(listOf(detection(x = 500f, y = 560f)), 3, 1000, 1000,
                interval * 2, listOf(appearance))
            assertNotEquals(first, tracker.lastFrameDetections.single().trackId)
            assertEquals(2, counts.weedCount)
        }
    }

    @Test
    fun provisionalMotionMatchesOnlyAStronglyOverlappingSameClassBox() {
        // Changed 2026-11-12 (user duplicate review of the 97-weed run): an unconfirmed bridge may
        // continue when a same-class box of similar size overlaps the bridged prediction strongly.
        fun bridged(): WeedTrackCounter = WeedTrackCounter().apply {
            update(listOf(detection(x = 200f, y = 560f)), 1, 1000, 1000, 0L)
            advanceMotion(translation(0.1f), 1000, 1000)
            advanceMotion(localDropout(), 1000, 1000)
            assertEquals(false, motionStates.single().connected)
        }
        // At the bridged position (400): same weed.
        bridged().let { tracker ->
            val id = tracker.lastFrameDetections.single().trackId
            val counts = tracker.update(listOf(detection(x = 400f, y = 560f)), 2, 1000, 1000, 200L)
            assertEquals(1, counts.weedCount)
            assertEquals(id, tracker.lastFrameDetections.single().trackId)
        }
        // Half a box away (IoU below 0.30): a new weed.
        bridged().let { tracker ->
            val counts = tracker.update(listOf(detection(x = 470f, y = 560f)), 2, 1000, 1000, 200L)
            assertEquals(2, counts.weedCount)
            assertEquals(true, tracker.lastFrameDetections.single().isNew)
        }
        // Other weed class at the same place: a new weed.
        bridged().let { tracker ->
            val counts = tracker.update(listOf(detection(classIndex = 1, x = 400f, y = 560f)), 2, 1000, 1000, 200L)
            assertEquals(2, counts.weedCount)
        }
        // Much larger box over the same place (size ratio below 0.35): a new weed.
        bridged().let { tracker ->
            val counts = tracker.update(listOf(detection(x = 400f, y = 560f, width = 260f, height = 260f)), 2, 1000, 1000, 200L)
            assertEquals(2, counts.weedCount)
        }
    }

    @Test
    fun weedLostOnTheNextFrameFollowsTheRecentGroundShift() {
        fun twoFrames(): WeedTrackCounter = WeedTrackCounter().apply {
            // Ground moves +250 px per frame; weed A is followed from frame 1 to 2, weed B appears in frame 2.
            update(listOf(detection(x = 100f, y = 300f)), 1, 1000, 1000, 0L)
            advanceMotion(translation(0.25f), 1000, 1000)
            update(listOf(detection(x = 350f, y = 300f), detection(x = 200f, y = 700f)), 2, 1000, 1000, 200L)
            assertEquals(2, lastFrameDetections.map { it.trackId }.distinct().size)
            // Motion fails for every track on the way to frame 3.
            advanceMotion(null, 1000, 1000)
        }
        twoFrames().let { tracker ->
            val idB = tracker.lastFrameDetections.single { it.detection.centerY == 700f }.trackId
            val counts = tracker.update(listOf(detection(x = 455f, y = 705f)), 3, 1000, 1000, 400L)
            assertEquals(idB, tracker.lastFrameDetections.single().trackId)
            assertEquals(2, counts.weedCount)
        }
        // A box that only touches the shifted position (overlap below 30%) is a different weed.
        twoFrames().let { tracker ->
            assertEquals(3, tracker.update(listOf(detection(x = 560f, y = 700f)), 3, 1000, 1000, 400L).weedCount)
        }
    }

    @Test
    fun twoBriefLocalDropoutsCanBeConfirmedWithoutRecounting() {
        val tracker = WeedTrackCounter()
        tracker.update(listOf(detection(x = 200f, y = 560f)), 1, 1000, 1000, 0L)
        val id = tracker.lastFrameDetections.single().trackId
        tracker.advanceMotion(translation(0.1f), 1000, 1000)
        repeat(2) { tracker.advanceMotion(localDropout(), 1000, 1000) }
        assertEquals(false, tracker.motionStates.single().connected)
        tracker.advanceMotion(translation(0.1f), 1000, 1000)
        assertEquals(true, tracker.motionStates.single().connected)
        val counts = tracker.update(listOf(detection(x = 600f, y = 560f)), 2, 1000, 1000, 333L)
        assertEquals(id, tracker.lastFrameDetections.single().trackId)
        assertEquals(1, counts.weedCount)
    }

    @Test
    fun longerDropoutCannotBeRestoredByLaterGoodMotion() {
        val tracker = WeedTrackCounter()
        tracker.update(listOf(detection(x = 200f, y = 560f)), 1, 1000, 1000, 0L)
        val id = tracker.lastFrameDetections.single().trackId
        tracker.advanceMotion(translation(0.1f), 1000, 1000)
        repeat(3) { tracker.advanceMotion(localDropout(), 1000, 1000) }
        tracker.advanceMotion(translation(0.1f), 1000, 1000)
        val counts = tracker.update(listOf(detection(x = 600f, y = 560f)), 2, 1000, 1000, 500L)
        assertNotEquals(id, tracker.lastFrameDetections.single().trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun conflictingFreshMotionCannotValidateProvisionalBridge() {
        val tracker = WeedTrackCounter()
        tracker.update(listOf(detection(x = 200f, y = 560f)), 1, 1000, 1000, 0L)
        tracker.advanceMotion(translation(0.1f), 1000, 1000)
        tracker.advanceMotion(localDropout(), 1000, 1000)
        tracker.advanceMotion(translation(-0.1f), 1000, 1000)
        assertEquals(false, tracker.motionStates.single().connected)
        assertEquals(2, tracker.update(listOf(detection(x = 300f, y = 560f)), 2, 1000, 1000, 333L).weedCount)
    }

    private fun localDropout() = FrameMotion(1f, 0f, 0f, 0f, 1f, 0f,
        points = listOf(MotionPoint(0.85f, 0.1f, 0.9f, 0.1f),
            MotionPoint(0.88f, 0.1f, 0.93f, 0.1f), MotionPoint(0.9f, 0.1f, 0.95f, 0.1f)),
        globalReliable = false)

    @Test
    fun classFlipKeepsOneTrackAndUsesConfidenceVote() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(classIndex = 0, confidence = 0.9f, y = 450f)), 1, 1000, 1000)
        val atLine = tracker.update(
            listOf(detection(classIndex = 1, confidence = 0.4f, y = 570f)),
            2,
            1000,
            1000,
        )
        val afterLine = tracker.update(
            listOf(detection(classIndex = 0, confidence = 0.8f, y = 700f)),
            3,
            1000,
            1000,
        )

        assertEquals(1, atLine.weedCount)
        assertEquals(1, afterLine.weedCount)
        assertEquals(1, afterLine.dicotCount)
        assertEquals(0, afterLine.monocotCount)
    }

    @Test
    fun weedJumpingAcrossBandStillCounts() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(y = 430f)), 1, 1000, 1000)
        val result = tracker.update(listOf(detection(y = 590f)), 2, 1000, 1000)

        assertEquals(1, result.weedCount)
    }

    @Test
    fun weedCountsOnceFromFirstDetection() {
        val tracker = WeedTrackCounter()

        val first = tracker.update(listOf(detection(y = 560f)), 1, 1000, 1000)
        val second = tracker.update(listOf(detection(y = 575f)), 2, 1000, 1000)
        val third = tracker.update(listOf(detection(y = 590f)), 3, 1000, 1000)

        assertEquals(1, first.weedCount)
        assertEquals(1, second.weedCount)
        assertEquals(1, third.weedCount)
    }

    @Test
    fun repeatedDetectionKeepsItsIdAndOnlyFirstFrameIsNew() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(y = 560f)), 1, 1000, 1000)
        val first = tracker.lastFrameDetections.single()
        tracker.update(listOf(detection(y = 590f)), 2, 1000, 1000)
        val repeated = tracker.lastFrameDetections.single()

        assertEquals(true, first.isNew)
        assertEquals(false, repeated.isNew)
        assertEquals(first.trackId, repeated.trackId)
    }

    @Test
    fun separateDetectionGetsNewIdAndIncreasesCount() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(x = 200f, y = 560f)), 1, 1000, 1000)
        val first = tracker.lastFrameDetections.single()
        val counts = tracker.update(listOf(detection(x = 800f, y = 560f)), 2, 1000, 1000)
        val second = tracker.lastFrameDetections.single()

        assertEquals(true, second.isNew)
        assertEquals(false, first.trackId == second.trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun sameWeedKeepsIdDuringFastHorizontalCameraMotion() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(x = 850f, y = 560f)), 1, 1000, 1000, sampleTimeMillis = 0L)
        tracker.update(listOf(detection(x = 680f, y = 555f)), 2, 1000, 1000, sampleTimeMillis = 500L)
        val established = tracker.lastFrameDetections.single()
        val counts = tracker.update(
            listOf(detection(x = 505f, y = 565f)), 3, 1000, 1000, sampleTimeMillis = 1_000L,
        )
        val continued = tracker.lastFrameDetections.single()

        assertEquals(established.trackId, continued.trackId)
        assertEquals(false, continued.isNew)
        assertEquals(1, counts.weedCount)
    }

    @Test
    fun measuredMotionKeepsTrackDuringVeryFastCameraMotion() {
        val tracker = WeedTrackCounter()
        val appearance = appearance(0.8f, 0.1f, 0.7f, 0.2f)

        tracker.update(
            listOf(detection(x = 100f, y = 560f)), 1, 1000, 1000,
            sampleTimeMillis = 0L,
            appearances = listOf(appearance),
        )
        val original = tracker.lastFrameDetections.single()
        tracker.advanceMotion(translation(0.35f), 1000, 1000)
        tracker.update(
            listOf(detection(x = 450f, y = 560f)), 2, 1000, 1000,
            sampleTimeMillis = 330L,
            appearances = listOf(appearance(0.78f, 0.12f, 0.68f, 0.22f)),
        )
        val bootstrapped = tracker.lastFrameDetections.single()
        tracker.advanceMotion(translation(0.35f), 1000, 1000)
        val counts = tracker.update(
            listOf(detection(x = 800f, y = 560f)), 3, 1000, 1000,
            sampleTimeMillis = 660L,
            appearances = listOf(appearance(0.76f, 0.14f, 0.66f, 0.24f)),
        )
        val continued = tracker.lastFrameDetections.single()

        assertEquals(false, bootstrapped.isNew)
        assertEquals(original.trackId, bootstrapped.trackId)
        assertEquals(original.trackId, continued.trackId)
        assertEquals(1, counts.weedCount)
    }

    @Test
    fun motionSupportedPartialBoxCanExpandWithoutRecounting() {
        val tracker = WeedTrackCounter()
        tracker.update(listOf(detection(x = 211.71547f, y = 683.52203f,
            width = 419.10495f, height = 319.2467f)), 45, 1080, 1920, sampleTimeMillis = 14_647L)
        val original = tracker.lastFrameDetections.single().trackId
        tracker.advanceMotion(FrameMotion(1f, 0f, 393.2165f / 1080, 0f, 1f, 21.26687f / 1920), 1080, 1920)
        val counts = tracker.update(listOf(detection(x = 317.45862f, y = 629.3795f,
            width = 631.9641f, height = 710.06006f)), 46, 1080, 1920, sampleTimeMillis = 14_980L)
        assertEquals(original, tracker.lastFrameDetections.single().trackId)
        assertEquals(1, counts.weedCount)
    }

    @Test
    fun changedBoxUsesSupportedTrackInsteadOfNearbyTrack() {
        val tracker = WeedTrackCounter()
        tracker.update(listOf(
            detection(x = 1049.2072f, y = 542.47687f, width = 176.61499f, height = 272.67517f),
            detection(x = 819.67474f, y = 574.42816f, width = 63.696533f, height = 104.31714f),
        ), 41, 1080, 1920, sampleTimeMillis = 13_315L)
        val supported = tracker.lastFrameDetections[1].trackId
        tracker.advanceMotion(translation(0f), 1080, 1920)
        val counts = tracker.update(listOf(detection(x = 917.56067f, y = 583.34216f,
            width = 216.28833f, height = 191.34253f)), 42, 1080, 1920, sampleTimeMillis = 13_648L)
        assertEquals(supported, tracker.lastFrameDetections.single().trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun largerNearbyBoxWithWeakOverlapCannotClaimTrack() {
        val tracker = WeedTrackCounter()
        tracker.update(listOf(detection(x = 200f, y = 500f)), 1, 1000, 1000, sampleTimeMillis = 0L)
        tracker.advanceMotion(translation(0f), 1000, 1000)
        val counts = tracker.update(listOf(detection(x = 385f, y = 500f,
            width = 300f, height = 200f)), 2, 1000, 1000, sampleTimeMillis = 330L)
        assertEquals(true, tracker.lastFrameDetections.single().isNew)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun similarNearbyWeedCannotClaimMotionPredictedTrack() {
        val tracker = WeedTrackCounter()
        val appearance = appearance(0.8f, 0.1f, 0.7f, 0.2f)
        tracker.update(
            listOf(detection(x = 100f, y = 560f)), 1, 1000, 1000,
            sampleTimeMillis = 0L, appearances = listOf(appearance),
        )
        val original = tracker.lastFrameDetections.single()
        tracker.advanceMotion(translation(0.1f), 1000, 1000)
        val counts = tracker.update(
            listOf(detection(x = 450f, y = 560f)), 2, 1000, 1000,
            sampleTimeMillis = 330L, appearances = listOf(appearance),
        )

        assertEquals(true, tracker.lastFrameDetections.single().isNew)
        assertEquals(false, original.trackId == tracker.lastFrameDetections.single().trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun continuousFeatureMotionBridgesMissedDetections() {
        val tracker = WeedTrackCounter()
        tracker.update(listOf(detection(x = 100f, y = 560f)), 1, 1000, 1000, sampleTimeMillis = 0L)
        val original = tracker.lastFrameDetections.single()
        for (frame in 2..4) {
            tracker.advanceMotion(translation(0.1f), 1000, 1000)
            tracker.update(emptyList(), frame, 1000, 1000, sampleTimeMillis = (frame - 1) * 200L)
        }
        tracker.advanceMotion(translation(0.1f), 1000, 1000)
        val counts = tracker.update(
            listOf(detection(x = 500f, y = 560f)), 5, 1000, 1000, sampleTimeMillis = 800L,
        )

        assertEquals(original.trackId, tracker.lastFrameDetections.single().trackId)
        assertEquals(1, counts.weedCount)
    }

    @Test
    fun failedMotionChainCannotReconnectUnconfirmedTrackAcrossGap() {
        val tracker = WeedTrackCounter()
        val appearance = appearance(0.8f, 0.1f, 0.7f, 0.2f)
        tracker.update(
            listOf(detection(x = 100f, y = 560f)), 1, 1000, 1000, sampleTimeMillis = 0L,
            appearances = listOf(appearance),
        )
        val original = tracker.lastFrameDetections.single()
        tracker.advanceMotion(null, 1000, 1000)
        tracker.advanceMotion(translation(0.1f), 1000, 1000)
        val counts = tracker.update(
            listOf(detection(x = 100f, y = 560f)), 5, 1000, 1000, sampleTimeMillis = 800L,
            appearances = listOf(appearance),
        )

        assertEquals(false, original.trackId == tracker.lastFrameDetections.single().trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun exitedWeedCannotDonateIdWhenCameraReverses() {
        val tracker = WeedTrackCounter()
        tracker.update(listOf(detection(x = 100f, y = 560f)), 1, 1000, 1000, sampleTimeMillis = 0L)
        val original = tracker.lastFrameDetections.single()
        tracker.advanceMotion(translation(-0.3f), 1000, 1000)
        tracker.advanceMotion(translation(0.3f), 1000, 1000)
        val counts = tracker.update(
            listOf(detection(x = 100f, y = 560f)), 2, 1000, 1000, sampleTimeMillis = 330L,
        )

        assertEquals(false, original.trackId == tracker.lastFrameDetections.single().trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun distantDetectionWithoutAppearanceDoesNotBootstrapOldTrack() {
        val tracker = WeedTrackCounter()

        tracker.update(
            listOf(detection(x = 100f, y = 560f)), 1, 1000, 1000,
            sampleTimeMillis = 0L,
        )
        val original = tracker.lastFrameDetections.single()
        val counts = tracker.update(
            listOf(detection(x = 450f, y = 560f)), 2, 1000, 1000,
            sampleTimeMillis = 330L,
        )
        val distant = tracker.lastFrameDetections.single()

        assertEquals(true, distant.isNew)
        assertEquals(false, original.trackId == distant.trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun establishedTrackDoesNotHopToAdjacentWeed() {
        val tracker = WeedTrackCounter()

        tracker.update(
            listOf(detection(x = 500f, y = 560f)), 1, 1000, 1000, sampleTimeMillis = 0L,
        )
        tracker.update(
            listOf(detection(x = 510f, y = 560f)), 2, 1000, 1000, sampleTimeMillis = 330L,
        )
        val first = tracker.lastFrameDetections.single()
        val counts = tracker.update(
            listOf(detection(x = 690f, y = 560f)), 3, 1000, 1000, sampleTimeMillis = 660L,
        )
        val adjacent = tracker.lastFrameDetections.single()

        assertEquals(true, adjacent.isNew)
        assertEquals(false, first.trackId == adjacent.trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun trackCannotGraduallyChangeIntoVeryDifferentBoxShape() {
        val tracker = WeedTrackCounter()

        tracker.update(
            listOf(detection(x = 500f, y = 560f, width = 80f, height = 80f)),
            1,
            1000,
            1000,
            sampleTimeMillis = 0L,
        )
        tracker.update(
            listOf(detection(x = 510f, y = 560f, width = 100f, height = 80f)),
            2,
            1000,
            1000,
            sampleTimeMillis = 330L,
        )
        val first = tracker.lastFrameDetections.single()
        val counts = tracker.update(
            listOf(detection(x = 520f, y = 560f, width = 420f, height = 60f)),
            3,
            1000,
            1000,
            sampleTimeMillis = 660L,
        )
        val differentShape = tracker.lastFrameDetections.single()

        assertEquals(true, differentShape.isNew)
        assertEquals(false, first.trackId == differentShape.trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun matchingAppearanceKeepsIdWhenBoxShapeChangesOnConsecutiveFrame() {
        val tracker = WeedTrackCounter()
        val appearance = appearance(0.8f, 0.1f, 0.7f, 0.2f)

        tracker.update(
            listOf(detection(x = 500f, y = 560f, width = 80f, height = 80f)),
            1,
            1000,
            1000,
            sampleTimeMillis = 0L,
            appearances = listOf(appearance),
        )
        tracker.update(
            listOf(detection(x = 510f, y = 560f, width = 100f, height = 80f)),
            2,
            1000,
            1000,
            sampleTimeMillis = 330L,
            appearances = listOf(appearance),
        )
        val original = tracker.lastFrameDetections.single()
        val counts = tracker.update(
            listOf(detection(x = 520f, y = 560f, width = 420f, height = 60f)),
            3,
            1000,
            1000,
            sampleTimeMillis = 660L,
            appearances = listOf(appearance(0.78f, 0.12f, 0.68f, 0.22f)),
        )
        val resized = tracker.lastFrameDetections.single()

        assertEquals(false, resized.isNew)
        assertEquals(original.trackId, resized.trackId)
        assertEquals(1, counts.weedCount)
    }

    @Test
    fun distantVerticalWeedDoesNotInheritExistingId() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(x = 500f, y = 250f)), 1, 1000, 1000, sampleTimeMillis = 0L)
        val first = tracker.lastFrameDetections.single()
        val counts = tracker.update(
            listOf(detection(x = 500f, y = 550f)), 2, 1000, 1000, sampleTimeMillis = 500L,
        )
        val second = tracker.lastFrameDetections.single()

        assertEquals(false, first.trackId == second.trackId)
        assertEquals(true, second.isNew)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun staleTrackCannotClaimLaterWeed() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(x = 500f, y = 500f)), 1, 1000, 1000, sampleTimeMillis = 0L)
        val first = tracker.lastFrameDetections.single()
        tracker.update(emptyList(), 2, 1000, 1000, sampleTimeMillis = 1_000L)
        val counts = tracker.update(
            listOf(detection(x = 500f, y = 500f)), 8, 1000, 1000, sampleTimeMillis = 3_000L,
        )
        val later = tracker.lastFrameDetections.single()

        assertEquals(false, first.trackId == later.trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun nearbyWeedsAreAssignedOneToOne() {
        val tracker = WeedTrackCounter()

        tracker.update(
            listOf(detection(x = 350f, y = 450f), detection(x = 650f, y = 450f)),
            1,
            1000,
            1000,
        )
        val result = tracker.update(
            listOf(detection(x = 360f, y = 590f), detection(x = 640f, y = 590f)),
            2,
            1000,
            1000,
        )

        assertEquals(2, result.weedCount)
    }

    @Test
    fun sizeIsAddedOnlyOnceWhenTrackStaysInCountingZone() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(y = 550f)), 1, 1000, 1000)
        val beforeLine = tracker.update(listOf(detection(y = 570f)), 2, 1000, 1000)
        val counted = tracker.update(
            listOf(detection(y = 590f)), 3, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate(0.02, 2_000L) },
        )
        tracker.recordHeight(tracker.lastFrameDetections.single().trackId, measuredHeight(16.0), 100f)
        val later = tracker.update(listOf(detection(y = 610f)), 4, 1000, 1000)

        assertEquals(1, beforeLine.weedCount)
        assertEquals(1, counted.weedCount)
        assertEquals(1, later.weedCount)
        assertEquals(0.02, later.areaM2!!, 0.000001)
        assertEquals(3_200L, later.volumeCm3) // 0.02 m2 x 16 cm measured height, added once
    }

    private fun measuredHeight(medianCm: Double) = MotionHeight.Result.Measured(topCm = medianCm + 4, medianCm = medianCm, pairs = 3)

    @Test
    fun validGreenAreaOutsideOldImageBandIsIncludedOncePerTrack() {
        val tracker = WeedTrackCounter()
        for (frame in 1..3) {
            val counts = tracker.update(listOf(detection(x = 500f, y = 200f)), frame, 1000, 1000,
                estimateSize = { _, _ -> WeedSizeEstimate(0.025, 0L) })
            assertEquals(1, counts.weedCount)
            assertEquals(0.025, counts.areaM2!!, 0.000001)
        }
    }

    @Test
    fun failureReasonClearsWhenSameWeedGetsValidArea() {
        val tracker = WeedTrackCounter()
        val unavailable = tracker.update(listOf(detection(y = 500f)), 1, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate(areaUnavailableCause = com.paperweed.weedscanner.measure.AreaUnavailableCause.NearHorizon) })
        assertEquals(setOf(com.paperweed.weedscanner.measure.AreaUnavailableCause.NearHorizon), unavailable.areaUnavailableCauses)
        val measured = tracker.update(listOf(detection(y = 505f)), 2, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate(0.02) })
        assertEquals(0.02, measured.areaM2!!, 0.000001)
        assertTrue(measured.areaUnavailableCauses.isEmpty())
    }

    @Test
    fun retiredUnmeasuredWeedStillExplainsIncompleteAreaTotal() {
        val tracker = WeedTrackCounter()
        tracker.update(listOf(detection(y = 500f)), 1, 1000, 1000, sampleTimeMillis = 0L,
            estimateSize = { _, _ -> WeedSizeEstimate(areaUnavailableCause = com.paperweed.weedscanner.measure.AreaUnavailableCause.NearHorizon) })
        val later = tracker.update(listOf(detection(y = 700f)), 2, 1000, 1000, sampleTimeMillis = 5_000L,
            estimateSize = { _, _ -> WeedSizeEstimate(0.02) })
        assertNull(later.areaM2)
        assertEquals(setOf(com.paperweed.weedscanner.measure.AreaUnavailableCause.NearHorizon), later.areaUnavailableCauses)
    }

    @Test
    fun unmeasurableWeedDoesNotProducePartialAreaTotal() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(y = 450f)), 1, 1000, 1000)
        val result = tracker.update(
            listOf(detection(y = 600f)), 2, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate() },
        )

        assertEquals(1, result.weedCount)
        assertNull(result.areaM2)
        assertNull(result.volumeCm3)
    }

    @Test
    fun countedWeedUsesMedianAreaFromItsTrack() {
        val tracker = WeedTrackCounter()

        tracker.update(
            listOf(detection(y = 500f)), 1, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate(0.01, 0L) },
        )
        tracker.update(
            listOf(detection(y = 560f)), 2, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate(0.20, 0L) },
        )
        val counted = tracker.update(
            listOf(detection(y = 600f)), 3, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate(0.03, 0L) },
        )

        assertEquals(1, counted.weedCount)
        assertEquals(0.03, counted.areaM2!!, 0.000001)
    }

    @Test
    fun laterTrackSampleRefinesAreaWithoutIncreasingCount() {
        val tracker = WeedTrackCounter()

        tracker.update(
            listOf(detection(y = 540f)), 1, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate(0.01, 0L) },
        )
        val counted = tracker.update(
            listOf(detection(y = 600f)), 2, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate(0.03, 0L) },
        )
        val refined = tracker.update(
            listOf(detection(y = 640f)), 3, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate(0.05, 0L) },
        )

        assertEquals(0.02, counted.areaM2!!, 0.000001)
        assertEquals(1, refined.weedCount)
        assertEquals(0.03, refined.areaM2!!, 0.000001)
    }

    @Test
    fun sizeUsesVotedClassWhenCurrentFrameFlips() {
        var estimatedClass = -1
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(classIndex = 0, confidence = 0.9f, y = 450f)), 1, 1000, 1000)
        tracker.update(
            listOf(detection(classIndex = 1, confidence = 0.4f, y = 590f)), 2, 1000, 1000,
            estimateSize = { _, classIndex ->
                estimatedClass = classIndex
                WeedSizeEstimate()
            },
        )

        assertEquals(0, estimatedClass)
    }

    @Test
    fun edgeOnlyWeedStillCountsButExplainsUnavailableArea() {
        val tracker = WeedTrackCounter()
        val counts = tracker.update(listOf(detection(x = 50f, y = 500f)), 1, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate(0.001) })
        assertEquals(1, counts.weedCount)
        assertNull(counts.areaM2)
        assertNull(counts.volumeCm3)
        assertEquals(setOf(com.paperweed.weedscanner.measure.AreaUnavailableCause.IncompleteView), counts.areaUnavailableCauses)
    }

    @Test
    fun edgeViewsDoNotShrinkTrackedAreaOrChangeIdentitiesAtAnyQuality() {
        for (fps in listOf(3, 5, 8)) {
            val measured = WeedTrackCounter()
            val reference = WeedTrackCounter()
            var result = WeedCounts()
            for (index in 0..9) {
                val x = when (index) { 0 -> 50f; 1 -> 90f; else -> 50f }
                val boxes = listOf(detection(x = x, y = 500f))
                val time = index * 1000L / fps
                result = measured.update(boxes, index + 1, 1000, 1000, sampleTimeMillis = time,
                    estimateSize = { _, _ -> WeedSizeEstimate(if (index == 1) 0.03 else 0.001) })
                if (index == 1) measured.recordHeight(measured.lastFrameDetections.single().trackId, measuredHeight(16.0), 100f)
                val baseline = reference.update(boxes, index + 1, 1000, 1000, sampleTimeMillis = time)
                assertEquals(baseline.weedCount, result.weedCount)
                assertEquals(reference.lastFrameDetections, measured.lastFrameDetections)
                if (index > 0) {
                    assertEquals(0.03, result.areaM2!!, 1e-9)
                    assertTrue(result.areaUnavailableCauses.isEmpty())
                }
            }
            assertEquals(1, result.weedCount)
            assertEquals(0.03, result.dicotAreaM2!!, 1e-9)
            assertEquals(4_800L, result.volumeCm3) // largest view 0.03 m2 x 16 cm
        }
    }

    @Test
    fun stationaryWeedCountsOnceAcrossConnectedFrames() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(y = 580f)), 1, 1000, 1000)
        val second = tracker.update(listOf(detection(y = 580f)), 2, 1000, 1000)
        val third = tracker.update(listOf(detection(y = 580f)), 3, 1000, 1000)

        assertEquals(1, second.weedCount)
        assertEquals(1, third.weedCount)
    }

    @Test
    fun weedAnywhereInFrameIsCounted() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(y = 520f)), 1, 1000, 1000)
        val confirmed = tracker.update(listOf(detection(y = 540f)), 2, 1000, 1000)

        assertEquals(1, confirmed.weedCount)
    }

    @Test
    fun weedSeenOutsideAreaSamplingBandStillCounts() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(y = 780f)), 1, 1000, 1000)
        val confirmed = tracker.update(listOf(detection(y = 800f)), 2, 1000, 1000)

        assertEquals(1, confirmed.weedCount)
    }

    @Test
    fun oneFrameAcceptedDetectionCountsAsOneWeed() {
        val tracker = WeedTrackCounter()

        val first = tracker.update(listOf(detection(y = 580f)), 1, 1000, 1000)
        val missing = tracker.update(emptyList(), 2, 1000, 1000)

        assertEquals(1, first.weedCount)
        assertEquals(1, missing.weedCount)
    }

    @Test
    fun slowWeedCrossingByTwoPixelsStillCounts() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(y = 579f)), 1, 1000, 1000)
        val crossed = tracker.update(listOf(detection(y = 581f)), 2, 1000, 1000)

        assertEquals(1, crossed.weedCount)
    }

    @Test
    fun countedWeedCanReappearAfterOneMissingSampleWithoutDoubleCount() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(y = 430f)), 1, 1000, 1000, sampleTimeMillis = 0L)
        tracker.update(emptyList(), 2, 1000, 1000, sampleTimeMillis = 330L)
        val reappeared = tracker.update(
            listOf(detection(y = 450f)), 3, 1000, 1000, sampleTimeMillis = 660L,
        )

        assertEquals(1, reappeared.weedCount)
    }

    @Test
    fun weedAfterSeveralMissingSamplesGetsNewId() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(y = 430f)), 1, 1000, 1000, sampleTimeMillis = 0L)
        val original = tracker.lastFrameDetections.single()
        tracker.update(emptyList(), 2, 1000, 1000, sampleTimeMillis = 330L)
        tracker.update(emptyList(), 3, 1000, 1000, sampleTimeMillis = 660L)
        tracker.update(emptyList(), 4, 1000, 1000, sampleTimeMillis = 990L)
        val counts = tracker.update(
            listOf(detection(y = 450f)), 5, 1000, 1000, sampleTimeMillis = 1_320L,
        )
        val later = tracker.lastFrameDetections.single()

        assertEquals(true, later.isNew)
        assertEquals(false, original.trackId == later.trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun matchingAppearanceReconnectsWeedAfterSeveralMissingSamples() {
        val tracker = WeedTrackCounter()
        val appearance = appearance(0.8f, 0.1f, 0.7f, 0.2f)

        tracker.update(
            listOf(detection(y = 430f)), 1, 1000, 1000, sampleTimeMillis = 0L,
            appearances = listOf(appearance),
        )
        tracker.update(
            listOf(detection(y = 435f)), 2, 1000, 1000, sampleTimeMillis = 330L,
            appearances = listOf(appearance),
        )
        val original = tracker.lastFrameDetections.single()
        tracker.update(emptyList(), 3, 1000, 1000, sampleTimeMillis = 660L)
        tracker.update(emptyList(), 4, 1000, 1000, sampleTimeMillis = 990L)
        tracker.update(emptyList(), 5, 1000, 1000, sampleTimeMillis = 1_320L)
        val counts = tracker.update(
            listOf(detection(y = 455f)), 6, 1000, 1000, sampleTimeMillis = 1_650L,
            appearances = listOf(appearance(0.78f, 0.12f, 0.68f, 0.22f)),
        )
        val reconnected = tracker.lastFrameDetections.single()

        assertEquals(false, reconnected.isNew)
        assertEquals(original.trackId, reconnected.trackId)
        assertEquals(1, counts.weedCount)
    }

    @Test
    fun oneFrameTrackCannotClaimSimilarWeedAfterSeveralMissingSamples() {
        val tracker = WeedTrackCounter()
        val appearance = appearance(0.8f, 0.1f, 0.7f, 0.2f)

        tracker.update(
            listOf(detection(y = 430f)), 1, 1000, 1000, sampleTimeMillis = 0L,
            appearances = listOf(appearance),
        )
        val original = tracker.lastFrameDetections.single()
        tracker.update(emptyList(), 2, 1000, 1000, sampleTimeMillis = 330L)
        tracker.update(emptyList(), 3, 1000, 1000, sampleTimeMillis = 660L)
        tracker.update(emptyList(), 4, 1000, 1000, sampleTimeMillis = 990L)
        val counts = tracker.update(
            listOf(detection(y = 450f)), 5, 1000, 1000, sampleTimeMillis = 1_320L,
            appearances = listOf(appearance(0.78f, 0.12f, 0.68f, 0.22f)),
        )
        val newWeed = tracker.lastFrameDetections.single()

        assertEquals(true, newWeed.isNew)
        assertEquals(false, original.trackId == newWeed.trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun differentAppearanceCannotClaimOldIdAfterSeveralMissingSamples() {
        val tracker = WeedTrackCounter()

        tracker.update(
            listOf(detection(y = 430f)), 1, 1000, 1000, sampleTimeMillis = 0L,
            appearances = listOf(appearance(0.9f, 0.9f, 0.1f, 0.1f)),
        )
        val original = tracker.lastFrameDetections.single()
        tracker.update(emptyList(), 2, 1000, 1000, sampleTimeMillis = 330L)
        tracker.update(emptyList(), 3, 1000, 1000, sampleTimeMillis = 660L)
        tracker.update(emptyList(), 4, 1000, 1000, sampleTimeMillis = 990L)
        val counts = tracker.update(
            listOf(detection(y = 450f)), 5, 1000, 1000, sampleTimeMillis = 1_320L,
            appearances = listOf(appearance(0.1f, 0.1f, 0.9f, 0.9f)),
        )
        val differentWeed = tracker.lastFrameDetections.single()

        assertEquals(true, differentWeed.isNew)
        assertEquals(false, original.trackId == differentWeed.trackId)
        assertEquals(2, counts.weedCount)
    }

    @Test
    fun nextWeedAboveLineDoesNotJoinPreviouslyCountedTrack() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(y = 430f)), 1, 1000, 1000)
        tracker.update(listOf(detection(y = 600f)), 2, 1000, 1000)
        tracker.update(listOf(detection(y = 680f)), 3, 1000, 1000)
        tracker.update(listOf(detection(y = 450f)), 4, 1000, 1000)
        val nextWeed = tracker.update(listOf(detection(y = 620f)), 5, 1000, 1000)

        assertEquals(2, nextWeed.weedCount)
    }

    @Test
    fun laterClassVoteCorrectsAlreadyCountedTotals() {
        val tracker = WeedTrackCounter()

        tracker.update(listOf(detection(classIndex = 0, confidence = 0.4f, y = 450f)), 1, 1000, 1000)
        val counted = tracker.update(
            listOf(detection(classIndex = 0, confidence = 0.4f, y = 600f)), 2, 1000, 1000,
            estimateSize = { _, _ -> WeedSizeEstimate(0.014) },
        )
        tracker.recordHeight(tracker.lastFrameDetections.single().trackId, measuredHeight(16.0), 100f)
        val corrected = tracker.update(
            listOf(detection(classIndex = 1, confidence = 0.95f, y = 650f)), 3, 1000, 1000,
        )

        assertEquals(1, counted.dicotCount)
        assertEquals(1, corrected.weedCount)
        assertEquals(0, corrected.dicotCount)
        assertEquals(1, corrected.monocotCount)
        // The area moves to the grass group; volume is area x measured height, the same for either type.
        assertEquals(0.014, corrected.monocotAreaM2!!, 1e-9)
        assertEquals(0.0, corrected.dicotAreaM2!!, 1e-9)
        assertEquals(2_240L, corrected.volumeCm3)
    }

    private fun detection(
        classIndex: Int = 0,
        confidence: Float = 0.8f,
        x: Float = 500f,
        y: Float,
        width: Float = 120f,
        height: Float = 120f,
    ) = ModelDetection(
        classIndex = classIndex,
        confidence = confidence,
        centerX = x,
        centerY = y,
        width = width,
        height = height,
    )

    private fun appearance(vararg greenCells: Float) = WeedAppearance(
        greenGrid = greenCells,
        normalizedRgb = floatArrayOf(0.25f, 0.50f, 0.25f),
    )

    private fun translation(x: Float) = FrameMotion(1f, 0f, x, 0f, 1f, 0f)
}
