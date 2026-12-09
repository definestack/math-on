package com.mathtugofwar.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathtugofwar.app.stats.MatchStats
import com.mathtugofwar.app.stats.OpponentKind
import com.mathtugofwar.app.stats.percentOf
import com.mathtugofwar.app.stats.recordFor
import com.mathtugofwar.app.stats.total
import com.mathtugofwar.app.ui.theme.BushBright
import com.mathtugofwar.app.ui.theme.CardWood
import com.mathtugofwar.app.ui.theme.ChartGlyph
import com.mathtugofwar.app.ui.theme.ComputerGlyph
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.MissGlyph
import com.mathtugofwar.app.ui.theme.PeopleGlyph
import com.mathtugofwar.app.ui.theme.PlankText
import com.mathtugofwar.app.ui.theme.PoleColor
import com.mathtugofwar.app.ui.theme.RopeColor
import com.mathtugofwar.app.ui.theme.SmallFlagGlyph
import com.mathtugofwar.app.ui.theme.TrophyGlyph
import com.mathtugofwar.app.ui.theme.WoodCard
import com.mathtugofwar.app.ui.theme.WoodText

/**
 * Shows locally tracked match stats as a set of wood-plank cards hanging by rope from a branch,
 * matching the hand-drawn jungle look used everywhere else in the app. The top pair of cards
 * ("vs Friends"/"vs Computer") are a tab switch, not just labels -- tapping one selects which
 * [OpponentRecord] the four cards below (Wins/Losses/Aborted percentages, and the raw Total Games
 * count) describe. Reachable from the Lobby.
 */
@Composable
fun StatsScreen(stats: MatchStats, onBack: () -> Unit) {
    var selected by remember { mutableStateOf(OpponentKind.HUMAN) }
    val record = stats.recordFor(selected)

    Box(modifier = Modifier.fillMaxSize()) {
        JungleBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text("Stats", color = WoodText, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            TreeBranch(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            CardRow {
                HangingCard(
                    selected = selected == OpponentKind.HUMAN,
                    onClick = { selected = OpponentKind.HUMAN },
                    modifier = Modifier.weight(1f).testTag("stats-tab-human"),
                ) {
                    PeopleGlyph(color = PlankText)
                    Text("vs Friends", color = PlankText, fontWeight = FontWeight.Bold)
                }
                HangingCard(
                    selected = selected == OpponentKind.COMPUTER,
                    onClick = { selected = OpponentKind.COMPUTER },
                    modifier = Modifier.weight(1f).testTag("stats-tab-computer"),
                ) {
                    ComputerGlyph(color = PlankText)
                    Text("vs Computer", color = PlankText, fontWeight = FontWeight.Bold)
                }
            }
            CardRow {
                HangingCard(modifier = Modifier.weight(1f).testTag("stats-wins")) {
                    TrophyGlyph(color = PlankText)
                    StatLabelAndValue("Wins", "${record.percentOf(record.wins)}%")
                }
                HangingCard(modifier = Modifier.weight(1f).testTag("stats-losses")) {
                    MissGlyph(color = PlankText)
                    StatLabelAndValue("Losses", "${record.percentOf(record.losses)}%")
                }
            }
            CardRow {
                HangingCard(modifier = Modifier.weight(1f).testTag("stats-aborted")) {
                    SmallFlagGlyph(poleColor = PlankText)
                    StatLabelAndValue("Aborted", "${record.percentOf(record.aborted)}%")
                }
                HangingCard(modifier = Modifier.weight(1f).testTag("stats-total")) {
                    ChartGlyph(color = PlankText)
                    StatLabelAndValue("Total Games", "${record.total}")
                }
            }
        }
        HomeButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .testTag("home-button"),
        )
    }
}

/** A row of two [HangingCard]s, spaced to match the gap [HangingCard] leaves for its own ropes. */
@Composable
private fun CardRow(content: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        content()
    }
}

/** A bold label line over a smaller value line, used by the four stat cards' content. */
@Composable
private fun StatLabelAndValue(label: String, value: String) {
    Text(label, color = PlankText, fontWeight = FontWeight.Bold)
    Text(value, color = PlankText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
}

/** Height reserved above each [HangingCard] for its two rope strands and knots. */
private val ROPE_ZONE_HEIGHT = 22.dp

/**
 * A wood-plank card that appears to hang from the branch above it by two rope strands tied off in
 * a knot -- the "hanging squares" look the Stats screen mockup uses, applied to every card rather
 * than just the top row, so each one individually reads as dangling in the clearing. When [onClick]
 * is given, the card is selectable (see [WoodCard]) and shows a gold border while [selected].
 */
@Composable
private fun HangingCard(
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().height(ROPE_ZONE_HEIGHT)) {
            val strokeWidth = size.width * 0.03f
            listOf(0.22f, 0.78f).forEach { xFrac ->
                val x = size.width * xFrac
                drawLine(
                    color = RopeColor,
                    start = Offset(x, size.height),
                    end = Offset(x, size.height * 0.3f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = PoleColor, radius = size.width * 0.035f, center = Offset(x, size.height * 0.22f))
            }
        }
        val cardContent: @Composable BoxScope.() -> Unit = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
        if (onClick != null) {
            WoodCard(selected = selected, onClick = onClick, modifier = Modifier.fillMaxWidth(), content = cardContent)
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardWood)
                    .border(2.dp, PoleColor, RoundedCornerShape(10.dp)),
                content = cardContent,
            )
        }
    }
}

/** A short horizontal branch with two small leaf sprigs, standing in for the mockup's tree limb. */
@Composable
private fun TreeBranch(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.height(26.dp)) {
        drawLine(
            color = PoleColor,
            start = Offset(0f, size.height * 0.4f),
            end = Offset(size.width, size.height * 0.55f),
            strokeWidth = size.height * 0.26f,
            cap = StrokeCap.Round,
        )
        listOf(0.06f to -1f, 0.94f to 1f).forEach { (xFrac, direction) ->
            val x = size.width * xFrac
            val y = size.height * 0.48f
            val leaf = Path().apply {
                moveTo(x, y)
                quadraticTo(x + direction * size.height * 1.4f, y - size.height * 1.6f, x + direction * size.height * 0.5f, y - size.height * 2.2f)
                quadraticTo(x - direction * size.height * 0.3f, y - size.height * 1.2f, x, y)
                close()
            }
            drawPath(leaf, color = BushBright)
        }
    }
}
