package com.lateralnord.sonetlauncher.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * A user-made group of apps. [members] are [AppEntry.key]s: all of them, whatever section they're
 * in. Below each of [dividers] is a section with its members; the others are in the
 * first section.
 */
data class AppGroup(
    val id: String,
    val name: String,
    val members: List<String>,
    val dividers: List<Divider> = emptyList(),
)

/**
 * The group without [gone]. A section left empty disappears with its divider; if that's the first
 * section, the next one takes its place.
 */
internal fun AppGroup.without(gone: Set<String>): AppGroup {
    if (members.none { it in gone }) return this
    val left = members.filterNot { it in gone }
    val below = dividers.map { it.copy(members = it.members.filterNot(gone::contains)) }.filter { it.members.isNotEmpty() }
    val divided = below.flatMapTo(HashSet()) { it.members }
    return copy(members = left, dividers = if (left.all { it in divided }) below.drop(1) else below)
}

/**
 * The group with [added] in it, in the first section, or in the same section as [nextTo]. Apps
 * already in it stay where they are.
 */
internal fun AppGroup.with(added: List<String>, nextTo: String? = null): AppGroup {
    val new = added.distinct() - members.toSet()
    return copy(
        members = members + new,
        dividers = dividers.map { if (nextTo in it.members) it.copy(members = it.members + new) else it },
    )
}

/**
 * The group split into [sections], top to bottom: each one's divider, and the members of it that
 * show (the first section's divider doesn't matter: it never has one). The others (on a round
 * button, for example) stay in their section, or go to the first one if theirs is gone.
 */
internal fun AppGroup.withSections(sections: List<Pair<String?, List<String>>>): AppGroup {
    val shown = sections.flatMapTo(HashSet()) { (_, keys) -> keys }
    val unseenIn = dividers.associate { d -> d.id to d.members.filterNot { it in shown } }
    return copy(
        dividers = sections.filter { (_, keys) -> keys.isNotEmpty() }.drop(1).mapNotNull { (id, keys) ->
            id?.let { Divider(it, keys + unseenIn[it].orEmpty()) }
        },
    )
}

/** A folder's name as it's saved: no spaces around it, and only one at a time within it. */
fun cleanFolderName(name: String): String = name.replace(Whitespace, " ").trim()

// Also the kinds that \s leaves out, such as non-breaking spaces.
private val Whitespace = Regex("[\\s\\p{Z}]+")

/**
 * Folders' names in [nameOrder], but those that start with a symbol, such as "..." or an emoji, go
 * after all others: that's a way to keep some folders last.
 */
internal fun folderOrder(nameOrder: Comparator<String>): Comparator<String> =
    compareBy<String>(::startsWithSymbol).then(nameOrder)

/** Whether [name] starts with something other than a letter, of any alphabet, or a digit. */
internal fun startsWithSymbol(name: String): Boolean {
    // Without invisible characters, such as those for the direction of the text.
    val visible = name.codePoints().filter { Character.getType(it) != Character.FORMAT.toInt() }.limit(2).toArray()
    val first = visible.firstOrNull() ?: return false
    // Some emoji are a digit or a letter, made into an emoji by what's after it.
    return !Character.isLetterOrDigit(first) || visible.getOrNull(1) in EmojiMarks
}

/** The emoji variation selector, and the key around a digit. */
private val EmojiMarks = setOf(0xFE0F, 0x20E3)

/**
 * Persists the user's app groups. An app belongs to at most one group, and a group always
 * holds at least [MIN_MEMBERS] apps: one left with fewer is ungrouped, its app going back
 * to the main list.
 */
class GroupStore(context: Context) {
    private val prefs = context.getSharedPreferences("app_groups", Context.MODE_PRIVATE)

    private val _groups = MutableStateFlow(read())
    val groups: StateFlow<List<AppGroup>> = _groups.asStateFlow()

    /**
     * Creates a group holding [members] (taken out of any other group), split by [dividers], and
     * returns its id.
     */
    fun create(name: String, members: List<String>, dividers: List<Divider> = emptyList()): String {
        val id = UUID.randomUUID().toString()
        update { groups -> groups.withoutMembers(members) + AppGroup(id, name, members.distinct(), dividers) }
        return id
    }

    /** Whether the launcher has run before: [seedDefaultsOnce] has been called. */
    val defaultsSeeded: Boolean get() = prefs.getBoolean(KEY_SEEDED, false)

