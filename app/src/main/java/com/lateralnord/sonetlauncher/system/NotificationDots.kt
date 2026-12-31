package com.lateralnord.sonetlauncher.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.LauncherPreferencesStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** An app in one profile: notifications don't say which of an app's launcher icons they're for. */
data class DottedApp(val packageName: String, val user: UserHandle)

val AppEntry.dotKey: DottedApp get() = DottedApp(packageName, user)

/**
 * Notification dots: which apps have a notification showing that may put a dot on them. Only
 * known with the user's "Notification access", and only followed while "Notifications" is on in
 * the launcher preferences.
 */
object NotificationDots {
    private val _apps = MutableStateFlow<Set<DottedApp>>(emptySet())
    val apps: StateFlow<Set<DottedApp>> = _apps.asStateFlow()

    private val _shadeHasNotifications = MutableStateFlow(false)
    /** Whether there's any notification in the shade, with or without a dot. */
    val shadeHasNotifications: StateFlow<Boolean> = _shadeHasNotifications.asStateFlow()

    /** How many notifications [ClockWidget] tells of: see [countedNotifications]. */
    val count: StateFlow<Int> get() = _count.asStateFlow()
    private val _count = MutableStateFlow(0)

    /** The apps those are from, in the order of the shade. */
    var countedApps: List<DottedApp> = emptyList()
        private set

    internal fun show(context: Context, apps: Set<DottedApp>, shadeHasNotifications: Boolean, counted: List<InShade>) {
        countedApps = counted.mapNotNull { it.app }.distinct()
        val count = counted.size
        _apps.value = apps
        _shadeHasNotifications.value = shadeHasNotifications
        if (count == _count.value) return
        _count.value = count
        // For those the system knows, up to 0.18.0 or on other home screens. Many can come or go right after
        // each other, as when they're all cleared.
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ ClockWidget.update(context.applicationContext) }, WIDGET_DELAY_MILLIS)
    }

    private val handler = Handler(Looper.getMainLooper())
    private const val WIDGET_DELAY_MILLIS = 100L

    internal fun component(context: Context) = ComponentName(context, NotificationDotsService::class.java)

    /** Whether the user has given Sonet notification access in Android's settings. */
    fun hasAccess(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(component(context))

    /** Starts or stops following notifications, after the preference changed. */
    fun setOn(context: Context, on: Boolean) {
        if (on) {
            // Without access there's nothing to start: Android does that once access is given.
            if (hasAccess(context)) NotificationListenerService.requestRebind(component(context))
        } else {
            NotificationDotsService.stop()
        }
    }
}

/**
 * Follows the notifications in the shade for [NotificationDots]. Remembers only which app each
 * one is from, not what it says, and nothing is saved.
 */
class NotificationDotsService : NotificationListenerService() {
    /** The current notifications, by key. All callbacks are on the main thread. */
    private val current = HashMap<String, Current>()

    private class Current(val app: DottedApp, val group: String, val ongoing: Boolean, val groupSummary: Boolean, val media: Boolean)

    override fun onListenerConnected() {
        // Android connects whenever access is given, also with the preference off.
        if (!LauncherPreferencesStore(this).notificationDots.value) {
            requestUnbind()
            return
        }
        connected = this
        current.clear()
        runCatching { activeNotifications }
            .onFailure { Log.w(TAG, "Could not read the notifications", it) }
            .getOrNull()
            ?.forEach(::track)
        update(currentRanking)
    }

    override fun onListenerDisconnected() = clear()

    override fun onDestroy() {
        clear()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap) {
        if (connected !== this) return
        track(sbn)
        update(rankingMap)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification, rankingMap: RankingMap) {
        if (connected !== this) return
        current.remove(sbn.key)
        update(rankingMap)
    }

    /** Also when the user changes which apps or categories may show dots. */
    override fun onNotificationRankingUpdate(rankingMap: RankingMap) {
        if (connected === this) update(rankingMap)
    }

