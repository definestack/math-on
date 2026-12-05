package com.mathtugofwar.app.net

import org.junit.Assert.assertEquals
import org.junit.Test

class NearbyPermissionsTest {

    private val location = setOf(
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION",
    )
    private val bluetooth = setOf(
        "android.permission.BLUETOOTH_SCAN",
        "android.permission.BLUETOOTH_ADVERTISE",
        "android.permission.BLUETOOTH_CONNECT",
    )

    @Test
    fun `before Android 12 only location is a runtime permission`() {
        assertEquals(location, nearbyRuntimePermissions(26).toSet())
        assertEquals(location, nearbyRuntimePermissions(30).toSet())
    }

    @Test
    fun `Android 12 and 12L need the nearby-devices Bluetooth trio plus location`() {
        assertEquals(bluetooth + location, nearbyRuntimePermissions(31).toSet())
        assertEquals(bluetooth + location, nearbyRuntimePermissions(32).toSet())
    }

    @Test
    fun `Android 13 and later swap location for NEARBY_WIFI_DEVICES`() {
        val expected = bluetooth + "android.permission.NEARBY_WIFI_DEVICES"
        assertEquals(expected, nearbyRuntimePermissions(33).toSet())
        assertEquals(expected, nearbyRuntimePermissions(35).toSet())
    }
}
