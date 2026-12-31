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
 * How big Sonet's clock and what's in it are on its home screen, in pixels. The time gets bigger as the widget gets
 * taller, up to what fits in its width. [line] is the size of the text below it, as that of app names.
 */
class ClockSizes(context: Context, private val line: Float, private val is24Hour: Boolean) {
    /** The font of app names. */
    val typeface: Typeface = systemTypeface(context)
    private val metrics = context.resources.displayMetrics
    private val locale = context.resources.configuration.locales[0]
    private val paint = TextPaint().also { it.typeface = typeface }
    private fun dp(value: Float) = value * metrics.density
    private fun sp(value: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, metrics)

    private val targets = TimeSizes.map(::sp)
    private val base = targets.first()

    // Of the time, for each pixel of its size. A line is this tall, and its digits are this much of that.
    private val lineHeight: Float
    private val digitHeight: Float
    /** Below the digits. */
    private val descent: Float
    private val timeWidth: Float

    init {
        paint.textSize = base
        val font = paint.fontMetrics
        descent = font.descent / base
        lineHeight = (font.descent - font.ascent) / base
        digitHeight = Rect().also { paint.getTextBounds("0", 0, 1, it) }.height() / base
        val pattern = if (is24Hour) DateFormat.getBestDateTimePattern(locale, "Hm") else ClockWidget.withSmallAmPm(DateFormat.getBestDateTimePattern(locale, "hm"))
        // In the morning and the evening, with two digits.
        timeWidth = listOf(10, 22).maxOf { hour ->
            val time = Calendar.getInstance().apply { set(2026, 0, 1, hour, 48) }
            Layout.getDesiredWidth(DateFormat.format(pattern, time), paint)
        } / base
    }

    /** Before the text, as far as app names are from the edge, and after it. */
    fun padding(centered: Boolean): Pair<Int, Int> = dp(if (centered) EndPadding else SidePadding).toInt() to dp(EndPadding).toInt()

    private fun room(width: Float, centered: Boolean) = padding(centered).let { (start, end) -> (width - start - end - 1).coerceAtLeast(1f) }

    private fun fitting(size: Float, width: Float, centered: Boolean) = minOf(size, room(width, centered) / timeWidth)

    // A bigger time has more space above and below its digits. That's left out, so it's as far from what's around it.
    private fun beyondBase(time: Float) = (time - base).coerceAtLeast(0f)
    fun spaceAbove(time: Float): Float = beyondBase(time) * (lineHeight - digitHeight - descent)
    private fun spaceBelow(time: Float): Float = beyondBase(time) * descent
    /** How tall the time's own view is without [spaceBelow]. Null: as it is. */
    fun shortened(time: Float): Float? = if (time > base) time * lineHeight - spaceBelow(time) else null
    private fun timeHeight(time: Float) = time * lineHeight - spaceAbove(time) - spaceBelow(time)

    private val lineBelow = dp(ClockWidget.LINE_GAP) + line * lineHeight

    /**
     * The heights it can have in this [width]: only the time; with a line below; and with a large and a massive time.
     * Some are the same if the width has no room for a larger one. Saved as [SavedHeights].
     */
    fun heights(width: Float, centered: Boolean): List<Float> =
        listOf(timeHeight(fitting(base, width, centered)) + dp(Margins)) +
            targets.map { timeHeight(fitting(it, width, centered)) + lineBelow + dp(Margins) }

    /** Whether there's room for the line below the time. A little early, as it springs to its height. */
    fun showsLine(width: Float, height: Float, centered: Boolean): Boolean = height >= heights(width, centered)[1] - dp(4f)

    /** How big the time is. */
    fun time(width: Float, height: Float, centered: Boolean): Float {
        val more = (height - heights(width, centered)[1]).coerceAtLeast(0f)
        return fitting((base + more / digitHeight).coerceAtMost(targets.last()), width, centered)
    }

    private fun widthOf(text: String) = paint.run { textSize = line; measureText(text) }

    /** What the longest date of the year takes, with the parts that [skeleton] says. */
    private fun widthOfDate(skeleton: String): Float {
        val format = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
        // Each weekday of each month, late in it, for two digits.
        return (1..12).flatMap { month -> (20..26).map { LocalDate.of(2026, month, it) } }.maxOf { widthOf(format.format(it)) }
    }

    private val fullDateWidth by lazy { widthOfDate(ClockWidget.FULL_DATE) }
    private val shortDateWidth by lazy { widthOfDate(ClockWidget.SHORT_DATE) }

    /** The date's format, in full if there's room, and its size. */
    fun date(width: Float, centered: Boolean): Pair<String, Float> {
        val full = fullDateWidth <= room(width, centered)
        val format = DateFormat.getBestDateTimePattern(locale, if (full) ClockWidget.FULL_DATE else ClockWidget.SHORT_DATE)
        return format to if (full) line else shrunk(shortDateWidth, width, centered)
    }

    /** The size of another [text] in the date's place. */
    fun line(text: String, width: Float, centered: Boolean): Float = shrunk(widthOf(text), width, centered)

    private fun shrunk(needed: Float, width: Float, centered: Boolean) = line * (room(width, centered) / needed).coerceIn(SmallestLine, 1f)

    companion object {
        /**
         * The [heights] as they're saved, whatever the font size. In dp, but further apart than they are: it could once have
         * any height, and one that was only a little taller keeps its size.
         */
        val SavedHeights = listOf(68f, 102f, 132f, 172f)
        /** The one it has until it's resized. */
        const val DEFAULT_HEIGHT = 1

        // In sp. The last is about as wide as a phone.
        private val TimeSizes = listOf(48f, 72f, 104f)
        // In dp.
        private const val SidePadding = 20f
        private const val EndPadding = 4f
        /** Above and below it all together. */
        private const val Margins = 8f
        /** Below this, a text is cut off instead. */
        private const val SmallestLine = 0.6f
    }
}
