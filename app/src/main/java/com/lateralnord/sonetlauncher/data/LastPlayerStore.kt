package com.lateralnord.sonetlauncher.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Remembers which app Sonet's media controls showed last, to open it when nothing is playing. Not what it played. */
class LastPlayerStore(context: Context) {
    private val prefs = context.getSharedPreferences("last_player", Context.MODE_PRIVATE)

    private val _packageName = MutableStateFlow(prefs.getString(KEY, null))
    val packageName: StateFlow<String?> = _packageName.asStateFlow()

    fun save(packageName: String) {
        if (packageName == _packageName.value) return
        prefs.edit { putString(KEY, packageName) }
        _packageName.value = packageName
    }

    private companion object {
        const val KEY = "package"
    }
}
