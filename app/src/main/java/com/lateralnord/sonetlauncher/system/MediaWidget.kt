package com.lateralnord.sonetlauncher.system

import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context

/**
 * Lists Sonet's media controls among the widgets, and says how large they may be. Sonet draws them by itself: see
 * [com.lateralnord.sonetlauncher.ui.MediaControls]. Other home screens are told not to list them.
 */
class MediaWidget : AppWidgetProvider() {
    companion object {
        fun component(context: Context) = ComponentName(context, MediaWidget::class.java)
    }
}
