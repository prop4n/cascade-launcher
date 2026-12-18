package io.github.prop4n.relauncher.core

import android.content.Context

/** The little persistence the launcher needs, behind an interface so the logic is testable. */
interface KeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
}

class PreferenceStore(context: Context, name: String) : KeyValueStore {

    private val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    override fun get(key: String): String? = prefs.getString(key, null)

    override fun put(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
}
