package com.project.mapaIMD.domain.positioning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class TrilaterationEngineTest {
    private fun anchor(id: String, x: Double, y: Double, targetX: Double = 3.0,
                       targetY: Double = 4.0, bias: Double = 0.0) =
        TrilaterationAnchor(id, x, y, hypot(x - targetX, y - targetY) + bias)

    @Test fun threeNonCollinearAnchorsFindExactPosition() {
        val result = TrilaterationEngine.estimate(listOf(
            anchor("a", 0.0, 0.0), anchor("b", 10.0, 0.0), anchor("c", 0.0, 10.0),
        )) as TrilaterationResult.Success
        assertEquals(3.0, result.position.xMeters, 1e-5)
        assertEquals(4.0, result.position.yMeters, 1e-5)
        assertEquals(0.0, result.rmsResidualMeters, 1e-5)
        assertTrue(result.position.uncertaintyMeters!! > 0.0)
    }

    @Test fun insufficientAndCollinearGeometryAreRejected() {
        val insufficient = TrilaterationEngine.estimate(listOf(
            anchor("a", 0.0, 0.0), anchor("b", 10.0, 0.0),
        )) as TrilaterationResult.Failure
        assertEquals(TrilaterationFailure.INSUFFICIENT_ANCHORS, insufficient.reason)
        val collinear = TrilaterationEngine.estimate(listOf(
            anchor("a", 0.0, 0.0), anchor("b", 5.0, 0.0), anchor("c", 10.0, 0.0),
        )) as TrilaterationResult.Failure
        assertEquals(TrilaterationFailure.DEGENERATE_GEOMETRY, collinear.reason)
    }

    @Test fun fourAnchorsUseLeastSquaresWithSmallNoise() {
        val result = TrilaterationEngine.estimate(listOf(
            anchor("a", 0.0, 0.0, bias = 0.2),
            anchor("b", 10.0, 0.0, bias = -0.1),
            anchor("c", 0.0, 10.0, bias = 0.15),
            anchor("d", 10.0, 10.0, bias = -0.2),
        )) as TrilaterationResult.Success
        assertEquals(4, result.usedAnchorCount)
        assertEquals(3.0, result.position.xMeters, 0.35)
        assertEquals(4.0, result.position.yMeters, 0.35)
        assertTrue(result.rmsResidualMeters > 0.0)
        assertFalse(result.residuals.any { it.excluded })
    }

    @Test fun strongOutlierIsFlaggedAndExcludedWhenGeometryAllows() {
        val result = TrilaterationEngine.estimate(listOf(
            anchor("a", 0.0, 0.0), anchor("b", 10.0, 0.0),
            anchor("c", 0.0, 10.0), anchor("d", 10.0, 10.0, bias = 15.0),
            anchor("e", 5.0, 12.0),
        )) as TrilaterationResult.Success
        assertEquals(4, result.usedAnchorCount)
        assertTrue(result.residuals.single { it.anchorId == "d" }.excluded)
        assertEquals(3.0, result.position.xMeters, 0.1)
        assertEquals(4.0, result.position.yMeters, 0.1)
    }

    @Test fun invalidRangeIsRejected() {
        val result = TrilaterationEngine.estimate(listOf(
            anchor("a", 0.0, 0.0), anchor("b", 10.0, 0.0),
            TrilaterationAnchor("c", 0.0, 10.0, Double.NaN),
        )) as TrilaterationResult.Failure
        assertEquals(TrilaterationFailure.INVALID_MEASUREMENT, result.reason)
    }
}
