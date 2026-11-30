package com.project.mapaIMD.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Número sequencial de leitura associado permanentemente ao BSSID. */
@Entity(tableName = "seen_access_points", indices = [Index(value = ["bssid"], unique = true)])
data class SeenAccessPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bssid: String,
)
