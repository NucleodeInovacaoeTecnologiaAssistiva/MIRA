package com.project.mapaIMD.data.wifi

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** Permissões de execução; ACCESS_WIFI_STATE e CHANGE_WIFI_STATE são normais. */
object WifiPermissions {
    val scanRuntimePermissions: List<String> = listOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION,
    )

    val rttRuntimePermissions: List<String>
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            scanRuntimePermissions + Manifest.permission.NEARBY_WIFI_DEVICES
        } else {
            scanRuntimePermissions
        }

    fun missingScanPermissions(context: Context): List<String> =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION).filter { permission ->
            context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED
        }

    fun missingRttPermissions(context: Context): List<String> =
        rttRuntimePermissions.filter { permission ->
            context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED
        }
}
