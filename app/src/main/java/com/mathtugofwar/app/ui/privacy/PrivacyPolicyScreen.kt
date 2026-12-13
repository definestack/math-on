package com.mathtugofwar.app.ui.privacy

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
 * Renders the policy from docs/privacy-policy.md natively and offline, reachable from Settings.
 * Kept in-app (not a browser link) to match the app's no-internet-needed identity -- see
 * docs/superpowers/specs/2026-12-13-privacy-policy-screen-design.md.
 */
@Composable
fun PrivacyPolicyScreen(onHome: () -> Unit = {}) {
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
            Text("Privacy Policy", style = MaterialTheme.typography.headlineSmall)
            Text("Last updated: December 13, 2026", style = MaterialTheme.typography.bodySmall)

            WoodenPlank(
                modifier = Modifier.fillMaxWidth().testTag("privacy-summary-card"),
                cornerRadius = 10.dp,
                elevation = 3.dp,
                seed = 50,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Your Privacy", color = PlankText, fontWeight = FontWeight.Bold)
                    Text(
                        "Math-On (the App) is developed by Define Stack (\"we\", \"us\").",
                        color = PlankText,
                    )
                    Text(
                        "Math-On does not collect, store, transmit, or share any personal data. " +
                            "There are no user accounts, no analytics, no advertising, and no in-app purchases.",
                        color = PlankText,
                    )
                }
            }

            WoodenPlank(
                modifier = Modifier.fillMaxWidth().testTag("privacy-data-card"),
                cornerRadius = 10.dp,
                elevation = 3.dp,
                seed = 51,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("What We Collect", color = PlankText, fontWeight = FontWeight.Bold)
                    Text(
                        "We collect nothing. The App does not require you to sign in, and does not " +
                            "send any information about you or your device to us or anyone else.",
                        color = PlankText,
                    )
                    Text(
                        "Your display name (e.g. \"Penguin 71\") is shown to the nearby device you " +
                            "choose to play with, so they can see who they're connecting to. It is " +
                            "never sent to us or over the internet.",
                        color = PlankText,
                    )
                    Text(
                        "Your game stats (wins, losses, aborted matches, total games) stay only on " +
                            "your own device, and are deleted if you uninstall the App or clear its data.",
                        color = PlankText,
                    )
                }
            }

            WoodenPlank(
                modifier = Modifier.fillMaxWidth().testTag("privacy-multiplayer-card"),
                cornerRadius = 10.dp,
                elevation = 3.dp,
                seed = 52,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Playing with a Friend", color = PlankText, fontWeight = FontWeight.Bold)
                    Text(
                        "To let two nearby devices play head-to-head without the internet, the App " +
                            "uses Google's Nearby Connections API, which needs permission for Wi-Fi, " +
                            "Bluetooth, nearby Wi-Fi devices, and (on older Android versions) Location.",
                        color = PlankText,
                    )
                    Text(
                        "These permissions are used only to find and connect to a nearby device for " +
                            "a match. The App never reads, logs, or stores your location or device " +
                            "information, and none of it is ever sent anywhere.",
                        color = PlankText,
                    )
                }
            }

            WoodenPlank(
                modifier = Modifier.fillMaxWidth().testTag("privacy-children-card"),
                cornerRadius = 10.dp,
                elevation = 3.dp,
                seed = 53,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Children's Privacy", color = PlankText, fontWeight = FontWeight.Bold)
                    Text(
                        "Math-On is designed to be suitable for children. Because the App collects " +
                            "no personal data from anyone, including children, there is nothing to " +
                            "disclose, sell, or use for advertising.",
                        color = PlankText,
                    )
                }
            }

            WoodenPlank(
                modifier = Modifier.fillMaxWidth().testTag("privacy-contact-card"),
                cornerRadius = 10.dp,
                elevation = 3.dp,
                seed = 54,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Questions?", color = PlankText, fontWeight = FontWeight.Bold)
                    Text("Email anu.viswan@gmail.com.", color = PlankText)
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
