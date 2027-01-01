package com.lateralnord.sonetlauncher.data

import com.lateralnord.sonetlauncher.system.clockLines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Someone's home screen has to survive every update. These load what past releases saved, as the app
 * does. scripts/saved_data.py made the files, each with the same home screen.
 *
 * If one fails after a change to what's saved, don't change the test or the files: the data needs
 * migrating. See "Saved data" in docs/DEVELOPING.md.
 */
class SavedDataTest {
    private val calendar = "com.google.android.calendar/com.android.calendar.AllInOneActivity"
    private val contacts = "com.google.android.contacts/com.android.contacts.activities.PeopleActivity"
    private val messages = "com.google.android.apps.messaging/.ui.ConversationListActivity"
    private val phone = "com.google.android.dialer/.extensions.GoogleDialtactsActivity"
    private val camera = "com.android.camera2/com.android.camera.CameraLauncher"
    private val chrome = "com.android.chrome/com.google.android.apps.chrome.Main"
    private val clock = "com.google.android.deskclock/com.android.deskclock.DeskClock"
    private val files = "com.google.android.documentsui/com.android.documentsui.LauncherActivity"
    private val maps = "com.google.android.apps.maps/com.google.android.maps.MapsActivity"
    private val gmail = "com.google.android.gm/.ConversationListActivityGmail"
    private val settings = "com.android.settings/.Settings"

    private fun inEveryVersion(check: (version: String, files: SavedFiles) -> Unit) {
        assertTrue("there are files to load", SavedFiles.versions.isNotEmpty())
        SavedFiles.versions.forEach { version ->
            try {
                check(version, SavedFiles.from(version))
            } catch (e: Throwable) {
                throw AssertionError("what $version saved isn't read as it was: ${e.message}", e)
            }
        }
    }

    @Test
    fun `folders keep their names, apps and sections`() = inEveryVersion { _, files ->
        val groups = GroupStore(files).groups.value
        assertEquals(listOf("Google", "New folder"), groups.map { it.name })
        val (google, other) = groups
        assertTrue(google.members.containsAll(listOf(maps, gmail)))
        assertEquals(listOf(listOf(maps)), google.dividers.map { it.members })
        assertEquals(setOf(clock, this.files), other.members.toSet())
        assertTrue(GroupStore(files).defaultsSeeded)
    }

    @Test
    fun `the main list keeps its sections`() = inEveryVersion { _, files ->
        val layout = DividerStore(files).layout.value
        assertEquals(listOf(calendar), layout.top)
        assertEquals(setOf(contacts, messages, phone), layout.dividers.first().members.toSet())
        // The one that new apps join, with those nobody moved.
        assertEquals(layout.dividers.last().id, layout.defaultDividerId)
        assertEquals(2, layout.dividers.size)
    }

    @Test
    fun `the round buttons keep their apps`() = inEveryVersion { _, files ->
        assertEquals(listOf(camera, chrome), ButtonSlotsStore(files).slots.value)
    }

    @Test
    fun `a folder on a round button is saved, and its place among the others`() {
        val files = SavedFiles()
        val slots = listOf(camera, folderSlot("2f0c"), chrome)
        ButtonSlotsStore(files).save(slots)
        assertEquals(slots, ButtonSlotsStore(files).slots.value)
        assertEquals("$camera\nfolder:2f0c\n$chrome", files.values.getValue("button_slots")["slots"])
    }

    @Test
    fun `hidden apps stay hidden`() = inEveryVersion { _, files ->
        assertTrue(settings in HiddenAppsStore(files).hidden.value)
    }

    @Test
    fun `widgets keep their place and size`() = inEveryVersion { _, files ->
        val widget = WidgetStore(files).widgets.value.single()
        assertEquals(WidgetSlot.TOP, widget.slot)
        assertTrue(widget.id > 0)
        assertNotNull(widget.height)
    }

    @Test
    fun `preferences stay as they were`() = inEveryVersion { version, files ->
        val preferences = LauncherPreferencesStore(files)
        assertEquals(AppListStyle.LeftWithColoredIcons, preferences.appListStyle.value)
        assertTrue(preferences.coloredIcons.value)
        assertTrue(preferences.hideStatusBar.value)
        assertTrue(preferences.highContrastText.value)
        // New in 0.12.0.
        assertEquals(version !in setOf("0.10.0", "0.11.0"), preferences.lastFolderSwipe.value)
        // Never changed, so they're what they are for anyone.
        assertTrue(preferences.folderSwipe.value)
        assertTrue(preferences.swipeDown.value)
        assertFalse(preferences.quickActions.value)
        assertFalse(preferences.strongOverlay.value)
        assertFalse(preferences.locked.value)
        assertEquals(IconShape.Circle, preferences.iconShape.value)
    }

