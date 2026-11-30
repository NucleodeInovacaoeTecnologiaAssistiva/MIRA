package com.project.mapaIMD.presentation.accesspoints

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.project.mapaIMD.R
import com.project.mapaIMD.domain.model.AccessPoint
import com.project.mapaIMD.presentation.plane.coordinateAt
import com.project.mapaIMD.presentation.plane.coordinateFraction
import com.project.mapaIMD.presentation.plane.planeExtent
import kotlin.math.roundToInt

@Composable
internal fun CoordinatePlane(
    xMeters: Double?,
    yMeters: Double?,
    knownAccessPoints: List<AccessPoint>,
    editingBssid: String?,
    onPointSelected: (Double, Double) -> Unit,
) {
    val extent = planeExtent(
        listOf(xMeters, yMeters) + knownAccessPoints.flatMap { listOf(it.xMeters, it.yMeters) },
    )
    val surface = MaterialTheme.colorScheme.surfaceVariant
    val grid = MaterialTheme.colorScheme.outlineVariant
    val axis = MaterialTheme.colorScheme.onSurfaceVariant
    val point = MaterialTheme.colorScheme.primary
    val otherPoint = MaterialTheme.colorScheme.tertiary
    val labelColor = axis.toArgb()
    val density = LocalDensity.current
    val marginPx = with(density) { 28.dp.toPx() }
    val markerRadius = with(density) { 7.dp.toPx() }
    val description = stringResource(R.string.plane_accessibility, extent)

    Column {
        Text(stringResource(R.string.plane_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.plane_help), style = MaterialTheme.typography.bodySmall)
        Canvas(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .aspectRatio(1f)
                .background(surface, RoundedCornerShape(12.dp))
                .semantics { contentDescription = description }
                .pointerInput(extent) {
                    detectTapGestures { tap ->
                        val side = (size.width - marginPx * 2).coerceAtLeast(1f)
                        if (tap.x in marginPx..(marginPx + side) && tap.y in marginPx..(marginPx + side)) {
                            val x = coordinateAt(tap.x, marginPx, side, extent, invert = false)
                            val y = coordinateAt(tap.y, marginPx, side, extent, invert = true)
                            onPointSelected(
                                (x * 100).roundToInt() / 100.0,
                                (y * 100).roundToInt() / 100.0,
                            )
                        }
                    }
                },
        ) {
            val side = (size.width - marginPx * 2).coerceAtLeast(1f)
            val left = marginPx
            val top = marginPx
            val right = left + side
            val bottom = top + side
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = labelColor
                textSize = 11.dp.toPx()
            }

            for (coordinate in -extent..extent step 5) {
                val fraction = coordinateFraction(coordinate.toDouble(), extent, invert = false)
                val x = left + side * fraction
                val y = bottom - side * fraction
                val isAxis = coordinate == 0
                drawLine(if (isAxis) axis else grid, Offset(x, top), Offset(x, bottom), if (isAxis) 2.dp.toPx() else 1.dp.toPx())
                drawLine(if (isAxis) axis else grid, Offset(left, y), Offset(right, y), if (isAxis) 2.dp.toPx() else 1.dp.toPx())
            }

            drawContext.canvas.nativeCanvas.apply {
                drawText("-$extent", left, bottom + 17.dp.toPx(), labelPaint)
                drawText("0", left + side / 2 + 4.dp.toPx(), bottom + 17.dp.toPx(), labelPaint)
                drawText("+$extent m", right - 34.dp.toPx(), bottom + 17.dp.toPx(), labelPaint)
                drawText("Y", left - 17.dp.toPx(), top + 4.dp.toPx(), labelPaint)
                drawText("X", right + 6.dp.toPx(), bottom + 4.dp.toPx(), labelPaint)
            }

            knownAccessPoints.filter { it.bssid != editingBssid }.forEach { accessPoint ->
                val location = Offset(
                    left + side * coordinateFraction(accessPoint.xMeters, extent, invert = false),
                    top + side * coordinateFraction(accessPoint.yMeters, extent, invert = true),
                )
                drawCircle(otherPoint, radius = markerRadius * 0.6f, center = location)
            }
            if (xMeters != null && yMeters != null && xMeters.isFinite() && yMeters.isFinite()) {
                val location = Offset(
                    left + side * coordinateFraction(xMeters, extent, invert = false),
                    top + side * coordinateFraction(yMeters, extent, invert = true),
                )
                drawCircle(point, radius = markerRadius, center = location)
                drawCircle(surface, radius = markerRadius * 0.4f, center = location)
            }
        }
        Text(stringResource(R.string.plane_legend), style = MaterialTheme.typography.bodySmall)
    }
}
