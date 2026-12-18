package com.example.subtracker.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader

/**
 * Draws the widget's line graph to a plain Bitmap (gradient fill under the line, current/last
 * point ringed) - Glance has no generic Canvas/Path composable, so this is rendered the way any
 * home-screen widget chart has to be: as an image, not a live-drawn shape. Kept separate from
 * [LineGraphMapper] so the actual point math stays unit-testable without Android.
 */
object LineGraphRenderer {

    fun render(
        values: List<Double>,
        widthPx: Int,
        heightPx: Int,
        lineColor: Int,
        fillColor: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val points = LineGraphMapper.normalize(values)
        if (points.isEmpty()) return bitmap

        // Padding keeps the line/dot clear of the bitmap edges.
        val padding = heightPx * 0.14f
        val top = padding
        val bottom = heightPx - padding
        val plotHeight = (bottom - top).coerceAtLeast(1f)

        fun px(p: LineGraphMapper.Point) = p.x * widthPx
        fun py(p: LineGraphMapper.Point) = bottom - p.y * plotHeight

        val linePath = Path().apply {
            points.forEachIndexed { i, p ->
                if (i == 0) moveTo(px(p), py(p)) else lineTo(px(p), py(p))
            }
        }

        if (points.size > 1) {
            val fillPath = Path(linePath).apply {
                lineTo(px(points.last()), bottom)
                lineTo(px(points.first()), bottom)
                close()
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, top, 0f, bottom,
                    fillColor, fillColor and 0x00FFFFFF, // same color fading to alpha 0
                    Shader.TileMode.CLAMP
                )
                style = Paint.Style.FILL
            }
            canvas.drawPath(fillPath, fillPaint)
        }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            style = Paint.Style.STROKE
            strokeWidth = heightPx * 0.035f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(linePath, linePaint)

        // Ring the last (current) point - mirrors the mockup's highlighted current-month dot.
        val last = points.last()
        val dotRadius = heightPx * 0.055f
        val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lineColor }
        val dotRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            style = Paint.Style.STROKE
            strokeWidth = heightPx * 0.025f
            alpha = 110
        }
        canvas.drawCircle(px(last), py(last), dotRadius * 1.8f, dotRing)
        canvas.drawCircle(px(last), py(last), dotRadius, dotFill)

        return bitmap
    }
}
