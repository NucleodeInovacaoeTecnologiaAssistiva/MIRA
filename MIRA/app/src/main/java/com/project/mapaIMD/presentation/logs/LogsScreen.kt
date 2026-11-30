package com.project.mapaIMD.presentation.logs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.mapaIMD.R
import com.project.mapaIMD.data.repository.LoggedReading
import com.project.mapaIMD.data.repository.LoggedScan
import java.text.DateFormat
import java.util.Date

@Composable
fun LogsScreen() {
    val context = LocalContext.current
    val factory = remember(context) { LogsViewModel.factory(context.applicationContext) }
    val viewModel: LogsViewModel = viewModel(factory = factory)
    val history by viewModel.history.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(stringResource(R.string.logs_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.logs_explanation), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
        if (history.isEmpty()) {
            Text(stringResource(R.string.logs_empty), style = MaterialTheme.typography.bodyLarge)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(history, key = LoggedScan::id) { scan -> ScanCard(scan) }
            }
        }
    }
}

@Composable
private fun ScanCard(scan: LoggedScan) {
    var expanded by rememberSaveable(scan.id) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                stringResource(R.string.log_scan_number, scan.id),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(formatDateTime(scan.startedAtEpochMillis))
            Text(scanStatus(scan.status))
            Text(stringResource(R.string.log_readings_count, scan.readings.size))
            Text(
                stringResource(if (expanded) R.string.log_collapse else R.string.log_expand),
                color = MaterialTheme.colorScheme.primary,
            )
            if (expanded) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                if (scan.readings.isEmpty()) {
                    Text(stringResource(R.string.log_no_readings))
                } else {
                    scan.readings.forEach { reading ->
                        ReadingDetails(reading)
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingDetails(reading: LoggedReading) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            stringResource(R.string.log_ap_number, reading.apNumber),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(reading.ssid ?: stringResource(R.string.hidden_ssid))
        Text(stringResource(R.string.bssid_value, reading.bssid))
        Text(stringResource(R.string.signal_value, reading.rssiDbm))
        Text(stringResource(R.string.log_frequency, reading.frequencyMhz))
        Text(stringResource(R.string.log_observed_at, formatDateTime(reading.observedAtEpochMillis)))
        Text(
            stringResource(
                if (reading.supportsRtt == true) R.string.rtt_ap_supported
                else R.string.rtt_ap_not_advertised,
            ),
        )
    }
}

@Composable
private fun scanStatus(status: String): String = when (status) {
    "UPDATED" -> stringResource(R.string.log_status_updated)
    "RESULTS_NOT_UPDATED" -> stringResource(R.string.log_status_old)
    "REQUEST_REJECTED" -> stringResource(R.string.log_status_rejected)
    "TIMED_OUT" -> stringResource(R.string.log_status_timeout)
    "PERMISSION_REVOKED" -> stringResource(R.string.log_status_permission)
    else -> stringResource(R.string.log_status_error)
}

private fun formatDateTime(epochMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(epochMillis))
