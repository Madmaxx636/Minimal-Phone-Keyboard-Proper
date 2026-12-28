package io.github.rickybrent.minimal_symlayer_keyboard

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.UserManager
import android.provider.Settings
import android.text.format.DateUtils
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import java.lang.ref.WeakReference
import kotlin.concurrent.thread

/**
 * What the auto-updating version adds to the keyboard. The other version has its own [Updates] that does
 * nothing, and no permission to go online.
 */
object Updates {
	const val ENABLED_KEY = "pref_auto_update"

	private const val CHANNEL = "updates"
	private const val NOTIFICATION_ID = 1

	private var screenOff: BroadcastReceiver? = null
	private var scheduled = false
	private var settings = WeakReference<PreferenceFragmentCompat>(null)

	private fun preferences(context: Context) = context.createDeviceProtectedStorageContext()
		.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)

	fun isEnabled(context: Context) = preferences(context).getBoolean(ENABLED_KEY, true)

	private fun isUnlocked(context: Context) = context.getSystemService(UserManager::class.java)?.isUserUnlocked == true

	fun onKeyboardCreated(context: Context) {
		val receiver = object : BroadcastReceiver() {
			override fun onReceive(received: Context, intent: Intent) {
				if (!isUnlocked(context) || !isEnabled(context)) return
				val app = context.applicationContext
				thread { Updater(app).install(userAsked = false) }
			}
		}
		context.registerReceiver(receiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
		screenOff = receiver
	}

	fun onKeyboardDestroyed(context: Context) {
		screenOff?.let { context.unregisterReceiver(it) }
		screenOff = null
	}

	/** The daily check is set up from here, as the keyboard can start before the phone has been unlocked. */
	fun onStartInput(context: Context) {
		if (!scheduled && isUnlocked(context)) scheduled = UpdateJobService.schedule(context)
	}

	/** Add the Updates group to the settings screen. */
	fun addSettings(fragment: PreferenceFragmentCompat) {
		fragment.addPreferencesFromResource(R.xml.preferences_updates)
		fragment.findPreference<Preference>("update_allow")?.setOnPreferenceClickListener {
			val app = fragment.requireContext().packageName
			fragment.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:$app".toUri()))
			true
		}
		fragment.findPreference<Preference>("update_check")?.setOnPreferenceClickListener {
			checkNow(fragment)
			true
		}
		refresh(fragment)
	}

	fun onSettingsResumed(fragment: PreferenceFragmentCompat) {
		settings = WeakReference(fragment)
		refresh(fragment)
		askForNotifications(fragment)
		if (isUnlocked(fragment.requireContext())) UpdateJobService.schedule(fragment.requireContext())
	}

	fun onSettingsPaused(fragment: PreferenceFragmentCompat) {
		if (settings.get() === fragment) settings.clear()
	}

	/** Something about the update changed, so what the settings screen says may be out of date. */
	fun changed() {
		Handler(Looper.getMainLooper()).post { settings.get()?.let { refresh(it) } }
	}

	private fun refresh(fragment: PreferenceFragmentCompat) {
		val context = fragment.context ?: return
		fragment.findPreference<Preference>("update_allow")?.summary =
			if (context.packageManager.canRequestPackageInstalls()) {
				"Allowed: new versions can install themselves."
			} else {
				"Needed once, so that new versions can install themselves. Tap, then turn on \"Allow from this source\"."
			}
		val check = fragment.findPreference<Preference>("update_check") ?: return
		if (!isUnlocked(context)) return
		val updater = Updater(context)
		val waiting = updater.waiting()
		val installError = updater.installError()
		val checkError = updater.checkError()
		val checked = updater.lastChecked()
		check.summary = when {
			waiting != null && installError != null -> "Version $waiting could not be installed: $installError. Tap to try again."
			waiting != null -> "Version $waiting is ready. Tap to install it."
			checkError != null -> "Could not check: $checkError. Tap to try again."
			checked == 0L -> "Version ${updater.installedVersion()}. Not checked yet."
			else -> "Version ${updater.installedVersion()} is the newest. Checked ${ago(checked)}."
		}
	}

	private fun ago(time: Long): String {
		val now = System.currentTimeMillis()
		if (now - time < DateUtils.MINUTE_IN_MILLIS) return "just now"
		return DateUtils.getRelativeTimeSpanString(time, now, DateUtils.MINUTE_IN_MILLIS).toString()
			.replaceFirstChar { it.lowercase() }
	}

	private fun checkNow(fragment: PreferenceFragmentCompat) {
		val app = fragment.requireContext().applicationContext
		if (!isUnlocked(app)) return
		fragment.findPreference<Preference>("update_check")?.summary = "Checking..."
		thread {
			val updater = Updater(app)
			if (updater.check() is Updater.Result.Ready) updater.install(userAsked = true)
			changed()
		}
	}

	/** Ask once to notify, for when an update is waiting for something only the user can give. */
	private fun askForNotifications(fragment: PreferenceFragmentCompat) {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
		val activity = fragment.activity ?: return
		if (activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
		val preferences = preferences(activity)
		if (preferences.getBoolean("asked_notifications", false)) return
		preferences.edit { putBoolean("asked_notifications", true) }
		activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
	}

	/** Android wants the user to confirm the update: show that now if the settings are open, or say so. */
	fun confirm(context: Context, confirmation: Intent) {
		confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
		val fragment = settings.get()
		if (fragment?.activity != null) {
			fragment.startActivity(confirmation)
		} else {
			notify(context, "Keyboard update ready", "Tap to install it", confirmation)
		}
	}

	fun notify(context: Context, title: String, text: String, open: Intent) {
		val notifications = context.getSystemService(NotificationManager::class.java) ?: return
		notifications.createNotificationChannel(
			NotificationChannel(CHANNEL, "Updates", NotificationManager.IMPORTANCE_DEFAULT),
		)
		val tap = PendingIntent.getActivity(
			context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
		)
		notifications.notify(
			NOTIFICATION_ID,
			Notification.Builder(context, CHANNEL)
				.setSmallIcon(R.drawable.ic_update)
				.setContentTitle(title)
				.setContentText(text)
				.setContentIntent(tap)
				.setAutoCancel(true)
				.build(),
		)
	}

	fun clearNotification(context: Context) {
		context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
	}
}
