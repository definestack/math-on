package com.mathtugofwar.app.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.critterShapeFor
import com.mathtugofwar.app.ui.critter.Critter
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.PlankDark
import com.mathtugofwar.app.ui.theme.PlankPanel
import com.mathtugofwar.app.ui.theme.PlankText
import com.mathtugofwar.app.ui.theme.PoleColor

/** Neutral neckerchief color for the splash screen's non-competing critter lineup. */
private val SPLASH_CRITTER_COLOR = Color.Gray

private val SPLASH_CRITTER_SIZE = 40.dp

/**
 * The app's opening screen: a jungle scene with all seven critters and a "Math-On" banner hanging
 * between two poles, shown for a fixed duration before [com.mathtugofwar.app.MathTugOfWarApp]
 * advances to the Lobby. Purely decorative -- it takes no parameters or callbacks.
 */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().testTag("splash-screen")) {
        JungleBackground(modifier = Modifier.fillMaxSize())

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp)
                .align(Alignment.TopCenter),
        ) {
            Banner()
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp, start = 8.dp, end = 8.dp)
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Animal.entries.forEach { animal ->
                Critter(
                    shape = critterShapeFor(animal, teamColor = SPLASH_CRITTER_COLOR),
                    modifier = Modifier
                        .size(SPLASH_CRITTER_SIZE)
                        .testTag("splash-critter-$animal"),
                )
            }
        }
    }
}

/** Two poles ("trees") with a sagging rope between them and a plank banner reading "Math-On". */
@Composable
private fun Banner() {
    Box(contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(60.dp),
        ) {
            val poleWidth = 6.dp.toPx()
            drawRect(color = PoleColor, topLeft = Offset(0f, 0f), size = Size(poleWidth, size.height))
            drawRect(color = PoleColor, topLeft = Offset(size.width - poleWidth, 0f), size = Size(poleWidth, size.height))
            val ropePath = Path().apply {
                moveTo(poleWidth / 2f, size.height * 0.3f)
                quadraticTo(size.width * 0.5f, size.height * 0.6f, size.width - poleWidth / 2f, size.height * 0.3f)
            }
            drawPath(path = ropePath, color = PlankDark, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
        PlankPanel {
            Text("Math-On", color = PlankText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}
