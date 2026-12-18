package com.example.subtracker.widget

/**
 * Pure logic, no Android dependency (same pattern as ProjectionCalculator/SpendCalculator) -
 * maps a series of monthly totals onto a unit square so the renderer (which needs Android's
 * Canvas) stays a thin, un-unit-testable layer on top of this.
 */
object LineGraphMapper {

    data class Point(val x: Float, val y: Float)

    /**
     * [values] -> points with x in 0f..1f (evenly spaced by index) and y in 0f..1f, where 1f
     * is the series maximum and 0f is the series minimum. A flat series (all equal, including
     * all-zero) maps to a flat mid-height line rather than dividing by zero, and a single value
     * maps to one centered point.
     */
    fun normalize(values: List<Double>): List<Point> {
        if (values.isEmpty()) return emptyList()
        if (values.size == 1) return listOf(Point(0f, 0.5f))

        val min = values.min()
        val max = values.max()
        val range = max - min
        val lastIndex = (values.size - 1).toFloat()

        return values.mapIndexed { i, v ->
            val x = i / lastIndex
            val y = if (range == 0.0) 0.5f else ((v - min) / range).toFloat()
            Point(x, y)
        }
    }
}
