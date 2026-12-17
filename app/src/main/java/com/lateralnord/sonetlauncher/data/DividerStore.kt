package com.lateralnord.sonetlauncher.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * A divider in the main list or a folder, and the apps in the section below it ([members] are
 * [AppEntry.key]s).
 */
data class Divider(
    val id: String,
    val members: List<String>,
)

/**
 * How the main list is split into sections, top to bottom: the first section, holding [top],
 * then a section below each of [dividers]. Apps that no section claims (newly installed apps,
 * apps taken out of a folder) join the section below [defaultDividerId], or the first section
 * if that's null or no longer there. Newly installed apps are given a section of their own at the
 * bottom, below [newAppsDividerId], which later ones join for as long as it's there (see
 * [withNewApps]).
 */
data class SectionLayout(
    val top: List<String> = emptyList(),
    val dividers: List<Divider> = emptyList(),
    val defaultDividerId: String? = null,
    val newAppsDividerId: String? = null,
)

/** Persists the main list's sections. */
class DividerStore(context: Context) {
    private val prefs = context.getSharedPreferences("dividers", Context.MODE_PRIVATE)

    private val _layout = MutableStateFlow(read())
    val layout: StateFlow<SectionLayout> = _layout.asStateFlow()

    fun save(layout: SectionLayout) {
        // A default section whose divider is gone falls back to the first section, and new apps
        // get a new section.
        fun there(id: String?) = id?.takeIf { layout.dividers.any { it.id == id } }
        val saved = layout.copy(
            defaultDividerId = there(layout.defaultDividerId),
            newAppsDividerId = there(layout.newAppsDividerId),
        )
        prefs.edit {
            putString(KEY, dividersToJson(saved.dividers).toString())
            putString(KEY_TOP, JSONArray(saved.top).toString())
            if (saved.defaultDividerId != null) putString(KEY_DEFAULT, saved.defaultDividerId) else remove(KEY_DEFAULT)
            if (saved.newAppsDividerId != null) putString(KEY_NEW_APPS, saved.newAppsDividerId) else remove(KEY_NEW_APPS)
        }
        _layout.value = saved
    }

    // Launchers from before the first section was stored have no top or default: then every
    // unclaimed app is in the first section, as it always was.
    private fun read() = SectionLayout(
        top = runCatching {
            val array = JSONArray(prefs.getString(KEY_TOP, "[]"))
            List(array.length()) { array.getString(it) }
        }.getOrDefault(emptyList()),
        dividers = readDividers(),
        defaultDividerId = prefs.getString(KEY_DEFAULT, null),
        newAppsDividerId = prefs.getString(KEY_NEW_APPS, null),
    )

    private fun readDividers(): List<Divider> =
        runCatching { dividersFromJson(JSONArray(prefs.getString(KEY, "[]"))) }.getOrDefault(emptyList())

    private companion object {
        const val KEY = "dividers"
        const val KEY_TOP = "top"
        const val KEY_DEFAULT = "default_section"
        const val KEY_NEW_APPS = "new_apps_section"
    }
}

internal fun dividersFromJson(array: JSONArray): List<Divider> = List(array.length()) { i ->
    val obj = array.getJSONObject(i)
    val members = obj.getJSONArray("members")
    Divider(id = obj.getString("id"), members = List(members.length()) { members.getString(it) })
}

internal fun dividersToJson(dividers: List<Divider>): JSONArray = JSONArray().apply {
    dividers.forEach { divider ->
        put(JSONObject().apply {
            put("id", divider.id)
            put("members", JSONArray(divider.members))
        })
    }
}
