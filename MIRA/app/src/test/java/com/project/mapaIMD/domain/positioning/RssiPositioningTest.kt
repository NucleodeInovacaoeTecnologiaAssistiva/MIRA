package com.project.mapaIMD.domain.positioning

import com.project.mapaIMD.domain.model.AccessPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RssiPositioningTest {
    private val calibrated = RssiCalibration(-50, 2.0, measured = true)

    @Test
    fun logDistanceMatchesReferenceAndRejectsInvalidParameters() {
        assertEquals(1.0, rssiDistanceMeters(-50, calibrated)!!, 0.0001)
        assertEquals(10.0, rssiDistanceMeters(-70, calibrated)!!, 0.0001)
        assertNull(rssiDistanceMeters(-70, RssiCalibration(-50, 0.0)))
        assertNull(rssiDistanceMeters(-120, calibrated))
    }

    @Test
    fun recentSignalMovesPreviewTowardStrongerAnchor() {
        val aps = listOf(
            AccessPoint("AA:BB:CC:00:00:01", "A", 0.0, 0.0),
            AccessPoint("AA:BB:CC:00:00:02", "B", 10.0, 0.0),
        )
        val result = estimateRssiPosition(
            aps,
            listOf(SignalSample(aps[0].bssid, -50, 1_000), SignalSample(aps[1].bssid, -70, 1_000)),
            calibrated,
            nowEpochMillis = 2_000,
        )
        assertEquals(2, result.ranges.size)
        assertEquals(0.1, result.approximatePosition!!.xMeters, 0.01)

        val stale = estimateRssiPosition(aps,
            listOf(SignalSample(aps[0].bssid, -50, 1_000)), calibrated, nowEpochMillis = 200_000)
        assertNull(stale.approximatePosition)
        assertEquals(0, stale.ranges.size)
    }

    @Test
    fun threeMappedRecentSignalsUseTrilateration() {
        val aps = listOf(
            AccessPoint("a", "A", 0.0, 0.0),
            AccessPoint("b", "B", 10.0, 0.0),
            AccessPoint("c", "C", 0.0, 10.0),
        )
        val samples = aps.map { ap ->
            SignalSample(ap.bssid, -60, 1_000)
        }
        val result = estimateRssiPosition(aps, samples, calibrated, nowEpochMillis = 2_000)
        assertTrue(result.trilateration is TrilaterationResult.Success)
        assertTrue(result.approximatePosition != null)
        val stale = estimateRssiPosition(aps, samples, calibrated, nowEpochMillis = 200_000)
        assertNull(stale.trilateration)
        assertNull(stale.approximatePosition)
    }
}
