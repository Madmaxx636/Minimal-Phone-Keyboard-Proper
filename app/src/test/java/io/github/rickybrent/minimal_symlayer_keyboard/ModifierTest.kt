package io.github.rickybrent.minimal_symlayer_keyboard

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModifierTest {
	// The defaults: 300 ms between the taps of a double press, and a tap is shorter than 350 ms.
	private val shift = Modifier()
	private var now = 10_000L

	/** Press and release, the key down for [length] ms, after waiting [gap] ms since the last release. */
	private fun tap(modifier: Modifier = shift, gap: Long = 1_000, length: Long = 100, turnsOffAutoCapital: Boolean = false) {
		now += gap
		modifier.onKeyDown(now, turnsOffAutoCapital)
		now += length
		modifier.onKeyUp(now)
	}

	/** A letter typed: it uses up a waiting tap and breaks off a double press. */
	private fun letter(modifier: Modifier = shift) {
		modifier.interrupt()
		modifier.nextDidConsume()
	}

	@Test
	fun aTapAppliesToTheNextKeyOnly() {
		tap()
		assertTrue(shift.get())
		assertFalse(shift.isLocked())
		letter()
		assertFalse(shift.get())
	}

	@Test
	fun aDoublePressLocks() {
		tap()
		tap(gap = 150)
		assertTrue(shift.isLocked())
		letter()
		letter()
		assertTrue(shift.get())
	}

	@Test
	fun theGapCountsFromLettingGoNotFromPressing() {
		// Down to down is 400 ms here, but only 250 ms passed between letting go and pressing again.
		tap(length = 150)
		tap(gap = 250, length = 150)
		assertTrue(shift.isLocked())
	}

	@Test
	fun aSlowSecondPressTurnsTheTapOffAndLocksNothing() {
		tap()
		tap(gap = 300)
		assertFalse(shift.isLocked())
		assertFalse(shift.get())
	}

	@Test
	fun theThresholdCanBeChanged() {
		shift.lockThreshold = 100
		tap()
		tap(gap = 150)
		assertFalse(shift.isLocked())
		shift.reset()
		tap()
		tap(gap = 90)
		assertTrue(shift.isLocked())
	}

	@Test
	fun onePressUnlocks() {
		tap()
		tap(gap = 150)
		tap()
		assertFalse(shift.isLocked())
		assertFalse(shift.get())
	}

	@Test
	fun theUnlockingPressDoesNotStartANewDoublePress() {
		tap()
		tap(gap = 150)
		tap()
		tap(gap = 100)
		// Not locked again: the second press only applies to the next key.
		assertFalse(shift.isLocked())
		assertTrue(shift.get())
	}

	@Test
	fun aThirdQuickPressUnlocks() {
		tap()
		tap(gap = 100)
		tap(gap = 100)
		assertFalse(shift.isLocked())
		assertFalse(shift.get())
	}

	@Test
	fun anotherKeyInBetweenStopsADoublePress() {
		tap()
		letter()
		tap(gap = 50)
		assertFalse(shift.isLocked())
		assertTrue("the second tap still applies to the next key", shift.get())
	}

	@Test
	fun holdingShiftToTypeIsNotTheFirstHalfOfADoublePress() {
		now += 1_000
		shift.onKeyDown(now)
		letter()
		now += 100
		shift.onKeyUp(now)
		assertFalse(shift.get())
		tap(gap = 50)
		assertFalse(shift.isLocked())
	}

	@Test
	fun aLongPressIsNotATap() {
		tap(length = 400)
		assertFalse(shift.get())
		tap(gap = 50)
		assertFalse(shift.isLocked())
	}

	@Test
	fun theKeyIsOnWhileItIsHeld() {
		now += 1_000
		shift.onKeyDown(now)
		assertTrue(shift.get())
		assertTrue(shift.isHeld())
		now += 800
		shift.onKeyUp(now)
		assertFalse(shift.get())
	}

	@Test
	fun theShiftThatTurnsOffAnAutomaticCapitalDoesNotArmTheNextKey() {
		tap(turnsOffAutoCapital = true)
		assertFalse(shift.get())
	}

	@Test
	fun aDoublePressLocksAtTheStartOfASentenceToo() {
		tap(turnsOffAutoCapital = true)
		tap(gap = 150)
		assertTrue(shift.isLocked())
	}

	@Test
	fun aPressUnlocksEvenWhenAnAutomaticCapitalIsWaiting() {
		tap()
		tap(gap = 150)
		tap(turnsOffAutoCapital = true)
		assertFalse(shift.isLocked())
		assertFalse(shift.get())
	}

	@Test
	fun aReleaseWithoutAPressDoesNothing() {
		shift.onKeyUp(now)
		assertFalse(shift.get())
	}

	@Test
	fun theShiftOnTheScreenTapsTheSameWay() {
		shift.tap(now)
		assertTrue(shift.get())
		assertFalse(shift.isHeld())
	}
}

class SimpleModifierTest {
	private val sym = SimpleModifier()

	@Test
	fun aTapStaysOnAndAHoldDoesNot() {
		sym.onKeyDown(1_000)
		sym.onKeyUp(1_100)
		assertTrue(sym.isLocked())
		sym.reset()
		sym.onKeyDown(2_000)
		sym.onKeyUp(2_500)
		assertFalse(sym.get())
	}

	@Test
	fun anotherTapSwitchesItOff() {
		sym.onKeyDown(1_000)
		sym.onKeyUp(1_100)
		sym.onKeyDown(1_200)
		sym.onKeyUp(1_300)
		assertFalse(sym.get())
	}
}

class TripleModifierTest {
	private val key = TripleModifier().also {
		it.shortPressKeyCode = 1
		it.longPressKeyCode = 2
		it.modKeyCode = 3
	}

	@Test
	fun aTapIsTheShortPressKeyAndALongPressTheOther() {
		key.onKeyDown()
		assertTrue(key.get())
		assertTrue(key.getKey() == 1)
		key.activateLongPress()
		assertTrue(key.getKey() == 2)
		key.reset()
		assertFalse(key.get())
		assertTrue(key.getKey() == 1)
	}

	@Test
	fun theModKeyIsOnlyGivenOnceAnotherKeyUsesIt() {
		key.onKeyDown()
		assertTrue(key.getModKey() == 0)
		key.activateModKey()
		assertTrue(key.getModKey() == 3)
	}

	@Test
	fun withoutAModKeyThereIsNone() {
		key.modKeyCode = 0
		key.onKeyDown()
		key.activateModKey()
		assertTrue(key.getModKey() == 0)
	}

	@Test
	fun aPressForgetsThatTheLastReleaseWasToBeSkipped() {
		key.activateSkipKeyUp()
		assertTrue(key.skipKeyUp())
		key.onKeyDown()
		assertFalse(key.skipKeyUp())
	}
}
