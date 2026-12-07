package com.mathtugofwar.app.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InMemoryUsernameStoreTest {

    @Test
    fun `username is null until explicitly set`() {
        val store = InMemoryUsernameStore()
        assertNull(store.username.value)
    }

    @Test
    fun `setUsername updates the flow`() {
        val store = InMemoryUsernameStore()
        store.setUsername("Captain Fox")
        assertEquals("Captain Fox", store.username.value)
    }

    @Test
    fun `effectiveDisplayName falls back only while nothing has been chosen`() {
        assertEquals("Fox 42", effectiveDisplayName(username = null, fallback = "Fox 42"))
        assertEquals("Captain Fox", effectiveDisplayName(username = "Captain Fox", fallback = "Fox 42"))
    }
}
