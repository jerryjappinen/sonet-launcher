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
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PointF
import android.graphics.RectF
import android.text.SpannableString
import android.text.Layout
import android.text.Spanned
import java.util.Calendar
import android.text.format.DateFormat
import android.text.style.RelativeSizeSpan
import android.util.SizeF
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RemoteViews
import android.widget.TextClock
import android.widget.TextView
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.PlacedWidget
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Sonet's own widget, which Sonet shows by itself: see [PlacedWidget.isOwn]. Other home screens can have it like any other.
 * It has the time, and below it the date if it's tall enough. The date is short where the
 * full one may not fit. On Sonet's home screen the time is also bigger the taller it is, and it's in the font of app names: see [ClockSizes]. A tap opens the phone's clock app. It has no background, so its text is light or
 * dark to suit the wallpaper: see [WidgetHost.onLightBackground]. On Sonet's home screen it's centered if
 * the apps are: see [WidgetView.clockLook]. With "Notifications" on, and when there are any, it says how many in
 * place of the date, and a tap on that opens the notification shade. Its texts keep time by themselves, and follow the phone's 12 or 24-hour
 * setting. Only their formats, which depend on the language and region, are set here.
 */
class ClockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = manager.updateAppWidget(ids, views(context))

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_LOCALE_CHANGED -> update(context)
            OPEN_NOTIFICATIONS -> expandNotificationShade(context)
        }
    }

    companion object {
        fun component(context: Context) = ComponentName(context, ClockWidget::class.java)

        /** For the language as it is now. Android doesn't tell when it's changed for Sonet alone. */
        fun update(context: Context) {
            // Not there on the rare phone without widgets.
            AppWidgetManager.getInstance(context)?.updateAppWidget(component(context), views(context))
        }

        /** Android picks the one that suits the widget's size, also as that changes. */
        fun views(context: Context): RemoteViews {
            val withTime = maxOf(widthOfTime(context), HALF + 1)
            val withDate = heightWithDate(context)
            return RemoteViews(
                mapOf(
                    SizeF(MIN_WIDTH, MIN_HEIGHT) to views(context, date = null, fit = NARROWEST),
                    SizeF(HALF, MIN_HEIGHT) to views(context, date = null, fit = HALF),
                    SizeF(withTime, MIN_HEIGHT) to views(context, date = null),
                    SizeF(MIN_WIDTH, withDate) to views(context, date = SHORT_DATE, fit = NARROWEST),
                    SizeF(HALF, withDate) to views(context, date = SHORT_DATE, fit = HALF),
                    SizeF(withTime, withDate) to views(context, date = SHORT_DATE),
                    SizeF(maxOf(widthOfFullDate(context), withTime + 1), withDate) to views(context, date = FULL_DATE),
                )
            )
        }

        /** For Sonet's own home screen and its list of widgets, where [applyLook] does the rest. */
        fun homeViews(context: Context): RemoteViews = views(context, date = FULL_DATE)

        /** Makes the widget shown in [view] suit Sonet's home screen. Other home screens show it as in its layout. */
        fun applyLook(view: View, look: ClockLook) {
            val side = if (look.centered) Gravity.CENTER_HORIZONTAL else Gravity.START
            view.findViewById<LinearLayout>(android.R.id.background)?.gravity = side or if (look.preview) Gravity.CENTER_VERTICAL else Gravity.BOTTOM
            view.findViewById<TextView>(R.id.clock_date)?.gravity = side or Gravity.TOP
            look.accent?.let { view.findViewById<TextView>(R.id.clock_notifications)?.setTextColor(it) }
            fit(view, look)
        }

        /** The size of everything in it, and what there's room for. */
        private fun fit(view: View, look: ClockLook) {
            val time = view.findViewById<TextClock>(R.id.clock_time) ?: return
            val date = view.findViewById<TextClock>(R.id.clock_date) ?: return
            val notifications = view.findViewById<TextView>(R.id.clock_notifications) ?: return
            val (sizes, width, height, centered, content) = look
            val (start, end) = sizes.padding(centered)
            val below = sizes.belowTime(look.mediaHeight).roundToInt()
            view.findViewById<View>(android.R.id.background)?.let {
                it.setPaddingRelative(start, sizes.edge, end, sizes.edge)
                // The media controls are below it.
                val params = it.layoutParams as? FrameLayout.LayoutParams
                // Android has it in the middle.
                if (params != null && (params.bottomMargin != below || params.gravity != Gravity.TOP)) {
                    it.layoutParams = params.apply { bottomMargin = below; gravity = Gravity.TOP }
                }
            }
            // Not with setTypeface, which makes it bolder a second time with "Bold text" on.
            for (text in listOf(time, date, notifications)) if (text.paint.typeface != sizes.typeface) {
                text.paint.typeface = sizes.typeface
                text.paint.letterSpacing = 0f
                text.requestLayout()
            }
            val timeSize = sizes.time(width, height - below, look.textHeight, centered)
            time.setTextSize(TypedValue.COMPLEX_UNIT_PX, timeSize)
            // Never on two lines: as wide as the text is, large text can still be a hair too wide, and AM or PM would be gone.
            time.setHorizontallyScrolling(true)
            // Not over what's below it, which a screen reader could then read first.
            time.setPlace(top = -sizes.spaceAbove(timeSize).roundToInt(), height = sizes.viewHeight(timeSize).roundToInt())
            // As it comes and goes, the text has less room than it needs: it's then partly over what's below.
            time.setBottomMargin(if (content.hasText) 0 else look.textHeight.roundToInt())
            for (text in listOf(date, notifications)) text.alpha = (look.textHeight / sizes.textHeight).coerceIn(0f, 1f)
            val missing = (look.textHeight - sizes.textHeight).roundToInt()
            date.visibility = if (content.date) View.VISIBLE else View.GONE
            notifications.visibility = if (content.notifications) View.VISIBLE else View.GONE
            val (format, dateSize) = sizes.date(width, centered)
            date.format12Hour = format
            date.format24Hour = format
            date.setTextSize(TypedValue.COMPLEX_UNIT_PX, dateSize)
            date.setPlace(top = 0)
            date.setBottomMargin(missing)
            notifications.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizes.line(notifications.text.toString(), width, centered))
            notifications.setPadding(notifications.paddingLeft, 0, notifications.paddingRight, notifications.paddingBottom)
            notifications.setPlace(top = 0)
            notifications.setBottomMargin(missing - notifications.paddingBottom)
        }

        private fun View.setPlace(top: Int, height: Int = ViewGroup.LayoutParams.WRAP_CONTENT) {
            val params = layoutParams as? ViewGroup.MarginLayoutParams ?: return
            if (params.topMargin == top && params.height == height) return
            params.topMargin = top
            params.height = height
            layoutParams = params
        }

        private fun View.setBottomMargin(margin: Int) {
            val params = layoutParams as? ViewGroup.MarginLayoutParams ?: return
            if (params.bottomMargin == margin) return
            params.bottomMargin = margin
            layoutParams = params
        }

        /** With the parts of the [date] there's room for, or the number of [notifications] instead. Null: no room for either. Both are as small as it takes to [fit] in a widget that wide, in dp. */
        private fun views(
            context: Context,
            date: String?,
            notifications: Int = NotificationDots.count.value,
            fit: Float? = null,
        ): RemoteViews {
            val locale = context.resources.configuration.locales[0]
            fun pattern(skeleton: String) = DateFormat.getBestDateTimePattern(locale, skeleton)
            fun time(pattern: CharSequence) = if (fit != null) toFit(fit, pattern, widthOfTime(context, pattern)) else pattern
            return RemoteViews(context.packageName, R.layout.widget_clock).apply {
                setLightBackgroundLayoutId(R.layout.widget_clock_on_light)
                setCharSequence(R.id.clock_time, "setFormat12Hour", time(withSmallAmPm(timePattern(locale, is24Hour = false))))
                setCharSequence(R.id.clock_time, "setFormat24Hour", time(timePattern(locale, is24Hour = true)))
                if (date != null) {
                    val format = if (fit != null) toFit(fit, pattern(date), widthOfDate(context, date)) else pattern(date)
                    setCharSequence(R.id.clock_date, "setFormat12Hour", format)
                    setCharSequence(R.id.clock_date, "setFormat24Hour", format)
                }
                val showNotifications = date != null && notifications > 0
                setViewVisibility(R.id.clock_date, if (date != null && !showNotifications) View.VISIBLE else View.GONE)
                setViewVisibility(R.id.clock_notifications, if (showNotifications) View.VISIBLE else View.GONE)
                if (showNotifications) {
                    setTextViewText(R.id.clock_notifications, context.resources.getQuantityString(R.plurals.clock_notifications, notifications, notifications))
                    setOnClickPendingIntent(R.id.clock_notifications, openNotifications(context))
                }
                openClock(context)?.let { setOnClickPendingIntent(android.R.id.background, it) }
            }
        }

        private fun openNotifications(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            // Right away, not when Android gets to it.
            Intent(context, ClockWidget::class.java).setAction(OPEN_NOTIFICATIONS).addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        /**
         * Opens the phone's clock app: the one that shows alarms when another app asks for them. If there
         * are several, it's the one that came with the phone. Null if there's none. Google's opens where it was
         * last, such as its timers, unless it's asked for the tab with the time.
         */
        private fun clockIntent(context: Context): Intent? {
            val packages = context.packageManager
            return packages.queryIntentActivities(Intent(AlarmClock.ACTION_SHOW_ALARMS), PackageManager.ResolveInfoFlags.of(0))
                .map { it.activityInfo.applicationInfo }
                .sortedByDescending { it.flags and ApplicationInfo.FLAG_SYSTEM != 0 }
                .firstNotNullOfOrNull { app ->
                    Intent(Intent.ACTION_VIEW, "clock-app://${app.packageName}/clock".toUri())
                        .setPackage(app.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .takeIf { packages.resolveActivity(it, PackageManager.ResolveInfoFlags.of(0)) != null }
                        ?: packages.getLaunchIntentForPackage(app.packageName)
                }
        }

        private fun openClock(context: Context): PendingIntent? = clockIntent(context)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        /** The phone's clock app, as a tap opens it. */
        fun clockPackage(context: Context): String? = clockIntent(context)?.let { it.`package` ?: it.component?.packageName }

        /** Does what a tap on the time does. */
        fun openClockApp(context: Context) {
            val open = clockIntent(context) ?: return
            runCatching { context.startActivity(open) }.onFailure { Log.w("SonetClock", "Could not open the clock app", it) }
        }

        /**
         * The time, or the number of notifications, if either is at a point in the window. Not the date, or
         * the space beside them.
         */
        fun textAt(view: View, x: Float, y: Float): ClockText? {
            val near = TEXT_REACH * view.resources.displayMetrics.density
            return listOf(R.id.clock_time, R.id.clock_notifications).firstNotNullOfOrNull { id ->
                val text = view.findViewById<TextView>(id)?.takeIf { it.isShown && it.width > 0 && it.height > 0 } ?: return@firstNotNullOfOrNull null
                val at = IntArray(2).also(text::getLocationInWindow)
                val bounds = RectF(
                    at[0] + text.paddingLeft.toFloat(),
                    at[1] + text.paddingTop.toFloat(),
                    at[0] + text.width - text.paddingRight.toFloat(),
                    at[1] + text.height - text.paddingBottom.toFloat(),
                )
                val reach = RectF(bounds).apply { inset(-near, -near) }
                if (reach.contains(x, y)) ClockText(text, isTime = id == R.id.clock_time, bounds, PointF(at[0].toFloat(), at[1].toFloat())) else null
            }
        }

        /** What the time and the date take below each other, in dp. More with a larger font size. */
        private fun heightWithDate(context: Context): Float {
            val metrics = context.resources.displayMetrics
            val text = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TIME_SIZE, metrics) +
                TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, DATE_SIZE, metrics)
            return text / metrics.density * LINE_HEIGHT + DATE_GAP
        }

        /** How wide it has to be for the date in full, in dp. */
        private fun widthOfFullDate(context: Context): Float = widthOfDate(context, FULL_DATE) + 2 * SIDE_PADDING + 1

        /** What the longest [date] of the year takes, in dp, in this language and font size. */
        private fun widthOfDate(context: Context, date: String): Float {
            val metrics = context.resources.displayMetrics
            val paint = TextView(context, null, 0, R.style.ClockWidgetText).paint
            paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, DATE_SIZE, metrics)
            val locale = context.resources.configuration.locales[0]
            val format = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, date), locale)
            // Each weekday of each month, late in it, for two digits.
            val widest = (1..12).flatMap { month -> (20..26).map { LocalDate.of(2026, month, it) } }.maxOf { paint.measureText(format.format(it)) }
            return widest / metrics.density
        }

        /** What the longest time in this [pattern] takes, in dp. */
        private fun widthOfTime(context: Context, pattern: CharSequence): Float {
            val metrics = context.resources.displayMetrics
            val paint = TextView(context, null, 0, R.style.ClockWidgetText).paint
            paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TIME_SIZE, metrics)
            // In the morning and the evening, with two digits.
            return listOf(10, 22).maxOf { hour ->
                val time = Calendar.getInstance().apply { set(2026, 0, 1, hour, 48) }
                Layout.getDesiredWidth(DateFormat.format(pattern, time), paint)
            } / metrics.density
        }

        /** How wide it has to be for the time at its usual size, in dp, with a 12-hour clock or a 24-hour one. */
        private fun widthOfTime(context: Context): Float {
            val locale = context.resources.configuration.locales[0]
            return maxOf(
                widthOfTime(context, withSmallAmPm(timePattern(locale, is24Hour = false))),
                widthOfTime(context, timePattern(locale, is24Hour = true)),
            ) + 2 * SIDE_PADDING + 1
        }

        /** The [pattern] for a text [width] dp wide, smaller if needed to fit in a widget [widget] dp wide. */
        private fun toFit(widget: Float, pattern: CharSequence, width: Float): CharSequence {
            val scale = (widget - 2 * SIDE_PADDING - 1) / width
            if (scale >= 1f) return pattern
            return SpannableString(pattern).apply { setSpan(RelativeSizeSpan(scale), 0, length, Spanned.SPAN_INCLUSIVE_INCLUSIVE) }
        }

        /** AM or PM is before or after the time, depending on the language, often with a space between. */
        internal fun withSmallAmPm(pattern: String): CharSequence {
            val amPm = Regex("\\p{Z}*a+\\p{Z}*").find(pattern)?.range ?: return pattern
            return SpannableString(pattern).apply {
                setSpan(RelativeSizeSpan(0.4f), amPm.first, amPm.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        // In dp. The smallest it can be, by widget_clock.xml or in Sonet, or less.
        /** How far beside a text a long press still counts as on it, in dp. */
        private const val TEXT_REACH = 8f
        private const val MIN_WIDTH = 50f
        /** The minResizeWidth in widget_clock.xml. */
        private const val NARROWEST = 150f
        /** What it has beside another widget on most phones, or a little less. */
        private const val HALF = 175f
        private const val MIN_HEIGHT = 40f
        private const val OPEN_NOTIFICATIONS = "com.lateralnord.sonetlauncher.OPEN_NOTIFICATIONS"
        // The parts of the date, for Android to put in the order the language has them.
        internal const val FULL_DATE = "EEEEMMMMd"
        internal const val SHORT_DATE = "EEEMMMd"
        // As in the layout.
        private const val SIDE_PADDING = 20f
        private const val TIME_SIZE = 48f
        private const val DATE_SIZE = 18f
        private const val DATE_GAP = 4f
        /** Of the text's size: a little more than most fonts need. */
        private const val LINE_HEIGHT = 1.25f
    }
}

/** A part of [ClockWidget] on Sonet's home screen that a long press opens a menu for. [bounds] are the text's own, in the window. */
class ClockText(private val view: TextView, val isTime: Boolean, val bounds: RectF, private val viewAt: PointF) {
    val text: String get() = view.text.toString()

    /** How it looks now, and where that is. A little larger than [bounds]. */
    fun picture(): Pair<Bitmap, PointF> = createBitmap(view.width, view.height).also { view.draw(Canvas(it)) } to viewAt

    /** Whether it's seen in its place. */
    fun show(shown: Boolean) { view.alpha = if (shown) 1f else 0f }
}

/**
 * How Sonet's home screen shows [ClockWidget]: its [sizes] when it's this wide and tall, in pixels, [centered], like the names
 * of apps, with this [content]. The notifications are in the [accent] color, if not the layout's. [mediaHeight] and [textHeight]
 * are what the media controls and the line of text take of its height at the moment. In a [preview], what's not filled is around it, and not above it.
 */
data class ClockLook(
    val sizes: ClockSizes,
    val width: Float,
    val height: Float,
    val centered: Boolean,
    val content: ClockContent,
    val mediaHeight: Float = 0f,
    val textHeight: Float = if (content.hasText) sizes.textHeight else 0f,
    val accent: Int? = null,
    val preview: Boolean = false,
)
