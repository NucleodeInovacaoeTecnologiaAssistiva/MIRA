package com.project.mapaIMD.presentation.floorplan

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.project.mapaIMD.R
import com.project.mapaIMD.domain.model.AccessPoint
import com.project.mapaIMD.domain.model.FloorElementKind
import com.project.mapaIMD.domain.model.FloorSegment
import com.project.mapaIMD.domain.model.PlanePoint
import com.project.mapaIMD.domain.positioning.AnchorRange
import com.project.mapaIMD.presentation.plane.coordinateAt
import com.project.mapaIMD.presentation.plane.coordinateFraction
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
internal fun FloorPlanCanvas(
    extent: Int,
    segments: List<FloorSegment>,
    accessPoints: List<AccessPoint>,
    selectedKind: FloorElementKind,
    pendingStart: PlanePoint?,
    dragPreview: Pair<PlanePoint, PlanePoint>?,
    onTap: (PlanePoint) -> Unit,
    onDragPreview: (Pair<PlanePoint, PlanePoint>?) -> Unit,
    onDragFinished: (PlanePoint, PlanePoint) -> Unit,
    interactive: Boolean = true,
    ranges: List<AnchorRange> = emptyList(),
    approximatePosition: PlanePoint? = null,
    positionUncertaintyMeters: Double? = null,
) {
    val density = LocalDensity.current
    val margin = with(density) { 28.dp.toPx() }
    val background = MaterialTheme.colorScheme.surfaceVariant
    val grid = MaterialTheme.colorScheme.outlineVariant
    val axis = MaterialTheme.colorScheme.onSurfaceVariant
    val wall = MaterialTheme.colorScheme.onSurface
    val door = MaterialTheme.colorScheme.primary
    val ap = MaterialTheme.colorScheme.tertiary
    val labelColor = axis.toArgb()
    val description = stringResource(
        if (interactive) R.string.floor_canvas_accessibility else R.string.map_canvas_accessibility,
        extent,
    )

    fun pointAt(pixel: Offset, canvasWidth: Float): PlanePoint? {
        val side = canvasWidth - margin * 2
        if (side <= 0 || pixel.x !in margin..(margin + side) || pixel.y !in margin..(margin + side)) return null
        val x = coordinateAt(pixel.x, margin, side, extent, invert = false)
        val y = coordinateAt(pixel.y, margin, side, extent, invert = true)
        return PlanePoint((x * 100).roundToInt() / 100.0, (y * 100).roundToInt() / 100.0)
    }

    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(background, RoundedCornerShape(12.dp))
            .semantics { contentDescription = description }
            .then(if (interactive) Modifier.pointerInput(extent, selectedKind) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val start = pointAt(down.position, size.width.toFloat())
                    var last = down.position
                    var moved = false
                    down.consume()
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.pressed) {
                            last = change.position
                            if (hypot(last.x - down.position.x, last.y - down.position.y) > 12.dp.toPx()) {
                                moved = true
                            }
                            if (moved && start != null) {
                                pointAt(last, size.width.toFloat())?.let { onDragPreview(start to it) }
                            }
                            change.consume()
                        }
                    } while (change.pressed)
                    onDragPreview(null)
                    if (start != null) {
                        if (moved) {
                            pointAt(last, size.width.toFloat())?.let { onDragFinished(start, it) }
                        } else {
                            onTap(start)
                        }
                    }
                }
            } else Modifier),
    ) {
        val side = size.width - margin * 2
        val left = margin
        val top = margin
        val right = left + side
        val bottom = top + side
        fun onCanvas(point: PlanePoint) = Offset(
            left + side * coordinateFraction(point.xMeters, extent, invert = false),
            top + side * coordinateFraction(point.yMeters, extent, invert = true),
        )

        val gridStep = max(5, ((extent / 10.0).roundToInt() / 5 + 1) * 5)
        for (coordinate in -extent..extent step gridStep) {
            val fraction = coordinateFraction(coordinate.toDouble(), extent, invert = false)
            val x = left + side * fraction
            val y = bottom - side * fraction
            drawLine(grid, Offset(x, top), Offset(x, bottom), 1.dp.toPx())
            drawLine(grid, Offset(left, y), Offset(right, y), 1.dp.toPx())
        }
        val middle = left + side / 2
        drawLine(axis, Offset(middle, top), Offset(middle, bottom), 1.5.dp.toPx())
        drawLine(axis, Offset(left, middle), Offset(right, middle), 1.5.dp.toPx())

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor
            textSize = 11.dp.toPx()
        }
        drawContext.canvas.nativeCanvas.apply {
            drawText("-$extent", left, bottom + 17.dp.toPx(), labelPaint)
            drawText("0", middle + 4.dp.toPx(), bottom + 17.dp.toPx(), labelPaint)
            drawText("+$extent m", right - 34.dp.toPx(), bottom + 17.dp.toPx(), labelPaint)
            drawText("Y", left - 17.dp.toPx(), top + 4.dp.toPx(), labelPaint)
            drawText("X", right + 6.dp.toPx(), bottom + 4.dp.toPx(), labelPaint)
        }

        ranges.forEach { range ->
            val radius = (range.distanceMeters / (extent * 2.0) * side).toFloat()
            drawCircle(
                ap.copy(alpha = 0.55f),
                radius = radius,
                center = onCanvas(PlanePoint(range.accessPoint.xMeters, range.accessPoint.yMeters)),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        segments.filter { it.kind == FloorElementKind.WALL }.forEach { segment ->
            drawLine(wall, onCanvas(segment.start), onCanvas(segment.end), 5.dp.toPx())
        }
        segments.filter { it.kind == FloorElementKind.DOOR }.forEach { segment ->
            drawLine(background, onCanvas(segment.start), onCanvas(segment.end), 11.dp.toPx())
            drawLine(door, onCanvas(segment.start), onCanvas(segment.end), 4.dp.toPx())
            drawCircle(door, 4.dp.toPx(), onCanvas(segment.start))
            drawCircle(door, 4.dp.toPx(), onCanvas(segment.end))
        }
        accessPoints.forEach { accessPoint ->
            val location = onCanvas(PlanePoint(accessPoint.xMeters, accessPoint.yMeters))
            drawCircle(ap, 6.dp.toPx(), location)
            drawCircle(background, 2.5.dp.toPx(), location)
        }
        approximatePosition?.let { position ->
            val location = onCanvas(position)
            positionUncertaintyMeters?.takeIf { it.isFinite() && it > 0.0 }?.let { uncertainty ->
                drawCircle(
                    door.copy(alpha = 0.7f),
                    radius = (uncertainty / (extent * 2.0) * side).toFloat(),
                    center = location,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            drawCircle(door.copy(alpha = 0.25f), 15.dp.toPx(), location)
            drawCircle(door, 8.dp.toPx(), location)
            drawCircle(background, 3.dp.toPx(), location)
        }
        val preview = dragPreview
        if (preview != null) {
            drawLine(if (selectedKind == FloorElementKind.WALL) wall else door,
                onCanvas(preview.first), onCanvas(preview.second), 3.dp.toPx())
        } else if (pendingStart != null) {
            drawCircle(if (selectedKind == FloorElementKind.WALL) wall else door,
                7.dp.toPx(), onCanvas(pendingStart))
        }
    }
}
