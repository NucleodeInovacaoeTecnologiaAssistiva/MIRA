package com.project.mapaIMD.domain.positioning

import com.project.mapaIMD.domain.model.Position
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

data class TrilaterationAnchor(
    val id: String,
    val xMeters: Double,
    val yMeters: Double,
    val distanceMeters: Double,
)

data class RangeResidual(
    val anchorId: String,
    val residualMeters: Double,
    val excluded: Boolean,
)

enum class TrilaterationFailure { INSUFFICIENT_ANCHORS, DEGENERATE_GEOMETRY, INVALID_MEASUREMENT, NO_SOLUTION }

sealed interface TrilaterationResult {
    data class Success(
        val position: Position,
        val rmsResidualMeters: Double,
        val residuals: List<RangeResidual>,
        val usedAnchorCount: Int,
    ) : TrilaterationResult

    data class Failure(val reason: TrilaterationFailure) : TrilaterationResult
}

/** Fits measured circles in metres. The reported uncertainty is a model diagnostic, not measured accuracy. */
object TrilaterationEngine {
    fun estimate(anchors: List<TrilaterationAnchor>): TrilaterationResult {
        if (anchors.size < 3) return TrilaterationResult.Failure(TrilaterationFailure.INSUFFICIENT_ANCHORS)
        if (anchors.any { !it.xMeters.isFinite() || !it.yMeters.isFinite() ||
                !it.distanceMeters.isFinite() || it.distanceMeters <= 0.0 || it.id.isBlank() } ||
            anchors.map { it.id }.distinct().size != anchors.size
        ) return TrilaterationResult.Failure(TrilaterationFailure.INVALID_MEASUREMENT)
        if (!hasUsableGeometry(anchors)) {
            return TrilaterationResult.Failure(TrilaterationFailure.DEGENERATE_GEOMETRY)
        }

        var used = anchors
        var fit = fit(used) ?: return TrilaterationResult.Failure(TrilaterationFailure.NO_SOLUTION)
        var excludedId: String? = null
        if (anchors.size >= 4 && fit.rms > 1.5) {
            val candidate = anchors.indices.mapNotNull { index ->
                val subset = anchors.filterIndexed { other, _ -> other != index }
                if (!hasUsableGeometry(subset)) null else fit(subset)?.let { Triple(index, subset, it) }
            }.minByOrNull { it.third.rms }
            if (candidate != null) {
                val omitted = anchors[candidate.first]
                val omittedResidual = abs(residual(omitted, candidate.third.x, candidate.third.y))
                if (candidate.third.rms < fit.rms * 0.5 &&
                    omittedResidual > max(3.0, 3.0 * candidate.third.rms)
                ) {
                    used = candidate.second
                    fit = candidate.third
                    excludedId = omitted.id
                }
            }
        }
        val residuals = anchors.map {
            RangeResidual(it.id, residual(it, fit.x, fit.y), it.id == excludedId)
        }
        val information = informationMatrix(used, fit.x, fit.y)
        val determinant = information.first * information.third - information.second * information.second
        if (determinant <= 1e-10) return TrilaterationResult.Failure(TrilaterationFailure.NO_SOLUTION)
        val geometryScale = sqrt((information.first + information.third) / determinant)
        val uncertainty = max(0.5, fit.rms) * geometryScale
        if (!uncertainty.isFinite()) return TrilaterationResult.Failure(TrilaterationFailure.NO_SOLUTION)
        return TrilaterationResult.Success(
            Position(fit.x, fit.y, uncertaintyMeters = uncertainty),
            fit.rms,
            residuals,
            used.size,
        )
    }

    private fun hasUsableGeometry(anchors: List<TrilaterationAnchor>): Boolean {
        if (anchors.size < 3) return false
        val cx = anchors.map { it.xMeters }.average()
        val cy = anchors.map { it.yMeters }.average()
        val xx = anchors.sumOf { (it.xMeters - cx) * (it.xMeters - cx) }
        val yy = anchors.sumOf { (it.yMeters - cy) * (it.yMeters - cy) }
        val xy = anchors.sumOf { (it.xMeters - cx) * (it.yMeters - cy) }
        val trace = xx + yy
        return trace > 1e-8 && (xx * yy - xy * xy) / (trace * trace) > 1e-4
    }

