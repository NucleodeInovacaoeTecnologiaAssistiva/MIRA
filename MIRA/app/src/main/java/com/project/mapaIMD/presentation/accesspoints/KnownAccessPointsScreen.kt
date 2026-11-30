package com.project.mapaIMD.presentation.accesspoints

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.mapaIMD.R
import com.project.mapaIMD.data.repository.AvailableAccessPoint
import com.project.mapaIMD.domain.model.AccessPoint
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun KnownAccessPointsScreen() {
    val context = LocalContext.current
    val factory = remember(context) { KnownAccessPointsViewModel.factory(context.applicationContext) }
    val viewModel: KnownAccessPointsViewModel = viewModel(factory = factory)
    val accessPoints by viewModel.accessPoints.collectAsStateWithLifecycle()
    val availableAccessPoints by viewModel.availableAccessPoints.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var editingBssid by rememberSaveable { mutableStateOf<String?>(null) }
    var bssid by rememberSaveable { mutableStateOf("") }
    var ssid by rememberSaveable { mutableStateOf("") }
    var xMeters by rememberSaveable { mutableStateOf("") }
    var yMeters by rememberSaveable { mutableStateOf("") }
    var frequencyMhz by rememberSaveable { mutableStateOf("") }
    var supportsRtt by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var formError by remember { mutableStateOf<AccessPointFormError?>(null) }
    var deleting by remember { mutableStateOf<AccessPoint?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun clearForm() {
        editingBssid = null
        bssid = ""
        ssid = ""
        xMeters = ""
        yMeters = ""
        frequencyMhz = ""
        supportsRtt = null
        formError = null
    }

    fun edit(accessPoint: AccessPoint) {
        editingBssid = accessPoint.bssid
        bssid = accessPoint.bssid
        ssid = accessPoint.ssid.orEmpty()
        xMeters = accessPoint.xMeters.toString()
        yMeters = accessPoint.yMeters.toString()
        frequencyMhz = accessPoint.frequencyMhz?.toString().orEmpty()
        supportsRtt = accessPoint.supportsRtt
        formError = null
    }

    fun choose(accessPoint: AvailableAccessPoint) {
        if (bssid != accessPoint.bssid) {
            xMeters = ""
            yMeters = ""
        }
        bssid = accessPoint.bssid
        ssid = accessPoint.ssid.orEmpty()
        frequencyMhz = accessPoint.frequencyMhz.toString()
        supportsRtt = accessPoint.supportsRtt
        formError = null
        showPicker = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.known_aps_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.known_aps_explanation))
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(
                        if (editingBssid == null) R.string.add_access_point else R.string.edit_access_point,
                    ),
                    style = MaterialTheme.typography.titleLarge,
                )
                OutlinedButton(
                    onClick = { showPicker = true },
                    enabled = editingBssid == null && availableAccessPoints.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.choose_detected_ap)) }
                if (availableAccessPoints.isEmpty() && editingBssid == null) {
                    Text(stringResource(R.string.no_detected_aps), style = MaterialTheme.typography.bodyMedium)
                }
                if (bssid.isNotBlank()) {
                    Text(ssid.ifBlank { stringResource(R.string.hidden_ssid) }, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.bssid_value, bssid))
                    if (frequencyMhz.isNotBlank()) {
                        Text(stringResource(R.string.log_frequency, frequencyMhz.toIntOrNull() ?: 0))
                    }
                }
                Spacer(Modifier.height(8.dp))
                CoordinatePlane(
                    xMeters = xMeters.replace(',', '.').toDoubleOrNull(),
                    yMeters = yMeters.replace(',', '.').toDoubleOrNull(),
                    knownAccessPoints = accessPoints,
                    editingBssid = editingBssid,
                    onPointSelected = { x, y ->
                        xMeters = String.format(Locale.US, "%.2f", x)
                        yMeters = String.format(Locale.US, "%.2f", y)
                        formError = null
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = xMeters,
                        onValueChange = { xMeters = it; formError = null },
                        label = { Text(stringResource(R.string.ap_x_meters)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = yMeters,
                        onValueChange = { yMeters = it; formError = null },
                        label = { Text(stringResource(R.string.ap_y_meters)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                formError?.let { error ->
                    Text(
                        stringResource(errorMessage(error)),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !saving,
                        onClick = {
                            saving = true
                            scope.launch {
                                formError = viewModel.save(
                                    AccessPointDraft(
                                        bssid = bssid,
                                        ssid = ssid,
                                        xMeters = xMeters,
                                        yMeters = yMeters,
                                        frequencyMhz = frequencyMhz,
                                        supportsRtt = supportsRtt,
                                    ),
                                    editingBssid,
                                )
                                saving = false
                                if (formError == null) clearForm()
                            }
                        },
                    ) { Text(stringResource(R.string.save_access_point)) }
                    if (editingBssid != null) {
                        OutlinedButton(onClick = ::clearForm) {
                            Text(stringResource(R.string.cancel_edit))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.known_aps_count, accessPoints.size),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (accessPoints.isEmpty()) Text(stringResource(R.string.no_known_aps))
            }
        }
        items(accessPoints, key = AccessPoint::bssid) { accessPoint ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        accessPoint.ssid ?: stringResource(R.string.hidden_ssid),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(R.string.bssid_value, accessPoint.bssid))
                    Text(stringResource(R.string.ap_coordinates, accessPoint.xMeters, accessPoint.yMeters))
                    accessPoint.frequencyMhz?.let { frequency ->
                        Text(stringResource(R.string.log_frequency, frequency))
                    }
                    Text(
                        stringResource(
                            when (accessPoint.supportsRtt) {
                                true -> R.string.rtt_ap_supported
                                false -> R.string.rtt_ap_not_advertised
                                null -> R.string.ap_rtt_unknown_label
                            },
                        ),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { edit(accessPoint) }) {
                            Text(stringResource(R.string.edit_action))
                        }
                        TextButton(onClick = { deleting = accessPoint }) {
                            Text(stringResource(R.string.delete_action))
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        AccessPointPicker(
            accessPoints = availableAccessPoints.filter { candidate ->
                accessPoints.none { it.bssid == candidate.bssid }
            },
            onSelect = ::choose,
            onDismiss = { showPicker = false },
        )
    }

    deleting?.let { accessPoint ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_ap_title)) },
            text = { Text(stringResource(R.string.delete_ap_message, accessPoint.bssid)) },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    scope.launch {
                        if (viewModel.delete(accessPoint.bssid) && editingBssid == accessPoint.bssid) {
                            clearForm()
                        }
                    }
                }) { Text(stringResource(R.string.delete_action)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel_edit)) }
            },
        )
    }
}

