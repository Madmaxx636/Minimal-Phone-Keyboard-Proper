package io.github.rickybrent.minimal_symlayer_keyboard

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.SigningInfo
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.content.edit
import androidx.core.net.toUri
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Looks for a newer version on GitHub, downloads and checks it, and hands it to Android to install.
 * These calls block, so they are made off the main thread, and only once the phone has been unlocked.
 */
class Updater(context: Context) {
	private val app = context.applicationContext
	private val state = app.createDeviceProtectedStorageContext().getSharedPreferences("updates", Context.MODE_PRIVATE)
	private val apk get() = File(app.cacheDir, "update.apk")

	sealed class Result {
		object UpToDate : Result()
		data class Ready(val versionName: String) : Result()
		data class Failed(val reason: String) : Result()
	}

	private fun installed() = app.packageManager.getPackageInfo(app.packageName, 0)

	/** The version that has been downloaded and is waiting to be installed, if there is one. */
	fun waiting(): String? {
		val code = state.getLong(VERSION_CODE, 0)
		if (code == 0L) return null
		if (code <= installed().longVersionCode || !apk.exists()) {
			discard()
			return null
		}
		return state.getString(VERSION_NAME, null)
	}

	fun installedVersion(): String = installed().versionName ?: "?"

	fun lastChecked() = state.getLong(LAST_CHECK, 0)

	/** Why the last check for a newer version failed, if it did. */
	fun checkError(): String? = state.getString(CHECK_ERROR, null)

	/** Why the downloaded version was not installed, if Android was asked to and did not. */
	fun installError(): String? = state.getString(INSTALL_ERROR, null)

	/** Ask what the newest version is, and download it if it is newer than this one. */
	fun check(): Result = synchronized(LOCK) {
		val result = try {
			val current = installed()
			val release = Release.parse(
				readText(Release.updateFileUrl(BuildConfig.RELEASES_URL)),
				Release.channelFor(current.versionName ?: ""),
			)
			if (release.isNewerThan(current.longVersionCode)) {
				if (waiting() == null || state.getString(SHA256, null) != release.sha256) download(release)
				Result.Ready(release.versionName)
			} else {
				discard()
				Result.UpToDate
			}
		} catch (e: Exception) {
			Log.w(TAG, "Could not check for updates", e)
			Result.Failed(e.message ?: e.javaClass.simpleName)
		}
		state.edit {
			putLong(LAST_CHECK, System.currentTimeMillis())
			putString(CHECK_ERROR, (result as? Result.Failed)?.reason)
		}
		result
	}

	/**
	 * Hand the downloaded version to Android, which installs it without asking when it may.
	 *
	 * @param userAsked Whether someone tapped to update. Otherwise it waits until installing has been allowed and
	 * the screen is off, since an update restarts the keyboard, and does not try the same version more than once
	 * a day. After a tap, Android itself asks for whatever it still needs.
	 */
	fun install(userAsked: Boolean): Unit = synchronized(LOCK) {
		val version = waiting() ?: return
		val code = state.getLong(VERSION_CODE, 0)
		if (!userAsked && !app.packageManager.canRequestPackageInstalls()) {
			if (state.getLong(ASKED_PERMISSION, 0) != code) {
				state.edit { putLong(ASKED_PERMISSION, code) }
				Updates.notify(
					app, "Keyboard update ready", "Allow the keyboard to install version $version",
					Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${app.packageName}".toUri()),
				)
			}
			return
		}
		val now = System.currentTimeMillis()
		if (!userAsked) {
			if (app.getSystemService(PowerManager::class.java)?.isInteractive != false) return
			if (state.getLong(TRIED_CODE, 0) == code && now - state.getLong(TRIED_AT, 0) < RETRY_AFTER_MS) return
		}
		state.edit {
			putLong(TRIED_CODE, code)
			putLong(TRIED_AT, now)
			remove(INSTALL_ERROR)
		}
		try {
			commit()
		} catch (e: Exception) {
			Log.w(TAG, "Could not install the update", e)
			installFailed(e.message)
		}
	}

	fun installFailed(reason: String?) {
		state.edit { putString(INSTALL_ERROR, reason ?: "Android did not install it") }
	}

	/** Forget a download that is no longer needed. */
	fun discard() {
		apk.delete()
		if (state.contains(VERSION_CODE)) {
			state.edit {
				remove(VERSION_CODE)
				remove(VERSION_NAME)
				remove(SHA256)
				remove(INSTALL_ERROR)
			}
			Updates.clearNotification(app)
		}
	}

