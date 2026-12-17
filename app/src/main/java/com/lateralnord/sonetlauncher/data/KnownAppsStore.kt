package com.lateralnord.sonetlauncher.data

import android.content.Context
import androidx.core.content.edit

/**
 * Every app Sonet has seen installed, so it can tell a newly installed one. An app being updated
 * can be missing for a moment, so apps are only forgotten when they're uninstalled.
 */
class KnownAppsStore(context: Context) {
    private val prefs = context.getSharedPreferences("known_apps", Context.MODE_PRIVATE)

    /** [AppEntry.key]s of the apps seen so far, or null before any have been. */
    val known: Set<String>? get() = prefs.getStringSet(KEY, null)?.toSet()

    fun add(keys: Collection<String>) {
        val current = known
        if (current == null || !current.containsAll(keys)) prefs.edit { putStringSet(KEY, current.orEmpty() + keys) }
    }

    /** Forgets every app for which [gone] is true: installed again, it's new again. */
    fun forgetWhere(gone: (String) -> Boolean) {
        val keys = known ?: return
        if (keys.any(gone)) prefs.edit { putStringSet(KEY, keys.filterNotTo(HashSet(), gone)) }
    }

    private companion object {
        const val KEY = "known"
    }
}
