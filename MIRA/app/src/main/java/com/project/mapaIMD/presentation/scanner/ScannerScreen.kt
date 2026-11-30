package com.project.mapaIMD.presentation.scanner

import android.content.Intent
import android.Manifest
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.mapaIMD.R
import com.project.mapaIMD.data.wifi.WifiPermissions
import com.project.mapaIMD.domain.model.WifiMeasurement
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay

@Composable
fun ScannerScreen() {
    val context = LocalContext.current
    val factory = remember(context) { ScannerViewModel.factory(context.applicationContext) }
    val viewModel: ScannerViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        viewModel.refreshPrerequisites()
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) viewModel.scan()
    }

    LaunchedEffect(viewModel) { viewModel.refreshPrerequisites() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPrerequisites() }

    var nowNanos by remember { mutableLongStateOf(SystemClock.elapsedRealtimeNanos()) }
    LaunchedEffect(state.measurements) {
        while (state.measurements.isNotEmpty()) {
            nowNanos = SystemClock.elapsedRealtimeNanos()
            delay(5_000)
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.scanner_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (state.rttSupportedByDevice) {
                    stringResource(R.string.rtt_device_supported)
                } else {
                    stringResource(R.string.rtt_device_unavailable)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))

            Text(statusText(state), style = MaterialTheme.typography.bodyLarge)
            state.notice?.let { notice ->
                Spacer(Modifier.height(4.dp))
                Text(noticeText(notice), style = MaterialTheme.typography.bodyMedium)
            }
            if (state.logSaveFailed) {
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.log_save_failed),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = state.phase != ScannerPhase.SCANNING,
                    onClick = {
                        if (state.phase == ScannerPhase.NEEDS_PERMISSION) {
                            permissionLauncher.launch(WifiPermissions.scanRuntimePermissions.toTypedArray())
                        } else {
                            viewModel.scan()
                        }
                    },
                ) {
                    Text(
                        stringResource(
                            if (state.phase == ScannerPhase.NEEDS_PERMISSION) {
                                R.string.grant_location
                            } else {
                                R.string.scan_now
                            },
                        ),
                    )
                }
                when (state.phase) {
                    ScannerPhase.NEEDS_PERMISSION -> SettingsButton(R.string.open_app_settings) {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    }
                    ScannerPhase.WIFI_OFF -> SettingsButton(R.string.open_wifi_settings) {
                        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                    }
                    ScannerPhase.LOCATION_OFF -> SettingsButton(R.string.open_location_settings) {
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                    else -> Unit
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.found_access_points, state.measurements.size),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.measurements) { measurement ->
                    AccessPointCard(measurement, nowNanos)
                }
            }
        }
    }
}

@Composable
private fun SettingsButton(label: Int, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) { Text(stringResource(label)) }
}

@Composable
private fun AccessPointCard(measurement: WifiMeasurement, nowNanos: Long) {
    val ageNanos = (nowNanos - measurement.timestampElapsedRealtimeNanos).coerceAtLeast(0L)
    val ageSeconds = ageNanos / 1_000_000_000L
    val observedAtMillis = System.currentTimeMillis() - ageNanos / 1_000_000L
    val observedAt = remember(observedAtMillis / 1_000L) {
        DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(observedAtMillis))
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                measurement.ssid ?: stringResource(R.string.hidden_ssid),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(stringResource(R.string.bssid_value, measurement.bssid))
            Text(stringResource(R.string.signal_value, measurement.rssiDbm))
            Text(
                stringResource(
                    R.string.frequency_value,
                    measurement.frequencyMhz,
                    bandLabel(measurement.frequencyMhz),
                ),
            )
            Text(stringResource(R.string.reading_time_value, observedAt, ageSeconds))
            Text(
                if (measurement.supportsRtt == true) {
                    stringResource(R.string.rtt_ap_supported)
                } else {
                    stringResource(R.string.rtt_ap_not_advertised)
                },
            )
            if (ageSeconds >= 60) {
                Text(
                    stringResource(R.string.stale_measurement),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun bandLabel(frequencyMhz: Int): String = when (frequencyMhz) {
    in 2_400..2_500 -> stringResource(R.string.band_24)
    in 4_900..5_924 -> stringResource(R.string.band_5)
    in 5_925..7_125 -> stringResource(R.string.band_6)
    else -> stringResource(R.string.band_other)
}

@Composable
private fun statusText(state: ScannerUiState): String = when (state.phase) {
    ScannerPhase.IDLE -> stringResource(R.string.scan_prompt)
    ScannerPhase.NEEDS_PERMISSION -> stringResource(R.string.permission_needed)
    ScannerPhase.WIFI_OFF -> stringResource(R.string.wifi_disabled)
    ScannerPhase.LOCATION_OFF -> stringResource(R.string.location_disabled)
    ScannerPhase.SCANNING -> stringResource(R.string.scanning)
    ScannerPhase.RESULTS -> stringResource(R.string.scan_results)
    ScannerPhase.EMPTY -> stringResource(R.string.no_access_points)
    ScannerPhase.ERROR -> stringResource(R.string.scan_failed)
}

@Composable
private fun noticeText(notice: ScanNotice): String = when (notice) {
    ScanNotice.FRESH -> stringResource(R.string.fresh_results)
    ScanNotice.OLD_RESULTS -> stringResource(R.string.old_results)
    ScanNotice.REQUEST_REJECTED -> stringResource(R.string.scan_rejected)
    ScanNotice.TIMED_OUT -> stringResource(R.string.scan_timeout)
    ScanNotice.WAIT_BEFORE_RETRY -> stringResource(R.string.scan_wait)
    ScanNotice.FAILED -> stringResource(R.string.scan_failed_detail)
}
