package com.project.mapaIMD.domain.model

/** Coleta bruta em uma posição conhecida; estatísticas serão geradas no mapeamento. */
data class WifiFingerprint(
    val position: Position,
    val measurements: List<WifiMeasurement>,
    val capturedAtEpochMillis: Long,
)