    private data class Fit(val x: Double, val y: Double, val rms: Double)

    private fun fit(anchors: List<TrilaterationAnchor>): Fit? {
        val weightedX = anchors.sumOf { it.xMeters / it.distanceMeters } /
            anchors.sumOf { 1.0 / it.distanceMeters }
        val weightedY = anchors.sumOf { it.yMeters / it.distanceMeters } /
            anchors.sumOf { 1.0 / it.distanceMeters }
        val initial = linearStart(anchors)
        val starts = listOfNotNull(initial, weightedX to weightedY)
        return starts.mapNotNull { start -> refine(anchors, start.first, start.second) }
            .minByOrNull { it.rms }
    }

    private fun linearStart(anchors: List<TrilaterationAnchor>): Pair<Double, Double>? {
        val base = anchors.first()
        var xx = 0.0; var xy = 0.0; var yy = 0.0; var xb = 0.0; var yb = 0.0
        anchors.drop(1).forEach { anchor ->
            val ax = 2.0 * (anchor.xMeters - base.xMeters)
            val ay = 2.0 * (anchor.yMeters - base.yMeters)
            val b = anchor.xMeters * anchor.xMeters + anchor.yMeters * anchor.yMeters -
                anchor.distanceMeters * anchor.distanceMeters -
                (base.xMeters * base.xMeters + base.yMeters * base.yMeters -
                    base.distanceMeters * base.distanceMeters)
            xx += ax * ax; xy += ax * ay; yy += ay * ay
            xb += ax * b; yb += ay * b
        }
        val determinant = xx * yy - xy * xy
        if (determinant <= 1e-10) return null
        return (xb * yy - yb * xy) / determinant to (xx * yb - xy * xb) / determinant
    }

    private fun refine(anchors: List<TrilaterationAnchor>, initialX: Double, initialY: Double): Fit? {
        var x = initialX; var y = initialY
        var cost = anchors.sumOf { residual(it, x, y).let { value -> value * value } }
        if (!cost.isFinite()) return null
        var damping = 1e-3
        repeat(80) {
            val (xx, xy, yy) = informationMatrix(anchors, x, y)
            var gx = 0.0; var gy = 0.0
            anchors.forEach { anchor ->
                val dx = x - anchor.xMeters; val dy = y - anchor.yMeters
                val radius = hypot(dx, dy).coerceAtLeast(1e-9)
                val error = radius - anchor.distanceMeters
                gx += dx / radius * error
                gy += dy / radius * error
            }
            val a = xx + damping; val c = yy + damping
            val determinant = a * c - xy * xy
            if (determinant <= 1e-12) return@repeat
            val stepX = (-gx * c + gy * xy) / determinant 
            val stepY = (-gy * a + gx * xy) / determinant
            val nextX = x + stepX; val nextY = y + stepY
            val nextCost = anchors.sumOf { residual(it, nextX, nextY).let { value -> value * value } }
            if (nextCost.isFinite() && nextCost < cost) {
                x = nextX; y = nextY; cost = nextCost
                damping = (damping / 3.0).coerceAtLeast(1e-8)
            } else {
                damping = (damping * 10.0).coerceAtMost(1e10)
            }
        }
        return if (x.isFinite() && y.isFinite()) Fit(x, y, sqrt(cost / anchors.size)) else null
    }

    private fun informationMatrix(anchors: List<TrilaterationAnchor>, x: Double, y: Double): Triple<Double, Double, Double> {
        var xx = 0.0; var xy = 0.0; var yy = 0.0
        anchors.forEach { anchor ->
            val dx = x - anchor.xMeters; val dy = y - anchor.yMeters
            val radius = hypot(dx, dy).coerceAtLeast(1e-9)
            val jx = dx / radius; val jy = dy / radius
            xx += jx * jx; xy += jx * jy; yy += jy * jy
        }
        return Triple(xx, xy, yy)
    }

    private fun residual(anchor: TrilaterationAnchor, x: Double, y: Double): Double =
        hypot(x - anchor.xMeters, y - anchor.yMeters) - anchor.distanceMeters
}
