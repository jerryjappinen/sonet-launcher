package com.lateralnord.sonetlauncher.data

import android.content.ComponentName
import android.content.pm.ApplicationInfo
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import java.text.Collator

data class AppEntry(
    /** Stable identifier, different for each profile's copy of an app; see [appKey]. */
    val key: String,
    val component: ComponentName,
    val profile: Profile,
    /** The app's own name. Shown as [name]. */
    val label: String,
    /** One-color glyph without a background, tinted when drawn; see [IconRenderer]. */
    val icon: ImageBitmap,
    /** The whole icon in its own colors, as a full square; only loaded with "Color icons" on. */
    val coloredIcon: ImageBitmap? = null,
    /** What the app or its store says it is: one of [ApplicationInfo]'s categories. Often undefined. */
    val category: Int,
    /** False for preinstalled system apps, and where the profile's admin doesn't allow it. */
    val canUninstall: Boolean,
    /**
     * Can't be opened for now: its profile is switched off, or an admin suspended the app. A
     * shortcut, also when its app has disabled it (as Contacts does for a deleted contact).
     */
    val paused: Boolean = false,
    /**
     * Set for a shortcut another app pinned to the home screen, such as a contact or a website,
     * rather than an app: then [component] is its app's activity, and [label] the shortcut's name.
     * It's listed, moved and hidden like an app, and its icon is always in color.
     */
    val shortcutId: String? = null,
) : Draggable {
    val isShortcut: Boolean get() = shortcutId != null

    val packageName: String get() = component.packageName
    val user: UserHandle get() = profile.user

    /** The name to show: a cloned app has an asterisk, to tell it from the original. */
    val name: String get() = if (profile.kind == ProfileKind.Clone) "$label*" else label
}

/**
 * The camera and wallet apps the launcher found: what the round buttons hold to begin with
 * (see [ButtonSlotsStore.seedOnce]).
 */
data class ButtonApps(
    val cameraPackage: String? = null,
    val walletPackage: String? = null,
) {
    val packages: Set<String> get() = setOfNotNull(cameraPackage, walletPackage)
}

data class InstalledApps(
    val apps: List<AppEntry> = emptyList(),
    val buttons: ButtonApps = ButtonApps(),
    val profiles: List<Profile> = emptyList(),
) {
    val personalApps: List<AppEntry> get() = apps.filter { it.profile.kind == ProfileKind.Personal }
}

/**
 * The order apps are listed in: alphabetical, and an app's copies in other profiles right after
 * it (so by [AppEntry.label], without the clones' asterisk).
 */
fun appOrder(): Comparator<AppEntry> {
    val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
    return Comparator<AppEntry> { a, b -> collator.compare(a.label, b.label) }
        .thenBy { it.profile.kind }
        .thenBy { it.profile.serial }
}

/** A group with its installed apps, alphabetical. */
data class GroupSection(
    val group: AppGroup,
    /** Those right in the group. */
    val apps: List<AppEntry>,
    /** The groups inside it, in order. */
    val nested: List<GroupSection> = emptyList(),
) {
    /** Also those in the groups inside it. */
    val allApps: List<AppEntry> get() = apps + nested.flatMap { it.apps }

    /** [apps] in the group's sections, without empty ones. */
    val sections: List<MainSection> by lazy {
        val dividerOf = buildMap { group.dividers.forEach { d -> d.members.forEach { put(it, d.id) } } }
        val bySection = apps.groupBy { dividerOf[it.key] }
        (listOf(null) + group.dividers.map { it.id }).mapNotNull { id -> bySection[id]?.let { MainSection(id, it) } }
    }
}

/**
 * A run of apps in the main list or in a folder, alphabetical. Every section but the first has a
 * divider above it, identified by [dividerId].
 */
data class MainSection(
    val dividerId: String?,
    val apps: List<AppEntry>,
)

/** A round button: with an [app], or with a [folder]. [slot] is what's saved for it. */
data class RoundButton(val slot: String, val app: AppEntry? = null, val folder: GroupSection? = null) {
    /** The app's key, or the folder's id. */
    val key: String get() = app?.key ?: folder!!.group.id
    val item: Draggable get() = app ?: folder!!.group

    fun holds(item: Draggable): Boolean = when (item) {
        is AppEntry -> app?.key == item.key
        is AppGroup -> folder?.group?.id == item.id
    }
}

