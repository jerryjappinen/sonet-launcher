package com.lateralnord.sonetlauncher.system

import android.content.Context
import android.graphics.Rect
import android.graphics.Typeface
import android.text.Layout
import android.text.TextPaint
import android.text.format.DateFormat
import android.util.TypedValue
import com.lateralnord.sonetlauncher.ui.theme.systemTypeface
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar

/**
 * How big Sonet's clock and what's in it are on its home screen, in pixels. It's one to four lines tall, and the time
 * fills what's left of that, up to what fits in its width. [line] is the size of the text below it, as that of app names.
 * What's in it starts [indent] further in than usual, to line up with them.
 */
class ClockSizes(context: Context, private val line: Float, private val is24Hour: Boolean, private val indent: Float = 0f) {
    /** The font of app names. */
    val typeface: Typeface = systemTypeface(context)
    private val metrics = context.resources.displayMetrics
    private val locale = context.resources.configuration.locales[0]
    private val paint = TextPaint().also { it.typeface = typeface }
    private fun dp(value: Float) = value * metrics.density
    private fun sp(value: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, metrics)

    // Of the time, for each pixel of its size. A line is this tall, and its digits are this much of that.
    private val lineHeight: Float
    private val digitHeight: Float
    /** Below the digits. */
    private val descent: Float
    private val timeWidth: Float

    init {
        paint.textSize = MEASURED_AT
        val font = paint.fontMetrics
        descent = font.descent / MEASURED_AT
        lineHeight = (font.descent - font.ascent) / MEASURED_AT
        digitHeight = Rect().also { paint.getTextBounds("0", 0, 1, it) }.height() / MEASURED_AT
        val pattern = timePattern(locale, is24Hour).let { if (is24Hour) it else ClockWidget.withSmallAmPm(it) }
        // In the morning and the evening, with two digits.
        timeWidth = listOf(10, 22).maxOf { hour ->
            val time = Calendar.getInstance().apply { set(2026, 0, 1, hour, 48) }
            Layout.getDesiredWidth(DateFormat.format(pattern, time), paint)
        } / MEASURED_AT
    }

    /** Before the text, as far as app names are from the edge, and after it. */
    fun padding(centered: Boolean): Pair<Int, Int> = (dp(if (centered) EndPadding else SidePadding) + indent).toInt() to dp(EndPadding).toInt()

    private fun room(width: Float, centered: Boolean) = padding(centered).let { (start, end) -> (width - start - end - 1).coerceAtLeast(1f) }

    /** How tall each line is: enough for a finger, and for what's playing. */
    val row: Float = maxOf(dp(48f), sp(MEDIA_TEXT * MEDIA_LINE_HEIGHT) + dp(2f))

    /** The heights it can have: one for each number of lines. */
    val heights: List<Float> = (1..MAX_CLOCK_LINES).map { it * row }

    /** How many lines there's room for. A little early, as it springs to its height. */
    fun lines(height: Float): Int = (heights.indexOfLast { it <= height + dp(4f) } + 1).coerceAtLeast(1)

    // Below the digits there's room for what small letters after them need, such as those of "pm".
    private val timeHeight = digitHeight + descent * SMALL_DESCENT

    /** How tall the line of text below the time is. */
    val textHeight: Float = line * lineHeight

    /** How big the time is, to fill a [height] with as much [text] below it, in pixels. */
    fun time(width: Float, height: Float, text: Float, centered: Boolean): Float {
        val left = height - 2 * dp(EDGE) - text
        return minOf(left.coerceAtLeast(dp(SMALLEST_TIME)) / timeHeight, room(width, centered) / timeWidth)
    }

    /** What a [height] has that the time can't fill, with this [content], as it's as wide as it can be. */
    fun unused(width: Float, height: Float, content: ClockContent, centered: Boolean): Float {
        val media = belowTime(content.mediaLines * row)
        val text = if (content.hasText) textHeight else 0f
        val time = time(width, height - media, text, centered) * timeHeight
        return (height - media - time - 2 * dp(EDGE) - text).coerceAtLeast(0f)
    }

    /** What the media controls take when they're that tall, with a little space above them. */
    fun belowTime(mediaHeight: Float): Float = mediaHeight + minOf(mediaHeight, dp(EDGE))

    /** What's left out above the digits of a [time] that big, for them to start at the top. */
    fun spaceAbove(time: Float): Float = time * (lineHeight - digitHeight - descent)
    /** How tall its view is, with [spaceAbove] but not all of what's below the digits. */
    fun viewHeight(time: Float): Float = spaceAbove(time) + time * timeHeight
    /** Above and below it all. */
    val edge: Int get() = dp(EDGE).toInt()

    private fun widthOf(text: String) = paint.run { textSize = line; measureText(text) }

    /** What the longest date of the year takes, with the parts that [skeleton] says. */
    private fun widthOfDate(skeleton: String): Float {
        val format = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
        // Each weekday of each month, late in it, for two digits.
        return (1..12).flatMap { month -> (20..26).map { LocalDate.of(2026, month, it) } }.maxOf { widthOf(format.format(it)) }
    }

    private val fullDateWidth by lazy { widthOfDate(ClockWidget.FULL_DATE) }
    private val shortDateWidth by lazy { widthOfDate(ClockWidget.SHORT_DATE) }

    /** The date's format, in full if there's room, and its size. The [indent] only makes it a little smaller. */
    fun date(width: Float, centered: Boolean): Pair<String, Float> {
        val full = fullDateWidth <= room(width, centered) + indent
        val format = DateFormat.getBestDateTimePattern(locale, if (full) ClockWidget.FULL_DATE else ClockWidget.SHORT_DATE)
        return format to shrunk(if (full) fullDateWidth else shortDateWidth, width, centered)
    }

    /** The size of another [text] in the date's place. */
    fun line(text: String, width: Float, centered: Boolean): Float = shrunk(widthOf(text), width, centered)

    private fun shrunk(needed: Float, width: Float, centered: Boolean) = line * (room(width, centered) / needed).coerceIn(SmallestLine, 1f)

    companion object {
        /** In pixels. Everything's as large for each pixel of its size. */
        private const val MEASURED_AT = 100f
        /** The title and artist of what's playing, in sp. */
        const val MEDIA_TEXT = 18f
        const val MEDIA_LINE_HEIGHT = 1.3f
        // In dp.
        private const val SidePadding = 20f
        private const val EndPadding = 4f
        private const val EDGE = 4f
        private const val SMALLEST_TIME = 12f
        private const val SMALL_DESCENT = 0.45f
        /** Below this, a text is cut off instead. */
        private const val SmallestLine = 0.6f
    }
}
