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
 * first section. A group can be inside another, its [parent] (an id), but only one level deep. Null: on
 * the main level.
 */
data class AppGroup(
    val id: String,
    val name: String,
    val members: List<String>,
    val dividers: List<Divider> = emptyList(),
    val parent: String? = null,
) : Draggable

/** What can be dragged on the home screen: an app or a group. */
sealed interface Draggable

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
 * The group with [key] in a section of its own, [newId], after the others: what's left of a group inside it. It may
 * not be a member, while that group is only out of view.
 */
internal fun AppGroup.withOwnSection(key: String, newId: String): AppGroup {
    if (members.all { it == key }) return copy(dividers = emptyList())
    val others = dividers.map { it.copy(members = it.members - key) }.filter { it.members.isNotEmpty() }
    return copy(dividers = others + Divider(newId, listOf(key)))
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

/**
 * These groups, none too deep or too small. A group has to hold at least [GroupStore.MIN_MEMBERS] things
 * (apps, or groups inside it): of one with less, what's left moves up a level, to a section of its own in its parent, or to the main list.
 */
internal fun List<AppGroup>.tidied(): List<AppGroup> {
    val topIds = filter { it.parent == null }.mapTo(HashSet()) { it.id }
    val (nested, small) = filter { it.parent in topIds }.partition { it.members.size >= GroupStore.MIN_MEMBERS }
    val nestedIds = nested.mapTo(HashSet()) { it.id }
    // Of any others, the parent is gone, or in another group itself.
    val top = filter { it.parent !in topIds }.map { group ->
        val left = small.filter { it.parent == group.id }.flatMap { it.members }
        left.fold(group.copy(parent = null)) { all, key -> all.with(listOf(key)).withOwnSection(key, UUID.randomUUID().toString()) }
    }
    val kept = top.filter { group -> group.members.size + nested.count { it.parent == group.id } >= GroupStore.MIN_MEMBERS }
        .associateBy { it.id }
    val nestedById = nested.associateBy { it.id }
    // In the order they were.
    return mapNotNull { group ->
        if (group.id in nestedIds) nestedById.getValue(group.id).let { if (it.parent in kept) it else it.copy(parent = null) }
        else kept[group.id]
    }
}

/** These groups with only the members that are [visible], each group and app where it shows then. */
internal fun List<AppGroup>.showing(visible: Set<String>): List<AppGroup> =
    map { group -> group.copy(members = group.members.filter { it in visible }) }.tidied()

/**
 * These groups with [id] inside [parent], or on the main level if that's null. Groups that were inside it
 * end up next to it there, as there's only one level. Nothing changes if [parent] can't hold groups.
 */
internal fun List<AppGroup>.withGroupIn(id: String, parent: String?): List<AppGroup> {
    if (parent == null) return map { if (it.id == id) it.copy(parent = null) else it }
    if (parent == id || none { it.id == parent && it.parent == null }) return this
    return map { if (it.id == id || it.parent == id) it.copy(parent = parent) else it }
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
 * holds at least [MIN_MEMBERS] apps or other groups: see [tidied]. [onUngrouped] is for an app that's then
 * left on the main level, just before it is. [onTidied] is for each change: the groups as they'd be, and
 * without those that are then too small.
 */
class GroupStore(
    context: Context,
    private val onUngrouped: (member: String) -> Unit = {},
    private val onTidied: (before: List<AppGroup>, after: List<AppGroup>) -> Unit = { _, _ -> },
) {
    private val prefs = context.getSharedPreferences("app_groups", Context.MODE_PRIVATE)

    private val _groups = MutableStateFlow(read())
    val groups: StateFlow<List<AppGroup>> = _groups.asStateFlow()

    /**
     * Creates a group holding [members] (taken out of any other group), split by [dividers], and
     * returns its id. It's inside [parent], if there is one: if nothing else is left in that, it takes its place.
     */
    fun create(name: String, members: List<String>, dividers: List<Divider> = emptyList(), parent: String? = null): String {
        val id = UUID.randomUUID().toString()
        update { groups -> groups.withoutMembers(members) + AppGroup(id, name, members.distinct(), dividers, parent) }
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

    /** Moves a group into another, or to the main level: see [withGroupIn]. */
    fun move(id: String, parent: String?) = update { it.withGroupIn(id, parent) }

    fun rename(id: String, name: String) =
        update { groups -> groups.map { if (it.id == id) it.copy(name = name) else it } }

    /** Saves how a group is split into sections; see [AppGroup.withSections]. */
    fun setSections(id: String, sections: List<MainSection>) {
        val keys = sections.map { section -> section.dividerId to section.apps.map { it.key } }
        update { groups -> groups.map { if (it.id == id) it.withSections(keys) else it } }
    }

    /** For an app that shows in the group only while the one it's in, inside this, has too little to show. */
    fun giveOwnSection(id: String, member: String) = update { groups ->
        groups.map { if (it.id == id) it.withOwnSection(member, UUID.randomUUID().toString()) else it }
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
        val changed = transform(_groups.value)
        val next = changed.tidied()
        val grouped = next.flatMapTo(HashSet()) { it.members }
        changed.flatMap { it.members }.filter { it !in grouped }.forEach(onUngrouped)
        onTidied(changed, next)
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
                // Nor could they be inside another.
                parent = obj.optString("parent").ifEmpty { null },
            )
        }
    }.getOrDefault(emptyList())
        // Launchers from before the minimum may have saved one-app groups.
        .tidied()

    private fun write(groups: List<AppGroup>): String = JSONArray().apply {
        groups.forEach { group ->
            put(JSONObject().apply {
                put("id", group.id)
                put("name", group.name)
                put("members", JSONArray(group.members))
                if (group.dividers.isNotEmpty()) put("dividers", dividersToJson(group.dividers))
                group.parent?.let { put("parent", it) }
            })
        }
    }.toString()

    companion object {
        /** A group of one thing is just that: it's ungrouped instead. */
        const val MIN_MEMBERS = 2
        private const val KEY = "groups"
        private const val KEY_SEEDED = "defaults_seeded"
    }
}
