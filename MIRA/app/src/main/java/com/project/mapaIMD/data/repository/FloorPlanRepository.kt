package com.project.mapaIMD.data.repository

import com.project.mapaIMD.data.database.FloorPlanConfigEntity
import com.project.mapaIMD.data.database.FloorPlanDao
import com.project.mapaIMD.data.database.FloorSegmentEntity
import com.project.mapaIMD.domain.model.FloorElementKind
import com.project.mapaIMD.domain.model.FloorSegment
import com.project.mapaIMD.domain.model.PlanePoint
import kotlinx.coroutines.flow.map

class FloorPlanRepository(private val dao: FloorPlanDao) {
    val segments = dao.observeSegments().map { rows ->
        rows.map { row ->
            FloorSegment(
                id = row.id,
                kind = FloorElementKind.valueOf(row.kind),
                start = PlanePoint(row.startX, row.startY),
                end = PlanePoint(row.endX, row.endY),
            )
        }
    }
    val extentMeters = dao.observeConfig().map { it?.extentMeters ?: 10 }

    suspend fun add(kind: FloorElementKind, start: PlanePoint, end: PlanePoint) {
        require(start.xMeters.isFinite() && start.yMeters.isFinite())
        require(end.xMeters.isFinite() && end.yMeters.isFinite())
        require(kotlin.math.hypot(end.xMeters - start.xMeters, end.yMeters - start.yMeters) >= 0.1)
        dao.insert(FloorSegmentEntity(
            kind = kind.name,
            startX = start.xMeters,
            startY = start.yMeters,
            endX = end.xMeters,
            endY = end.yMeters,
        ))
    }

    suspend fun setExtent(meters: Int) {
        require(meters in 10..200 && meters % 5 == 0)
        dao.saveConfig(FloorPlanConfigEntity(extentMeters = meters))
    }

    suspend fun delete(id: Long) = dao.delete(id)
    suspend fun undo() = dao.deleteLast()
    suspend fun clear() = dao.clear()
}
