package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.lateralnord.sonetlauncher.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * About Sonet itself: its icon, name and [version] (which open Android's page about it), and links to its author's website, its page on
 * GitHub and the privacy policy (which Google Play requires), and the licenses of the libraries in it. Takes the place
 * of everything else in the launcher preferences, until [onClose] (the button at the top right).
 */
@Composable
internal fun AboutPanel(
    version: String,
    onOpenAppInfo: () -> Unit,
    onOpenAuthorSite: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onShowLicenses: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetPanel(stringResource(R.string.about), onClose, modifier) {
        Column(
            Modifier
                .focusItem(RoundedCornerShape(24.dp), outset = 0.dp, first = false)
                .clip(RoundedCornerShape(24.dp))
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.app_info), onClick = onOpenAppInfo)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 1.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIcon(Modifier.padding(bottom = 12.dp).size(AboutIconSize))
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = AlertDialogDefaults.titleContentColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.version, version),
                style = MaterialTheme.typography.bodyLarge,
                color = AlertDialogDefaults.titleContentColor,
                textAlign = TextAlign.Center,
            )
        }
        AboutLink(R.string.author, onOpenAuthorSite)
        Spacer(Modifier.height(24.dp))
        // Quieter than the name: in the color of other text.
        AboutLink(R.string.github, onOpenGitHub, AlertDialogDefaults.textContentColor)
        AboutLink(R.string.privacy_policy, onOpenPrivacyPolicy, AlertDialogDefaults.textContentColor)
        AboutLink(R.string.licenses, onShowLicenses, AlertDialogDefaults.textContentColor)
    }
}

/** A link in [AboutPanel], with text as large as the version above them. */
@Composable
private fun AboutLink(label: Int, onClick: () -> Unit, color: Color = MaterialTheme.colorScheme.primary) = Text(
    stringResource(label),
    style = MaterialTheme.typography.bodyLarge,
    color = color,
    textAlign = TextAlign.Center,
    modifier = Modifier
        .focusItem(outset = 0.dp)
        .clip(CircleShape)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 1.dp),
)

/**
 * Asks before making the launcher preferences harder to open, in the same place as [AboutPanel]
 * and explaining how to open them after that.
 */
@Composable
internal fun LockPanel(onLock: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    // Open until the button is pressed; then it snaps shut, and the sheet closes after that.
    val open = remember { Animatable(1f) }
    val nudge = remember { Animatable(0f) }
    var locking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun lock() {
        if (locking) return
        locking = true
        // Nothing to wait for: each step would only flash by.
        if (scope.animationsOff) return onLock()
        scope.launch {
            open.animateTo(0f, tween(LockShutMillis, easing = FastOutLinearInEasing))
            launch {
                nudge.animateTo(1f, tween(LockNudgeMillis))
                nudge.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
            }
            delay(LockedPauseMillis)
            onLock()
        }
    }
    SheetPanel(stringResource(R.string.lock), onClose, modifier) {
        Padlock(
            open = open.value,
            nudge = nudge.value,
            color = AlertDialogDefaults.iconContentColor,
            size = 36.dp,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Text(
            stringResource(R.string.lock_title),
            style = MaterialTheme.typography.headlineSmall,
            color = AlertDialogDefaults.titleContentColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        // Locking is only for touch, so it's another story with a screen reader: its actions still
        // work, and a long press doesn't reach the wallpaper.
        val spoken = stringResource(R.string.a11y_lock_text, stringResource(R.string.a11y_settings), stringResource(R.string.unlock))
        Text(
            stringResource(R.string.lock_text),
            style = MaterialTheme.typography.bodyLarge,
            color = AlertDialogDefaults.textContentColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = LockTextWidth).padding(top = 12.dp, bottom = 24.dp).semantics { contentDescription = spoken },
        )
        BigButton(stringResource(R.string.lock_down), onClick = ::lock)
    }
}

private val LockTextWidth = 320.dp

/** How long the padlock in [LockPanel] takes to shut, then to be pressed down. */
private const val LockShutMillis = 120
private const val LockNudgeMillis = 80

/** From when it's shut until the sheet starts to close: long enough to see it pressed down. */
private const val LockedPauseMillis = 260L

/**
 * A big button, with text as large as the choices in dialogs: in the accent color for the one
 * choice that matters most, or plain, as the pills, if not [accented]. Without a [background], only the
 * text, colored as a plain one, and as small as the links in [AboutPanel]. With [smallText] it's that small on a background too.
 */
@Composable
internal fun BigButton(
    label: String,
    modifier: Modifier = Modifier,
    accented: Boolean = true,
    background: Boolean = true,
    smallText: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .focusItem()
            .clip(CircleShape)
            .then(if (background) Modifier.background(if (accented) colors.primary else colors.surfaceContainerHighest) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge.let {
                when {
                    !background -> it
                    smallText -> it.copy(fontWeight = ButtonWeight)
                    else -> it.copy(fontSize = DialogOptionSize, lineHeight = 26.sp, fontWeight = ButtonWeight)
                }
            },
            color = if (accented) colors.onPrimary else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Takes the place of everything else in the launcher preferences, with [content] in the middle,
 * until [onClose] (the button at the top right). [name] is for screen readers.
 */
@Composable
private fun SheetPanel(
    name: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // On a small screen the sheet may have been scrolled down to reach the button for this.
    val top = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) { top.bringIntoView() }
    // What's behind can't be touched.
    Box(modifier.pointerInput(Unit) {}.semantics { paneTitle = name }) {
        ShrinkToFit(Modifier.align(Alignment.Center)) {
            Column(
                Modifier
                    // Only if it still doesn't fit, with very large text.
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SheetMargin, vertical = CloseButtonSize + CloseButtonMargin),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
        SheetCloseButton(onClose, Modifier.align(Alignment.TopEnd).bringIntoViewRequester(top).padding(CloseButtonMargin))
    }
}

/** At the top right of what takes up a whole sheet. */
@Composable
internal fun SheetCloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) = Box(
    modifier
        .size(CloseButtonSize)
        .focusItem(first = false)
        .clip(CircleShape)
        // Like the pills.
        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        .clickable(role = Role.Button, onClick = onClick),
    contentAlignment = Alignment.Center,
) {
    Icon(
        painterResource(R.drawable.ic_close),
        contentDescription = stringResource(R.string.close),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private val CloseButtonSize = 48.dp
internal val CloseButtonMargin = 16.dp

private val AboutIconSize = 56.dp

/** Sonet's own icon, in the system's icon shape. */
@Composable
internal fun AppIcon(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val size = with(LocalDensity.current) { AboutIconSize.roundToPx() }
    val icon = remember(context, size) {
        context.applicationInfo.loadIcon(context.packageManager).toBitmap(size, size).asImageBitmap()
    }
    Image(icon, contentDescription = null, modifier = modifier)
}
