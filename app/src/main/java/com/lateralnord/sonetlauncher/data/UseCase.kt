package com.lateralnord.sonetlauncher.data

import android.content.pm.ApplicationInfo
import androidx.annotation.StringRes
import com.lateralnord.sonetlauncher.R

/**
 * What an app is used for, which decides its folder for a new user whose phone has on-device AI. The AI picks one
 * of these for each app, by its name here and the [hint] in the prompt; those without a hint it can't pick.
 * [title] is the folder's name. None of this is saved.
 */
enum class UseCase(@param:StringRes val title: Int, val hint: String?) {
    Social(R.string.folder_social, "social networks, chat, dating, communities"),
    Games(R.string.folder_games, "games, and apps for players"),
    /** All of the next three, and for apps known to be one of them, but not which. */
    Media(R.string.folder_media, null),
    Music(R.string.folder_music, "music, radio, podcasts, audiobooks"),
    Video(R.string.folder_video, "video, films, TV, streaming"),
    Photos(R.string.folder_photos, "camera, photos, drawing, photo and video editing"),
    News(R.string.folder_news, "news, magazines, weather"),
    Productivity(R.string.folder_productivity, "email, notes, calendar, documents, work, AI assistants"),
    Education(R.string.folder_education, "learning, languages, books, reference"),
    Finance(R.string.folder_finance, "banks, payments, investing, insurance, taxes"),
    Shopping(R.string.folder_shopping, "stores, marketplaces, loyalty cards, parcels"),
    Food(R.string.folder_food, "restaurants, food delivery, groceries, recipes"),
    Travel(R.string.folder_travel, "maps, public transport, taxis, cars, flights, hotels"),
    Health(R.string.folder_health, "fitness, sports, sleep, doctors, medicine"),
    Home(R.string.folder_home, "smart home, appliances, TV remotes, speakers"),
    Utilities(R.string.folder_utility, "files, passwords, security, VPN, phone settings, tools"),
    Other(R.string.folder_other, "anything else");

    /** The folder it shares with others, as long as that isn't too big. */
    val shared: UseCase
        get() = when (this) {
            Music, Video, Photos -> Media
            Education -> Productivity
            Food -> Shopping
            Home -> Utilities
            else -> this
        }

    /** Where its apps go when there are too few for a folder. */
    val whenFew: UseCase
        get() = when (this) {
            News -> Media
            Finance, Productivity -> Utilities
            else -> Other
        }
}

/** An app as the AI is told about it. */
data class AppToSort(val packageName: String, val name: String)

/** Few enough for the answer to be well within what the model can write at once: 256 tokens. */
const val APPS_PER_PROMPT = 20

/** Asks for the [UseCase] of each of [apps], by number: see [parseUseCases]. */
fun useCasePrompt(apps: List<AppToSort>): String = buildString {
    appendLine("Sort these Android apps by what people use them for. Categories:")
    UseCase.entries.forEach { if (it.hint != null) appendLine("${it.name}: ${it.hint}") }
    appendLine()
    appendLine("Apps, each with its package name:")
    apps.forEachIndexed { i, app -> appendLine("${i + 1}. ${app.name.forPrompt()} (${app.packageName})") }
    appendLine()
    appendLine("For every app, write one line with its number and one category from the list, such as \"1: Travel\". Write nothing else.")
}

/** On one line, and not too long: apps can call themselves anything. */
private fun String.forPrompt() = replace(Regex("[\\s\\p{Z}\\p{C}]+"), " ").trim().take(40)

/**
 * The AI's [answer] to [useCasePrompt], by package name. Lines that aren't as asked are skipped, and so are apps
 * it gave two different answers for.
 */
fun parseUseCases(answer: String, apps: List<AppToSort>): Map<String, UseCase> {
    val byName = UseCase.entries.filter { it.hint != null }.associateBy { it.name.lowercase() }
    return AnswerLine.findAll(answer)
        .mapNotNull { line ->
            val app = line.groupValues[1].toIntOrNull()?.let { apps.getOrNull(it - 1) } ?: return@mapNotNull null
            byName[line.groupValues[2].lowercase()]?.let { app.packageName to it }
        }
        .groupBy({ it.first }, { it.second })
        .mapNotNull { (packageName, found) -> found.distinct().singleOrNull()?.let { packageName to it } }
        .toMap()
}

private val AnswerLine = Regex("^[\\s*-]*(\\d{1,3})[*\\s]*[:.)-][*\\s]*([A-Za-z]+)[*\\s.]*$", RegexOption.MULTILINE)

/** The [UseCase] of an app that the AI gave none for, from what Sonet and Android know about it. */
fun knownUseCaseOf(packageName: String, category: Int, roles: AppRoles): UseCase =
    when (defaultFolderOf(packageName, category, roles)) {
        DefaultFolder.Games -> UseCase.Games
        DefaultFolder.Social -> UseCase.Social
        DefaultFolder.News -> UseCase.News
        DefaultFolder.Productivity -> UseCase.Productivity
        DefaultFolder.Utility -> UseCase.Utilities
        DefaultFolder.Media -> categoryUseCase(category).takeIf { it.shared == UseCase.Media } ?: UseCase.Media
        // Who made it isn't what it's for.
        DefaultFolder.Google, DefaultFolder.Samsung, DefaultFolder.Other, null -> categoryUseCase(category)
    }

private fun categoryUseCase(category: Int): UseCase = when (category) {
    ApplicationInfo.CATEGORY_GAME -> UseCase.Games
    ApplicationInfo.CATEGORY_AUDIO -> UseCase.Music
    ApplicationInfo.CATEGORY_VIDEO -> UseCase.Video
    ApplicationInfo.CATEGORY_IMAGE -> UseCase.Photos
    ApplicationInfo.CATEGORY_SOCIAL -> UseCase.Social
    ApplicationInfo.CATEGORY_NEWS -> UseCase.News
    ApplicationInfo.CATEGORY_MAPS -> UseCase.Travel
    ApplicationInfo.CATEGORY_PRODUCTIVITY -> UseCase.Productivity
    else -> UseCase.Other
}
