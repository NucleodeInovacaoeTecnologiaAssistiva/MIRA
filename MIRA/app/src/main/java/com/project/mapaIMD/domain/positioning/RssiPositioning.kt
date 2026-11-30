package com.project.mapaIMD.domain.positioning

import com.project.mapaIMD.domain.model.AccessPoint
import com.project.mapaIMD.domain.model.PlanePoint
import kotlin.math.pow

data class RssiCalibration(
    val rssiAtOneMeterDbm: Int = -50,
    val pathLossExponent: Double = 2.5,
    val measured: Boolean = false,
) {
    fun isValid(): Boolean = rssiAtOneMeterDbm in -100..-20 &&
        pathLossExponent.isFinite() && pathLossExponent in 1.0..6.0
}

data class SignalSample(
    val bssid: String,
    val rssiDbm: Int,
    val observedAtEpochMillis: Long,
)

data class AnchorRange(
    val accessPoint: AccessPoint,
    val sample: SignalSample,
    val distanceMeters: Double,
)

data class RssiPositioningResult(
    val ranges: List<AnchorRange>,
    val approximatePosition: PlanePoint?,
    val trilateration: TrilaterationResult? = null,
)

/** Log-distance baseline. Values outside the map's useful range are omitted. */
fun rssiDistanceMeters(rssiDbm: Int, calibration: RssiCalibration): Double? {
    if (!calibration.isValid() || rssiDbm !in -120..-10) return null
    val distance = 10.0.pow(
        (calibration.rssiAtOneMeterDbm - rssiDbm) / (10.0 * calibration.pathLossExponent),
    )
    if (!distance.isFinite() || distance > 200.0) return null
    return distance.coerceAtLeast(0.2)
}

fun estimateRssiPosition(
    accessPoints: List<AccessPoint>,
    samples: List<SignalSample>,
    calibration: RssiCalibration,
    nowEpochMillis: Long,
    maxAgeMillis: Long = 120_000L,
): RssiPositioningResult {
    val latestByBssid = samples
        .filter { it.observedAtEpochMillis <= nowEpochMillis &&
            nowEpochMillis - it.observedAtEpochMillis <= maxAgeMillis }
        .groupBy { it.bssid.uppercase() }
        .mapValues { (_, rows) -> rows.maxBy { it.observedAtEpochMillis } }
    val ranges = accessPoints.mapNotNull { accessPoint ->
        val sample = latestByBssid[accessPoint.bssid.uppercase()] ?: return@mapNotNull null
        val distance = rssiDistanceMeters(sample.rssiDbm, calibration) ?: return@mapNotNull null
        AnchorRange(accessPoint, sample, distance)
    }
    if (ranges.size < 2) return RssiPositioningResult(ranges, null)
    if (ranges.size >= 3) {
        val estimate = TrilaterationEngine.estimate(ranges.map {
            TrilaterationAnchor(it.accessPoint.bssid, it.accessPoint.xMeters,
                it.accessPoint.yMeters, it.distanceMeters)
        })
        val position = (estimate as? TrilaterationResult.Success)?.position
        return RssiPositioningResult(ranges,
            position?.let { PlanePoint(it.xMeters, it.yMeters) }, estimate)
    }
    val weights = ranges.map { 1.0 / it.distanceMeters.coerceAtLeast(1.0).pow(2) }
    val totalWeight = weights.sum()
    val x = ranges.indices.sumOf { ranges[it].accessPoint.xMeters * weights[it] } / totalWeight
    val y = ranges.indices.sumOf { ranges[it].accessPoint.yMeters * weights[it] } / totalWeight
    return RssiPositioningResult(ranges, PlanePoint(x, y))
}
