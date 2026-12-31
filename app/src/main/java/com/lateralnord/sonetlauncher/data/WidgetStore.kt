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
 */
data class PlacedWidget(
    val id: Int,
    val slot: String,
    val height: Float? = null,
    val width: Float? = null,
    /** Which of Sonet's own it is. Only means anything if it [isOwn]. */
    val own: OwnWidget = OwnWidget.Clock,
) {
    /** Whether Sonet shows it by itself. */
    val isOwn: Boolean get() = id < 0
}

/** The widgets Sonet shows by itself. [key] is how it's saved. */
enum class OwnWidget(val key: String) { Clock("clock"), Media("media") }

/** An id for another widget of Sonet's own. */
fun List<PlacedWidget>.nextOwnId(): Int = minOf(minOfOrNull { it.id } ?: 0, FIRST_OWN_ID + 1) - 1

/**
 * These with [widget], one of Sonet's own, where it goes when it's tapped: the clock at the very top of the
 * list, and the media controls right below the clock, if that's at the top too. [isClock] is for telling a clock.
 */
fun List<PlacedWidget>.withOwnOnTop(widget: PlacedWidget, isClock: (PlacedWidget) -> Boolean): List<PlacedWidget> {
    val clock = if (widget.own == OwnWidget.Media) indexOfFirst { it.slot == WidgetSlot.TOP && isClock(it) } else -1
    return toMutableList().apply { add(clock + 1, widget.copy(slot = WidgetSlot.TOP)) }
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

/** Persists the home screen's widgets, in order. A [newUser] starts with Sonet's own at the top. */
class WidgetStore(context: Context, newUser: Boolean = false) {
    private val prefs = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    init {
        if (newUser && !prefs.contains(KEY)) {
            prefs.edit { putString(KEY, write(listOf(PlacedWidget(emptyList<PlacedWidget>().nextOwnId(), WidgetSlot.TOP)))) }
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
        List(array.length()) { i ->
            val obj = array.getJSONObject(i)
            PlacedWidget(
                id = obj.getInt("id"),
                slot = obj.getString("slot"),
                height = if (obj.has("height")) obj.getDouble("height").toFloat() else null,
                width = if (obj.has("width")) obj.getDouble("width").toFloat() else null,
                // Not there for the clock, which was the only one at first.
                own = OwnWidget.entries.find { it.key == obj.optString("own") } ?: OwnWidget.Clock,
            )
        }
    }.getOrDefault(emptyList())

    private fun write(widgets: List<PlacedWidget>): String = JSONArray().apply {
        widgets.forEach { widget ->
            put(JSONObject().apply {
                put("id", widget.id)
                put("slot", widget.slot)
                widget.height?.let { put("height", it.toDouble()) }
                widget.width?.let { put("width", it.toDouble()) }
                if (widget.own != OwnWidget.Clock) put("own", widget.own.key)
            })
        }
    }.toString()

    private companion object {
        const val KEY = "widgets"
    }
}
