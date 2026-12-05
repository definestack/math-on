package com.mathtugofwar.app

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.mathtugofwar.app.domain.friendlyDeviceName
import com.mathtugofwar.app.net.NearbyConnectionsTransport
import com.mathtugofwar.app.net.nearbyRuntimePermissions
import com.mathtugofwar.app.sound.AndroidSoundEffects

/** Nearby Connections service id; both devices must advertise/discover under the same one. */
private const val NEARBY_SERVICE_ID = "com.mathtugofwar.app"

class MainActivity : ComponentActivity() {

    // The lobby's callback for the permission prompt currently on screen, if any.
    private var pendingPermissionResult: ((granted: Boolean) -> Unit)? = null

    // Registered unconditionally during construction, as the Activity Result API requires.
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val callback = pendingPermissionResult
        pendingPermissionResult = null
        callback?.invoke(results.isNotEmpty() && results.values.all { it })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A fresh friendly name per launch (e.g. "Fox 42"): unlike Build.MODEL, it tells two
        // identical phones apart in the pairing list and the host's confirmation dialog.
        val displayName = friendlyDeviceName()
        val transport = NearbyConnectionsTransport(this, NEARBY_SERVICE_ID, localEndpointName = displayName)
        val soundEffects = AndroidSoundEffects(this)
        setContent {
            MaterialTheme {
                Surface {
                    MathTugOfWarApp(
                        transport = transport,
                        soundEffects = soundEffects,
                        onQuit = ::finish,
                        localDisplayName = displayName,
                        requestPermissions = ::requestNearbyPermissions,
                    )
                }
            }
        }
    }

    /**
     * Ensures every Nearby runtime permission for this Android version is granted, prompting for
     * the missing ones, then reports the outcome to [onResult] (on the main thread).
     */
    private fun requestNearbyPermissions(onResult: (granted: Boolean) -> Unit) {
        val missing = nearbyRuntimePermissions().filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            onResult(true)
            return
        }
        pendingPermissionResult = onResult
        permissionLauncher.launch(missing.toTypedArray())
    }
}