	private fun download(release: Release) {
		val part = File(app.cacheDir, PART_FILE)
		val digest = MessageDigest.getInstance("SHA-256")
		open(release.url(BuildConfig.RELEASES_URL)) { input ->
			part.outputStream().use { output ->
				val buffer = ByteArray(64 * 1024)
				var total = 0L
				while (true) {
					val count = input.read(buffer)
					if (count < 0) break
					total += count
					if (total > MAX_APK_BYTES) throw IOException("The download is too big")
					digest.update(buffer, 0, count)
					output.write(buffer, 0, count)
				}
			}
		}
		try {
			val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
			check(sha256 == release.sha256) { "The download does not match its checksum" }
			checkApk(part, release)
			check(part.renameTo(apk)) { "Could not save the download" }
		} finally {
			part.delete()
		}
		state.edit {
			putLong(VERSION_CODE, release.versionCode)
			putString(VERSION_NAME, release.versionName)
			putString(SHA256, release.sha256)
			remove(INSTALL_ERROR)
		}
	}

	/** Android checks the signature again when installing. Checking here as well says what is wrong. */
	private fun checkApk(file: File, release: Release) {
		val packages = app.packageManager
		val info = packages.getPackageArchiveInfo(file.path, PackageManager.GET_SIGNING_CERTIFICATES)
		checkNotNull(info) { "The download is not an app" }
		check(info.packageName == app.packageName) { "The download is a different app" }
		check(info.longVersionCode == release.versionCode) { "The download is a different version" }
		val mine = packages.getPackageInfo(app.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo
		val theirs = info.signingInfo
		if (mine != null && theirs != null) {
			check(signers(mine) == signers(theirs)) { "The download is signed by someone else" }
		}
	}

	private fun signers(info: SigningInfo) = info.apkContentsSigners.map { it.toCharsString() }.toSet()

	private fun commit() {
		val installer = app.packageManager.packageInstaller
		for (old in installer.mySessions) {
			if (old.appPackageName == app.packageName) runCatching { installer.abandonSession(old.sessionId) }
		}
		val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
		params.setAppPackageName(app.packageName)
		params.setSize(apk.length())
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
			params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
		}
		val id = installer.createSession(params)
		installer.openSession(id).use { session ->
			session.openWrite("update.apk", 0, apk.length()).use { output ->
				apk.inputStream().use { it.copyTo(output) }
				session.fsync(output)
			}
			// Android adds what happened to the intent, so it has to be mutable.
			val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
			val result = PendingIntent.getBroadcast(
				app, id, Intent(app, UpdateInstallReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or mutable,
			)
			session.commit(result.intentSender)
		}
	}

	private fun readText(url: String): String = open(url) { input ->
		val bytes = ByteArray(MAX_UPDATE_FILE_BYTES + 1)
		var length = 0
		while (length < bytes.size) {
			val count = input.read(bytes, length, bytes.size - length)
			if (count < 0) break
			length += count
		}
		if (length > MAX_UPDATE_FILE_BYTES) throw IOException("The update file is too big")
		String(bytes, 0, length, Charsets.UTF_8)
	}

	private fun <T> open(url: String, read: (InputStream) -> T): T {
		val connection = URL(url).openConnection() as HttpURLConnection
		try {
			connection.connectTimeout = 30_000
			connection.readTimeout = 60_000
			// Without this the request says which phone and Android version it comes from.
			connection.setRequestProperty("User-Agent", "MinimalKeyboardProper-Updater")
			if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${connection.responseCode}")
			return connection.inputStream.use(read)
		} finally {
			connection.disconnect()
		}
	}

	private companion object {
		const val TAG = "Updater"
		val LOCK = Any()

		const val VERSION_CODE = "versionCode"
		const val VERSION_NAME = "versionName"
		const val SHA256 = "sha256"
		const val LAST_CHECK = "lastCheck"
		const val CHECK_ERROR = "checkError"
		const val INSTALL_ERROR = "installError"
		const val TRIED_CODE = "triedCode"
		const val TRIED_AT = "triedAt"
		const val ASKED_PERMISSION = "askedPermissionFor"

		const val PART_FILE = "update.apk.part"
		const val MAX_UPDATE_FILE_BYTES = 16 * 1024
		const val MAX_APK_BYTES = 100L * 1024 * 1024
		const val RETRY_AFTER_MS = 24L * 60 * 60 * 1000
	}
}
