package com.lateralnord.sonetlauncher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import com.lateralnord.sonetlauncher.data.AppFont
import com.lateralnord.sonetlauncher.data.GoogleSansLook

/**
 * Material You (dynamic) colors from the system palette, following light/dark mode.
 * Text is in the picked [font], if it supports the language, or else one of the phone's own interface.
 * The launcher itself draws over the system wallpaper.
 */
@Composable
fun SonetTheme(
    font: AppFont,
    look: GoogleSansLook,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    // Changes along with the system palette, whose colors are then read again.
    val configuration = LocalConfiguration.current
    val script = remember(context, configuration) { languageScript(context) }
    val systemIsGoogleSans = remember(context) { systemIsGoogleSans() }
    val used = font.usedFor(script, systemIsGoogleSans)
    MaterialTheme(
        colorScheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
        typography = remember(context, used, look) { typographyIn(fontFamilyOf(used, look, context)) },
    ) {
        CompositionLocalProvider(LocalFont provides FontChoice(used, look, script, systemIsGoogleSans), content = content)
    }
}

/** The font in use, and the script of the language, which says what others there are to pick from. */
data class FontChoice(val font: AppFont, val look: GoogleSansLook, val script: String, val systemIsGoogleSans: Boolean)

val LocalFont = staticCompositionLocalOf { FontChoice(AppFont.System, GoogleSansLook(), "Latn", systemIsGoogleSans = false) }

/**
 * A key for what's made once with the colors of the system palette, such as a widget's view:
 * changes when they do.
 */
@Composable
fun systemPaletteKey(): Any = listOf(
    colorResource(android.R.color.system_accent1_500),
    colorResource(android.R.color.system_accent2_500),
    colorResource(android.R.color.system_accent3_500),
    colorResource(android.R.color.system_neutral1_500),
    colorResource(android.R.color.system_neutral2_500),
)

/**
 * Behind everything that opens over the home screen: dialogs and the launcher preferences.
 * The same color as Android's own dialogs, such as the one that confirms an uninstall.
 */
val ColorScheme.popupContainer: Color get() = surfaceContainer
