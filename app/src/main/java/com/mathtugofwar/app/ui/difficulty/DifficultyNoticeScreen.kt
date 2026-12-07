package com.mathtugofwar.app.ui.difficulty

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.PlankButton

/**
 * Shown to the guest instead of [DifficultyPickScreen] in a human-vs-human match: the host alone
 * picks the match's difficulty, and the guest is only notified of that choice.
 *
 * While [tier] is `null` (the host hasn't picked yet, or this screen was reached before the
 * host's [com.mathtugofwar.app.net.GameMessage.DifficultyPick] arrived), shows a short waiting
 * message. Once it arrives, shows the chosen tier and a "Continue" button that calls [onContinue].
 * [onHome] is this screen's Home button, returning to the Lobby.
 */
@Composable
fun DifficultyNoticeScreen(tier: DifficultyTier?, onContinue: () -> Unit, onHome: () -> Unit = {}) {
    Box(modifier = Modifier.fillMaxSize()) {
        JungleBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (tier == null) {
                Text(
                    "Waiting for your friend to choose a difficulty…",
                    style = MaterialTheme.typography.headlineSmall,
                )
            } else {
                Text(
                    "Your friend chose: ${tier.displayName}",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.testTag("host-tier-choice"),
                )
                PlankButton(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                    Text("Continue")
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
