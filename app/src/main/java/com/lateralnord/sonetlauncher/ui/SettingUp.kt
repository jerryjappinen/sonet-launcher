package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import kotlin.time.Duration.Companion.milliseconds

/** In place of a new user's home screen while it's [visible], if it takes a while to put the apps in folders. */
@Composable
internal fun SettingUp(visible: Boolean, style: RowStyle, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible, modifier, enter = fadeIn(tween(SettingUpFadeMillis)), exit = fadeOut(tween(SettingUpFadeMillis))) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(SettingUpMargin), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.setting_up),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = style.text,
                style = MaterialTheme.typography.titleLarge.copy(
                    textAlign = TextAlign.Center,
                    lineBreak = LineBreak.Heading,
                    shadow = style.textShadow,
                ),
            )
        }
    }
}

/** Setting up that's done sooner than this needs no explanation. */
internal val SettingUpDelay = 800.milliseconds
/** How long it stays at least, with its fade-in. */
internal val SettingUpTime = 1_500.milliseconds
internal const val SettingUpFadeMillis = 300
private val SettingUpMargin = 32.dp
