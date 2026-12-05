package com.mathtugofwar.app.net

import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.domain.Side
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The wire protocol exchanged between the two phones in a match.
 *
 * Each variant is a self-contained message; kotlinx.serialization's
 * polymorphic sealed-interface support (auto-discovered within this module)
 * handles tagging each encoded message with its concrete type.
 */
@Serializable
sealed interface GameMessage {

    @Serializable
    data class RosterPick(val side: Side, val animal: Animal) : GameMessage

    @Serializable
    data class DifficultyPick(val side: Side, val tier: DifficultyTier) : GameMessage

    @Serializable
    data class ReadyToStart(val side: Side) : GameMessage

    @Serializable
    data class CorrectAnswer(val side: Side) : GameMessage

    @Serializable
    data class MatchStateUpdate(val pullCount: Int, val winner: Side?) : GameMessage

    @Serializable
    object RematchRequest : GameMessage

    @Serializable
    object NewTeamRequest : GameMessage
}

private val json = Json

/** Serializes this message to JSON bytes for transport. */
fun GameMessage.encode(): ByteArray = json.encodeToString(GameMessage.serializer(), this).toByteArray()

/** Deserializes a [GameMessage] from JSON bytes received over the transport. */
fun decodeGameMessage(bytes: ByteArray): GameMessage =
    json.decodeFromString(GameMessage.serializer(), bytes.decodeToString())
