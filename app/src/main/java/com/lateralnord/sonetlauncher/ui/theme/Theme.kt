package com.lateralnord.sonetlauncher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource

/**
 * Material You (dynamic) colors from the system palette, following light/dark mode.
 * Text is in a font of the phone's own interface (see [systemFontFamily]).
 * The launcher itself draws over the system wallpaper.
 */
@Composable
fun SonetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    // Changes along with the system palette, whose colors are then read again.
    LocalConfiguration.current
    MaterialTheme(
        colorScheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
        typography = remember(context) { typographyIn(systemFontFamily(context)) },
        content = content,
    )
}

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