    @Test
    fun `new users start with the current look, and keep it`() {
        val files = SavedFiles()
        LauncherPreferencesStore(files, newUser = true)
        // From the second start on, they're not new.
        val preferences = LauncherPreferencesStore(files)
        assertEquals(AppListStyle.LeftWithColoredIcons, preferences.appListStyle.value)
        assertTrue(preferences.coloredIcons.value)
        assertEquals(IconShape.Square, preferences.iconShape.value)
        assertTrue(preferences.strongOverlay.value)
        assertFalse(preferences.hideStatusBar.value)
    }

    @Test
    fun `new users start with Sonet's own widget, until they remove it`() {
        val files = SavedFiles()
        val widget = WidgetStore(files, newUser = true).widgets.value.single()
        assertTrue(widget.isOwn)
        assertEquals(WidgetSlot.TOP, widget.slot)
        // Closed before it was all set up, they still count as new the next time.
        assertEquals(listOf(widget), WidgetStore(files, newUser = true).widgets.value)
        WidgetStore(files).save(emptyList())
        assertEquals(emptyList<PlacedWidget>(), WidgetStore(files, newUser = true).widgets.value)
    }

    @Test
    fun `those who already use Sonet don't get its widget`() {
        assertEquals(emptyList<PlacedWidget>(), WidgetStore(SavedFiles()).widgets.value)
        inEveryVersion { _, files -> assertTrue(WidgetStore(files).widgets.value.none { it.isOwn }) }
    }

    @Test
    fun `each of Sonet's own widgets gets an id that no other has`() {
        val system = PlacedWidget(7, WidgetSlot.TOP)
        val first = PlacedWidget(listOf(system).nextOwnId(), WidgetSlot.TOP)
        val second = PlacedWidget(listOf(system, first).nextOwnId(), WidgetSlot.TOP)
        assertTrue(first.isOwn && second.isOwn)
        // Android has -1 for no id.
        assertEquals(3, setOf(-1, first.id, second.id).size)
    }

    @Test
    fun `a clock from before it had lines gets about the height it had`() {
        // Below about 86, it had no date.
        val lines = listOf(null to 2, 56f to 1, 80f to 1, 90f to 2, 100f to 2, 125f to 3, 200f to 4, 640f to 4)
        lines.forEach { (saved, expected) -> assertEquals("$saved", expected, PlacedWidget(-2, WidgetSlot.TOP, height = saved).clockLines) }
        assertEquals(4, WidgetStore(SavedFiles(), newUser = true).widgets.value.single().clockLines)
    }

    @Test
    fun `widgets saved before two could be side by side each have a row, and two that are stay that way`() {
        inEveryVersion { _, files -> assertTrue(WidgetStore(files).widgets.value.all { it.split == null }) }
        val files = SavedFiles()
        val pair = listOf(PlacedWidget(1, WidgetSlot.TOP, width = 200f), PlacedWidget(2, WidgetSlot.TOP, split = 0.25f))
        WidgetStore(files).save(pair)
        assertEquals(pair, WidgetStore(files).widgets.value)
    }

    private fun widgets(json: String) = SavedFiles(mapOf("widgets" to mapOf("widgets" to json)))

    @Test
    fun `which of Sonet's own it is and its lines are saved, and those saved before are the clock`() {
        val files = widgets("""[{"id":-3,"slot":"top"}]""")
        val store = WidgetStore(files)
        val clock = store.widgets.value.single()
        assertEquals(OwnWidget.Clock, clock.own)
        val both = newOwnWidget(OwnWidget.ClockMedia, store.widgets.value)
        store.save(listOf(clock, both.copy(lines = 3)))
        assertEquals(listOf(clock, both.copy(lines = 3)), WidgetStore(files).widgets.value)
    }

    @Test
    fun `media controls from when they were a widget of their own go into the clock`() {
        val files = widgets("""[{"id":7,"slot":"top"},{"id":-2,"slot":"top","height":68,"width":200},{"id":-3,"slot":"top","own":"media","height":160,"split":0.5}]""")
        val expected = listOf(PlacedWidget(7, WidgetSlot.TOP), PlacedWidget(-2, WidgetSlot.TOP, width = 200f, own = OwnWidget.ClockMedia, lines = 4))
        // The second time, it's no longer there.
        repeat(2) { assertEquals(expected, WidgetStore(files).widgets.value) }
        // Side by side the other way around, the clock is alone in its row.
        assertEquals(null, WidgetStore(widgets("""[{"id":-3,"slot":"top","own":"media"},{"id":-2,"slot":"top","split":0.5}]""")).widgets.value.single().split)
    }

