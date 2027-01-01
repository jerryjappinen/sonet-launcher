package com.lateralnord.sonetlauncher.data

import androidx.annotation.StringRes
import kotlin.math.roundToInt

/** A folder that "Organize apps" makes, with its apps in [sections]. */
data class OrganizedFolder<T>(@param:StringRes val title: Int, val sections: List<List<T>>) {
    val apps: List<T> get() = sections.flatten()
}

/**
 * Sorts [apps] into folders by what they're used for. Use cases that are alike share a folder (see
 * [UseCase.shared]) until it has more than [BIG_FOLDER] apps: then those with enough apps get their own. A
 * folder with too few apps goes in another ([UseCase.whenFew]). A single app left over is in none of them.
 */
fun <T> foldersByUseCase(apps: List<T>, useCaseOf: (T) -> UseCase): List<OrganizedFolder<T>> {
    val sorted = apps.map { it to useCaseOf(it) }
    val shared = UseCase.entries.associateWithTo(LinkedHashMap()) { folder -> sorted.filter { it.second.shared == folder } }
    // Utilities after those that may add to it, and Other last, as all the rest may.
    val merging = UseCase.entries.filter { it != UseCase.Other && it.shared == it }
        .sortedBy { folder -> if (folder.whenFew == UseCase.Other) 1 else 0 }
    for (folder in merging) {
        val members = shared.getValue(folder)
        if (members.size >= FEW_APPS) continue
        shared[folder.whenFew] = shared.getValue(folder.whenFew) + members
        shared[folder] = emptyList()
    }
    return shared
        .filterValues { it.size >= GroupStore.MIN_MEMBERS }
        .flatMap { (folder, members) -> splitIfBig(folder, members) }
        .map { (folder, members) ->
            // As they were: those that moved here were added at the end.
            val inOrder = sorted.filter { it in members }
            OrganizedFolder(folder.title, sectionsByUseCase(inOrder))
        }
}

/** The folders new users start with, for when there's no AI to ask: see [sortIntoFolders]. */
fun <T> foldersByDefault(apps: List<T>, fallbackOf: (T) -> DefaultFolder, folderOf: (T) -> DefaultFolder?): List<OrganizedFolder<T>> =
    sortIntoFolders(apps, fallbackOf, folderOf).map { (folder, members) ->
        OrganizedFolder(folder.title, if (members.size <= SHORT_FOLDER) listOf(members) else fewSections(members))
    }

private fun <T> splitIfBig(folder: UseCase, members: List<Pair<T, UseCase>>): List<Pair<UseCase, List<Pair<T, UseCase>>>> {
    var rest = members
    val own = mutableListOf<Pair<UseCase, List<Pair<T, UseCase>>>>()
    // The biggest first, so that there are as few folders as possible.
    val parts = members.groupBy { it.second }.filterKeys { it != folder }.toList().sortedByDescending { it.second.size }
    for ((useCase, part) in parts) {
        if (rest.size <= BIG_FOLDER) break
        if (part.size < FEW_APPS || rest.size - part.size < FEW_APPS) continue
        own += useCase to part
        rest = rest - part.toSet()
    }
    // "Music", if that's all that's left of Media.
    val left = rest.map { it.second }.distinct().singleOrNull() ?: folder
    return listOf(left to rest) + own
}

/** Sections by use case if a longer folder has several with enough apps, and else a few even ones. */
private fun <T> sectionsByUseCase(members: List<Pair<T, UseCase>>): List<List<T>> {
    val apps = members.map { it.first }
    if (apps.size <= SHORT_FOLDER) return listOf(apps)
    val (big, small) = members.groupBy { it.second }.values.partition { it.size >= FEW_APPS }
    if (big.size < 2 || big.size > MAX_SECTIONS - 1) return fewSections(apps)
    // Those with only an app or two are together at the end.
    val rest = small.flatten().toSet()
    return (big + listOf(members.filter { it in rest })).filter { it.isNotEmpty() }.map { part -> part.map { it.first } }
}

/** [apps] in the same order, in at most [MAX_SECTIONS] even sections: a divider or two to find the way in a long list. */
fun <T> fewSections(apps: List<T>): List<List<T>> {
    val count = (apps.size / APPS_PER_SECTION).roundToInt().coerceIn(1, MAX_SECTIONS)
    return List(count) { i -> apps.subList(apps.size * i / count, apps.size * (i + 1) / count) }
}

/** As for the folders new users start with: one of two saves little space. */
private const val FEW_APPS = 3
/** About what fits on the screen at once. */
private const val BIG_FOLDER = 12
/** One that needs no dividers. */
private const val SHORT_FOLDER = 8
private const val MAX_SECTIONS = 4
private const val APPS_PER_SECTION = 7f
