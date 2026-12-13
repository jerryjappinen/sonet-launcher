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
        isMusicPlayer: Boolean = false,
    ) = defaultFolderOf(packageName, category, isMusicPlayer)

    @Test
    fun knownAppsNeedNoCategory() {
        assertEquals(DefaultFolder.Media, folderOf("com.spotify.music"))
        assertEquals(DefaultFolder.Social, folderOf("com.reddit.frontpage"))
        assertEquals(DefaultFolder.Games, folderOf("com.mojang.minecraftpe"))
        assertEquals(DefaultFolder.Utility, folderOf("com.google.android.deskclock"))
    }

    @Test
    fun knownAppsIgnoreTheirCategory() {
        assertEquals(DefaultFolder.Google, folderOf("com.google.android.youtube", ApplicationInfo.CATEGORY_VIDEO))
        assertEquals(DefaultFolder.Media, folderOf("tv.twitch.android.app", ApplicationInfo.CATEGORY_SOCIAL))
        // Messaging apps stay in the main list.
        assertNull(folderOf("com.whatsapp", ApplicationInfo.CATEGORY_SOCIAL))
    }

    @Test
    fun otherAppsGoByTheirCategory() {
        assertEquals(DefaultFolder.Games, folderOf("com.example", ApplicationInfo.CATEGORY_GAME))
        assertEquals(DefaultFolder.Media, folderOf("com.example", ApplicationInfo.CATEGORY_AUDIO))
        assertEquals(DefaultFolder.Media, folderOf("com.example", ApplicationInfo.CATEGORY_VIDEO))
        assertEquals(DefaultFolder.Social, folderOf("com.example", ApplicationInfo.CATEGORY_SOCIAL))
        assertEquals(DefaultFolder.Media, folderOf("com.example", isMusicPlayer = true))
        assertEquals(DefaultFolder.Games, folderOf("com.example", ApplicationInfo.CATEGORY_GAME, isMusicPlayer = true))
    }

    @Test
    fun unknownAppsStayInTheMainList() {
        assertNull(folderOf("com.example"))
        assertNull(folderOf("com.example", ApplicationInfo.CATEGORY_NEWS))
        assertNull(folderOf("com.example", ApplicationInfo.CATEGORY_PRODUCTIVITY))
    }

    @Test
    fun smallFoldersAreLeftOut() {
        val apps = listOf("g1", "m1", "g2", "m2", "g3", "x")
        val folders = sortIntoFolders(apps) {
            when (it[0]) {
                'g' -> DefaultFolder.Games
                'm' -> DefaultFolder.Media
                else -> null
            }
        }
        assertEquals(mapOf(DefaultFolder.Games to listOf("g1", "g2", "g3")), folders)
    }

    @Test
    fun everyKnownAppIsInOneList() {
        val lists = with(DefaultApps) {
            listOf(
                HIDDEN_PACKAGES, GOOGLE_GROUP_PACKAGES, UNSORTED_PACKAGES, GAMES_PACKAGES,
                MEDIA_PACKAGES, SOCIAL_PACKAGES, UTILITY_PACKAGES,
            )
        }
        val repeated = lists.flatten().groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertTrue("In several lists: $repeated", repeated.isEmpty())
    }
}
