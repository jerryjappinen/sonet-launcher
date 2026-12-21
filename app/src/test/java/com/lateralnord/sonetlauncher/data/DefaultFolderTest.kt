package com.lateralnord.sonetlauncher.data

import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultFolderTest {
    private fun folderOf(
        packageName: String,
        category: Int = ApplicationInfo.CATEGORY_UNDEFINED,
        roles: AppRoles = AppRoles(),
    ) = defaultFolderOf(packageName, category, roles)

    @Test
    fun everydayAppsStayInTheMainList() {
        assertNull(folderOf("com.google.android.deskclock"))
        assertNull(folderOf("com.sec.android.daemonapp"))
        assertNull(folderOf("com.example.clock", roles = AppRoles(everyday = setOf("com.example.clock"))))
        // Android counts messaging apps as social.
        assertNull(folderOf("com.whatsapp", ApplicationInfo.CATEGORY_SOCIAL))
    }

    @Test
    fun calculatorsStartInUtility() {
        assertEquals(DefaultFolder.Utility, folderOf("com.google.android.calculator"))
        assertEquals(DefaultFolder.Utility, folderOf("com.sec.android.app.popupcalculator"))
        assertEquals(DefaultFolder.Utility, folderOf("com.example.calc", roles = AppRoles(calculators = setOf("com.example.calc"))))
    }

    @Test
    fun onlyMainAppsStayInTheMainList() {
        val chrome = "com.android.chrome"
        val photos = "com.google.android.apps.photos"
        val calendar = "com.google.android.calendar"
        val pixel = AppRoles(mainApps = setOf(chrome, photos, calendar))
        pixel.mainApps.forEach { assertNull(folderOf(it, roles = pixel)) }

        val samsung = AppRoles(mainApps = setOf("com.sec.android.app.sbrowser", "com.sec.android.gallery3d", "com.samsung.android.calendar"))
        samsung.mainApps.forEach {
            assertNull(folderOf(it, roles = samsung))
            assertEquals(DefaultFolder.Samsung, folderOf(it, roles = pixel))
        }
        assertEquals(DefaultFolder.Google, folderOf(chrome, roles = samsung))
        assertEquals(DefaultFolder.Google, folderOf(photos, roles = samsung))
        assertEquals(DefaultFolder.Google, folderOf(calendar, roles = samsung))
    }

    @Test
    fun knownAppsNeedNoCategory() {
        assertEquals(DefaultFolder.Media, folderOf("com.spotify.music"))
        assertEquals(DefaultFolder.Social, folderOf("com.reddit.frontpage"))
        assertEquals(DefaultFolder.Games, folderOf("com.mojang.minecraftpe"))
        assertEquals(DefaultFolder.Utility, folderOf("com.google.android.apps.recorder"))
    }

    @Test
    fun knownAppsIgnoreTheirCategory() {
        assertEquals(DefaultFolder.Media, folderOf("com.google.android.youtube", ApplicationInfo.CATEGORY_VIDEO))
        assertEquals(DefaultFolder.Media, folderOf("com.google.android.apps.youtube.music", ApplicationInfo.CATEGORY_AUDIO))
        assertEquals(DefaultFolder.Google, folderOf("com.google.android.gm", ApplicationInfo.CATEGORY_PRODUCTIVITY))
        assertEquals(DefaultFolder.Media, folderOf("tv.twitch.android.app", ApplicationInfo.CATEGORY_SOCIAL))
        // The Google app can show alarms too.
        val google = "com.google.android.googlequicksearchbox"
        assertEquals(DefaultFolder.Google, folderOf(google, roles = AppRoles(everyday = setOf(google))))
    }

    @Test
    fun otherGoogleAppsGoByTheirPackageName() {
        assertEquals(DefaultFolder.Google, folderOf("com.google.android.apps.playconsole", ApplicationInfo.CATEGORY_PRODUCTIVITY))
        assertEquals(DefaultFolder.Google, folderOf("com.google.android.apps.magazines", ApplicationInfo.CATEGORY_NEWS))
        assertEquals(DefaultFolder.Google, folderOf("com.chrome.beta"))
        assertEquals(DefaultFolder.Other, folderOf("com.googleish.example"))
        // Those with a place of their own keep it.
        assertEquals(DefaultFolder.Media, folderOf("com.google.android.videos"))
        assertEquals(DefaultFolder.Games, folderOf("com.google.android.play.games"))
        assertNull(folderOf("com.google.android.apps.messaging"))
    }

    @Test
    fun samsungAppsGoByTheirPackageName() {
        assertEquals(DefaultFolder.Samsung, folderOf("com.samsung.android.app.notes"))
        assertEquals(DefaultFolder.Samsung, folderOf("com.sec.android.app.music", ApplicationInfo.CATEGORY_AUDIO))
        assertEquals(DefaultFolder.Samsung, folderOf("com.samsung.android.app.reminder", ApplicationInfo.CATEGORY_PRODUCTIVITY))
        assertEquals(DefaultFolder.Other, folderOf("com.section.example"))
    }

    @Test
    fun otherAppsGoByTheirCategory() {
        assertEquals(DefaultFolder.Games, folderOf("com.example", ApplicationInfo.CATEGORY_GAME))
        assertEquals(DefaultFolder.Media, folderOf("com.example", ApplicationInfo.CATEGORY_AUDIO))
        assertEquals(DefaultFolder.Media, folderOf("com.example", ApplicationInfo.CATEGORY_VIDEO))
        assertEquals(DefaultFolder.Social, folderOf("com.example", ApplicationInfo.CATEGORY_SOCIAL))
        assertEquals(DefaultFolder.News, folderOf("com.example", ApplicationInfo.CATEGORY_NEWS))
        assertEquals(DefaultFolder.Productivity, folderOf("com.example", ApplicationInfo.CATEGORY_PRODUCTIVITY))
        val musicPlayer = AppRoles(musicPlayers = setOf("com.example"))
        assertEquals(DefaultFolder.Media, folderOf("com.example", roles = musicPlayer))
        assertEquals(DefaultFolder.Games, folderOf("com.example", ApplicationInfo.CATEGORY_GAME, musicPlayer))
    }

    @Test
    fun everythingElseGoesInOther() {
        assertEquals(DefaultFolder.Other, folderOf("com.example"))
        assertEquals(DefaultFolder.Other, folderOf("com.example", ApplicationInfo.CATEGORY_MAPS))
    }

    private fun sort(vararg apps: String) = sortIntoFolders(apps.toList()) {
        when (it[0]) {
            'g' -> DefaultFolder.Games
            'm' -> DefaultFolder.Media
            'o' -> DefaultFolder.Other
            else -> null
        }
    }

    @Test
    fun youTubeGoesWithGoogleWithoutAMediaFolder() {
        val youTube = "com.google.android.youtube"
        val music = "com.google.android.apps.youtube.music"
        fun sort(vararg apps: String) = sortIntoFolders(apps.toList(), fallbackOf = ::defaultFallbackOf) { folderOf(it) }
        assertEquals(
            mapOf(DefaultFolder.Google to listOf("com.google.android.gm", youTube, music)),
            sort("com.google.android.gm", youTube, music),
        )
        // Together with Google's own when there are too few of those for a folder, too.
        assertEquals(mapOf(DefaultFolder.Google to listOf("com.google.android.gm", youTube)), sort("com.google.android.gm", youTube))
        // In Media when there are enough.
        assertEquals(
            mapOf(DefaultFolder.Media to listOf(youTube, music, "com.spotify.music")),
            sort(youTube, music, "com.spotify.music"),
        )
        // Other apps still go in Other.
        assertEquals(
            mapOf(DefaultFolder.Google to listOf(youTube, music), DefaultFolder.Other to listOf("com.example", "com.example.two")),
            sort(youTube, music, "com.example", "com.example.two"),
        )
    }

    @Test
    fun appsOfSmallFoldersGoInOther() {
        assertEquals(
            mapOf(DefaultFolder.Games to listOf("g1", "g2", "g3"), DefaultFolder.Other to listOf("m1", "m2", "o1")),
            sort("g1", "m1", "g2", "x", "m2", "g3", "o1"),
        )
    }

    @Test
    fun aSingleLeftoverStaysInTheMainList() {
        assertEquals(emptyMap<DefaultFolder, List<String>>(), sort("m1", "x"))
    }

    @Test
    fun longFoldersStartInEvenSections() {
        fun sizes(apps: Int) = evenSections(List(apps) { it }).map { it.size }
        assertEquals(listOf(2), sizes(2))
        assertEquals(listOf(7), sizes(7))
        assertEquals(listOf(4, 4), sizes(8))
        assertEquals(listOf(5, 4, 4), sizes(13))
        assertEquals(listOf(5, 5, 5, 4, 4), sizes(23))
        for (n in 2..200) {
            val apps = List(n) { it }
            assertEquals(apps, evenSections(apps).flatten())
            if (n >= 8) assertTrue("$n: ${sizes(n)}", sizes(n).all { it in 4..6 })
        }
    }

    @Test
    fun everyKnownAppIsInOneList() {
        val lists = with(DefaultApps) {
            listOf(
                HIDDEN_PACKAGES, GOOGLE_GROUP_PACKAGES, EVERYDAY_PACKAGES, MESSAGING_PACKAGES, GAMES_PACKAGES,
                MEDIA_PACKAGES, SOCIAL_PACKAGES, UTILITY_PACKAGES,
            )
        }
        val repeated = lists.flatten().groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertTrue("In several lists: $repeated", repeated.isEmpty())
    }
}
