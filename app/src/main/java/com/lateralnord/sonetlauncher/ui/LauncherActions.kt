package com.lateralnord.sonetlauncher.ui

import com.lateralnord.sonetlauncher.data.TutorialTask
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppListStyle
import com.lateralnord.sonetlauncher.data.AppFont
import com.lateralnord.sonetlauncher.data.IconShape
import com.lateralnord.sonetlauncher.data.GoogleSansLook
import com.lateralnord.sonetlauncher.data.MainSection
import com.lateralnord.sonetlauncher.data.PlacedWidget
import com.lateralnord.sonetlauncher.data.QuickAction
import com.lateralnord.sonetlauncher.data.Wallpaper

/** Everything the home screen can change. Implemented by the ViewModel. */
interface LauncherActions {
    /** Returns the new group's id. It's inside the group [parent], if there is one. */
    fun createGroup(name: String, apps: List<AppEntry>, parent: String? = null): String
    /** Into another group, [parent], or to the main level. */
    fun moveGroup(groupId: String, parent: String?)
    /** To the folder's last section, or to its place in [sections], the folder's sections with it. */
    fun addToGroup(groupId: String, app: AppEntry, sections: List<MainSection>? = null)
    fun removeFromGroup(app: AppEntry)
    /**
     * Sorts all apps into new folders, in place of the ones there are. Returns whether on-device AI sorted them, or null if
     * they're being organized already.
     */
    suspend fun organizeApps(): Boolean?
    /** Puts folders and sections back as they were before that. */
    fun undoOrganizing()
    fun renameGroup(groupId: String, name: String)
    fun setHidden(app: AppEntry, hidden: Boolean)
    /** Saves the main list's sections as given, e.g. after dragging an app. */
    fun saveSections(main: List<MainSection>)
    /** The same for the sections of a folder. */
    fun saveFolderSections(groupId: String, sections: List<MainSection>)
    fun setAppListStyle(style: AppListStyle)
    fun setStrongOverlay(strong: Boolean)
    fun setSwipeDown(on: Boolean)
    fun setLastFolderSwipe(on: Boolean)
    fun setFolderSwipe(on: Boolean)
    fun setQuickActions(on: Boolean)
    fun setSearch(on: Boolean)
    /** What [app] offers to do, the most important first: often nothing. */
    suspend fun quickActions(app: AppEntry): List<QuickAction>
    fun setHighContrastText(on: Boolean)
    fun setLocked(on: Boolean)
    fun setHideStatusBar(hide: Boolean)
    fun setIconShape(shape: IconShape)
    fun setFont(font: AppFont)
    fun setGoogleSansLook(look: GoogleSansLook)
    /** For both the home and the lock screen. */
    fun setWallpaper(wallpaper: Wallpaper)
    /** Notifications on or off; on does nothing until the user gives notification access. */
    fun setNotificationDots(on: Boolean)
    fun declineMediaSetUp()

    /** Dots on the apps that have notifications, which only show while notifications are on. */
    fun setNotificationsPerApp(on: Boolean)
    /** Puts [app] on the round button in [slot] (0 is the bottom); see withAppInSlot. */
    fun placeInSlot(app: AppEntry, slot: Int)
    /** Takes [app] off its round button, back to where it was in the list. */
    fun removeFromSlots(app: AppEntry)
    /** The new user's entrance has played; next is the tutorial. */
    fun finishEntrance()
    /** The user did [task] of the tutorial. Only the first time counts. */
    fun finishTask(task: TutorialTask)
    /** The tutorial is over, whether or not all of it was done. */
    fun dismissWelcome()
    /** Saves the widgets as given, e.g. after one moved. */
    fun saveWidgets(widgets: List<PlacedWidget>)
    fun removeWidget(id: Int)
    /** Takes a pinned shortcut off the home screen for good (see [AppEntry.shortcutId]). */
    fun deleteShortcut(app: AppEntry)
}
