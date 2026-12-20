package com.lateralnord.sonetlauncher.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.heading
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.ui.theme.popupContainer
import com.lateralnord.sonetlauncher.data.AppEntry

/**
 * What to do with [app], just dropped on the trash: hide it (or, if it's [hidden], bring it back)
 * or uninstall it. If it can't be uninstalled, a note at the bottom says so, and the system's App
 * info, which may have more to offer, such as disabling it, takes the place of uninstalling.
 * A pinned shortcut is deleted instead ([onDelete]).
 */
@Composable
fun TrashDialog(
    app: AppEntry,
    hidden: Boolean,
    onToggleHidden: () -> Unit,
    onUninstall: () -> Unit,
    onAppInfo: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(shape = AlertDialogDefaults.shape, color = MaterialTheme.colorScheme.popupContainer) {
            Column(Modifier.padding(top = 24.dp, bottom = 12.dp)) {
                Text(
                    app.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AlertDialogDefaults.titleContentColor,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp).semantics { heading() },
                )
                DialogOption(hideLabel(app, hidden), onToggleHidden)
                if (app.isShortcut) {
                    DialogOption(R.string.delete_shortcut, onDelete)
                } else if (app.canUninstall) {
                    DialogOption(R.string.uninstall, onUninstall)
                } else {
                    DialogOption(R.string.app_info, onAppInfo)
                    Text(
                        stringResource(R.string.cannot_uninstall),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp),
                    )
                }
            }
        }
    }
}

/**
 * Why Sonet asks for access to notifications, before Android's settings open to give it: those
 * only say what any app with access could do. Google Play expects this too.
 */
@Composable
fun NotificationAccessDialog(onContinue: () -> Unit, onDismiss: () -> Unit) {
    InfoDialog(
        title = stringResource(R.string.notification_access_title),
        text = stringResource(R.string.notification_access_reason),
        onDismiss = onDismiss,
    ) {
        BigButton(stringResource(R.string.notification_access_continue), Modifier.fillMaxWidth(), onClick = onContinue)
        BigButton(stringResource(R.string.notification_access_not_now), Modifier.fillMaxWidth(), accented = false, onClick = onDismiss)
    }
}

/** The open-source libraries in Sonet, and their license. Closing it goes back to [AboutPanel]. */
@Composable
fun LicensesDialog(onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val libraries = stringArrayResource(R.array.licensed_libraries)
    val license = remember(resources) {
        reflow(resources.openRawResource(R.raw.apache_license_2_0).bufferedReader().use { it.readText() })
    }
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = AlertDialogDefaults.shape,
            color = MaterialTheme.colorScheme.popupContainer,
            // Room above and below to tap outside it.
            modifier = Modifier.heightIn(max = LocalWindowInfo.current.containerDpSize.height * 0.75f),
        ) {
            LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text(
                        stringResource(R.string.licenses),
                        style = MaterialTheme.typography.headlineSmall,
                        color = AlertDialogDefaults.titleContentColor,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                item { LicenseText(stringResource(R.string.licenses_intro), MaterialTheme.typography.bodyLarge) }
                items(libraries) { LicenseText(it, MaterialTheme.typography.bodyMedium.inEnglish()) }
                item { Spacer(Modifier.height(12.dp)) }
                items(license) { LicenseText(it, MaterialTheme.typography.bodySmall.inEnglish()) }
            }
        }
    }
}

@Composable
private fun LicenseText(text: String, style: TextStyle) =
    Text(text, style = style, color = AlertDialogDefaults.textContentColor, modifier = Modifier.fillMaxWidth())

/** For what's in English in every language: left to right also where the rest isn't. */
private fun TextStyle.inEnglish() = copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left)

/** The paragraphs of a [text] with lines of a fixed length, each as one line, to wrap to the screen. */
internal fun reflow(text: String): List<String> =
    text.trim().split(Regex("\\n\\s*\\n")).map { paragraph -> paragraph.lines().joinToString(" ") { it.trim() } }

/**
 * A dialog with a [title] and some [text], and [options] below them: [BigButton]s, as wide as the
 * dialog, the main one first, as for a wallpaper in the launcher preferences.
 */
@Composable
private fun InfoDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    options: @Composable ColumnScope.() -> Unit,
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(shape = AlertDialogDefaults.shape, color = MaterialTheme.colorScheme.popupContainer) {
            Column(Modifier.padding(vertical = 24.dp)) {
                // Scrolls if it's too tall, with very large text, so the options stay in reach.
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = AlertDialogDefaults.titleContentColor,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(text, style = MaterialTheme.typography.bodyLarge, color = AlertDialogDefaults.textContentColor)
                }
                Column(
                    Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(DialogButtonGap),
                    content = options,
                )
            }
        }
    }
}

internal val DialogOptionSize = 20.sp
private val DialogButtonGap = 8.dp

/** One of the choices in a dialog, across its whole width. */
@Composable
private fun DialogOption(label: Int, onClick: () -> Unit) {
    Text(
        stringResource(label),
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = DialogOptionSize, lineHeight = 26.sp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .focusItem(RoundedCornerShape(16.dp), outset = (-4).dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 13.dp),
    )
}

/** What hiding [app] (or, if it's [hidden], bringing it back) is called: an app or a shortcut. */
fun hideLabel(app: AppEntry, hidden: Boolean): Int = when {
    app.isShortcut -> if (hidden) R.string.unhide_shortcut else R.string.hide_shortcut
    else -> if (hidden) R.string.unhide_app else R.string.hide_app
}
