package com.mathtugofwar.app

import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.mathtugofwar.app.domain.friendlyDeviceName
import com.mathtugofwar.app.net.NearbyConnectionsTransport
import com.mathtugofwar.app.net.nearbyRuntimePermissions
import com.mathtugofwar.app.settings.SharedPreferencesUsernameStore
import com.mathtugofwar.app.settings.effectiveDisplayName
import com.mathtugofwar.app.sound.AndroidSoundEffects
import com.mathtugofwar.app.stats.SharedPreferencesStatsStore
import com.mathtugofwar.app.ui.theme.MathTugOfWarTheme

/** Nearby Connections service id; both devices must advertise/discover under the same one. */
private const val NEARBY_SERVICE_ID = "com.mathtugofwar.app"

class MainActivity : ComponentActivity() {

    // Created in onCreate, torn down in onDestroy.
    private var transport: NearbyConnectionsTransport? = null
    private var soundEffects: AndroidSoundEffects? = null

    // The lobby's callback for the permission prompt currently on screen, if any.
    private var pendingPermissionResult: ((granted: Boolean) -> Unit)? = null

    // Registered unconditionally during construction, as the Activity Result API requires.
    // The lint suppression: play-services pulls in androidx.fragment 1.1.0, and lint flags any
    // registerForActivityResult while fragment < 1.3.0 is on the classpath. That bug only affects
    // FragmentActivity/Fragment callers; this is a plain ComponentActivity, which handles the result
    // itself.
    @SuppressLint("InvalidFragmentVersionForActivityResult")
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val callback = pendingPermissionResult
        pendingPermissionResult = null
        callback?.invoke(results.isNotEmpty() && results.values.all { it })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // The app is light-themed only (no dark mode), so system bar icons must stay dark
        // regardless of the device's system dark-mode setting -- enableEdgeToEdge()'s default
        // SystemBarStyle.auto follows system dark mode and would otherwise draw white (invisible)
        // icons over this screen's light backgrounds.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(TRANSPARENT, TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(TRANSPARENT, TRANSPARENT),
        )
        // A fresh friendly name per launch (e.g. "Fox 42"): unlike Build.MODEL, it tells two
        // identical phones apart in the pairing list and the host's confirmation dialog. Used only
        // as a fallback until the player chooses their own username (see UsernameStore).
        val fallbackDisplayName = friendlyDeviceName()
        val usernameStore = SharedPreferencesUsernameStore(this)
        val initialDisplayName = effectiveDisplayName(usernameStore.username.value, fallbackDisplayName)
        val transport = NearbyConnectionsTransport(this, NEARBY_SERVICE_ID, localEndpointName = initialDisplayName)
        val soundEffects = AndroidSoundEffects(this)
        val statsStore = SharedPreferencesStatsStore(this)
        this.transport = transport
        this.soundEffects = soundEffects
        setContent {
            // Keeps the real transport's advertised name in step with the player's chosen
            // username, so a change in Settings takes effect on this device's *next* Host/Join
            // attempt without needing to restart the app.
            val username by usernameStore.username.collectAsState()
            val displayName = effectiveDisplayName(username, fallbackDisplayName)
            LaunchedEffect(displayName) { transport.updateLocalEndpointName(displayName) }
            MathTugOfWarTheme {
                Surface {
                    MathTugOfWarApp(
                        transport = transport,
                        soundEffects = soundEffects,
                        statsStore = statsStore,
                        usernameStore = usernameStore,
                        onQuit = ::finish,
                        localDisplayName = fallbackDisplayName,
                        requestPermissions = ::requestNearbyPermissions,
                    )
                }
            }
        }
    }

    /**
     * Hangs up and frees audio. The manifest locks orientation and handles config changes in place,
     * so this normally runs only when the activity is finishing. It disconnects even when it isn't
     * (e.g. the system destroyed a backgrounded activity): the session's state lives only in this
     * activity's composition, so a recreated activity starts over at the lobby with a new transport
     * anyway, and hanging up lets the other phone show "Connection lost" instead of freezing.
     */
    override fun onDestroy() {
        transport?.disconnect()
        soundEffects?.release()
        super.onDestroy()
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
