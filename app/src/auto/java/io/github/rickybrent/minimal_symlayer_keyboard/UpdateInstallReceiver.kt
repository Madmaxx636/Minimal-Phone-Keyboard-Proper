package io.github.rickybrent.minimal_symlayer_keyboard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller

/** Hears from Android how an install went. */
class UpdateInstallReceiver : BroadcastReceiver() {
	override fun onReceive(context: Context, intent: Intent) {
		when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
			PackageInstaller.STATUS_PENDING_USER_ACTION -> {
				@Suppress("DEPRECATION")
				val confirmation = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
				Updates.confirm(context, confirmation)
			}
			PackageInstaller.STATUS_SUCCESS -> Updater(context).discard()
			// Someone said no. The downloaded version stays, to be installed from the settings.
			PackageInstaller.STATUS_FAILURE_ABORTED -> Unit
			else -> Updater(context).installFailed(intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
		}
		Updates.changed()
	}
}
