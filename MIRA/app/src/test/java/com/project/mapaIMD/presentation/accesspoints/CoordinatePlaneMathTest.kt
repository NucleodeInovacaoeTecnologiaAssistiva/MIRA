package com.project.mapaIMD.presentation.accesspoints

import org.junit.Assert.assertEquals
import org.junit.Test
import com.project.mapaIMD.presentation.plane.coordinateAt
import com.project.mapaIMD.presentation.plane.coordinateFraction
import com.project.mapaIMD.presentation.plane.planeExtent

class CoordinatePlaneMathTest {
    @Test
    fun tapAndTypedCoordinateUseTheSameAxes() {
        val extent = planeExtent(listOf(12.0, -3.0))
        assertEquals(15, extent)

        val x = coordinateAt(pixel = 75f, start = 25f, length = 100f, extent = extent, invert = false)
        val y = coordinateAt(pixel = 25f, start = 25f, length = 100f, extent = extent, invert = true)
        assertEquals(0.0, x, 0.001)
        assertEquals(15.0, y, 0.001)
        assertEquals(0.5f, coordinateFraction(x, extent, invert = false), 0.001f)
        assertEquals(0f, coordinateFraction(y, extent, invert = true), 0.001f)
    }

    @Test
    fun typedCoordinateExpandsTheVisiblePlane() {
        assertEquals(10, planeExtent(listOf(null, null)))
        assertEquals(25, planeExtent(listOf(21.0, -8.0)))
        assertEquals(1f, coordinateFraction(25.0, 25, invert = false), 0.001f)
    }
}
