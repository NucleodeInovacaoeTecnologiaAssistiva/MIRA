package com.project.mapaIMD.data.wifi

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.project.mapaIMD.domain.model.WifiMeasurement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class AndroidWifiScanner(context: Context) : WifiScanner {
    private val appContext = context.applicationContext
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    override suspend fun scan(): WifiScanBatch = withContext(Dispatchers.Main.immediate) {
        val status = withTimeoutOrNull(SCAN_TIMEOUT_MS) {
            callbackFlow {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context, intent: Intent) {
                        if (intent.action == WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) {
                            val updated = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false)
                            trySend(
                                if (updated) WifiScanStatus.UPDATED
                                else WifiScanStatus.RESULTS_NOT_UPDATED,
                            )
                        }
                    }
                }

                ContextCompat.registerReceiver(
                    appContext,
                    receiver,
                    IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION),
                    ContextCompat.RECEIVER_EXPORTED,
                )
                val accepted = try {
                    @Suppress("DEPRECATION")
                    wifiManager.startScan()
                } catch (error: Exception) {
                    appContext.unregisterReceiver(receiver)
                    throw error
                }
                if (!accepted) trySend(WifiScanStatus.REQUEST_REJECTED)
                awaitClose { appContext.unregisterReceiver(receiver) }
            }.first()
        } ?: WifiScanStatus.TIMED_OUT

        if (appContext.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            throw SecurityException("Localização precisa necessária para ler o scan Wi-Fi")
        }
        // Mesmo após um broadcast, o sistema pode devolver o último conjunto conhecido.
        WifiScanBatch(
            measurements = wifiManager.scanResults.map { it.toMeasurement() }
                .sortedByDescending(WifiMeasurement::rssiDbm),
            status = status,
        )
    }

    private fun ScanResult.toMeasurement(): WifiMeasurement = WifiMeasurement(
        bssid = BSSID.orEmpty(),
        ssid = SSID.takeUnless(String::isBlank),
        rssiDbm = level,
        frequencyMhz = frequency,
        timestampElapsedRealtimeNanos = timestamp * 1_000L,
        supportsRtt = is80211mcResponder ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && is80211azNtbResponder),
    )

    private companion object {
        const val SCAN_TIMEOUT_MS = 15_000L
    }
}
