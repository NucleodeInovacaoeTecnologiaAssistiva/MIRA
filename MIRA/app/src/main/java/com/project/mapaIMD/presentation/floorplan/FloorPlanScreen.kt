package com.project.mapaIMD.presentation.floorplan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.mapaIMD.R
import com.project.mapaIMD.domain.model.FloorElementKind
import com.project.mapaIMD.domain.model.FloorSegment
import com.project.mapaIMD.domain.model.PlanePoint
import com.project.mapaIMD.presentation.plane.planeExtent
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun FloorPlanScreen() {
    val context = LocalContext.current
    val factory = remember(context) { FloorPlanViewModel.factory(context.applicationContext) }
    val viewModel: FloorPlanViewModel = viewModel(factory = factory)
    val segments by viewModel.segments.collectAsStateWithLifecycle()
    val accessPoints by viewModel.accessPoints.collectAsStateWithLifecycle()
    val storedExtent by viewModel.extentMeters.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf(FloorElementKind.WALL) }
    var pendingStart by remember { mutableStateOf<PlanePoint?>(null) }
    var dragPreview by remember { mutableStateOf<Pair<PlanePoint, PlanePoint>?>(null) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    val occupiedCoordinates = segments.flatMap {
        listOf(it.start.xMeters, it.start.yMeters, it.end.xMeters, it.end.yMeters)
    } + accessPoints.flatMap { listOf(it.xMeters, it.yMeters) }
    val minimumExtent = planeExtent(occupiedCoordinates)
    val extent = max(storedExtent, minimumExtent)

    fun addSegment(start: PlanePoint, end: PlanePoint) {
        pendingStart = null
        if (hypot(end.xMeters - start.xMeters, end.yMeters - start.yMeters) < 0.1) {
            error = true
            return
        }
        scope.launch { error = !viewModel.add(kind, start, end) }
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.floor_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.floor_intro), style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kind == FloorElementKind.WALL,
                        onClick = { kind = FloorElementKind.WALL; pendingStart = null },
                        label = { Text(stringResource(R.string.floor_wall)) },
                    )
                    FilterChip(
                        selected = kind == FloorElementKind.DOOR,
                        onClick = { kind = FloorElementKind.DOOR; pendingStart = null },
                        label = { Text(stringResource(R.string.floor_door)) },
                    )
                }
                Text(
                    stringResource(if (pendingStart == null) R.string.floor_draw_help else R.string.floor_finish_help),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = extent > minimumExtent,
                        onClick = { scope.launch { error = !viewModel.setExtent(extent - 5) } },
                    ) { Text(stringResource(R.string.floor_smaller_area)) }
                    OutlinedButton(
                        enabled = extent < 200,
                        onClick = { scope.launch { error = !viewModel.setExtent(extent + 5) } },
                    ) { Text(stringResource(R.string.floor_larger_area)) }
                }
                Text(stringResource(R.string.floor_extent, extent), style = MaterialTheme.typography.bodySmall)
                FloorPlanCanvas(
                    extent = extent,
                    segments = segments,
                    accessPoints = accessPoints,
                    selectedKind = kind,
                    pendingStart = pendingStart,
                    dragPreview = dragPreview,
                    onTap = { point ->
                        val start = pendingStart
                        if (start == null) pendingStart = point else addSegment(start, point)
                    },
                    onDragPreview = { dragPreview = it },
                    onDragFinished = { start, end -> addSegment(start, end) },
                )
                Text(stringResource(R.string.floor_legend), style = MaterialTheme.typography.bodySmall)
                if (error) Text(stringResource(R.string.floor_save_error), color = MaterialTheme.colorScheme.error)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = pendingStart != null,
                        onClick = { pendingStart = null },
                    ) { Text(stringResource(R.string.floor_cancel_point)) }
                    OutlinedButton(
                        enabled = segments.isNotEmpty(),
                        onClick = { scope.launch { error = !viewModel.undo() } },
                    ) { Text(stringResource(R.string.floor_undo)) }
                }
                TextButton(
                    enabled = segments.isNotEmpty(),
                    onClick = { showClearConfirmation = true },
                ) { Text(stringResource(R.string.floor_clear)) }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.floor_segments_count, segments.size), style = MaterialTheme.typography.titleMedium)
                if (segments.isEmpty()) Text(stringResource(R.string.floor_empty))
            }
        }
        items(segments.reversed(), key = FloorSegment::id) { segment ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(
                            if (segment.kind == FloorElementKind.WALL) R.string.floor_wall_number
                            else R.string.floor_door_number,
                            segment.id,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(stringResource(R.string.floor_segment_coordinates,
                        segment.start.xMeters, segment.start.yMeters,
                        segment.end.xMeters, segment.end.yMeters))
                    TextButton(onClick = { scope.launch { error = !viewModel.delete(segment.id) } }) {
                        Text(stringResource(R.string.delete_action))
                    }
                }
            }
        }
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text(stringResource(R.string.floor_clear_title)) },
            text = { Text(stringResource(R.string.floor_clear_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirmation = false
                    pendingStart = null
                    scope.launch { error = !viewModel.clearPlan() }
                }) { Text(stringResource(R.string.floor_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) { Text(stringResource(R.string.cancel_edit)) }
            },
        )
    }
}
