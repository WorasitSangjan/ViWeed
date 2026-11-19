package com.paperweed.weedscanner

import com.paperweed.weedscanner.capture.*
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingGpsTest {
    private val request = 200_000_000_000L
    private val now = request + 2_000_000_000L

    @Test fun acceptsNewAccurateFix() {
        assertTrue(isRecordingGpsFixUsable(request + 1, request, now, 20f))
    }

    @Test fun rejectsCachedFixEvenIfRecent() {
        assertFalse(isRecordingGpsFixUsable(request - 1, request, now, 5f))
    }

    @Test fun rejectsMissingInvalidAndPoorAccuracy() {
        listOf(null, Float.NaN, Float.POSITIVE_INFINITY, -1f, 20.1f).forEach {
            assertFalse(isRecordingGpsFixUsable(request + 1, request, now, it))
        }
    }

    @Test fun rejectsFutureAndStaleFixes() {
        assertFalse(isRecordingGpsFixUsable(now + 1, request, now, 5f))
        assertFalse(isRecordingGpsFixUsable(request, request, request + 100_000_000_001L, 5f))
    }
}
