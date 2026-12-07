package com.mathtugofwar.app.settings

import kotlinx.coroutines.flow.StateFlow

/**
 * Local persistence for the player's chosen display name, if any.
 *
 * [username] is `null` until the player explicitly sets one from the Settings screen -- callers
 * fall back to a per-launch random name (see [com.mathtugofwar.app.domain.friendlyDeviceName])
 * while it is unset, via [effectiveDisplayName].
 */
interface UsernameStore {
    val username: StateFlow<String?>

    fun setUsername(name: String)
}

/** The name to show/advertise: the player's chosen [username] if set, else [fallback]. */
fun effectiveDisplayName(username: String?, fallback: String): String = username ?: fallback
