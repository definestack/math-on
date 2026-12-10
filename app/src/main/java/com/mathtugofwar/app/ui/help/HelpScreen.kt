package com.mathtugofwar.app.ui.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.PlankText
import com.mathtugofwar.app.ui.theme.WoodenPlank

/**
 * Explains the happy path for both ways to play, reachable from Settings: a short vs-Computer
 * summary and a step-by-step vs-Friend walkthrough (Host/Join, picking a friend from the list,
 * confirming the matching pairing code). Deliberately stays happy-path only -- permission/start
 * failures are already shown inline on the Lobby when they happen.
 */
@Composable
fun HelpScreen(onHome: () -> Unit = {}) {
    Box(modifier = Modifier.fillMaxSize()) {
        JungleBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("How to Play", style = MaterialTheme.typography.headlineSmall)

            WoodenPlank(
                modifier = Modifier.fillMaxWidth().testTag("help-vs-computer-card"),
                cornerRadius = 10.dp,
                elevation = 3.dp,
                seed = 30,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Playing vs Computer", color = PlankText, fontWeight = FontWeight.Bold)
                    Text(
                        "Pick your animal and a difficulty, then answer equations as fast as you " +
                            "can. Each correct answer pulls the rope toward your side -- first to " +
                            "pull it all the way wins!",
                        color = PlankText,
                    )
                }
            }

            WoodenPlank(
                modifier = Modifier.fillMaxWidth().testTag("help-vs-friend-card"),
                cornerRadius = 10.dp,
                elevation = 3.dp,
                seed = 31,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Playing with a Friend", color = PlankText, fontWeight = FontWeight.Bold)
                    Text("1. Get both phones close together, with Bluetooth and Wi-Fi turned on.", color = PlankText)
                    Text("2. One player taps \"Host Game\", the other taps \"Join Game\".", color = PlankText)
                    Text("3. The joining player picks their friend's name from the list that appears.", color = PlankText)
                    Text(
                        "4. Both phones show a code -- check that it matches on both screens, then tap Connect.",
                        color = PlankText,
                    )
                    Text(
                        "5. Pick your animal. Only the host picks the difficulty, and it applies to both players.",
                        color = PlankText,
                    )
                    Text(
                        "6. Answer equations as fast as you can -- first to pull the rope all the way to their side wins!",
                        color = PlankText,
                    )
                }
            }
        }
        HomeButton(
            onClick = onHome,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .testTag("home-button"),
        )
    }
}
