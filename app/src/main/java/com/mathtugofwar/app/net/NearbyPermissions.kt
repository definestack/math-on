package com.mathtugofwar.app.net

import android.Manifest
import android.annotation.SuppressLint
import android.os.Build

/**
 * The runtime ("dangerous") permissions Nearby Connections needs on a device running [sdkInt],
 * which must be granted before [ConnectionTransport.startHosting]/[ConnectionTransport.startDiscovery]
 * can work. Without them Nearby fails the start call with a `MISSING_PERMISSION_*` status.
 *
 * Mirrors the Nearby Connections setup guide and the `maxSdkVersion` scoping in the manifest:
 * - Android 8-11 (26-30): location only (the legacy BLUETOOTH/BLUETOOTH_ADMIN/Wi-Fi state
 *   permissions are install-time).
 * - Android 12/12L (31-32): the "Nearby devices" Bluetooth trio, plus location for Wi-Fi.
 * - Android 13+ (33+): the Bluetooth trio plus NEARBY_WIFI_DEVICES, which replaces location.
 *
 * The constants are inlined at compile time, so naming a newer API level's permission on an
 * older device is safe; it is just never returned there.
 */
@SuppressLint("InlinedApi")
fun nearbyRuntimePermissions(sdkInt: Int = Build.VERSION.SDK_INT): List<String> {
    val bluetooth = listOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_ADVERTISE,
        Manifest.permission.BLUETOOTH_CONNECT,
    )
    val location = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )
    return when {
        sdkInt >= Build.VERSION_CODES.TIRAMISU -> bluetooth + Manifest.permission.NEARBY_WIFI_DEVICES
        sdkInt >= Build.VERSION_CODES.S -> bluetooth + location
        else -> location
    }
}
