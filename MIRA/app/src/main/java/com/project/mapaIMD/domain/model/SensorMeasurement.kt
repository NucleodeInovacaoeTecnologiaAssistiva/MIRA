package com.project.mapaIMD.domain.model

enum class SensorKind {
    ACCELERATION,
    ANGULAR_VELOCITY,
    ORIENTATION,
    STEP_DETECTED,
    STEP_COUNT,
    MAGNETIC_FIELD,
}

/** Valores usam as unidades nativas do sensor, documentadas pelo adaptador de coleta. */
data class SensorMeasurement(
    val kind: SensorKind,
    val values: List<Float>,
    val timestampElapsedRealtimeNanos: Long,
)
