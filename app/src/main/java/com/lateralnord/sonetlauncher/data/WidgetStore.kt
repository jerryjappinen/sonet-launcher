package com.lateralnord.sonetlauncher.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * A widget on the home screen: its system widget id and where in the list it sits. Sonet's own has a
 * negative [id], unknown to the system: it needs no permission to be there. (Up to 0.18.0, it had a system id
 * like the others, and those still do.) Widgets
 * in the same [slot] are shown in the order they're stored. [height] is in dp, if the user
 * resized it; otherwise the widget's own default applies. Likewise [width], in dp; if not set,
 * the widget is full width.
 *
 * With a [split], it's beside the widget before it, which gets that part of the room there is for both (0 to
 * 1), and this one the rest. Their own [width]s are for when they're no longer side by side. A part,
 * and not a width, as it may be shown on another screen. Never more than two: see [widgetRows].
 */
data class PlacedWidget(
    val id: Int,
    val slot: String,
    val height: Float? = null,
    val width: Float? = null,
    /** Which of Sonet's own it is. Only means anything if it [isOwn]. */
    val own: OwnWidget = OwnWidget.Clock,
    val split: Float? = null,
    /** How many lines tall it is, if it's a clock. Not there for those from before 0.21.0, which had a [height] in dp. */
    val lines: Int? = null,
) {
    /** Whether Sonet shows it by itself. */
    val isOwn: Boolean get() = id < 0

    companion object {
        /** The most [lines] there are, which new ones have. */
        const val MAX_LINES = 4
    }
}

/** The widgets Sonet shows by itself. [key] is how it's saved. */
enum class OwnWidget(val key: String) {
    ClockMedia("clock_media"),
    Clock("clock"),
}

/** The key of what was a widget of its own in 0.19.0 and 0.20.0: only the media controls. */
private const val OLD_MEDIA = "media"

/**
 * These without the ones in [oldMedia], which had only the media controls. The first clock gets them instead, at its
 * place; without one, the first of them becomes a clock that has them. [isClock] is for those that the system knows.
 */
internal fun List<PlacedWidget>.withMediaInClock(oldMedia: Set<Int>, isClock: (id: Int) -> Boolean): List<PlacedWidget> {
    if (oldMedia.isEmpty()) return this
    val clock = find { it.id !in oldMedia && if (it.isOwn) true else isClock(it.id) } ?: first { it.id in oldMedia }
    val left = oldMedia.filter { it != clock.id }.fold(this) { widgets, id -> widgets.withoutWidget(id) }
    return left.map {
        if (it.id != clock.id) it
        else it.copy(id = if (it.isOwn) it.id else nextOwnId(), own = OwnWidget.ClockMedia, height = null, lines = PlacedWidget.MAX_LINES)
    }
}

/** An id for another widget of Sonet's own. */
fun List<PlacedWidget>.nextOwnId(): Int = minOf(minOfOrNull { it.id } ?: 0, FIRST_OWN_ID + 1) - 1

/** One of Sonet's own to add to these [widgets], as tall as it can be. It goes to the very top unless it's put elsewhere. */
fun newOwnWidget(own: OwnWidget, widgets: List<PlacedWidget>) =
    PlacedWidget(widgets.nextOwnId(), WidgetSlot.TOP, own = own, lines = PlacedWidget.MAX_LINES)

/** Widgets of one place, by row: alone, or two side by side, from start to end. */
fun List<PlacedWidget>.widgetRows(): List<List<PlacedWidget>> {
    val rows = ArrayList<List<PlacedWidget>>()
    forEach { widget ->
        val before = rows.lastOrNull()?.singleOrNull()
        if (widget.split != null && before != null && before.slot == widget.slot) rows[rows.lastIndex] = listOf(before, widget)
        else rows += listOf(widget)
    }
    return rows
}

/** The one that's in the same row as widget [id], if any. */
fun List<PlacedWidget>.besideWidget(id: Int): PlacedWidget? {
    val slot = find { it.id == id }?.slot ?: return null
    return filter { it.slot == slot }.widgetRows().find { row -> row.any { it.id == id } }?.find { it.id != id }
}

/** These without widget [id]. One that was beside it is then alone, as wide as it was before. */
fun List<PlacedWidget>.withoutWidget(id: Int): List<PlacedWidget> {
    val beside = besideWidget(id)?.id
    return filter { it.id != id }.map { if (it.id == beside) it.copy(split = null) else it }
}

/** Not -1, which Android has for no id. */
private const val FIRST_OWN_ID = -2

/**
 * Places a widget can sit: above the first app, between two sections (above the divider of
 * the lower one), between the apps and the folders, or at the very end of the list.
 */
object WidgetSlot {
    const val TOP = "top"
    const val FOLDERS = "folders"
    const val BOTTOM = "bottom"
    fun beforeDivider(dividerId: String) = "before:$dividerId"
    /** The divider of a [slot] between two sections, or null if it's another place. */
    fun dividerId(slot: String): String? = slot.removePrefix("before:").takeIf { it != slot }
}

/**
 * Persists the home screen's widgets, in order. A [newUser] starts with Sonet's clock at the top, with media controls.
 * [isClock] tells whether one that the system knows is Sonet's clock.
 */
class WidgetStore(context: Context, newUser: Boolean = false, private val isClock: (id: Int) -> Boolean = { false }) {
    private val prefs = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    init {
        if (newUser && !prefs.contains(KEY)) {
            prefs.edit { putString(KEY, write(listOf(newOwnWidget(OwnWidget.ClockMedia, emptyList())))) }
        }
    }

    private val _widgets = MutableStateFlow(read())
    val widgets: StateFlow<List<PlacedWidget>> = _widgets.asStateFlow()

    fun save(widgets: List<PlacedWidget>) {
        prefs.edit { putString(KEY, write(widgets)) }
        _widgets.value = widgets
    }

    private fun read(): List<PlacedWidget> = runCatching {
        val array = JSONArray(prefs.getString(KEY, "[]"))
        val oldMedia = HashSet<Int>()
        val widgets = List(array.length()) { i ->
            val obj = array.getJSONObject(i)
            if (obj.optString("own") == OLD_MEDIA) oldMedia += obj.getInt("id")
            PlacedWidget(
                id = obj.getInt("id"),
                slot = obj.getString("slot"),
                height = if (obj.has("height")) obj.getDouble("height").toFloat() else null,
                width = if (obj.has("width")) obj.getDouble("width").toFloat() else null,
                // Not there for the clock, which was the only one at first.
                own = OwnWidget.entries.find { it.key == obj.optString("own") } ?: OwnWidget.Clock,
                split = if (obj.has("split")) obj.getDouble("split").toFloat() else null,
                lines = if (obj.has("lines")) obj.getInt("lines") else null,
            )
        }
        // Saved right away: a clock that the system knows is forgotten once it's replaced.
        widgets.withMediaInClock(oldMedia, isClock).also { if (oldMedia.isNotEmpty()) prefs.edit { putString(KEY, write(it)) } }
    }.getOrDefault(emptyList())

    private fun write(widgets: List<PlacedWidget>): String = JSONArray().apply {
        widgets.forEach { widget ->
            put(JSONObject().apply {
                put("id", widget.id)
                put("slot", widget.slot)
                widget.height?.let { put("height", it.toDouble()) }
                widget.width?.let { put("width", it.toDouble()) }
                if (widget.own != OwnWidget.Clock) put("own", widget.own.key)
                widget.split?.let { put("split", it.toDouble()) }
                widget.lines?.let { put("lines", it) }
            })
        }
    }.toString()

    private companion object {
        const val KEY = "widgets"
    }
}
