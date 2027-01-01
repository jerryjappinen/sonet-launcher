package com.lateralnord.sonetlauncher.data

/**
 * The font of Sonet's text. Listed in the order the menu shows them. Saved by name, so reordering is safe.
 *
 * Android draws any letter that a font doesn't have in another one, so nothing is ever missing, but names
 * would be in a mix of fonts. So each is only offered for languages written in one of its [scripts] (as ISO 15924 calls
 * them): null is for all of them. One more font is one more line here, its files in fontFamilyOf and its license.
 */
enum class AppFont(private val scripts: Set<String>?) {
    /** The phone's own: see systemFontFamily. What it is if nothing is saved. */
    System(null),
    /** Rounded, and the only one with sliders: see [GoogleSansLook]. Not offered on phones whose own font it is. */
    GoogleSansFlex(setOf("Latn")),
    /** Android's own. It comes with one for each of these scripts. */
    Serif(
        EUROPEAN + setOf(
            "Hans", "Hant", "Jpan", "Kore", "Hebr", "Thai", "Deva", "Armn", "Beng", "Ethi", "Geor", "Gujr", "Guru",
            "Khmr", "Knda", "Laoo", "Mlym", "Mymr", "Sinh", "Taml", "Telu",
        )
    ),
    Manrope(EUROPEAN),
    JetBrainsMono(EUROPEAN);

    fun supports(script: String): Boolean = scripts == null || script in scripts

    /**
     * This one, or the phone's own for a [script] that it doesn't support, or if it's the same one
     * ([systemIsGoogleSans]). What's picked stays saved meanwhile.
     */
    fun usedFor(script: String, systemIsGoogleSans: Boolean): AppFont = if (this in offeredFor(script, systemIsGoogleSans)) this else System

    /** Whether [GoogleSansLook] changes how it looks in [script]. */
    fun hasLook(script: String, systemIsGoogleSans: Boolean): Boolean =
        GoogleSansFlex.supports(script) && this == if (systemIsGoogleSans) System else GoogleSansFlex

    companion object {
        /** Those to pick from for a language in [script]. It's only for [GoogleSansFlex] that the phone's own may be the same. */
        fun offeredFor(script: String, systemIsGoogleSans: Boolean): List<AppFont> =
            entries.filter { it.supports(script) && !(it == GoogleSansFlex && systemIsGoogleSans) }
    }
}

/**
 * How Google Sans Flex looks, whether it's Sonet's or the phone's own. Not how bold it is: that's up to Android's settings.
 */
data class GoogleSansLook(
    /** From 0, with plain ends, to 100, fully round. */
    val roundness: Int = ROUNDNESS.last,
    /** In percent of the usual. */
    val width: Int = 100,
) {
    companion object {
        val ROUNDNESS = 0..100
        /** As far as Sonet's own goes. The original goes further both ways, but then names are hard to read, or too long. */
        val WIDTH = 75..125
    }
}

private val EUROPEAN = setOf("Latn", "Grek", "Cyrl")