@Composable
private fun AccessPointPicker(
    accessPoints: List<AvailableAccessPoint>,
    onSelect: (AvailableAccessPoint) -> Unit,
    onDismiss: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    val matching = accessPoints.filter { accessPoint ->
        search.isBlank() || accessPoint.bssid.contains(search, ignoreCase = true) ||
            accessPoint.ssid.orEmpty().contains(search, ignoreCase = true) ||
            accessPoint.apNumber.toString().contains(search)
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.choose_ap_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.choose_ap_help), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text(stringResource(R.string.search_aps)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (matching.isEmpty()) {
                    Text(stringResource(if (accessPoints.isEmpty()) R.string.all_aps_registered else R.string.no_matching_aps))
                } else {
                    LazyColumn(Modifier.heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(matching, key = AvailableAccessPoint::bssid) { accessPoint ->
                            Column(
                                Modifier.fillMaxWidth().clickable { onSelect(accessPoint) }.padding(vertical = 10.dp),
                            ) {
                                Text(
                                    stringResource(R.string.detected_ap_label, accessPoint.apNumber,
                                        accessPoint.ssid ?: stringResource(R.string.hidden_ssid)),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(accessPoint.bssid, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    stringResource(R.string.detected_ap_signal, accessPoint.rssiDbm, accessPoint.frequencyMhz),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_edit)) }
            }
        }
    }
}

private fun errorMessage(error: AccessPointFormError): Int = when (error) {
    AccessPointFormError.BSSID -> R.string.error_bssid
    AccessPointFormError.DUPLICATE_BSSID -> R.string.error_duplicate_bssid
    AccessPointFormError.DUPLICATE_COORDINATES -> R.string.error_duplicate_coordinates
    AccessPointFormError.X -> R.string.error_x
    AccessPointFormError.Y -> R.string.error_y
    AccessPointFormError.FREQUENCY -> R.string.error_frequency
    AccessPointFormError.DATABASE -> R.string.error_database
}
