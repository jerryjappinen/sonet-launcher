package com.lateralnord.sonetlauncher.data

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import java.io.InputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.Node

/**
 * Stands in for Android where the stores read and save: [values] has what's in each of Sonet's
 * files, by the file's name and then the key. Files that aren't there are empty, as on Android.
 */
class SavedFiles(files: Map<String, Map<String, Any>> = emptyMap()) : ContextWrapper(null) {
    val values: MutableMap<String, MutableMap<String, Any>> = files.mapValuesTo(HashMap()) { it.value.toMutableMap() }

    override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
        require(mode == Context.MODE_PRIVATE)
        return SavedValues(values.getOrPut(name) { HashMap() })
    }

    companion object {
        /** The versions there are files from, in app/src/test/resources/saved. Oldest first. */
        val versions: List<String> = resource("versions.txt").bufferedReader().readLines().filter { it.isNotBlank() }

        /** What [version] saved, in the files as Android wrote them. */
        fun from(version: String) = SavedFiles(
            FILES.mapNotNull { name -> resourceOrNull("$version/$name.xml")?.let { name to read(it) } }.toMap(),
        )

        /** Every file that a store has. The wallpaper's isn't one: it's not kept in backups. */
        private val FILES = listOf(
            "app_groups", "button_slots", "dividers", "hidden_apps", "known_apps", "last_player", "launcher_preferences", "profile_apps", "welcome", "widgets",
        )

        private fun resource(path: String) = checkNotNull(resourceOrNull(path)) { "no saved/$path" }

        private fun resourceOrNull(path: String): InputStream? = SavedFiles::class.java.getResourceAsStream("/saved/$path")

        private fun read(file: InputStream): Map<String, Any> {
            val map = file.use { DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it) }.documentElement
            return map.elements().associate { item ->
                item.getAttribute("name") to when (item.tagName) {
                    "string" -> item.textContent
                    "boolean" -> item.getAttribute("value").toBooleanStrict()
                    "set" -> item.elements().mapTo(HashSet()) { it.textContent }
                    else -> error("no store saves a ${item.tagName}: add it here")
                }
            }
        }

        private fun Node.elements() = List(childNodes.length) { childNodes.item(it) }.filterIsInstance<Element>()
    }
}

/** As Android does, throws if what's saved is of another type than what's asked for. */
private class SavedValues(private val values: MutableMap<String, Any>) : SharedPreferences {
    override fun getAll(): Map<String, *> = values.toMap()
    override fun contains(key: String) = key in values
    override fun getString(key: String, default: String?) = values[key]?.let { it as String } ?: default
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, default: Set<String>?) = values[key]?.let { it as Set<String> } ?: default
    override fun getBoolean(key: String, default: Boolean) = values[key]?.let { it as Boolean } ?: default
    override fun getInt(key: String, default: Int) = values[key]?.let { it as Int } ?: default
    override fun getLong(key: String, default: Long) = values[key]?.let { it as Long } ?: default
    override fun getFloat(key: String, default: Float) = values[key]?.let { it as Float } ?: default
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit

    override fun edit() = object : SharedPreferences.Editor {
        private val changes = ArrayList<() -> Unit>()
        private fun change(key: String, value: Any?) = apply {
            changes += { if (value == null) values.remove(key) else values[key] = value }
        }

        override fun putString(key: String, value: String?) = change(key, value)
        override fun putStringSet(key: String, value: Set<String>?) = change(key, value?.toSet())
        override fun putBoolean(key: String, value: Boolean) = change(key, value)
        override fun putInt(key: String, value: Int) = change(key, value)
        override fun putLong(key: String, value: Long) = change(key, value)
        override fun putFloat(key: String, value: Float) = change(key, value)
        override fun remove(key: String) = change(key, null)
        override fun clear() = apply { changes += { values.clear() } }
        override fun apply() = changes.forEach { it() }
        override fun commit() = true.also { apply() }
    }
}
