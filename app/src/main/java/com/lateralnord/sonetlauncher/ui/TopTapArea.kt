package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.system.expandNotificationShade

/**
 * The top of the screen while the status bar is hidden: tapping it opens the notification shade, as
 * does swiping down from there (which the list under it would otherwise see to).
 *
 * With [showBar], there's a small rounded bar where the status bar has its clock and notification
 * icons, in the color of the app list and centered over its icons ([iconCenter] from the screen's
 * edge, whether or not the list style shows them). With [showLowBattery], it says so on a pill
 * in the round buttons' colors, where the status bar has its battery icon, a little lower than
 * the bar. Both go away while something is over the home screen: see [uncovered], for
 * [covered] and [ownPopupOpen] too.
 */
@Composable
internal fun TopTapArea(
    showBar: Boolean,
    showLowBattery: Boolean,
    covered: Boolean,
    ownPopupOpen: Boolean,
    style: RowStyle,
    buttonColors: RoundButtonColors,
    statusBarHeight: Dp,
    iconCenter: Dp,
    modifier: Modifier = Modifier,
) {
    val barAlpha by animateFloatAsState(if (showBar) 1f else 0f, tween(200), label = "notificationBar")
    val lowBatteryAlpha by animateFloatAsState(if (showLowBattery) 1f else 0f, tween(200), label = "lowBattery")
    val uncovered = uncovered(covered, ownPopupOpen)
    fun GraphicsLayerScope.show(shown: Float) {
        alpha = shown * uncovered.value
        scaleX = CoveredScale + (1f - CoveredScale) * uncovered.value
        scaleY = scaleX
    }
    val label = stringResource(R.string.notification_dots)
    val hasNotifications = stringResource(R.string.a11y_has_notifications)
    val lowBattery = stringResource(R.string.low_battery)
    val aligned = iconCenter - NotificationBarWidth / 2
    // A camera in that corner: start after it, as the clock does.
    val cutout = LocalView.current.rootWindowInsets?.displayCutout?.boundingRectTop
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val screen = LocalWindowInfo.current.containerSize.width
    val from = cutout?.let { if (rtl) screen - it.right else it.left } ?: 0
    val to = cutout?.let { if (rtl) screen - it.left else it.right } ?: 0
    val start = with(LocalDensity.current) {
        val overlaps = to > from && from.toDp() < aligned + NotificationBarWidth && to.toDp() > aligned
        if (overlaps) to.toDp() + 8.dp else aligned
    }
    // Likewise in the other corner, where the text ends in line with the round buttons, which are
    // smaller with "Color icons".
    val buttonInset = if (LocalColoredIcons.current) (RoundButtonSize - ColoredButtonSize) / 2 else 0.dp
    val end = with(LocalDensity.current) {
        val inCorner = to > from && from > screen * 3 / 4
        if (inCorner) (screen - from).toDp() + 8.dp else ButtonsMargin + buttonInset
    }
    val context = LocalContext.current
    Box(
        modifier
            .fillMaxWidth()
            .height(maxOf(statusBarHeight, MinTouchHeight))
            .focusItem(color = style.text, outset = (-2).dp, first = false)
            .clickable(
                interactionSource = null,
                indication = null,
                onClickLabel = stringResource(R.string.a11y_open),
                role = Role.Button,
            ) { expandNotificationShade(context) }
            .pointerInput(Unit) {
                var opened = false
                detectVerticalDragGestures(onDragStart = { opened = false }) { _, down ->
                    if (down > 0 && !opened) {
                        opened = true
                        expandNotificationShade(context)
                    }
                }
            }
            .semantics {
                contentDescription = label
                val states = listOfNotNull(hasNotifications.takeIf { showBar }, lowBattery.takeIf { showLowBattery })
                if (states.isNotEmpty()) stateDescription = states.joinToString()
            },
    ) {
        Box(
            Modifier
                .padding(start = start, top = ((statusBarHeight - NotificationBarHeight) / 2).coerceAtLeast(0.dp))
                .size(NotificationBarWidth, NotificationBarHeight)
                .graphicsLayer { show(barAlpha) }
                .background(style.text, CircleShape),
        )
        if (lowBatteryAlpha > 0f) {
            val (fill, content) = buttonColors
            Text(
                lowBattery,
                color = content,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = end, top = LowBatteryDrop)
                    .height(statusBarHeight)
                    .wrapContentHeight(unbounded = true)
                    .graphicsLayer { show(lowBatteryAlpha) }
                    .background(fill, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    // Said by the area as a whole.
                    .clearAndSetSemantics { },
            )
        }
    }
}

/**
 * From 1 to 0 as something covers the home screen, and back a little after it's gone: an open
 * folder or a dragged app or widget ([covered]), or anything that isn't part of the home screen. Android
 * doesn't tell apps that the notification shade is open, but the shade does take the focus from
 * the home screen, as do other apps and the power menu. Sonet's own menus and dialogs
 * ([ownPopupOpen]) do so too, but don't count.
 */
@Composable
private fun uncovered(covered: Boolean, ownPopupOpen: Boolean): State<Float> {
    val focused = LocalWindowInfo.current.isWindowFocused
    var focusTaken by remember { mutableStateOf(!focused) }
    // Decided when the focus goes, not while it's away: a menu has closed slightly before the
    // focus is back.
    LaunchedEffect(focused) { focusTaken = !focused && !ownPopupOpen }
    val away = covered || focusTaken
    return animateFloatAsState(
        targetValue = if (away) 0f else 1f,
        animationSpec = if (away) tween(CoverMillis) else tween(UncoverMillis, delayMillis = UncoverDelayMillis),
        label = "uncovered",
    )
}

private const val CoverMillis = 120
private const val UncoverMillis = 350
private const val UncoverDelayMillis = 450
/** How small the bar and the pill get as they go away. */
private const val CoveredScale = 0.9f

/** How far below the status bar's middle the text sits, to clear the display's round corner. */
private val LowBatteryDrop = 10.dp
private val NotificationBarWidth = 40.dp
private val NotificationBarHeight = 6.dp
// The least height for comfortable tapping (it stays within the empty space above the list).
private val MinTouchHeight = 48.dp