    private fun track(sbn: StatusBarNotification) {
        val flags = sbn.notification.flags
        current[sbn.key] = Current(
            app = DottedApp(sbn.packageName, sbn.user),
            group = sbn.groupKey,
            ongoing = flags and Notification.FLAG_ONGOING_EVENT != 0,
            groupSummary = flags and Notification.FLAG_GROUP_SUMMARY != 0,
            media = sbn.notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION),
        )
    }

    private fun update(rankingMap: RankingMap?) {
        val ranking = Ranking()
        val dotted = HashSet<DottedApp>()
        val inShade = ArrayList<InShade>()
        rankingMap?.orderedKeys?.forEach { key ->
            val notification = current[key] ?: return@forEach
            if (!rankingMap.getRanking(key, ranking)) return@forEach
            if (isInShade(ranking.isSuspended, ranking.suppressedVisualEffects, notification.media)) {
                inShade += InShade(notification.group, notification.ongoing, notification.groupSummary, notification.app)
            }
            // A group's summary only repeats what's in the group.
            val dot = !notification.groupSummary && showsDot(
                canShowBadge = ranking.canShowBadge(),
                suspended = ranking.isSuspended,
                suppressedEffects = ranking.suppressedVisualEffects,
                ongoing = notification.ongoing,
                channelId = ranking.channel?.id,
            )
            if (dot) dotted += notification.app
        }
        NotificationDots.show(this, dotted, inShade.isNotEmpty(), countedNotifications(inShade))
    }

    private fun clear() {
        // A newer connection may already have taken over.
        if (connected != null && connected !== this) return
        connected = null
        current.clear()
        NotificationDots.show(this, emptySet(), shadeHasNotifications = false, counted = emptyList())
    }

    companion object {
        private const val TAG = "SonetDots"
        private var connected: NotificationDotsService? = null

        internal fun stop() {
            val service = connected ?: return
            service.clear()
            runCatching { service.requestUnbind() }.onFailure { Log.w(TAG, "Could not disconnect", it) }
        }
    }
}

/**
 * Whether a notification is listed in the shade. Not while its app is paused, or Do Not Disturb
 * keeps it out; and a [media] player sits among the quick settings instead.
 */
internal fun isInShade(suspended: Boolean, suppressedEffects: Int, media: Boolean): Boolean =
    !media && !suspended && suppressedEffects and NotificationManager.Policy.SUPPRESSED_EFFECT_NOTIFICATION_LIST == 0

/** A notification in the shade. Those with the same [group] are shown together, and one of them may be their [summary]. */
internal class InShade(val group: String, val ongoing: Boolean, val summary: Boolean, val app: DottedApp? = null)

/**
 * Which of the notifications in the shade are news to the user. Not ongoing ones, such as a timer's, some
 * of which are always there. A group's summary only counts if there's nothing else in the group.
 */
internal fun countedNotifications(inShade: List<InShade>): List<InShade> {
    val groups = inShade.filterNot { it.summary }.mapTo(HashSet()) { it.group }
    return inShade.filter { !it.ongoing && !(it.summary && it.group in groups) }
}

/**
 * Whether a notification puts a dot on its app, by the same rules as Android's own launcher.
 * [canShowBadge] has the user's choices in it (dots off for the phone, the app or the category)
 * and the app's own. Beyond that: not while the app is paused, or Do Not Disturb hides dots, and
 * not for an ongoing notification in the catch-all category of apps that don't use categories.
 */
internal fun showsDot(
    canShowBadge: Boolean,
    suspended: Boolean,
    suppressedEffects: Int,
    ongoing: Boolean,
    channelId: String?,
): Boolean = canShowBadge && !suspended &&
    suppressedEffects and NotificationManager.Policy.SUPPRESSED_EFFECT_BADGE == 0 &&
    !(ongoing && channelId == NotificationChannel.DEFAULT_CHANNEL_ID)
