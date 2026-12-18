package com.lateralnord.sonetlauncher

import android.app.Activity
import android.content.pm.LauncherApps
import android.os.Bundle
import android.util.Log
import android.widget.Toast

/**
 * Takes a shortcut that another app asks to pin to the home screen, as Chrome or Contacts do with
 * "Add to home screen". It's added without asking again, as the app has asked already, and then
 * shows up like a newly installed app (see [com.lateralnord.sonetlauncher.data.AppEntry.shortcutId]).
 * Android sends the request only to the default home app.
 */
class PinShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val request = getSystemService(LauncherApps::class.java).getPinItemRequest(intent)
        val added = request != null &&
            request.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT &&
            request.isValid &&
            runCatching { request.accept() }.onFailure { Log.w(TAG, "Could not pin a shortcut", it) }.getOrDefault(false)
        if (added) Toast.makeText(this, R.string.shortcut_added, Toast.LENGTH_SHORT).show()
        finish()
    }

    private companion object {
        const val TAG = "PinShortcutActivity"
    }
}
