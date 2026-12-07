package com.mathtugofwar.app.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PREFS_NAME = "settings"
private const val KEY_USERNAME = "username"

/**
 * Real [UsernameStore], backed by a single [SharedPreferences] file. Loads into an in-memory
 * [MutableStateFlow] at construction and keeps both the flow and [SharedPreferences] in sync on
 * every write (`apply()`, not `commit()` -- nothing here needs to block on disk).
 */
class SharedPreferencesUsernameStore(context: Context) : UsernameStore {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _username = MutableStateFlow(prefs.getString(KEY_USERNAME, null))
    override val username: StateFlow<String?> = _username.asStateFlow()

    override fun setUsername(name: String) {
        _username.value = name
        prefs.edit().putString(KEY_USERNAME, name).apply()
    }
}
