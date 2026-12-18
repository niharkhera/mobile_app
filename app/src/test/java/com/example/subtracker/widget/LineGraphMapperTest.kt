package com.example.subtracker.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineGraphMapperTest {

    @Test
    fun emptyList_mapsToNoPoints() {
        assertEquals(emptyList<LineGraphMapper.Point>(), LineGraphMapper.normalize(emptyList()))
    }

    @Test
    fun singleValue_mapsToOneCenteredPoint() {
        val points = LineGraphMapper.normalize(listOf(42.0))

        assertEquals(1, points.size)
        assertEquals(0f, points[0].x)
        assertEquals(0.5f, points[0].y)
    }

    @Test
    fun flatSeries_mapsToAFlatMidHeightLine_notDivideByZero() {
        val points = LineGraphMapper.normalize(listOf(10.0, 10.0, 10.0))

        assertTrue(points.all { it.y == 0.5f })
    }

    @Test
    fun allZeroSeries_mapsToAFlatLine_notDivideByZero() {
        val points = LineGraphMapper.normalize(listOf(0.0, 0.0, 0.0, 0.0))

        assertTrue(points.all { it.y == 0.5f })
    }

    @Test
    fun risingSeries_minMapsToZero_maxMapsToOne() {
        val points = LineGraphMapper.normalize(listOf(10.0, 20.0, 30.0))

        assertEquals(0f, points[0].y)
        assertEquals(1f, points[2].y)
    }

    @Test
    fun middleValue_mapsProportionally() {
        val points = LineGraphMapper.normalize(listOf(0.0, 25.0, 100.0))

        assertEquals(0.25f, points[1].y)
    }

    @Test
    fun xCoordinates_areEvenlySpacedFromZeroToOne() {
        val points = LineGraphMapper.normalize(listOf(1.0, 2.0, 3.0, 4.0, 5.0))

        assertEquals(listOf(0f, 0.25f, 0.5f, 0.75f, 1f), points.map { it.x })
    }

    @Test
    fun unsortedSeries_minAndMaxStillFoundRegardlessOfPosition() {
        // Spike (Money Leak-style: a yearly charge landing mid-series), not monotonic.
        val points = LineGraphMapper.normalize(listOf(5.0, 5.0, 65.0, 5.0, 5.0, 5.0))

        assertEquals(0f, points[0].y)
        assertEquals(1f, points[2].y)
        assertEquals(0f, points[4].y)
    }
}
