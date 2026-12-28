package io.github.rickybrent.minimal_symlayer_keyboard

import org.json.JSONObject

/** The newest version of one language set, as the update file of the latest release describes it. */
data class Release(
	val tag: String,
	val versionCode: Long,
	val versionName: String,
	val file: String,
	val sha256: String,
) {
	/** Only names that can't lead anywhere but the release they belong to, and a real checksum. */
	val isValid: Boolean
		get() = versionCode > 0 && versionName.isNotBlank() && SAFE_NAME.matches(tag) &&
			SAFE_NAME.matches(file) && file.endsWith(".apk") && SHA256.matches(sha256)

	fun url(releases: String) = "$releases/download/$tag/$file"

	fun isNewerThan(installedVersionCode: Long) = versionCode > installedVersionCode

	companion object {
		private val SAFE_NAME = Regex("[A-Za-z0-9][A-Za-z0-9._-]*")
		private val SHA256 = Regex("[0-9a-f]{64}")

		/** The entry of the update file that belongs to the installed version: each language set has its own. */
		fun channelFor(versionName: String) = if (versionName.endsWith("-all")) "all" else "standard"

		fun updateFileUrl(releases: String) = "$releases/latest/download/update.json"

		fun parse(json: String, channel: String): Release {
			val root = JSONObject(json)
			val entry = root.getJSONObject(channel)
			val release = Release(
				tag = root.getString("tag"),
				versionCode = entry.getLong("versionCode"),
				versionName = entry.getString("versionName"),
				file = entry.getString("file"),
				sha256 = entry.getString("sha256").lowercase(),
			)
			require(release.isValid) { "The update file is not valid" }
			return release
		}
	}
}
