package com.mathtugofwar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.mathtugofwar.app.net.NearbyConnectionsTransport
import com.mathtugofwar.app.sound.AndroidSoundEffects

/** Nearby Connections service id; both devices must advertise/discover under the same one. */
private const val NEARBY_SERVICE_ID = "com.mathtugofwar.app"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transport = NearbyConnectionsTransport(this, NEARBY_SERVICE_ID)
        val soundEffects = AndroidSoundEffects(this)
        setContent {
            MaterialTheme {
                Surface {
                    MathTugOfWarApp(transport, soundEffects)
                }
            }
        }
    }
}
