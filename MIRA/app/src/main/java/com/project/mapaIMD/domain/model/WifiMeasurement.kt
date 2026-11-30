package com.project.mapaIMD.domain.model

/** Leitura de um AP; o adaptador Android converte o timestamp do scan para nanos. */
data class WifiMeasurement(
    val bssid: String,
    val ssid: String?,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val timestampElapsedRealtimeNanos: Long,
    val supportsRtt: Boolean? = null,
)
