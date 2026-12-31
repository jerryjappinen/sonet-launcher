package com.lateralnord.sonetlauncher.system

import android.os.Build
import android.text.format.DateFormat
import java.util.Locale

/** The hours and minutes for Sonet's clock, written as in Android's status bar: see [asInStatusBar]. */
fun timePattern(locale: Locale, is24Hour: Boolean): String =
    DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm").let {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) it.asInStatusBar(is24Hour) else it
    }

/**
 * A language's own [this] pattern as Android 17's status bar and quick settings have it: 1:05 in every language, where it
 * might be 1.05 or 01:05 by itself (SystemUI's ClockViewModel has "H:mm" and "h:mm"). Until then, the status bar went by the
 * language too. AM or PM stays where the language has it: the status bar leaves it out.
 */
internal fun String.asInStatusBar(is24Hour: Boolean): String =
    if (is24Hour) "H:mm" else replaceFirst(Regex("[hK]+\\P{L}+m+"), "h:mm")