    @Test
    fun `media controls without a clock become one that has them, at their place`() {
        val files = widgets("""[{"id":7,"slot":"top"},{"id":-3,"slot":"top","own":"media","height":56,"split":0.4},{"id":-4,"slot":"bottom","own":"media"}]""")
        val expected = listOf(PlacedWidget(7, WidgetSlot.TOP), PlacedWidget(-3, WidgetSlot.TOP, own = OwnWidget.ClockMedia, split = 0.4f, lines = 4))
        assertEquals(expected, WidgetStore(files).widgets.value)
    }

    @Test
    fun `media controls also go into a clock that the system knows`() {
        val files = widgets("""[{"id":7,"slot":"bottom"},{"id":-3,"slot":"top","own":"media"}]""")
        val clock = WidgetStore(files, isClock = { it == 7 }).widgets.value.single()
        assertEquals(PlacedWidget(-4, WidgetSlot.BOTTOM, own = OwnWidget.ClockMedia, lines = 4), clock)
        // The system has forgotten the old one since.
        assertEquals(clock, WidgetStore(files).widgets.value.single())
    }

    @Test
    fun `declining to set up the media controls is remembered`() {
        val files = SavedFiles()
        assertFalse(LauncherPreferencesStore(files).mediaSetUpDeclined.value)
        LauncherPreferencesStore(files).declineMediaSetUp()
        assertTrue(LauncherPreferencesStore(files).mediaSetUpDeclined.value)
    }

    @Test
    fun `what a new user changes isn't put back`() {
        val files = SavedFiles()
        LauncherPreferencesStore(files, newUser = true).run {
            setAppListStyle(AppListStyle.LeftWithIcons)
            setIconShape(IconShape.Circle)
            setStrongOverlay(false)
        }
        val preferences = LauncherPreferencesStore(files, newUser = true)
        assertEquals(AppListStyle.LeftWithIcons, preferences.appListStyle.value)
        assertEquals(IconShape.Circle, preferences.iconShape.value)
        assertFalse(preferences.strongOverlay.value)
    }

    @Test
    fun `those who never changed how it looks keep the look from before`() {
        val preferences = LauncherPreferencesStore(SavedFiles())
        assertEquals(AppListStyle.LeftWithIcons, preferences.appListStyle.value)
        assertEquals(IconShape.Circle, preferences.iconShape.value)
        assertFalse(preferences.strongOverlay.value)
    }

    @Test
    fun `search counts as turned on before only once it has been`() {
        fun saved(vararg values: Pair<String, Any>) = SavedFiles(mapOf("launcher_preferences" to mapOf(*values)))
        fun SavedFiles.turnedOnBefore() = LauncherPreferencesStore(this).searchTurnedOnBefore.value

        val new = saved()
        assertFalse(new.turnedOnBefore())
        LauncherPreferencesStore(new).setSearch(false)
        assertFalse(new.turnedOnBefore())
        LauncherPreferencesStore(new).setSearch(true)
        LauncherPreferencesStore(new).setSearch(false)
        assertTrue(new.turnedOnBefore())

        // From 0.17.0: asked about it, and kept it off.
        assertFalse(saved("search" to false, "search_tip_seen" to true).turnedOnBefore())
        assertFalse(saved("search_tip_seen" to true).turnedOnBefore())
        // Turned it on, and turns it off only after updating.
        val on = saved("search" to true, "search_tip_seen" to true)
        assertTrue(on.turnedOnBefore())
        LauncherPreferencesStore(on).setSearch(false)
        assertTrue(on.turnedOnBefore())
    }

    @Test
    fun `those who had notification dots keep them, and nobody else gets them`() {
        fun saved(vararg values: Pair<String, Any>) = SavedFiles(mapOf("launcher_preferences" to mapOf(*values)))
        fun SavedFiles.perApp() = LauncherPreferencesStore(this).notificationsPerApp.value

        // From up to 0.18.0, with them on.
        val on = saved("notification_dots" to true)
        assertTrue(on.perApp())
        LauncherPreferencesStore(on).setNotificationDots(false)
        LauncherPreferencesStore(on).setNotificationDots(true)
        assertTrue(on.perApp())
        LauncherPreferencesStore(on).setNotificationsPerApp(false)
        assertFalse(on.perApp())

        // Turned on only later, notifications come without them.
        for (off in listOf(saved(), saved("notification_dots" to false))) {
            assertFalse(off.perApp())
            LauncherPreferencesStore(off).setNotificationDots(true)
            assertFalse(off.perApp())
        }
    }

