package com.project.mapaIMD.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "floor_segments")
data class FloorSegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val startX: Double,
    val startY: Double,
    val endX: Double,
    val endY: Double,
)

@Entity(tableName = "floor_plan_config")
data class FloorPlanConfigEntity(
    @PrimaryKey val id: Int = 1,
    val extentMeters: Int = 10,
)
