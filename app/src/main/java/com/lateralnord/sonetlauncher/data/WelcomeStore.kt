package com.lateralnord.sonetlauncher.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** How far a new user has got with the welcome. Saved by name. */
enum class WelcomeStep {
    /** Sonet has only just been installed: the home screen's entrance hasn't played to its end. */
    Entrance,
    /** The tutorial isn't over. It was only a message before there was one, hence the name. */
    Message,
    /** Seen it all, or not a new user. */
    Done,
}

/**
 * What a new user has tried in the tutorial, of what can't be asked from Android. Saved by name.
 */
enum class TutorialTask {
    /** Picked up an app, whatever came of it, or locked the home screen, where they can't be. */
    Drag,
    /** Opened the launcher preferences. */
    Customize,
}

/**
 * Remembers the [WelcomeStep], and the [TutorialTask]s done. [newUser] (Sonet has never run before) only counts the first time:
 * anyone who used Sonet before there was a welcome starts at [WelcomeStep.Done].
 */
class WelcomeStore(context: Context, newUser: Boolean) {
    private val prefs = context.getSharedPreferences("welcome", Context.MODE_PRIVATE)

    private val _step = MutableStateFlow(
        prefs.getString(KEY, null)?.let { saved -> WelcomeStep.entries.firstOrNull { it.name == saved } ?: WelcomeStep.Done }
            ?: (if (newUser) WelcomeStep.Entrance else WelcomeStep.Done).also(::write)
    )
    val step: StateFlow<WelcomeStep> = _step.asStateFlow()

    private val _tasksDone = MutableStateFlow(
        prefs.getStringSet(TASKS_KEY, null).orEmpty().mapNotNull { saved -> TutorialTask.entries.firstOrNull { it.name == saved } }.toSet()
    )
    val tasksDone: StateFlow<Set<TutorialTask>> = _tasksDone.asStateFlow()

    fun finish(task: TutorialTask) {
        if (task in _tasksDone.value) return
        _tasksDone.value += task
        prefs.edit { putStringSet(TASKS_KEY, _tasksDone.value.map { it.name }.toSet()) }
    }

    fun save(step: WelcomeStep) {
        write(step)
        _step.value = step
    }

    private fun write(step: WelcomeStep) = prefs.edit { putString(KEY, step.name) }

    private companion object {
        const val KEY = "step"
        const val TASKS_KEY = "tasks_done"
    }
}
