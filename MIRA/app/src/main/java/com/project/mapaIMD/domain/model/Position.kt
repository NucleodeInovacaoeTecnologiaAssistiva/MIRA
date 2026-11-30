package com.project.mapaIMD.domain.model

/** Posição no único andar, em metros a partir da origem da planta. */
data class Position(
    val xMeters: Double,
    val yMeters: Double,
    val uncertaintyMeters: Double? = null,
    val timestampElapsedRealtimeNanos: Long? = null,
)