    @Test
    fun `the font stays the phone's own until another is picked`() {
        fun saved(vararg values: Pair<String, Any>) = SavedFiles(mapOf("launcher_preferences" to mapOf(*values)))
        SavedFiles.versions.forEach { assertEquals(AppFont.System, LauncherPreferencesStore(SavedFiles.from(it)).font.value) }
        val files = saved()
        LauncherPreferencesStore(files, newUser = true)
        assertEquals(AppFont.System, LauncherPreferencesStore(files).font.value)
        LauncherPreferencesStore(files).setFont(AppFont.JetBrainsMono)
        assertEquals(AppFont.JetBrainsMono, LauncherPreferencesStore(files).font.value)
        // From a newer version, with a font that this one doesn't have.
        assertEquals(AppFont.System, LauncherPreferencesStore(saved("font" to "Comfortaa")).font.value)
    }

    @Test
    fun `the phone's own font looks as before until it's changed`() {
        fun saved(vararg values: Pair<String, Any>) = SavedFiles(mapOf("launcher_preferences" to mapOf(*values)))
        fun SavedFiles.look() = LauncherPreferencesStore(this).googleSansLook.value
        SavedFiles.versions.forEach { assertEquals(GoogleSansLook(roundness = 100, width = 100), SavedFiles.from(it).look()) }
        val files = saved()
        LauncherPreferencesStore(files).setGoogleSansLook(GoogleSansLook(roundness = 30, width = 85))
        LauncherPreferencesStore(files).setFont(AppFont.Serif)
        assertEquals(GoogleSansLook(roundness = 30, width = 85), files.look())
        // From a version whose sliders go further.
        assertEquals(GoogleSansLook(roundness = 100, width = 75), saved("google_sans_roundness" to 140, "google_sans_width" to 25).look())
    }

    @Test
    fun `nobody sees the welcome again`() = inEveryVersion { _, files ->
        assertEquals(WelcomeStep.Done, WelcomeStore(files, newUser = false).step.value)
    }

    @Test
    fun `the tutorial goes on where it was`() {
        fun saved(vararg values: Pair<String, Any>) = SavedFiles(mapOf("welcome" to mapOf(*values)))
        // From before there was one, when it was a message that hadn't been dismissed.
        val files = saved("step" to "Message")
        assertEquals(WelcomeStep.Message, WelcomeStore(files, newUser = false).step.value)
        assertEquals(emptySet<TutorialTask>(), WelcomeStore(files, newUser = false).tasksDone.value)
        WelcomeStore(files, newUser = false).finish(TutorialTask.Customize)
        assertEquals(setOf(TutorialTask.Customize), WelcomeStore(files, newUser = false).tasksDone.value)
        WelcomeStore(files, newUser = false).finish(TutorialTask.Drag)
        assertEquals(TutorialTask.entries.toSet(), WelcomeStore(files, newUser = false).tasksDone.value)
        // From a newer version, with something else to try.
        assertEquals(setOf(TutorialTask.Drag), WelcomeStore(saved("tasks_done" to setOf("Drag", "Fold")), newUser = false).tasksDone.value)
    }

    @Test
    fun `apps already there aren't taken for new ones`() = inEveryVersion { version, files ->
        // New in 0.11.0. Without it, every app counts as seen before.
        val known = KnownAppsStore(files).known
        if (version == "0.10.0") assertEquals(null, known) else assertTrue(known!!.containsAll(listOf(calendar, chrome, settings)))
    }

    /**
     * Fails when a change alters what's saved, even if older files still load: then the next release's
     * users have files that none of these tests know.
     */
    @Test
    fun `what's saved is still the same as in the newest files`() {
        val version = SavedFiles.versions.last()
        val before = SavedFiles.from(version)
        val after = SavedFiles.from(version)

        GroupStore(after).run { groups.value.first().let { rename(it.id, it.name) } }
        DividerStore(after).run { save(layout.value) }
        ButtonSlotsStore(after).run { save(slots.value!!) }
        HiddenAppsStore(after).run { setHidden(settings, true) }
        WidgetStore(after).run { save(widgets.value) }
        WelcomeStore(after, newUser = false).run { save(step.value) }
        LauncherPreferencesStore(after).run {
            setAppListStyle(appListStyle.value)
            setHideStatusBar(hideStatusBar.value)
            setHighContrastText(highContrastText.value)
            setLastFolderSwipe(lastFolderSwipe.value)
        }

        assertEquals(
            "What Sonet saves has changed since $version. See \"Saved data\" in docs/DEVELOPING.md.",
            before.values.comparable(), after.values.comparable(),
        )
    }

    /** Without the order of a JSON object's fields, which doesn't matter. */
    private fun Map<String, Map<String, Any>>.comparable() = mapValues { (_, file) ->
        file.mapValues { (_, value) -> if (value is String && value.startsWith("[")) json(org.json.JSONArray(value)) else value }
    }

    private fun json(value: Any?): Any? = when (value) {
        is org.json.JSONArray -> List(value.length()) { json(value[it]) }
        is org.json.JSONObject -> value.keys().asSequence().associateWith { json(value[it]) }
        is Number -> value.toFloat()
        else -> value
    }
}
