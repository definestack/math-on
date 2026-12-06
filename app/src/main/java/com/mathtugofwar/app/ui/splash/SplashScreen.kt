package com.mathtugofwar.app.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.mathtugofwar.app.ui.theme.PlankLight
import com.mathtugofwar.app.ui.theme.PlankText
import com.mathtugofwar.app.ui.theme.PoleColor
import com.mathtugofwar.app.ui.theme.RopeColor

/** Neutral neckerchief color for the splash screen's non-competing critter lineup. */
private val SPLASH_CRITTER_COLOR = Color.Gray

private val SPLASH_CRITTER_SIZE = 40.dp
private val BANNER_WIDTH = 220.dp
private val BANNER_HEIGHT = 72.dp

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
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 32.dp)
                .align(Alignment.TopCenter),
            contentAlignment = Alignment.Center,
        ) {
            Banner()
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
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

/**
 * Two poles ("trees") spanning [BANNER_HEIGHT] with a sagging rope between them, and a narrow
 * plank tag reading "Math-On" hanging below the rope's sag -- fixed-width so it stays narrower
 * than the pole spacing, unlike [com.mathtugofwar.app.ui.theme.PlankPanel] (always full-width),
 * which would otherwise cover the rope and poles entirely.
 */
@Composable
private fun Banner() {
    Box(modifier = Modifier.width(BANNER_WIDTH).height(BANNER_HEIGHT), contentAlignment = Alignment.TopCenter) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val poleWidth = 6.dp.toPx()
            drawRect(color = PoleColor, topLeft = Offset(0f, 0f), size = Size(poleWidth, size.height))
            drawRect(color = PoleColor, topLeft = Offset(size.width - poleWidth, 0f), size = Size(poleWidth, size.height))
            val ropePath = Path().apply {
                moveTo(poleWidth / 2f, size.height * 0.3f)
                quadraticTo(size.width * 0.5f, size.height * 0.55f, size.width - poleWidth / 2f, size.height * 0.3f)
            }
            drawPath(path = ropePath, color = RopeColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
        Box(
            modifier = Modifier
                .padding(top = 28.dp)
                .heightIn(min = 36.dp)
                .testTag("splash-banner")
                .clip(RoundedCornerShape(8.dp))
                .background(Brush.verticalGradient(listOf(PlankLight, PlankDark)))
                .border(2.dp, PlankDark, RoundedCornerShape(8.dp))
                .padding(horizontal = 16.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Math-On", color = PlankText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}
