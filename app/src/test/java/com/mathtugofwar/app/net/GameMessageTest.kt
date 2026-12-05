package com.mathtugofwar.app.net

import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.domain.Side
import org.junit.Assert.assertEquals
import org.junit.Test

class GameMessageTest {

    @Test
    fun `every message variant survives an encode-decode round trip`() {
        val messages = listOf(
            GameMessage.RosterPick(Side.HOST, Animal.FOX),
            GameMessage.DifficultyPick(Side.GUEST, DifficultyTier.TIMBER),
            GameMessage.ReadyToStart(Side.HOST),
            GameMessage.CorrectAnswer(Side.GUEST),
            GameMessage.MatchStateUpdate(pullCount = 4, winner = null),
            GameMessage.MatchStateUpdate(pullCount = 10, winner = Side.HOST),
            GameMessage.RematchRequest,
            GameMessage.NewTeamRequest,
        )
        messages.forEach { original ->
            assertEquals(original, decodeGameMessage(original.encode()))
        }
    }
}