/** What the home screen shows, top to bottom: ungrouped apps in sections, then groups. */
data class AppSections(
    val main: List<MainSection> = emptyList(),
    val groups: List<GroupSection> = emptyList(),
    /** Apps the user hid, alphabetically. Shown only on request. */
    val hidden: List<AppEntry> = emptyList(),
    /** The round buttons, from the bottom up (see [ButtonSlotsStore]). */
    val buttons: List<RoundButton> = emptyList(),
    /** False until the apps are first loaded, when there's nothing to show yet. */
    val loaded: Boolean = true,
) {
    val mainApps: List<AppEntry> get() = main.flatMap { it.apps }

    /** Those in the list, and on the round buttons. Not those inside another. */
    val allGroups: List<GroupSection> by lazy { groups + buttons.mapNotNull { it.folder } }

    /** The one with [id], on the main level or inside another. */
    fun group(id: String): GroupSection? = allGroups.firstOrNull { it.group.id == id } ?: allGroups.firstNotNullOfOrNull { it.nested(id) }

    /** The one that [id] is inside of, if any. */
    fun parentOf(id: String): GroupSection? = allGroups.firstOrNull { it.nested(id) != null }

    /** Whether the group with [id] is on a round button, or inside one that is. */
    fun isAtButtons(id: String): Boolean = (parentOf(id)?.group?.id ?: id).let { top -> buttons.any { it.key == top } }

    private fun GroupSection.nested(id: String) = nested.firstOrNull { it.group.id == id }
}

/**
 * Splits apps into the main list and the user's groups.
 * - Apps on a round button ([slotKeys], from the bottom up) aren't listed at all, not even as
 *   hidden. They keep their section and group, so taking one off a button puts it back there.
 * - A group on a round button isn't listed either, nor are its apps. If it's too small to show as a group, the
 *   app left of it is on the button instead.
 * - Apps in a group aren't in the main list.
 * - Hidden apps ([hiddenKeys]) are in neither, only in [AppSections.hidden]. They keep their
 *   section, so unhiding puts them back there.
 * - Only installed, visible apps count towards a group: one with fewer than
 *   [GroupStore.MIN_MEMBERS] of them isn't shown as a group, and its app is a level up: in the
 *   main list, or the group that one is inside of. The same goes for a group with only a group in it.
 *   (Hidden and uninstalled apps also leave their group for good, see LauncherViewModel; this
 *   covers what's left, such as apps that are disabled.)
 * - The main list is split into sections as [layout] says; apps no section claims join its
 *   default section. Sections with no apps are left out, so a divider never sits next to
 *   another.
 * App order is preserved, so sort [installed]'s apps before calling; groups are ordered by [nameOrder],
 * as [folderOrder] says.
 */
fun partitionApps(
    installed: InstalledApps,
    groups: List<AppGroup>,
    layout: SectionLayout,
    hiddenKeys: Set<String>,
    slotKeys: List<String>,
    nameOrder: Comparator<String>,
): AppSections {
    val byKey = installed.apps.associateBy { it.key }
    val onButtons = slotKeys.filterTo(HashSet()) { it in byKey }
    val (hidden, apps) = installed.apps
        .filter { it.key !in onButtons }
        .partition { it.key in hiddenKeys }
    val visibleKeys = apps.mapTo(HashSet()) { it.key }
    // Where each app and group shows, if it's in a group: without members that don't show.
    val shownGroups = groups.showing(visibleKeys)
    val groupOf = buildMap { shownGroups.forEach { g -> g.members.forEach { put(it, g.id) } } }
    val shownSlots = slotKeys.afterGroups(before = groups.map { g -> g.copy(members = g.members.filter { it in visibleKeys }) }, after = shownGroups)
    val ungrouped = apps.filter { it.key !in groupOf && it.key !in shownSlots }
    val appsByGroup = apps.filter { it.key in groupOf }.groupBy { groupOf.getValue(it.key) }
    val saved = groups.associateBy { it.id }
    val inOrder = compareBy<GroupSection, String>(folderOrder(nameOrder)) { it.group.name }
    fun sectionsIn(parent: String?): List<GroupSection> = shownGroups.filter { it.parent == parent }
        .map { GroupSection(saved.getValue(it.id), appsByGroup[it.id].orEmpty(), if (parent == null) sectionsIn(it.id) else emptyList()) }
        .sortedWith(inOrder)
    val (floating, sections) = sectionsIn(null).partition { folderSlot(it.group.id) in shownSlots }
    // An app no longer installed leaves its slot, and the ones above it move down.
    val buttons = slotKeys.zip(shownSlots).mapNotNull { (slot, shown) ->
        val app = byKey[shown]
        val folder = floating.firstOrNull { folderSlot(it.group.id) == shown }
        if (app == null && folder == null) null else RoundButton(slot, app, folder)
    }
    val dividers = layout.dividers
    val dividerOf = buildMap { dividers.forEachIndexed { i, d -> d.members.forEach { put(it, i) } } }
    val inTop = layout.top.toHashSet()
    // null is the first section.
    val defaultSection = dividers.indexOfFirst { it.id == layout.defaultDividerId }.takeIf { it >= 0 }
    val bySection = ungrouped.groupBy { dividerOf[it.key] ?: if (it.key in inTop) null else defaultSection }
    val mainSections = (listOf(null) + dividers.indices).mapNotNull { i ->
        bySection[i]?.let { apps -> MainSection(i?.let { dividers[it].id }, apps) }
    }
    return AppSections(main = mainSections, groups = sections, hidden = hidden, buttons = buttons)
}
