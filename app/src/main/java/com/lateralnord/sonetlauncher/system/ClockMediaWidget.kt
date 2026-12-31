package com.lateralnord.sonetlauncher.system

import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context

/**
 * Lists Sonet's clock with media controls among the widgets. It's [ClockWidget] with what Sonet draws below it by
 * itself: see [com.lateralnord.sonetlauncher.ui.MediaControls]. Other home screens are told not to list it.
 */
class ClockMediaWidget : AppWidgetProvider() {
    companion object {
        fun component(context: Context) = ComponentName(context, ClockMediaWidget::class.java)
    }
}
