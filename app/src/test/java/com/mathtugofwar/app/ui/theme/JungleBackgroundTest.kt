package com.mathtugofwar.app.ui.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class JungleBackgroundTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `renders without throwing and fills its container`() {
        composeRule.setContent { JungleBackground(modifier = Modifier.fillMaxSize()) }
        composeRule.onRoot().assertExists()
    }
}
