package com.mathtugofwar.app.settings

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SharedPreferencesUsernameStoreTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun `a fresh instance with nothing saved yet has no username`() {
        assertNull(SharedPreferencesUsernameStore(context).username.value)
    }

    @Test
    fun `a saved username persists across separate instances, simulating a process restart`() {
        SharedPreferencesUsernameStore(context).setUsername("Captain Fox")

        val reloaded = SharedPreferencesUsernameStore(context)

        assertEquals("Captain Fox", reloaded.username.value)
    }
}
