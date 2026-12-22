package com.lateralnord.sonetlauncher.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.text.SpannableString
import android.text.Spanned
import android.text.format.DateFormat
import android.text.style.RelativeSizeSpan
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.lateralnord.sonetlauncher.R

/**
 * Sonet's own widget: the time, and below it the date if it's tall enough. A tap opens the phone's clock app. It has no background, so its text is light
 * or dark to suit the wallpaper: see [WidgetHost.onLightBackground]. Its texts keep time by themselves,
 * and follow the phone's 12 or 24-hour setting. Only their formats, which depend on the language and
 * region, are set here.
 */
class ClockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = manager.updateAppWidget(ids, views(context))

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_LOCALE_CHANGED) update(context)
    }

    companion object {
        fun component(context: Context) = ComponentName(context, ClockWidget::class.java)

        /** For the language as it is now. Android doesn't tell when it's changed for Sonet alone. */
        fun update(context: Context) {
            // Not there on the rare phone without widgets.
            AppWidgetManager.getInstance(context)?.updateAppWidget(component(context), views(context))
        }

        /** Android picks the one that suits the widget's size, also as that changes. */
        fun views(context: Context): RemoteViews = RemoteViews(
            mapOf(
                SizeF(MIN_WIDTH, MIN_HEIGHT) to views(context, withDate = false),
                SizeF(MIN_WIDTH, heightWithDate(context)) to views(context, withDate = true),
            )
        )

        /** For the list of widgets, where Android doesn't know its size. */
        fun preview(context: Context): RemoteViews = views(context, withDate = true)

        private fun views(context: Context, withDate: Boolean): RemoteViews {
            val locale = context.resources.configuration.locales[0]
            fun pattern(skeleton: String) = DateFormat.getBestDateTimePattern(locale, skeleton)
            return RemoteViews(context.packageName, R.layout.widget_clock).apply {
                setLightBackgroundLayoutId(R.layout.widget_clock_on_light)
                setCharSequence(R.id.clock_time, "setFormat12Hour", withSmallAmPm(pattern("hm")))
                setCharSequence(R.id.clock_time, "setFormat24Hour", pattern("Hm"))
                val date = pattern("EEEEMMMMd")
                setCharSequence(R.id.clock_date, "setFormat12Hour", date)
                setCharSequence(R.id.clock_date, "setFormat24Hour", date)
                setViewVisibility(R.id.clock_date, if (withDate) View.VISIBLE else View.GONE)
                openClock(context)?.let { setOnClickPendingIntent(android.R.id.background, it) }
            }
        }

        /**
         * Opens the phone's clock app: the one that shows alarms when another app asks for them. If there
         * are several, it's the one that came with the phone. Null if there's none.
         */
        private fun openClock(context: Context): PendingIntent? {
            val packages = context.packageManager
            val open = packages.queryIntentActivities(Intent(AlarmClock.ACTION_SHOW_ALARMS), PackageManager.ResolveInfoFlags.of(0))
                .map { it.activityInfo.applicationInfo }
                .sortedByDescending { it.flags and ApplicationInfo.FLAG_SYSTEM != 0 }
                .firstNotNullOfOrNull { packages.getLaunchIntentForPackage(it.packageName) }
                ?: return null
            return PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        /** What the time and the date take below each other, in dp. More with a larger font size. */
        private fun heightWithDate(context: Context): Float {
            val metrics = context.resources.displayMetrics
            val text = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TIME_SIZE, metrics) +
                TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, DATE_SIZE, metrics)
            return text / metrics.density * LINE_HEIGHT + DATE_GAP
        }

        /** AM or PM is before or after the time, depending on the language, often with a space between. */
        private fun withSmallAmPm(pattern: String): CharSequence {
            val amPm = Regex("\\p{Z}*a+\\p{Z}*").find(pattern)?.range ?: return pattern
            return SpannableString(pattern).apply {
                setSpan(RelativeSizeSpan(0.4f), amPm.first, amPm.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        // In dp. The smallest it can be, by widget_clock.xml or in Sonet, or less.
        private const val MIN_WIDTH = 50f
        private const val MIN_HEIGHT = 40f
        // As in the layout.
        private const val TIME_SIZE = 48f
        private const val DATE_SIZE = 18f
        private const val DATE_GAP = 4f
        /** Of the text's size: a little more than most fonts need. */
        private const val LINE_HEIGHT = 1.25f
    }
}
