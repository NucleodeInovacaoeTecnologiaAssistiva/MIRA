package com.project.mapaIMD.presentation.localization

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.mapaIMD.R
import com.project.mapaIMD.domain.model.FloorElementKind
import com.project.mapaIMD.domain.positioning.AnchorRange
import com.project.mapaIMD.domain.positioning.SignalSample
import com.project.mapaIMD.domain.positioning.TrilaterationFailure
import com.project.mapaIMD.domain.positioning.TrilaterationResult
import com.project.mapaIMD.domain.positioning.estimateRssiPosition
import com.project.mapaIMD.presentation.floorplan.FloorPlanCanvas
import com.project.mapaIMD.presentation.plane.planeExtent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max

@Composable
fun LocalizationScreen() {
    val context = LocalContext.current
    val factory = remember(context) { LocalizationViewModel.factory(context.applicationContext) }
    val viewModel: LocalizationViewModel = viewModel(factory = factory)
    val calibration by viewModel.calibration.collectAsStateWithLifecycle()
    val segments by viewModel.segments.collectAsStateWithLifecycle()
    val accessPoints by viewModel.accessPoints.collectAsStateWithLifecycle()
    val readings by viewModel.readings.collectAsStateWithLifecycle()
    val storedExtent by viewModel.extentMeters.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var editingCalibration by rememberSaveable { mutableStateOf(false) }
    var aText by rememberSaveable { mutableStateOf(calibration.rssiAtOneMeterDbm.toString()) }
    var nText by rememberSaveable { mutableStateOf(calibration.pathLossExponent.toString()) }
    var calibrationError by remember { mutableStateOf<CalibrationError?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(5_000)
        }
    }

    val samples = readings.map { SignalSample(it.bssid, it.rssiDbm, it.observedAtEpochMillis) }
    val positioning = estimateRssiPosition(accessPoints, samples, calibration, now)
    val fix = positioning.trilateration as? TrilaterationResult.Success
    val failure = positioning.trilateration as? TrilaterationResult.Failure
    val lastObservedAt = readings.maxOfOrNull { it.observedAtEpochMillis }
    val ageSeconds = lastObservedAt?.let { ((now - it).coerceAtLeast(0L) / 1_000L) }
    val coordinates = segments.flatMap {
        listOf(it.start.xMeters, it.start.yMeters, it.end.xMeters, it.end.yMeters)
    } + accessPoints.flatMap { listOf(it.xMeters, it.yMeters) }
    val extent = max(storedExtent, planeExtent(coordinates))

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.map_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.map_intro), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.map_matched_count, positioning.ranges.size, accessPoints.size),
                    style = MaterialTheme.typography.titleMedium,
                )
                val status = when {
                    accessPoints.isEmpty() -> R.string.map_no_known_aps
                    readings.isEmpty() -> R.string.map_no_scan
                    ageSeconds == null || ageSeconds > 120 -> R.string.map_stale_scan
                    positioning.ranges.size < 2 -> R.string.map_not_enough_aps
                    failure?.reason == TrilaterationFailure.DEGENERATE_GEOMETRY -> R.string.map_degenerate_geometry
                    failure != null -> R.string.map_no_trilateration_solution
                    positioning.ranges.size == 2 -> R.string.map_two_anchor_preview
                    !calibration.measured -> R.string.map_uncalibrated_position
                    fix != null -> R.string.map_trilateration_position
                    else -> R.string.map_provisional_position
                }
                Text(stringResource(status), color = MaterialTheme.colorScheme.onSurfaceVariant)
                ageSeconds?.let { Text(stringResource(R.string.map_reading_age, it)) }
                FloorPlanCanvas(
                    extent = extent,
                    segments = segments,
                    accessPoints = accessPoints,
                    selectedKind = FloorElementKind.WALL,
                    pendingStart = null,
                    dragPreview = null,
                    onTap = {},
                    onDragPreview = {},
                    onDragFinished = { _, _ -> },
                    interactive = false,
                    ranges = positioning.ranges,
                    approximatePosition = positioning.approximatePosition,
                    positionUncertaintyMeters = fix?.position?.uncertaintyMeters,
                )
                Text(stringResource(if (fix == null) R.string.map_legend else R.string.map_legend_trilateration),
                    style = MaterialTheme.typography.bodySmall)
                positioning.approximatePosition?.let { position ->
                    Text(
                        stringResource(R.string.map_position_coordinates, position.xMeters, position.yMeters),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(if (fix == null) R.string.map_method else R.string.map_trilateration_method),
                        style = MaterialTheme.typography.bodySmall)
                }
                if (fix != null) {
                    Text(
                        stringResource(R.string.map_fit_diagnostics, fix.usedAnchorCount,
                            fix.rmsResidualMeters, fix.position.uncertaintyMeters ?: 0.0),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (fix.residuals.any { it.excluded }) {
                        Text(stringResource(R.string.map_outlier_note),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Text(stringResource(R.string.map_uncertainty_note),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    stringResource(R.string.map_calibration_summary,
                        calibration.rssiAtOneMeterDbm, calibration.pathLossExponent),
                    style = MaterialTheme.typography.titleSmall,
                )
                if (!calibration.measured) Text(stringResource(R.string.map_example_parameters))
                OutlinedButton(onClick = {
                    aText = calibration.rssiAtOneMeterDbm.toString()
                    nText = calibration.pathLossExponent.toString()
                    editingCalibration = !editingCalibration
                    calibrationError = null
                }) { Text(stringResource(R.string.map_adjust_calibration)) }
                if (editingCalibration) {
                    Text(stringResource(R.string.map_calibration_help), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = aText,
                        onValueChange = { aText = it; calibrationError = null },
                        label = { Text(stringResource(R.string.map_reference_rssi)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = nText,
                        onValueChange = { nText = it; calibrationError = null },
                        label = { Text(stringResource(R.string.map_path_loss_exponent)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    calibrationError?.let { error ->
                        Text(stringResource(when (error) {
                            CalibrationError.REFERENCE_RSSI -> R.string.map_error_reference
                            CalibrationError.EXPONENT -> R.string.map_error_exponent
                            CalibrationError.DATABASE -> R.string.map_error_save
                        }), color = MaterialTheme.colorScheme.error)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            scope.launch {
                                calibrationError = viewModel.saveCalibration(aText, nText)
                                if (calibrationError == null) editingCalibration = false
                            }
                        }) { Text(stringResource(R.string.map_save_calibration)) }
                        OutlinedButton(onClick = { editingCalibration = false }) {
                            Text(stringResource(R.string.cancel_edit))
                        }
                    }
                }
                Text(stringResource(R.string.map_ranges_title), style = MaterialTheme.typography.titleMedium)
                if (positioning.ranges.isEmpty()) Text(stringResource(R.string.map_ranges_empty))
            }
        }
        items(positioning.ranges.sortedBy(AnchorRange::distanceMeters), key = { it.accessPoint.bssid }) { range ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        range.accessPoint.ssid ?: stringResource(R.string.hidden_ssid),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(range.accessPoint.bssid)
                    Text(stringResource(R.string.map_range_value, range.sample.rssiDbm, range.distanceMeters))
                    fix?.residuals?.firstOrNull { it.anchorId == range.accessPoint.bssid }?.let { residual ->
                        Text(stringResource(if (residual.excluded) R.string.map_excluded_residual
                            else R.string.map_residual_value, residual.residualMeters))
                    }
                }
            }
        }
    }
}
