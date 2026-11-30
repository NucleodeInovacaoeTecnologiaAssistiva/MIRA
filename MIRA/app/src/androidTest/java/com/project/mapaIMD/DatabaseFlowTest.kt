package com.project.mapaIMD

import android.os.SystemClock
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.project.mapaIMD.data.database.AppDatabase
import com.project.mapaIMD.data.repository.KnownAccessPointRepository
import com.project.mapaIMD.data.repository.FloorPlanRepository
import com.project.mapaIMD.data.repository.ScanLogRepository
import com.project.mapaIMD.data.repository.RssiCalibrationRepository
import com.project.mapaIMD.data.wifi.WifiScanBatch
import com.project.mapaIMD.data.wifi.WifiScanStatus
import com.project.mapaIMD.domain.model.AccessPoint
import com.project.mapaIMD.domain.model.FloorElementKind
import com.project.mapaIMD.domain.model.PlanePoint
import com.project.mapaIMD.domain.model.WifiMeasurement
import com.project.mapaIMD.domain.positioning.RssiCalibration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseFlowTest {
    private lateinit var database: AppDatabase

    @Before
    fun openDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun closeDatabase() = database.close()

    @Test
    fun bssidKeepsItsLogNumberAndKnownApCanBeEditedAndRemoved() = runBlocking {
        val logs = ScanLogRepository(database)
        val known = KnownAccessPointRepository(database.knownAccessPointDao())
        val bssid = "AA:BB:CC:11:22:33"
        val measurement = WifiMeasurement(
            bssid = bssid,
            ssid = "Teste",
            rssiDbm = -48,
            frequencyMhz = 5_180,
            timestampElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos(),
            supportsRtt = true,
        )

        logs.record(WifiScanBatch(listOf(measurement), WifiScanStatus.UPDATED), 1_000L)
        logs.record(WifiScanBatch(listOf(measurement.copy(rssiDbm = -52)), WifiScanStatus.UPDATED), 2_000L)
        val history = logs.history.first()
        assertEquals(2, history.size)
        assertEquals(history[0].readings.single().apNumber, history[1].readings.single().apNumber)
        assertTrue(history[0].readings.single().apNumber > 0)
        assertEquals(-52, logs.availableAccessPoints.first().single().rssiDbm)

        known.save(AccessPoint(bssid, "Teste", 3.5, 8.2, 5_180, true))
        assertEquals(3.5, known.accessPoints.first().single().xMeters, 0.0)
        assertTrue(known.exists(bssid))
        assertTrue(known.coordinatesUsedByAnother(3.5, 8.2, "AA:BB:CC:44:55:66"))
        known.save(AccessPoint(bssid, "Teste", 4.0, 8.2, 5_180, true))
        assertEquals(4.0, known.accessPoints.first().single().xMeters, 0.0)
        known.delete(bssid)
        assertTrue(known.accessPoints.first().isEmpty())
        assertEquals(2, logs.history.first().size)
    }

    @Test
    fun floorPlanStoresWallsDoorsAndExtent() = runBlocking {
        val plan = FloorPlanRepository(database.floorPlanDao())
        plan.add(FloorElementKind.WALL, PlanePoint(-4.0, 1.0), PlanePoint(4.0, 1.0))
        plan.add(FloorElementKind.DOOR, PlanePoint(-0.5, 1.0), PlanePoint(0.5, 1.0))
        plan.setExtent(25)
        assertEquals(2, plan.segments.first().size)
        assertEquals(FloorElementKind.DOOR, plan.segments.first().last().kind)
        assertEquals(25, plan.extentMeters.first())
        plan.undo()
        assertEquals(1, plan.segments.first().size)
    }

    @Test
    fun calibrationPersistsWithoutChangingFloorPlan() = runBlocking {
        val plan = FloorPlanRepository(database.floorPlanDao())
        val calibration = RssiCalibrationRepository(database.rssiCalibrationDao())
        plan.add(FloorElementKind.WALL, PlanePoint(0.0, 0.0), PlanePoint(3.0, 0.0))
        calibration.save(RssiCalibration(-47, 2.8, measured = true))
        assertEquals(-47, calibration.calibration.first().rssiAtOneMeterDbm)
        assertEquals(2.8, calibration.calibration.first().pathLossExponent, 0.0001)
        assertEquals(1, plan.segments.first().size)
    }
}
