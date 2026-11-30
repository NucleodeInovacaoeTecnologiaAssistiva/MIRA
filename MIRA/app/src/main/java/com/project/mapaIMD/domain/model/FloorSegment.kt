package com.project.mapaIMD.domain.model

data class PlanePoint(val xMeters: Double, val yMeters: Double)

enum class FloorElementKind { WALL, DOOR }

data class FloorSegment(
    val id: Long,
    val kind: FloorElementKind,
    val start: PlanePoint,
    val end: PlanePoint,
)
