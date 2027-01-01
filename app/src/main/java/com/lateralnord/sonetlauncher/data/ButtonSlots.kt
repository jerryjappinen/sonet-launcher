package com.lateralnord.sonetlauncher.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** How many round buttons there can be, stacked in the bottom right corner. */
const val BUTTON_SLOTS = 4

/**
 * What's on the round buttons in the bottom right corner, from the bottom up: an app, by [AppEntry.key],
 * or a folder, as [folderSlot]. Occupied slots are always together at the bottom: there are no gaps.
 *
 * An app on a button keeps its section and group, so taking it off puts it back where it was
 * (in its folder, if that still exists). See [partitionApps].
 *
 * Folders came after 0.24.0. Older versions skip what isn't an app, and show the folder in the list.
 */
class ButtonSlotsStore(context: Context) {
    private val prefs = context.getSharedPreferences("button_slots", Context.MODE_PRIVATE)

    /** Null until the slots are first filled ([seedOnce]), so nothing shows in the wrong place. */
    private val _slots = MutableStateFlow(
        if (prefs.getBoolean(KEY_SEEDED, false)) read() else null
    )
    val slots: StateFlow<List<String>?> = _slots.asStateFlow()

    fun save(keys: List<String>) {
        val next = keys.distinct().take(BUTTON_SLOTS)
        prefs.edit {
            putString(KEY, next.joinToString(SEPARATOR))
            putBoolean(KEY_SEEDED, true)
        }
        _slots.value = next
    }

    /**
     * Fills the slots the first time (also on launchers from before they could be chosen, which
     * had fixed camera and wallet buttons); later calls do nothing.
     */
    fun seedOnce(keys: List<String>) {
        if (prefs.getBoolean(KEY_SEEDED, false)) return
        save(keys)
    }

    private fun read(): List<String> =
        prefs.getString(KEY, null).orEmpty().split(SEPARATOR).filter { it.isNotEmpty() }

    private companion object {
        const val KEY = "slots"
        const val KEY_SEEDED = "seeded"
        // Not a character an app key (a component name) can contain.
        const val SEPARATOR = "\n"
    }
}

/** What's saved for a folder on a button: app keys start with a package name, which can't have a colon. */
fun folderSlot(id: String): String = FOLDER_PREFIX + id

private const val FOLDER_PREFIX = "folder:"

/**
 * The slots with [slot] at [index] (0 is the bottom) among the others, which make way for it. One that's
 * there already moves. A new one only fits if there are fewer than [BUTTON_SLOTS].
 */
fun List<String>.withSlotAt(slot: String, index: Int): List<String> {
    val others = this - slot
    if (others.size >= BUTTON_SLOTS) return this
    return others.toMutableList().apply { add(index.coerceIn(0, size), slot) }
}

/**
 * The slots once the groups there were [before] are down to those [after] (see [tidied]): what's left of a folder
 * too small to be one takes over its button, unless it has one. A folder that's now inside another has none.
 * Anything else on a button stays. As long as the list: null where nothing is left.
 */
internal fun List<String>.afterGroups(before: List<AppGroup>, after: List<AppGroup>): List<String?> {
    val grouped = after.flatMapTo(HashSet()) { it.members }
    fun leftOf(id: String): String? {
        after.firstOrNull { it.id == id }?.let { return if (it.parent == null) folderSlot(id) else null }
        val inside = before.filter { it.parent == id }
        inside.firstOrNull { nested -> after.any { it.id == nested.id && it.parent == null } }?.let { return folderSlot(it.id) }
        return (before.filter { it.id == id } + inside).flatMap { it.members }.firstOrNull { it !in grouped }
    }
    return map { slot ->
        if (!slot.startsWith(FOLDER_PREFIX)) slot
        else leftOf(slot.removePrefix(FOLDER_PREFIX)).takeUnless { it != slot && it in this }
    }
}
