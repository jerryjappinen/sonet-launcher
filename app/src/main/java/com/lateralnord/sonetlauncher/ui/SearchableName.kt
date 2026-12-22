package com.lateralnord.sonetlauncher.ui

import java.text.Normalizer
import java.util.Locale

/** How well a name matches what was typed, best first. */
internal enum class NameMatch { Start, WordStart, Initials, EveryWord, Within }

/**
 * An app's [name], ready to be searched: whatever the case, spaces, punctuation and accents, in it or
 * in what's typed. So "playstore" finds Play Store, and "pokemon" Pokémon.
 */
internal class SearchableName(private val name: String) {
    private val plain = name.plain()
    private val words = name.words()
    private val initials = words.joinToString("") { it.take(1) }
    /** From each word to the end, without spaces: "playstore" and "store" for Play Store. */
    private val fromEachWord = words.indices.map { words.drop(it).joinToString("") }

    /** How it matches [query]. Null if it doesn't. */
    fun match(query: String): NameMatch? {
        val typed = query.words()
        // Such as an emoji, which can be all there is in a name.
        if (typed.isEmpty()) return NameMatch.Within.takeIf { query.isNotBlank() && query.trim() in name }
        val joined = typed.joinToString("")
        return when {
            fromEachWord.firstOrNull()?.startsWith(joined) == true -> NameMatch.Start
            fromEachWord.any { it.startsWith(joined) } -> NameMatch.WordStart
            // One letter is the start of a word already.
            joined.length > 1 && joined in initials -> NameMatch.Initials
            typed.size > 1 && typed.all { part -> words.any { it.startsWith(part) } } -> NameMatch.EveryWord
            query.trim().plain() in plain -> NameMatch.Within
            else -> null
        }
    }

    /** Whether [query] is in it with the same accents, as "ä" and "a" are different letters in many languages. */
    fun hasExactly(query: String) = name.contains(query.trim(), ignoreCase = true)
}

/** These, by their [name], that match [query]: the best matches first, then by the alphabet. */
internal fun <T> List<T>.matching(query: String, name: (T) -> SearchableName, label: (T) -> String): List<T> =
    mapNotNull { item -> name(item).match(query)?.let { item to it } }
        .sortedWith(compareBy({ it.second }, { !name(it.first).hasExactly(query) }, { label(it.first).lowercase() }))
        .map { it.first }

/** In lower case and without accents, but only those of letters such as Latin and Greek: in others, they can be vowels. */
private fun String.plain(): String =
    Normalizer.normalize(lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Accents, "")
        .map { OtherLetters[it] ?: it.toString() }
        .joinToString("")

/** The words in it, [plain]. A capital in the middle starts one too, as in YouTube. */
private fun String.words(): List<String> =
    replace(CapitalInside, " ").plain().split(NotInWords).filter { it.isNotEmpty() }

private val Accents = Regex("[\\u0300-\\u036F]")
/** Letters that aren't another one with an accent, but are typed that way. */
private val OtherLetters = mapOf('ß' to "ss", 'æ' to "ae", 'œ' to "oe", 'ø' to "o", 'ł' to "l", 'đ' to "d", 'ı' to "i")
private val CapitalInside = Regex("(?<=\\p{Ll})(?=\\p{Lu})")
/** Marks are part of a word, as vowels in Hindi are. */
private val NotInWords = Regex("[^\\p{L}\\p{M}\\p{N}]+")
