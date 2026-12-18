package com.example.subtracker.widget

import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * [LineGraphRenderer] needs a real android.graphics.Canvas/Bitmap, so unlike
 * LineGraphMapperTest (pure math, JVM) this has to run on-device. Mainly guards against a
 * crash on the edge-case inputs the widget can actually hand it (no subscriptions, exactly
 * one, a flat series) - not a pixel-perfect visual check, which the emulator/real-device pass
 * covers instead.
 */
class LineGraphRendererTest {

    private val line = Color.parseColor("#2563EB")
    private val fill = Color.parseColor("#2563EB")

    @Test
    fun emptyValues_rendersABlankBitmap_withoutCrashing() {
        val bitmap = LineGraphRenderer.render(emptyList(), widthPx = 400, heightPx = 100, line, fill)

        assertEquals(400, bitmap.width)
        assertEquals(100, bitmap.height)
    }

    @Test
    fun singleValue_rendersWithoutCrashing() {
        val bitmap = LineGraphRenderer.render(listOf(50.0), widthPx = 400, heightPx = 100, line, fill)

        assertEquals(400, bitmap.width)
        assertEquals(100, bitmap.height)
    }

    @Test
    fun flatSeries_rendersALine_notACrash() {
        val bitmap = LineGraphRenderer.render(
            listOf(10.0, 10.0, 10.0, 10.0),
            widthPx = 400,
            heightPx = 100,
            line,
            fill
        )

        // Some pixel in the middle row should have been painted (not left fully transparent) -
        // a cheap way to confirm something was actually drawn, not just an untouched bitmap.
        val middleRowHasPaintedPixel = (0 until bitmap.width).any { x ->
            Color.alpha(bitmap.getPixel(x, bitmap.height / 2)) > 0
        }
        assertFalse("expected at least one painted pixel", !middleRowHasPaintedPixel)
    }

    @Test
    fun requestedSize_isRespectedExactly() {
        val bitmap = LineGraphRenderer.render(
            listOf(1.0, 5.0, 2.0, 8.0, 3.0, 9.0),
            widthPx = 600,
            heightPx = 150,
            line,
            fill
        )

        assertEquals(600, bitmap.width)
        assertEquals(150, bitmap.height)
    }
}
