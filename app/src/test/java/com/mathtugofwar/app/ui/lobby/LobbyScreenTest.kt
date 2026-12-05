package com.mathtugofwar.app.ui.lobby

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.mathtugofwar.app.net.FakeConnectionTransport
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LobbyScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `host and join buttons are both visible initially`() {
        composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport()) {} }
        composeRule.onNodeWithText("Host Game").assertExists()
        composeRule.onNodeWithText("Join Game").assertExists()
    }

    @Test
    fun `incoming request shows the device name and a confirm dialog, not an auto-connect`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport) {} }
        transport.simulateIncomingRequestForTest("id1", "Alex's Phone")
        composeRule.onNodeWithText("Alex's Phone").assertExists()
        composeRule.onNodeWithText("Connect").assertExists()
    }
}
