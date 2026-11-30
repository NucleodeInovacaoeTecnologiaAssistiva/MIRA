package com.project.mapaIMD.data.wifi

import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build

interface WifiPrerequisites {
    fun hasScanPermission(): Boolean
    fun isWifiEnabled(): Boolean
    fun isLocationEnabled(): Boolean
    fun isRttSupported(): Boolean
}

class AndroidWifiPrerequisites(context: Context) : WifiPrerequisites {
    private val appContext = context.applicationContext
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    override fun hasScanPermission(): Boolean = WifiPermissions.missingScanPermissions(appContext).isEmpty()

    override fun isWifiEnabled(): Boolean = wifiManager.isWifiEnabled

    override fun isLocationEnabled(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            locationManager.isLocationEnabled
        } else {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }

    override fun isRttSupported(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT)
}
