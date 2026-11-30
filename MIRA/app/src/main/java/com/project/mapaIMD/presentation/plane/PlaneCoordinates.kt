package com.project.mapaIMD.presentation.plane

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max

internal fun planeExtent(values: List<Double?>): Int {
    val largest = values.filterNotNull().filter(Double::isFinite).maxOfOrNull(::abs) ?: 0.0
    return max(10, ceil(largest / 5.0).toInt() * 5)
}

internal fun coordinateAt(pixel: Float, start: Float, length: Float, extent: Int, invert: Boolean): Double {
    val fraction = ((pixel - start) / length).coerceIn(0f, 1f).toDouble()
    return (if (invert) 1.0 - fraction else fraction) * extent * 2 - extent
}

internal fun coordinateFraction(value: Double, extent: Int, invert: Boolean): Float {
    val fraction = ((value + extent) / (extent * 2.0)).coerceIn(0.0, 1.0)
    return (if (invert) 1.0 - fraction else fraction).toFloat()
}