    /**
     * Creates the default groups the first time the launcher runs. [defaults] maps a group
     * name to its members, in order; long ones are split into [evenSections]. Members already in a
     * group are skipped, as are groups that would end up with fewer than two apps. Returns the
     * members that were grouped.
     */
    fun seedDefaultsOnce(defaults: Map<String, List<String>>): List<String> {
        if (prefs.getBoolean(KEY_SEEDED, false)) return emptyList()
        val alreadyGrouped = _groups.value.flatMapTo(HashSet()) { it.members }
        val grouped = buildList {
            defaults.forEach { (name, members) ->
                val fresh = members.filterNot { it in alreadyGrouped }
                if (fresh.size >= MIN_MEMBERS) {
                    create(name, fresh, evenSections(fresh).drop(1).map { Divider(UUID.randomUUID().toString(), it) })
                    addAll(fresh)
                }
            }
        }
        prefs.edit { putBoolean(KEY_SEEDED, true) }
        return grouped
    }

    fun rename(id: String, name: String) =
        update { groups -> groups.map { if (it.id == id) it.copy(name = name) else it } }

    /** Saves how a group is split into sections; see [AppGroup.withSections]. */
    fun setSections(id: String, sections: List<MainSection>) {
        val keys = sections.map { section -> section.dividerId to section.apps.map { it.key } }
        update { groups -> groups.map { if (it.id == id) it.withSections(keys) else it } }
    }

    /** Adds [member] to the first section, or to the section [nextTo] is in. */
    fun addMember(id: String, member: String, nextTo: String? = null) = addMembers(id, listOf(member), nextTo)

    fun addMembers(id: String, members: List<String>, nextTo: String? = null) = update { groups ->
        groups.map { if (it.id == id) it.with(members, nextTo) else it.without(members.toSet()) }
    }

    /** Puts [member] in the group, split into [sections], which has it too. */
    fun addMember(id: String, member: String, sections: List<MainSection>) {
        val keys = sections.map { section -> section.dividerId to section.apps.map { it.key } }
        update { groups ->
            groups.map { if (it.id == id) it.with(listOf(member)).withSections(keys) else it.without(setOf(member)) }
        }
    }

    fun removeMember(member: String) = update { groups -> groups.withoutMembers(listOf(member)) }

    /** Takes out of their groups every member for which [gone] is true, e.g. uninstalled apps. */
    fun removeMembersWhere(gone: (String) -> Boolean) {
        val members = _groups.value.flatMap { it.members }.filter(gone)
        if (members.isNotEmpty()) update { groups -> groups.withoutMembers(members) }
    }

    private fun List<AppGroup>.withoutMembers(members: List<String>): List<AppGroup> =
        map { it.without(members.toSet()) }

    /** Every change goes through here, so no change can leave a group too small. */
    private fun update(transform: (List<AppGroup>) -> List<AppGroup>) {
        val next = transform(_groups.value).withoutSmallGroups()
        prefs.edit { putString(KEY, write(next)) }
        _groups.value = next
    }

    private fun read(): List<AppGroup> = runCatching {
        val array = JSONArray(prefs.getString(KEY, "[]"))
        List(array.length()) { i ->
            val obj = array.getJSONObject(i)
            val members = obj.getJSONArray("members")
            AppGroup(
                id = obj.getString("id"),
                name = obj.getString("name"),
                members = List(members.length()) { members.getString(it) },
                // Groups saved before they could have sections have none.
                dividers = obj.optJSONArray("dividers")?.let(::dividersFromJson).orEmpty(),
            )
        }
    }.getOrDefault(emptyList())
        // Launchers from before the minimum may have saved one-app groups.
        .withoutSmallGroups()

    private fun List<AppGroup>.withoutSmallGroups() = filter { it.members.size >= MIN_MEMBERS }

    private fun write(groups: List<AppGroup>): String = JSONArray().apply {
        groups.forEach { group ->
            put(JSONObject().apply {
                put("id", group.id)
                put("name", group.name)
                put("members", JSONArray(group.members))
                if (group.dividers.isNotEmpty()) put("dividers", dividersToJson(group.dividers))
            })
        }
    }.toString()

    companion object {
        /** A group of one app is just that app: it's ungrouped instead. */
        const val MIN_MEMBERS = 2
        private const val KEY = "groups"
        private const val KEY_SEEDED = "defaults_seeded"
    }
}
