package com.project.mapaIMD.domain.model

/** AP cadastrado fisicamente; BSSID é a identidade, SSID é apenas um rótulo. */
data class AccessPoint(
    val bssid: String,
    val ssid: String?,
    val xMeters: Double,
    val yMeters: Double,
    val frequencyMhz: Int? = null,
    val supportsRtt: Boolean? = null,
)
