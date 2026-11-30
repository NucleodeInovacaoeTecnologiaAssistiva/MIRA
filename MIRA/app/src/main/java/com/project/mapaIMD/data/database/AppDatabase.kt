package com.project.mapaIMD.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.AutoMigration
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SeenAccessPointEntity::class,
        ScanSessionEntity::class,
        ScanReadingEntity::class,
        KnownAccessPointEntity::class,
        FloorSegmentEntity::class,
        FloorPlanConfigEntity::class,
        RssiCalibrationEntity::class,
    ],
    version = 3,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scanLogDao(): ScanLogDao
    abstract fun knownAccessPointDao(): KnownAccessPointDao
    abstract fun floorPlanDao(): FloorPlanDao
    abstract fun rssiCalibrationDao(): RssiCalibrationDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "mapaimd.db",
            ).build().also { instance = it }
        }
    }
}
