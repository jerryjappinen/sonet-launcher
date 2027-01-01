package com.lateralnord.sonetlauncher.ui.theme

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Paint
import android.graphics.Typeface
import android.icu.util.ULocale
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppFont
import com.lateralnord.sonetlauncher.data.GoogleSansLook

/**
 * The phone's own font: the rounded Google Sans of Pixels' lock screen and notification shade if the phone
 * has it, else the font of the phone's own interface (its settings, for example), which can be
 * another one than Android's standard font for apps. With neither, it's the standard font.
 */
private fun systemFontFamily(look: GoogleSansLook, context: Context): FontFamily {
    val interfaceFont = interfaceFontName(context)
    // For each weight, the first font that the phone has is used.
    return FontFamily(
        FontWeights.flatMap { weight ->
            listOfNotNull(
                Font(DeviceFontFamilyName(ROUNDED_FONT), weight = weight, variationSettings = roundedSettings(weight, look)),
                interfaceFont?.let { Font(DeviceFontFamilyName(it), weight = weight) },
            )
        }
    )
}

/** [font], for Compose, with the [look] if it's Google Sans Flex, also as the phone's own. */
fun fontFamilyOf(font: AppFont, look: GoogleSansLook, context: Context): FontFamily = when (font) {
    AppFont.System -> systemFontFamily(look, context)
    AppFont.GoogleSansFlex -> FontFamily(FontWeights.map { Font(R.font.google_sans_flex, weight = it, variationSettings = roundedSettings(it, look)) })
    AppFont.Serif -> FontFamily.Serif
    AppFont.Manrope -> bundledFontFamily(R.font.manrope)
    AppFont.JetBrainsMono -> bundledFontFamily(R.font.jetbrains_mono)
}

/** One of Sonet's own fonts, in a file with every weight. */
private fun bundledFontFamily(file: Int) = FontFamily(FontWeights.map { Font(file, weight = it, variationSettings = weightSettings(it)) })

private fun weightSettings(weight: FontWeight) = FontVariation.Settings(FontVariation.weight(weight.weight))

/** [font] for regular text, for Android's own views. */
fun typefaceOf(font: AppFont, look: GoogleSansLook, context: Context): Typeface {
    // As Android's "Bold text" setting does to the others.
    val bolder = context.resources.configuration.fontWeightAdjustment.takeIf { it != Configuration.FONT_WEIGHT_ADJUSTMENT_UNDEFINED } ?: 0
    val weight = FontWeight((FontWeight.Normal.weight + bolder).coerceIn(1, 1000))
    return when (font) {
        AppFont.System -> systemTypeface(context, weight, look)
        AppFont.GoogleSansFlex -> context.resources.getFont(R.font.google_sans_flex).with(roundedSettings(weight, look), context)
        AppFont.Serif -> Typeface.create(Typeface.SERIF, weight.weight, false)
        AppFont.Manrope -> context.resources.getFont(R.font.manrope).with(weightSettings(weight), context)
        AppFont.JetBrainsMono -> context.resources.getFont(R.font.jetbrains_mono).with(weightSettings(weight), context)
    }
}

private fun Typeface.with(settings: FontVariation.Settings, context: Context): Typeface {
    val density = Density(context)
    return Paint().also { paint ->
        paint.typeface = this
        paint.fontVariationSettings = settings.settings.joinToString { "'${it.axisName}' ${it.toVariationValue(density)}" }
    }.typeface
}

/**
 * What the language of app names is written in, such as "Latn" or "Jpan": the one chosen for Sonet, or else the phone's
 * first one, also if Sonet's own text isn't in that.
 */
fun languageScript(context: Context): String {
    val locales = context.getSystemService(LocaleManager::class.java)
    val language = locales.applicationLocales.takeUnless { it.isEmpty } ?: locales.systemLocales
    return ULocale.addLikelySubtags(ULocale.forLocale(language[0])).script
}

/** The font of [systemFontFamily], for Android's own views. */
private fun systemTypeface(context: Context, weight: FontWeight, look: GoogleSansLook): Typeface {
    val rounded = roundedTypeface() ?: return Typeface.create(Typeface.create(interfaceFontName(context), Typeface.NORMAL), weight.weight, false)
    return rounded.with(roundedSettings(weight, look), context)
}

/** Null if the phone doesn't have that font: then it's the standard one. */
private fun roundedTypeface(): Typeface? = Typeface.create(ROUNDED_FONT, Typeface.NORMAL).takeIf { it != Typeface.DEFAULT }

/** Whether the phone's own font is Google Sans Flex, as on Pixels: then Sonet's would be the same one again. */
fun systemIsGoogleSans(): Boolean = roundedTypeface() != null

/** What the phone's maker calls its interface's font, in the theme that system apps use. */
private fun interfaceFontName(context: Context): String? {
    val attributes = context.obtainStyledAttributes(
        android.R.style.TextAppearance_DeviceDefault, intArrayOf(android.R.attr.fontFamily),
    )
    return try {
        attributes.getString(0)?.takeIf { it.isNotBlank() }
    } finally {
        attributes.recycle()
    }
}

/** One of the rounded styles of Google Sans Flex on Pixels. */
private const val ROUNDED_FONT = "variable-headline-small-emphasized"

/**
 * How bold the rounded font is for each weight. Regular text, such as app names, is a little
 * bolder than in other fonts, as it looks light otherwise. Bold is also what Android's "Bold text"
 * setting makes of the others.
 */
private fun roundedWeight(weight: FontWeight): Int = when (weight) {
    FontWeight.Normal -> 450
    FontWeight.Bold -> 800
    else -> weight.weight
}

/**
 * All of the font's settings, as any left out could go back to the font's own defaults. Sonet's own file doesn't have the
 * last two, and is made with the same size.
 */
private fun roundedSettings(weight: FontWeight, look: GoogleSansLook) = FontVariation.Settings(
    FontVariation.weight(roundedWeight(weight)),
    FontVariation.width(look.width.toFloat()),
    FontVariation.Setting("ROND", look.roundness.toFloat()),
    FontVariation.grade(0),
    // Drawn for text of about this size: between app names and the smaller texts.
    FontVariation.Setting("opsz", 20f),
)

private val FontWeights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

/**
 * Material's text styles, in [family]. Without the extra space that Material puts between the
 * letters of its smaller styles, which is meant for Roboto and looks loose in other fonts.
 */
fun typographyIn(family: FontFamily): Typography {
    fun TextStyle.inFamily() = copy(fontFamily = family, letterSpacing = 0.sp)
    return with(Typography()) {
        copy(
            displayLarge = displayLarge.inFamily(),
            displayMedium = displayMedium.inFamily(),
            displaySmall = displaySmall.inFamily(),
            headlineLarge = headlineLarge.inFamily(),
            headlineMedium = headlineMedium.inFamily(),
            headlineSmall = headlineSmall.inFamily(),
            titleLarge = titleLarge.inFamily(),
            titleMedium = titleMedium.inFamily(),
            titleSmall = titleSmall.inFamily(),
            bodyLarge = bodyLarge.inFamily(),
            bodyMedium = bodyMedium.inFamily(),
            bodySmall = bodySmall.inFamily(),
            labelLarge = labelLarge.inFamily(),
            labelMedium = labelMedium.inFamily(),
            labelSmall = labelSmall.inFamily(),
        )
    }
}
