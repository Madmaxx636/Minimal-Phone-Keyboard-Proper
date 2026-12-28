package io.github.rickybrent.minimal_symlayer_keyboard

import android.content.Context
import androidx.preference.PreferenceFragmentCompat

/**
 * This version never goes online and does not update itself, so none of these do anything. The
 * auto-updating version has its own copy that does.
 */
@Suppress("UNUSED_PARAMETER")
object Updates {
	fun onKeyboardCreated(context: Context) = Unit
	fun onKeyboardDestroyed(context: Context) = Unit
	fun onStartInput(context: Context) = Unit
	fun addSettings(fragment: PreferenceFragmentCompat) = Unit
	fun onSettingsResumed(fragment: PreferenceFragmentCompat) = Unit
	fun onSettingsPaused(fragment: PreferenceFragmentCompat) = Unit
}
