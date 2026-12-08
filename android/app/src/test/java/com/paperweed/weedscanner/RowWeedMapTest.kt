package com.paperweed.weedscanner

import com.paperweed.weedscanner.measure.RowWeedMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RowWeedMapTest {

    private fun weed(trackId: Int, classIndex: Int?, first: Double?, last: Double? = first) = WeedRecord(
        trackId = trackId,
        classIndex = classIndex,
        firstSeenSeconds = first,
        lastSeenSeconds = last,
        areaM2 = 0.05,
        heightCm = null,
        heightSource = null,
    )

    @Test
    fun returnsNullWhenNoWeedsOrNoTimestamps() {
        assertNull(RowWeedMap.from(emptyList(), videoSeconds = 60L, rowLengthMeters = 50.0))
        assertNull(RowWeedMap.from(listOf(weed(1, 0, null)), videoSeconds = 60L, rowLengthMeters = 50.0))
    }

    @Test
    fun placesDotsAndCountsPerSectionAndFindsBusiest() {
        val weeds = listOf(
            weed(1, 1, 4.0, 6.0), // mid 5s -> fraction 0.05 -> section 0 (grass)
            weed(2, 0, 62.0, 66.0), // mid 64s -> fraction 0.64 -> section 3 (broadleaf)
            weed(3, 0, 68.0, 72.0), // mid 70s -> fraction 0.70 -> section 3 (broadleaf)
            weed(4, 1, 74.0, 76.0), // mid 75s -> fraction 0.75 -> section 3 (grass)
            weed(5, 0, 99.0, 100.0), // mid 99.5s -> fraction 0.995 -> section 4 (broadleaf)
        )

        val map = RowWeedMap.from(weeds, videoSeconds = 100L, rowLengthMeters = 50.0, sectionCount = 5)
        assertNotNull(map)
        map!!

        assertEquals(5, map.dots.size)
        assertEquals(5, map.sections.size)
        assertEquals(0.05f, map.dots[0].fraction, 0.001f)
        assertEquals(2.5, map.dots[0].estimatedDistanceMeters!!, 0.01)

        assertEquals(1, map.sections[0].monocotCount)
        assertEquals(0, map.sections[0].dicotCount)

        assertEquals(3, map.busiestSection.index)
        assertEquals(1, map.busiestSection.monocotCount)
        assertEquals(2, map.busiestSection.dicotCount)
        assertEquals(30.0, map.busiestSection.startMeters!!, 0.01)
        assertEquals(40.0, map.busiestSection.endMeters!!, 0.01)
    }

    @Test
    fun worksWithoutRowLengthAndFormatsTime() {
        val weeds = listOf(weed(1, 0, 12.0, 14.0))
        val map = RowWeedMap.from(weeds, videoSeconds = 90L, rowLengthMeters = null)
        assertNotNull(map)
        assertNull(map!!.rowLengthMeters)
        assertNull(map.dots[0].estimatedDistanceMeters)
        assertNull(map.sections[0].startMeters)
        assertEquals("0:00", RowWeedMap.formatTime(0.0))
        assertEquals("1:30", RowWeedMap.formatTime(90.0))
    }
}
