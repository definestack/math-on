package com.mathtugofwar.app.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A [UsernameStore] with no persistence, backed purely by an in-memory [MutableStateFlow]. Used as
 * [com.mathtugofwar.app.MathTugOfWarApp]'s default (previews, and any test that doesn't care about
 * surviving a restart) -- it needs no Android `Context`, so it doubles as its own test double
 * rather than needing a separate fake.
 */
class InMemoryUsernameStore(initial: String? = null) : UsernameStore {

    private val _username = MutableStateFlow(initial)
    override val username: StateFlow<String?> = _username.asStateFlow()

    override fun setUsername(name: String) {
        _username.value = name
    }
}
