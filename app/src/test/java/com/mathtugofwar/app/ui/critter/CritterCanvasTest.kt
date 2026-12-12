package com.mathtugofwar.app.ui.critter

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.EyeStyle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CritterCanvasTest {

    @get:Rule val composeRule = createComposeRule()

    // NOTE: ComposeContentTestRule.setContent may only be called once per test (it throws
    // "Cannot call setContent twice per test!" otherwise), so all animals/facings/eye styles are
    // composed in one setContent call here.
    @Test
    fun `critter renders without throwing for every animal, team color, and eye style`() {
        composeRule.setContent {
            Column {
                Animal.entries.forEach { animal ->
                    Critter(animal = animal, teamColor = Color.Red)
                    Critter(animal = animal, teamColor = Color.Blue, eyeStyle = EyeStyle.STAR, leaning = true, facingRight = false)
                }
            }
        }
        composeRule.onRoot().assertExists()
    }

    @Test
    fun `drawFox renders without throwing, normal and star eyes`() {
        composeRule.setContent {
            Column {
                Canvas(Modifier.size(60.dp)) { drawFox(Color.Red, EyeStyle.NORMAL) }
                Canvas(Modifier.size(60.dp)) { drawFox(Color.Red, EyeStyle.STAR) }
            }
        }
        composeRule.onRoot().assertExists()
    }

    @Test
    fun `drawBunny renders without throwing, normal and star eyes`() {
        composeRule.setContent {
            Column {
                Canvas(Modifier.size(60.dp)) { drawBunny(Color.Red, EyeStyle.NORMAL) }
                Canvas(Modifier.size(60.dp)) { drawBunny(Color.Red, EyeStyle.STAR) }
            }
        }
        composeRule.onRoot().assertExists()
    }

    @Test
    fun `drawBear renders without throwing, normal and star eyes`() {
        composeRule.setContent {
            Column {
                Canvas(Modifier.size(60.dp)) { drawBear(Color.Red, EyeStyle.NORMAL) }
                Canvas(Modifier.size(60.dp)) { drawBear(Color.Red, EyeStyle.STAR) }
            }
        }
        composeRule.onRoot().assertExists()
    }

    @Test
    fun `drawRaccoon renders without throwing, normal and star eyes`() {
        composeRule.setContent {
            Column {
                Canvas(Modifier.size(60.dp)) { drawRaccoon(Color.Red, EyeStyle.NORMAL) }
                Canvas(Modifier.size(60.dp)) { drawRaccoon(Color.Red, EyeStyle.STAR) }
            }
        }
        composeRule.onRoot().assertExists()
    }

    @Test
    fun `drawChipmunk renders without throwing, normal and star eyes`() {
        composeRule.setContent {
            Column {
                Canvas(Modifier.size(60.dp)) { drawChipmunk(Color.Red, EyeStyle.NORMAL) }
                Canvas(Modifier.size(60.dp)) { drawChipmunk(Color.Red, EyeStyle.STAR) }
            }
        }
        composeRule.onRoot().assertExists()
    }

    @Test
    fun `drawKoala renders without throwing, normal and star eyes`() {
        composeRule.setContent {
            Column {
                Canvas(Modifier.size(60.dp)) { drawKoala(Color.Red, EyeStyle.NORMAL) }
                Canvas(Modifier.size(60.dp)) { drawKoala(Color.Red, EyeStyle.STAR) }
            }
        }
        composeRule.onRoot().assertExists()
    }

    @Test
    fun `drawPenguin renders without throwing, normal and star eyes`() {
        composeRule.setContent {
            Column {
                Canvas(Modifier.size(60.dp)) { drawPenguin(Color.Red, EyeStyle.NORMAL) }
                Canvas(Modifier.size(60.dp)) { drawPenguin(Color.Red, EyeStyle.STAR) }
            }
        }
        composeRule.onRoot().assertExists()
    }

    @Test
    fun `drawHedgehog renders without throwing, normal and star eyes`() {
        composeRule.setContent {
            Column {
                Canvas(Modifier.size(60.dp)) { drawHedgehog(Color.Red, EyeStyle.NORMAL) }
                Canvas(Modifier.size(60.dp)) { drawHedgehog(Color.Red, EyeStyle.STAR) }
            }
        }
        composeRule.onRoot().assertExists()
    }
}
