package com.lateralnord.sonetlauncher

import com.lateralnord.sonetlauncher.system.ClockWidget
import android.appwidget.AppWidgetManager
import com.lateralnord.sonetlauncher.ui.withNewWidget
import com.lateralnord.sonetlauncher.ui.widgetSlots
import com.lateralnord.sonetlauncher.ui.WidgetDrop
import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lateralnord.sonetlauncher.data.cleanFolderName
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppGroup
import com.lateralnord.sonetlauncher.data.AppToSort
import com.lateralnord.sonetlauncher.data.foldersByDefault
import com.lateralnord.sonetlauncher.data.foldersByUseCase
import com.lateralnord.sonetlauncher.data.knownUseCaseOf
import com.lateralnord.sonetlauncher.data.AppListStyle
import com.lateralnord.sonetlauncher.data.AppRepository
import com.lateralnord.sonetlauncher.data.AppSections
import com.lateralnord.sonetlauncher.data.ButtonSlotsStore
import com.lateralnord.sonetlauncher.data.DefaultApps
import com.lateralnord.sonetlauncher.data.Divider
import com.lateralnord.sonetlauncher.data.SectionLayout
import com.lateralnord.sonetlauncher.data.DividerStore
import com.lateralnord.sonetlauncher.data.AppFont
import com.lateralnord.sonetlauncher.data.IconShape
import com.lateralnord.sonetlauncher.data.GoogleSansLook
import com.lateralnord.sonetlauncher.data.InstalledApps
import com.lateralnord.sonetlauncher.data.MainSection
import com.lateralnord.sonetlauncher.data.GroupStore
import com.lateralnord.sonetlauncher.data.HiddenAppsStore
import com.lateralnord.sonetlauncher.data.LauncherPreferencesStore
import com.lateralnord.sonetlauncher.data.OrganizedFolder
import com.lateralnord.sonetlauncher.data.OwnWidget
import com.lateralnord.sonetlauncher.data.PlacedWidget
import com.lateralnord.sonetlauncher.data.without
import com.lateralnord.sonetlauncher.data.withoutWidget
import com.lateralnord.sonetlauncher.data.Wallpaper
import com.lateralnord.sonetlauncher.data.WallpaperStore
import com.lateralnord.sonetlauncher.data.TutorialTask
import com.lateralnord.sonetlauncher.data.UseCase
import com.lateralnord.sonetlauncher.data.WelcomeStep
import com.lateralnord.sonetlauncher.data.WelcomeStore
import com.lateralnord.sonetlauncher.data.WidgetSlot
import com.lateralnord.sonetlauncher.data.WidgetStore
import com.lateralnord.sonetlauncher.data.newOwnWidget
import com.lateralnord.sonetlauncher.system.NotificationDots
import com.lateralnord.sonetlauncher.system.OnDeviceAi
import com.lateralnord.sonetlauncher.system.currentWallpaperId
import com.lateralnord.sonetlauncher.system.isDefaultHome
import com.lateralnord.sonetlauncher.system.setWallpaper
import com.lateralnord.sonetlauncher.system.WidgetHost
import com.lateralnord.sonetlauncher.data.ProfileAppsStore
import com.lateralnord.sonetlauncher.data.withNewApps
import com.lateralnord.sonetlauncher.data.KnownAppsStore
import com.lateralnord.sonetlauncher.data.ProfileKind
import com.lateralnord.sonetlauncher.data.defaultFolderOf
import com.lateralnord.sonetlauncher.data.packageOf
import com.lateralnord.sonetlauncher.data.partitionApps
import com.lateralnord.sonetlauncher.data.personalKeyOf
import com.lateralnord.sonetlauncher.data.profileSerialOf
import com.lateralnord.sonetlauncher.data.sortIntoFolders
import com.lateralnord.sonetlauncher.data.defaultFallbackOf
import com.lateralnord.sonetlauncher.data.withNextTo
import com.lateralnord.sonetlauncher.data.withOwnSection
import com.lateralnord.sonetlauncher.data.withAppInSlot
import com.lateralnord.sonetlauncher.ui.LauncherActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.text.Collator
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application), LauncherActions {
    private val groupStore = GroupStore(application, onUngrouped = ::giveOwnSection)
    // An uninstalled app leaves its group for good, so a group can't be left with one app
    // (and reinstalling it doesn't put it back).
    // Asked before the first-run setup below, which is what tells a new user from others.
    private val welcomeStore = WelcomeStore(application, newUser = !groupStore.defaultsSeeded)
    private val repository = AppRepository(application, ::onUninstalled)
    private val profileApps = ProfileAppsStore(application)
    private val knownApps = KnownAppsStore(application)
    private val workName = application.getString(R.string.work)
    private val dividerStore = DividerStore(application)
    private val hiddenStore = HiddenAppsStore(application)
    private val preferencesStore = LauncherPreferencesStore(application, newUser = !groupStore.defaultsSeeded)
    private val widgetStore = WidgetStore(application, newUser = !groupStore.defaultsSeeded) { id ->
        AppWidgetManager.getInstance(application)?.getAppWidgetInfo(id)?.provider == ClockWidget.component(application)
    }
    private val slotsStore = ButtonSlotsStore(application)
    val widgetHost = WidgetHost(application, onRemoved = ::removeWidget)

    /** Widgets on the home screen, in order; see [WidgetSlot] for where each sits. */
    val widgets: StateFlow<List<PlacedWidget>> = widgetStore.widgets

    val welcomeStep: StateFlow<WelcomeStep> = welcomeStore.step
    val tasksDone: StateFlow<Set<TutorialTask>> = welcomeStore.tasksDone

    private val _setUp = MutableStateFlow(false)
    /** Whether the apps are loaded and, on the first run, in their starting places. */
    val setUp: StateFlow<Boolean> = _setUp.asStateFlow()

    val appListStyle: StateFlow<AppListStyle> = preferencesStore.appListStyle
    val strongOverlay: StateFlow<Boolean> = preferencesStore.strongOverlay
    val swipeDown: StateFlow<Boolean> = preferencesStore.swipeDown
    val lastFolderSwipe: StateFlow<Boolean> = preferencesStore.lastFolderSwipe
    val folderSwipe: StateFlow<Boolean> = preferencesStore.folderSwipe
    val quickActions: StateFlow<Boolean> = preferencesStore.quickActions
    val search: StateFlow<Boolean> = preferencesStore.search
    val mediaSetUpDeclined: StateFlow<Boolean> = preferencesStore.mediaSetUpDeclined
    val searchTurnedOnBefore: StateFlow<Boolean> = preferencesStore.searchTurnedOnBefore
    val highContrastText: StateFlow<Boolean> = preferencesStore.highContrastText
    val locked: StateFlow<Boolean> = preferencesStore.locked
    val hideStatusBar: StateFlow<Boolean> = preferencesStore.hideStatusBar
    val coloredIcons: StateFlow<Boolean> = preferencesStore.coloredIcons
    val iconShape: StateFlow<IconShape> = preferencesStore.iconShape
    val font: StateFlow<AppFont> = preferencesStore.font
    val googleSansLook: StateFlow<GoogleSansLook> = preferencesStore.googleSansLook

    private val notificationAccess = MutableStateFlow(NotificationDots.hasAccess(application))
    /** Whether Sonet has access to notifications, as of the last [checkNotificationAccess]. */
    val hasNotificationAccess: StateFlow<Boolean> = notificationAccess.asStateFlow()

    /** Whether notifications show: turned on, and Sonet still has notification access. */
    val notificationDots: StateFlow<Boolean> =
        combine(preferencesStore.notificationDots, notificationAccess) { on, access -> on && access }
            .stateIn(viewModelScope, SharingStarted.Eagerly, preferencesStore.notificationDots.value && notificationAccess.value)

    /** Whether apps with notifications get a dot: turned on, as well as [notificationDots]. */
    val notificationsPerApp: StateFlow<Boolean> =
        combine(notificationDots, preferencesStore.notificationsPerApp) { shown, perApp -> shown && perApp }
            .stateIn(viewModelScope, SharingStarted.Eagerly, notificationDots.value && preferencesStore.notificationsPerApp.value)

    /** Android doesn't say when access changes, so it's checked each time the home screen shows. */
    fun checkNotificationAccess() {
        notificationAccess.value = NotificationDots.hasAccess(getApplication())
    }

    private val _defaultHome = MutableStateFlow(isDefaultHome(application))
    /** Whether Sonet is the phone's default home app. */
    val defaultHome: StateFlow<Boolean> = _defaultHome.asStateFlow()

    /** Android doesn't say when this changes either, so it's checked at the same times. */
    fun checkDefaultHome() {
        _defaultHome.value = isDefaultHome(getApplication())
    }

    // Reloaded when apps change, and when "Color icons" is switched (to draw those icons).
    private val apps: StateFlow<InstalledApps?> = combine(repository.changes(), preferencesStore.coloredIcons) { _, colored -> colored }
        .conflate()
        .map { repository.loadApps(coloredIcons = it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val sections: StateFlow<AppSections> =
        combine(
            apps.filterNotNull(), groupStore.groups, dividerStore.layout, hiddenStore.hidden,
            // Not before the slots are first filled, so the camera doesn't flash up in the list.
            slotsStore.slots.filterNotNull(),
        ) { apps, groups, layout, hidden, slots ->
            val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
            partitionApps(apps, groups, layout, hidden, slots, collator::compare)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, AppSections(loaded = false))

    init {
        // Once the apps are there, so they show first.
        viewModelScope.launch { apps.filterNotNull().collect { repository.saveIcons() } }
        // Whether there are widgets to add, known before the sheet opens: without any, it has only
        // the preferences. Apps bring and take their widgets with them.
        viewModelScope.launch(Dispatchers.IO) { apps.filterNotNull().collect { widgetHost.availableWidgets() } }

        // Forget widgets whose app is gone, and release ids left over from an interrupted add.
        // (Not while a profile is locked or switched off: its widgets can't be found then, but
        // they come back.)
        val saved = widgetStore.widgets.value
        val placed = if (repository.allProfilesUnlocked()) saved.filter { widgetHost.info(it) != null } else saved
        if (placed != saved) widgetStore.save(placed)
        widgetHost.deleteAllExcept(placed.mapTo(HashSet()) { it.id })

        // First run: hide the default hidden apps (e.g. Settings), sort apps into the default
        // folders and put the phone apps in a section at the top, once the app list is known.
        // Only personal apps: see placeProfileApps for the others.
        viewModelScope.launch {
            val installed = apps.filterNotNull().first()
            // The round buttons start with the camera at the bottom and a wallet app above it,
            // as they were before they could be chosen.
            val personalApps = installed.personalApps
            fun keyOf(packageName: String?) = personalApps.firstOrNull { it.packageName == packageName }?.key
            slotsStore.seedOnce(listOfNotNull(keyOf(installed.buttons.cameraPackage), keyOf(installed.buttons.walletPackage)))
            val firstRun = !groupStore.defaultsSeeded
            hiddenStore.hideDefaultsOnce(
                personalApps.filter { it.packageName in DefaultApps.HIDDEN_PACKAGES }.map { it.key }
            )
            val topApps = if (firstRun) {
                val packages = withContext(Dispatchers.IO) { repository.communicationPackages() }
                val hiddenApps = hiddenStore.hidden.value
                personalApps
                    .filter { it.packageName in packages && it.packageName !in installed.buttons.packages && it.key !in hiddenApps }
                    .map { it.key }
            } else emptyList()
            if (firstRun) {
                val roles = withContext(Dispatchers.IO) { repository.appRoles() }
                val hiddenApps = hiddenStore.hidden.value
                val loose = personalApps.filter {
                    it.packageName !in installed.buttons.packages && it.key !in hiddenApps && it.key !in topApps
                }
                val folders = sortIntoFolders(loose, fallbackOf = { defaultFallbackOf(it.packageName) }) {
                    defaultFolderOf(it.packageName, it.category, roles)
                }
                groupStore.seedDefaultsOnce(
                    folders.entries.associate { (folder, apps) -> application.getString(folder.title) to apps.map { it.key } }
                )
            }

            // The phone apps get the first section to themselves: every other app, including
            // apps installed later, is in the section below.
            if (topApps.isNotEmpty() && dividerStore.layout.value == SectionLayout()) {
                val rest = UUID.randomUUID().toString()
                dividerStore.save(SectionLayout(top = topApps, dividers = listOf(Divider(rest, emptyList())), defaultDividerId = rest))
            }

            // Groups saved before hidden and uninstalled apps left their groups may still hold
            // them. (Not "missing from the app list": an app being updated can be missing.)
            val hidden = hiddenStore.hidden.value
            val uninstalled = withContext(Dispatchers.IO) {
                groupStore.groups.value.flatMap { it.members }
                    .filterNotTo(HashSet(), repository::isInstalled)
            }
            groupStore.removeMembersWhere { key -> key in hidden || key in uninstalled }

            apps.filterNotNull().collect {
                placeProfileApps(it)
                placeNewApps(it)
                _setUp.value = true
            }
        }
    }

    override fun deleteShortcut(app: AppEntry) {
        if (!app.isShortcut) return
        // Forgotten like an uninstalled app, so if it's pinned again, it's new again.
        groupStore.removeMembersWhere { it == app.key }
        profileApps.forgetWhere { it == app.key }
        knownApps.forgetWhere { it == app.key }
        viewModelScope.launch { repository.unpinShortcut(app) }
    }

    private fun onUninstalled(packageName: String, profileSerial: Long?) {
        fun isGone(key: String) = packageOf(key) == packageName && profileSerialOf(key) == profileSerial
        val workGroup = profileSerial?.let(profileApps::workGroup)
        val hadWorkGroup = groupStore.groups.value.any { it.id == workGroup }
        groupStore.removeMembersWhere(::isGone)
        profileApps.forgetWhere(::isGone)
        knownApps.forgetWhere(::isGone)
        // Too few work apps left for a folder, which isn't the user's doing: with more of them,
        // there will be a Work folder again.
        if (profileSerial != null && hadWorkGroup && groupStore.groups.value.none { it.id == workGroup }) {
            profileApps.setWorkGroup(profileSerial, null)
        }
    }

    /**
     * Gives work and cloned apps their starting place when they first appear. After that they're
     * the user's to move, like any other app.
     * - Work apps go in a "Work" folder, one for each work profile, made once there are enough
     *   apps for a folder. If the user empties it, later work apps go in the main list.
     * - Cloned apps go where the original is: in its folder, or its section of the main list.
     */
    private fun placeProfileApps(installed: InstalledApps) {
        // Apps of a profile that was removed leave their groups for good, like uninstalled apps.
        val serials = installed.profiles.mapTo(HashSet()) { it.serial }
        fun isGone(key: String) = profileSerialOf(key).let { it != null && it !in serials }
        groupStore.removeMembersWhere(::isGone)
        profileApps.forgetWhere(::isGone)
        // Nor are its widgets any use. Android doesn't say so, and lists them until it restarts.
        val users = installed.profiles.mapTo(HashSet()) { it.user }
        widgetStore.widgets.value
            .filter { widget -> widgetHost.info(widget)?.let { it.profile !in users } ?: false }
            .forEach { removeWidget(it.id) }

        val placed = profileApps.placed
        val (work, clones) = installed.apps
            .filter { it.profile.kind != ProfileKind.Personal }
            .partition { it.profile.kind == ProfileKind.Work }

        val hidden = hiddenStore.hidden.value
        work.groupBy { it.profile.serial }.forEach { (serial, apps) ->
            val grouped = groupStore.groups.value.flatMapTo(HashSet()) { it.members }
            val loose = apps.map { it.key }.filter { it !in grouped && it !in hidden }
            val folder = profileApps.workGroup(serial)
            if (folder == null) {
                if (loose.size >= GroupStore.MIN_MEMBERS) profileApps.setWorkGroup(serial, groupStore.create(workName, loose))
            } else {
                val new = loose.filter { it !in placed }
                if (new.isNotEmpty() && groupStore.groups.value.any { it.id == folder }) groupStore.addMembers(folder, new)
            }
        }

        clones.map { it.key }.filter { it !in placed }.forEach { key ->
            val original = personalKeyOf(key)
            val folder = groupStore.groups.value.firstOrNull { original in it.members }
            if (folder != null) groupStore.addMember(folder.id, key, nextTo = original)
            val layout = dividerStore.layout.value
            val next = layout.withNextTo(key, original)
            if (next != layout) dividerStore.save(next)
        }

        profileApps.addPlaced((work + clones).map { it.key }.filter { it !in placed })
    }

    /**
     * Puts newly installed apps in a section of their own at the bottom of the main list, or in
     * the one the last new apps went to, while it's still there. Not those that already have a
     * place: in a folder (such as work apps), next to their original (clones), on a round button,
     * or hidden. Apps there before Sonet first looked, at its first run or since an update, aren't new.
     */
    private fun placeNewApps(installed: InstalledApps) {
        val keys = installed.apps.map { it.key }
        val known = knownApps.known
        knownApps.add(keys)
        if (known == null) return
        val grouped = groupStore.groups.value.flatMapTo(HashSet()) { it.members }
        val hidden = hiddenStore.hidden.value
        val onButtons = slotsStore.slots.value.orEmpty().toHashSet()
        val new = installed.apps
            .filter { it.key !in known && it.profile.kind != ProfileKind.Clone }
            .map { it.key }
            .filter { it !in grouped && it !in hidden && it !in onButtons }
        if (new.isEmpty()) return
        val layout = dividerStore.layout.value
        val shown = sections.value.main.mapNotNullTo(HashSet()) { it.dividerId }
        val next = layout.withNewApps(new, shown, UUID.randomUUID().toString())
        if (next != layout) dividerStore.save(next)
    }

    override fun createGroup(name: String, apps: List<AppEntry>, parent: String?): String {
        val id = groupStore.create(cleanFolderName(name), apps.map { it.key }, parent = parent)
        apps.forEach(::unhide)
        return id
    }

    private class Arrangement(val groups: List<AppGroup>, val layout: SectionLayout)

    private val _organizing = MutableStateFlow(false)
    /** Whether apps are being organized, which can take the AI a while. */
    val organizing: StateFlow<Boolean> = _organizing.asStateFlow()

    /** How the home screen was before apps were organized, and after. Only until Sonet restarts. */
    private val organized = MutableStateFlow<Pair<Arrangement, Arrangement>?>(null)

    /** Not once anything was changed by hand since, as that would be lost too. */
    val canUndoOrganizing: StateFlow<Boolean> =
        combine(groupStore.groups, dividerStore.layout, organized) { groups, layout, organized ->
            organized != null && organized.second.groups == groups && organized.second.layout == layout
        }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // Goes on if the home screen is left or started over meanwhile.
    override suspend fun organizeApps(): Boolean? {
        if (_organizing.value) return null
        _organizing.value = true
        return viewModelScope.async { try { organize() } finally { _organizing.value = false } }.await()
    }

    /**
     * Personal and cloned apps go in folders by what they're used for, or as for new users if there's no AI to tell.
     * The apps opened the most stay in the main list, as for new users, with the phone apps in the section at the top, and
     * so do pinned shortcuts. Work apps keep their folder, and hidden apps and those on round buttons stay there.
     */
    private suspend fun organize(): Boolean {
        val (roles, phoneApps) = withContext(Dispatchers.IO) { repository.appRoles() to repository.communicationPackages() }
        fun staysInMain(app: AppEntry) =
            app.isShortcut || app.packageName in phoneApps || defaultFolderOf(app.packageName, app.category, roles) == null

        // Games say what they are, and there can be a lot of them.
        val unsure = appsToOrganize().filter { !staysInMain(it) && knownUseCaseOf(it.packageName, it.category, roles) != UseCase.Games }
        val useCases = OnDeviceAi.useCasesOf(unsure.distinctBy { it.packageName }.map { AppToSort(it.packageName, it.label) })

        // As they are now: the AI may have taken a while.
        val (main, sortable) = appsToOrganize().partition(::staysInMain)
        val folders = if (useCases != null) {
            foldersByUseCase(sortable) { useCases[it.packageName] ?: knownUseCaseOf(it.packageName, it.category, roles) }
        } else {
            foldersByDefault(sortable, fallbackOf = { defaultFallbackOf(it.packageName) }) { defaultFolderOf(it.packageName, it.category, roles) }
        }
        val inFolders = folders.flatMapTo(HashSet()) { it.apps }
        val (top, rest) = (main + sortable.filter { it !in inFolders }).partition { !it.isShortcut && it.packageName in phoneApps }
        arrange(folders, top, rest)
        return useCases != null
    }

    private fun appsToOrganize(): List<AppEntry> {
        val hidden = hiddenStore.hidden.value
        val onButtons = slotsStore.slots.value.orEmpty()
        return apps.value?.apps.orEmpty().filter { it.profile.kind != ProfileKind.Work && it.key !in hidden && it.key !in onButtons }
    }

    private fun arrange(folders: List<OrganizedFolder<AppEntry>>, top: List<AppEntry>, rest: List<AppEntry>) {
        val before = Arrangement(groupStore.groups.value, dividerStore.layout.value)
        val workProfiles = apps.value?.profiles.orEmpty().filter { it.kind == ProfileKind.Work }.map { it.serial }
        // What's left of the folders there are: work apps, also those that can't be seen while their profile is off.
        val work = before.groups.map { group ->
            group.without(group.members.filterTo(HashSet()) { profileSerialOf(it) !in workProfiles }).copy(parent = null)
        }
        groupStore.replaceAll(
            work + folders.map { folder ->
                AppGroup(
                    id = UUID.randomUUID().toString(),
                    name = getApplication<Application>().getString(folder.title),
                    members = folder.apps.map { it.key },
                    dividers = folder.sections.drop(1).map { section -> Divider(UUID.randomUUID().toString(), section.map { it.key }) },
                )
            }
        )
        val below = Divider(UUID.randomUUID().toString(), rest.map { it.key })
        dividerStore.save(SectionLayout(top = top.map { it.key }, dividers = listOf(below), defaultDividerId = below.id))
        organized.value = before to Arrangement(groupStore.groups.value, dividerStore.layout.value)
    }

    override fun undoOrganizing() {
        if (!canUndoOrganizing.value) return
        val before = organized.value?.first ?: return
        organized.value = null
        groupStore.replaceAll(before.groups)
        dividerStore.save(before.layout)
    }

    override fun moveGroup(groupId: String, parent: String?) = groupStore.move(groupId, parent)

    override fun addToGroup(groupId: String, app: AppEntry, sections: List<MainSection>?) {
        if (sections != null) {
            groupStore.addMember(groupId, app.key, sections)
        } else {
            // The last section that shows: one below it may only have apps that are on round buttons.
            val last = this.sections.value.group(groupId)?.sections?.lastOrNull()
            groupStore.addMember(groupId, app.key, nextTo = last?.apps?.firstOrNull()?.key)
        }
        unhide(app)
    }

    /** A hidden app dragged to a folder or a round button is no longer hidden. */
    private fun unhide(app: AppEntry) {
        if (app.key in hiddenStore.hidden.value) hiddenStore.setHidden(app.key, false)
    }

    override fun placeInSlot(app: AppEntry, slot: Int) {
        // A hidden app dragged onto a button is unhidden, so it goes to the main list when it
        // leaves the button again.
        unhide(app)
        // It keeps its folder, which isn't shown with only one app left in it.
        val folder = sections.value.groups.flatMap { listOf(it) + it.nested }.firstOrNull { app in it.apps }
        val left = folder?.takeIf { it.nested.isEmpty() }?.let { it.apps - app }?.singleOrNull()
        if (left != null) {
            val parent = sections.value.parentOf(folder.group.id)
            if (parent != null) groupStore.giveOwnSection(parent.group.id, left.key) else giveOwnSection(left.key)
        }
        slotsStore.save(currentSlots().withAppInSlot(app.key, slot))
    }

    /** Puts the app left of a folder in a section of its own in the main list. */
    private fun giveOwnSection(key: String) =
        dividerStore.save(dividerStore.layout.value.withOwnSection(key, UUID.randomUUID().toString()))

    override fun removeFromSlots(app: AppEntry) = slotsStore.save(currentSlots() - app.key)

    /** The slots as shown: without apps that are no longer installed. */
    private fun currentSlots(): List<String> = sections.value.buttons.map { it.key }

    override fun setHidden(app: AppEntry, hidden: Boolean) {
        hiddenStore.setHidden(app.key, hidden)
        // A hidden app leaves its group; unhidden, it comes back in the main list.
        if (hidden) groupStore.removeMember(app.key)
    }

    override fun removeFromGroup(app: AppEntry) = groupStore.removeMember(app.key)

    override fun setAppListStyle(style: AppListStyle) = preferencesStore.setAppListStyle(style)

    override fun setStrongOverlay(strong: Boolean) = preferencesStore.setStrongOverlay(strong)

    override fun setSwipeDown(on: Boolean) = preferencesStore.setSwipeDown(on)

    override fun setLastFolderSwipe(on: Boolean) = preferencesStore.setLastFolderSwipe(on)
    override fun setFolderSwipe(on: Boolean) = preferencesStore.setFolderSwipe(on)

    override fun setQuickActions(on: Boolean) = preferencesStore.setQuickActions(on)
    override fun setSearch(on: Boolean) = preferencesStore.setSearch(on)


    override suspend fun quickActions(app: AppEntry) = repository.quickActions(app, colored = coloredIcons.value)

    override fun setHighContrastText(on: Boolean) = preferencesStore.setHighContrastText(on)

    override fun setLocked(on: Boolean) = preferencesStore.setLocked(on)

    override fun setHideStatusBar(hide: Boolean) = preferencesStore.setHideStatusBar(hide)

    override fun finishEntrance() = welcomeStore.save(WelcomeStep.Message)

    override fun finishTask(task: TutorialTask) = welcomeStore.finish(task)

    override fun dismissWelcome() = welcomeStore.save(WelcomeStep.Done)

    override fun declineMediaSetUp() = preferencesStore.declineMediaSetUp()

    override fun setNotificationDots(on: Boolean) {
        preferencesStore.setNotificationDots(on)
        NotificationDots.setOn(getApplication(), on)
    }

    override fun setNotificationsPerApp(on: Boolean) = preferencesStore.setNotificationsPerApp(on)

    override fun setIconShape(shape: IconShape) = preferencesStore.setIconShape(shape)

    override fun setFont(font: AppFont) = preferencesStore.setFont(font)

    override fun setGoogleSansLook(look: GoogleSansLook) = preferencesStore.setGoogleSansLook(look)

    private val settingWallpaper = Mutex()
    private var chosenWallpaper: Wallpaper? = null
    private val wallpaperStore = WallpaperStore(application.noBackupFilesDir.resolve("wallpaper"))

    private val _currentWallpaper = MutableStateFlow<Wallpaper?>(null)
    /** Which of Sonet's wallpapers the home screen has, if it's one of them. */
    val currentWallpaper: StateFlow<Wallpaper?> = _currentWallpaper.asStateFlow()

    /** It can be changed outside Sonet too, so it's checked each time the home screen shows. */
    fun checkWallpaper() {
        viewModelScope.launch { settingWallpaper.withLock { findCurrentWallpaper() } }
    }

    private suspend fun findCurrentWallpaper() {
        val current = withContext(Dispatchers.IO) {
            runCatching { wallpaperStore.withId(currentWallpaperId(getApplication())) }.getOrNull()
        }
        // Not if another was tapped meanwhile: that one shows as the current one already.
        if (chosenWallpaper == null) _currentWallpaper.value = current
    }

    override fun setWallpaper(wallpaper: Wallpaper) {
        chosenWallpaper = wallpaper
        // Right away: setting it takes a moment.
        _currentWallpaper.value = wallpaper
        viewModelScope.launch {
            // One at a time. If several were tapped meanwhile, only the last is set.
            settingWallpaper.withLock {
                if (chosenWallpaper != wallpaper) return@launch
                chosenWallpaper = null
                val application = getApplication<Application>()
                val set = withContext(Dispatchers.IO) {
                    val id = setWallpaper(application, wallpaper)
                    if (id != null) runCatching { wallpaperStore.save(wallpaper, id) }
                    id != null
                }
                findCurrentWallpaper()
                if (!set) Toast.makeText(application, R.string.could_not_set_wallpaper, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * A widget that has been bound (and set up, if it asked to be): it goes first in [slot],
     * e.g. the top of the list, or at [drop].
     */
    fun placeWidget(id: Int, slot: String, drop: WidgetDrop?) = placeWidget(PlacedWidget(id, slot), drop)

    private fun placeWidget(widget: PlacedWidget, drop: WidgetDrop?) {
        if (drop != null) {
            val slots = sections.value.let { widgetSlots(it.main, hasFolders = it.groups.isNotEmpty()) }
            val placed = withNewWidget(widgetStore.widgets.value, widget.id, drop, slots)
            return widgetStore.save(placed.map { if (it.id == widget.id) it.copy(own = widget.own, lines = widget.lines) else it })
        }
        // At the bottom it goes last, at the very end of the list; elsewhere first in its place.
        val all = widgetStore.widgets.value
        widgetStore.save(if (widget.slot == WidgetSlot.BOTTOM) all + widget else listOf(widget) + all)
    }

    /** A widget whose add was canceled, or that's being removed: the system can forget it. */
    fun discardWidget(id: Int) = widgetHost.host.deleteAppWidgetId(id)

    /**
     * Sonet's own needs nothing from the system. With a [drop], it goes there, as for [placeWidget].
     * Otherwise it goes to the very top.
     */
    fun placeOwnWidget(own: OwnWidget, drop: WidgetDrop?) = placeWidget(newOwnWidget(own, widgetStore.widgets.value), drop)

    override fun saveWidgets(widgets: List<PlacedWidget>) = widgetStore.save(widgets)

    override fun removeWidget(id: Int) {
        val all = widgetStore.widgets.value
        widgetStore.save(all.withoutWidget(id))
        if (all.none { it.id == id && it.isOwn }) discardWidget(id)
    }

    override fun renameGroup(groupId: String, name: String) = groupStore.rename(groupId, cleanFolderName(name))

    override fun saveFolderSections(groupId: String, sections: List<MainSection>) = groupStore.setSections(groupId, sections)

    override fun saveSections(main: List<MainSection>) = editSections {
        clear()
        main.forEach { section -> add(DraftSection(section.dividerId, section.apps.mapTo(ArrayList()) { it.key })) }
    }

    private class DraftSection(val id: String?, val keys: MutableList<String>)

    /**
     * Edits the sections as currently shown and saves the result. Saving from what's shown
     * keeps hidden apps in their section, but drops apps that have since moved into a folder
     * or been uninstalled; if they come back, they start in the default section (see
     * [SectionLayout]). Empty sections lose their divider.
     */
    private fun editSections(edit: MutableList<DraftSection>.() -> Unit) {
        val drafts = sections.value.main
            .map { section -> DraftSection(section.dividerId, section.apps.mapTo(ArrayList()) { it.key }) }
            .toMutableList()
        drafts.edit()
        // Hidden apps aren't shown, so keep them in whichever section they were in. Except one
        // just dragged into the list, about to be unhidden: it's only in its new section.
        val hidden = hiddenStore.hidden.value - drafts.flatMapTo(HashSet()) { it.keys }
        val layout = dividerStore.layout.value
        val hiddenIn = layout.dividers.associate { d -> d.id to d.members.filter { it in hidden } }
        val sections = drafts.filter { it.keys.isNotEmpty() }
        dividerStore.save(
            SectionLayout(
                // The first section has no divider, whatever it was before.
                top = sections.firstOrNull()?.keys.orEmpty() + layout.top.filter { it in hidden },
                dividers = sections.drop(1)
                    .map { Divider(it.id ?: UUID.randomUUID().toString(), it.keys + hiddenIn[it.id].orEmpty()) },
                defaultDividerId = layout.defaultDividerId,
                newAppsDividerId = layout.newAppsDividerId,
            )
        )
    }
}
