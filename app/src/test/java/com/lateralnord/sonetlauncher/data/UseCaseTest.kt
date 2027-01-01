package com.lateralnord.sonetlauncher.data

import android.content.pm.ApplicationInfo
import com.lateralnord.sonetlauncher.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UseCaseTest {
    private val apps = listOf(AppToSort("a", "Areena"), AppToSort("b", "Bank"), AppToSort("c", "Cab"))

    /** [counts] apps of each use case, named after it. */
    private fun folders(vararg counts: Pair<UseCase, Int>): Map<Int, List<List<String>>> {
        val apps = counts.flatMap { (useCase, count) -> List(count) { "$useCase$it" to useCase } }.toMap()
        val folders = foldersByUseCase(apps.keys.toList()) { apps.getValue(it) }
        assertEquals("no folder twice", folders.size, folders.distinctBy { it.title }.size)
        return folders.associate { it.title to it.sections }
    }

    private fun Map<Int, List<List<String>>>.sizes() = mapValues { (_, sections) -> sections.sumOf { it.size } }

    @Test
    fun `an answer is read by number`() {
        assertEquals(
            mapOf("a" to UseCase.Video, "b" to UseCase.Finance, "c" to UseCase.Travel),
            parseUseCases("1: Video\n2. finance\n **3**: Travel.\n", apps),
        )
    }

    @Test
    fun `what wasn't asked for is skipped`() {
        val answer = "Here you go:\n0: Video\n1: Banking\n2: Finance\n2: Shopping\n3: Travel\n4: Games\n1: Media\n99999: Games"
        assertEquals(mapOf("c" to UseCase.Travel), parseUseCases(answer, apps))
        assertEquals(emptyMap<String, UseCase>(), parseUseCases("", apps))
    }

    @Test
    fun `names of apps stay on their line in the prompt`() {
        val prompt = useCasePrompt(listOf(AppToSort("com.example", "Nice\n2. app" + "!".repeat(100))))
        assertTrue(prompt.lines().any { it.startsWith("1. Nice 2. app!") && it.endsWith("(com.example)") && it.length < 70 })
        assertFalse(prompt.contains("Media:"))
    }

    @Test
    fun `alike apps share a folder until it's too big`() {
        assertEquals(mapOf(R.string.folder_media to 9), folders(UseCase.Music to 4, UseCase.Video to 5).sizes())
        assertEquals(
            mapOf(R.string.folder_music to 6, R.string.folder_video to 8),
            folders(UseCase.Music to 6, UseCase.Video to 8).sizes(),
        )
        assertEquals(
            mapOf(R.string.folder_media to 7, R.string.folder_video to 8),
            folders(UseCase.Music to 5, UseCase.Photos to 2, UseCase.Video to 8).sizes(),
        )
    }

    @Test
    fun `too few apps for a folder go in another`() {
        assertEquals(
            mapOf(R.string.folder_utility to 6, R.string.folder_other to 3),
            folders(UseCase.Finance to 2, UseCase.Utilities to 4, UseCase.Health to 1, UseCase.Travel to 2).sizes(),
        )
        // One left over is in no folder.
        assertEquals(mapOf(R.string.folder_games to 3), folders(UseCase.Games to 3, UseCase.Health to 1).sizes())
    }

    @Test
    fun `no app is lost or in two folders`() {
        for (count in 1..20) {
            val all = UseCase.entries.associateWith { (it.ordinal * count) % 17 }
            val sorted = folders(*all.toList().toTypedArray()).values.flatten().flatten()
            assertEquals(sorted.size, sorted.distinct().size)
            assertTrue(all.values.sum() - sorted.size <= 1)
        }
    }

    @Test
    fun `only longer folders have sections, and not many`() {
        assertEquals(1, folders(UseCase.Games to 8).getValue(R.string.folder_games).size)
        assertEquals(listOf(6, 6), folders(UseCase.Games to 12).getValue(R.string.folder_games).map { it.size })
        assertEquals(4, folders(UseCase.Games to 60).getValue(R.string.folder_games).size)
        // By use case, where there are several.
        val media = folders(UseCase.Music to 4, UseCase.Video to 5, UseCase.Photos to 1).getValue(R.string.folder_media)
        assertEquals(listOf(4, 5, 1), media.map { it.size })
        assertTrue(media[0].all { it.startsWith("Music") })
    }

    @Test
    fun `without an answer, apps go by what's known`() {
        assertEquals(UseCase.Music, knownUseCaseOf("com.spotify.music", ApplicationInfo.CATEGORY_AUDIO, AppRoles()))
        assertEquals(UseCase.Media, knownUseCaseOf("com.spotify.music", ApplicationInfo.CATEGORY_UNDEFINED, AppRoles()))
        assertEquals(UseCase.Travel, knownUseCaseOf("com.google.android.apps.maps", ApplicationInfo.CATEGORY_MAPS, AppRoles()))
        assertEquals(UseCase.Other, knownUseCaseOf("com.example", ApplicationInfo.CATEGORY_UNDEFINED, AppRoles()))
    }
}
