package com.mathtugofwar.app.ui.splash

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SplashScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows the Math-On banner and all seven critters`() {
        composeRule.setContent { SplashScreen() }
        composeRule.onNodeWithTag("splash-screen").assertExists()
        composeRule.onNodeWithText("Math-On").assertExists()
        com.mathtugofwar.app.domain.Animal.entries.forEach {
            composeRule.onNodeWithTag("splash-critter-$it").assertExists()
        }
    }
}
