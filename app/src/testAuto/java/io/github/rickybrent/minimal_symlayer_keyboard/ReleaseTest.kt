package io.github.rickybrent.minimal_symlayer_keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseTest {
	private val release = Release(
		tag = "v0.96",
		versionCode = 26,
		versionName = "0.96",
		file = "Minimal-Keyboard-Proper-AutoUpdate.apk",
		sha256 = "a".repeat(64),
	)

	@Test
	fun downloadsFromItsOwnRelease() {
		assertEquals(
			"https://example.com/releases/download/v0.96/Minimal-Keyboard-Proper-AutoUpdate.apk",
			release.url("https://example.com/releases"),
		)
		assertEquals(
			"https://example.com/releases/latest/download/update.json",
			Release.updateFileUrl("https://example.com/releases"),
		)
	}

	@Test
	fun onlyAHigherVersionIsAnUpdate() {
		assertTrue(release.isNewerThan(25))
		assertFalse(release.isNewerThan(26))
		assertFalse(release.isNewerThan(27))
	}

	@Test
	fun eachLanguageSetStaysItself() {
		assertEquals("standard", Release.channelFor("0.96"))
		assertEquals("all", Release.channelFor("0.96-all"))
	}

	@Test
	fun acceptsAnOrdinaryRelease() {
		assertTrue(release.isValid)
	}

	@Test
	fun refusesNamesThatLeadElsewhere() {
		for (name in listOf("", "../x.apk", "a/b.apk", "https://example.com/x.apk", ".hidden.apk", "x.apk?y=1", "x.sh")) {
			assertFalse(name, release.copy(file = name).isValid)
		}
		for (tag in listOf("", "..", "v1/../../other", "v1#")) {
			assertFalse(tag, release.copy(tag = tag).isValid)
		}
	}

	@Test
	fun refusesAChecksumThatIsNotOne() {
		assertFalse(release.copy(sha256 = "").isValid)
		assertFalse(release.copy(sha256 = "a".repeat(63)).isValid)
		assertFalse(release.copy(sha256 = "g".repeat(64)).isValid)
	}

	@Test
	fun refusesAVersionThatIsNotOne() {
		assertFalse(release.copy(versionCode = 0).isValid)
		assertFalse(release.copy(versionName = " ").isValid)
	}
}
