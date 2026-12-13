package com.lateralnord.sonetlauncher.data

import android.content.pm.ApplicationInfo
import androidx.annotation.StringRes
import com.lateralnord.sonetlauncher.R

/**
 * The folders new users start with. Each is only made if at least [minApps] apps belong in it.
 * After that they're ordinary folders: nothing is sorted into them again.
 */
enum class DefaultFolder(@param:StringRes val title: Int, val minApps: Int) {
    Google(R.string.folder_google, GroupStore.MIN_MEMBERS),
    Games(R.string.folder_games, MIN_APPS),
    Media(R.string.folder_media, MIN_APPS),
    Social(R.string.folder_social, MIN_APPS),
    Utility(R.string.folder_utility, MIN_APPS),
}

/** A folder of two saves little space, and costs an extra tap. */
private const val MIN_APPS = 3

/**
 * The folder an app starts in, or null for the main list. The lists of known apps in
 * [DefaultApps] come first; other apps go by the [category] they report, if any, and by
 * whether they say they're a music player.
 */
fun defaultFolderOf(packageName: String, category: Int, isMusicPlayer: Boolean): DefaultFolder? = when (packageName) {
    in DefaultApps.GOOGLE_GROUP_PACKAGES -> DefaultFolder.Google
    in DefaultApps.UNSORTED_PACKAGES -> null
    in DefaultApps.GAMES_PACKAGES -> DefaultFolder.Games
    in DefaultApps.MEDIA_PACKAGES -> DefaultFolder.Media
    in DefaultApps.SOCIAL_PACKAGES -> DefaultFolder.Social
    in DefaultApps.UTILITY_PACKAGES -> DefaultFolder.Utility
    else -> when (category) {
        ApplicationInfo.CATEGORY_GAME -> DefaultFolder.Games
        ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> DefaultFolder.Media
        ApplicationInfo.CATEGORY_SOCIAL -> DefaultFolder.Social
        else -> if (isMusicPlayer) DefaultFolder.Media else null
    }
}

/** Sorts [apps] into the folders [folderOf] gives, leaving out folders with too few apps. */
fun <T> sortIntoFolders(apps: List<T>, folderOf: (T) -> DefaultFolder?): Map<DefaultFolder, List<T>> = buildMap {
    apps.groupBy(folderOf).forEach { (folder, members) ->
        if (folder != null && members.size >= folder.minApps) put(folder, members)
    }
}
