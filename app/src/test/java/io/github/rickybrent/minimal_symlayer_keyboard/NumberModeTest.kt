package io.github.rickybrent.minimal_symlayer_keyboard

import android.text.InputType
import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NumberModeTest {
	private val letters = (KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z).toList()

	private fun typed(mode: NumberMode, keyCodes: List<Int>) = keyCodes.mapNotNull { mode.characterFor(it) }.joinToString("")

	private val numberKeys = listOf(
		KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_R,
		KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_F,
		KeyEvent.KEYCODE_Z, KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_C
	)

	@Test
	fun theNumberKeysTypeTheDigitsInEveryMode() {
		for (mode in NumberMode.values()) assertEquals(mode.name, "123456789", typed(mode, numberKeys))
	}

	@Test
	fun noLetterIsEverTyped() {
		for (mode in NumberMode.values()) {
			assertTrue(mode.name, typed(mode, letters).none { it.isLetter() })
		}
	}

	@Test
	fun aNumberFieldTakesOnlyDigitsAndTheSignsOfANumber() {
		assertEquals(setOf('-', '+', ','), letters.mapNotNull { NumberMode.NUMBER.characterFor(it) }.filterNot { it.isDigit() }.toSet())
		assertNull(NumberMode.NUMBER.characterFor(KeyEvent.KEYCODE_SPACE))
	}

	@Test
	fun aPhoneFieldHasTheDialSignsAndASpace() {
		val signs = letters.mapNotNull { NumberMode.PHONE.characterFor(it) }.filterNot { it.isDigit() }.toSet()
		assertEquals(setOf('+', '*', '#', '-', ',', ';'), signs)
		assertEquals(' ', NumberMode.PHONE.characterFor(KeyEvent.KEYCODE_SPACE))
	}

	@Test
	fun aCalculatorHasItsOperators() {
		val signs = letters.mapNotNull { NumberMode.CALCULATOR.characterFor(it) }.filterNot { it.isDigit() }.toSet()
		assertEquals(setOf('+', '-', '*', '/', '=', '%', ','), signs)
		assertEquals('/', NumberMode.CALCULATOR.characterFor(KeyEvent.KEYCODE_N))
		assertNull(NumberMode.CALCULATOR.characterFor(KeyEvent.KEYCODE_SPACE))
	}

	@Test
	fun aDateFieldHasItsSeparators() {
		val signs = letters.mapNotNull { NumberMode.DATE_TIME.characterFor(it) }.filterNot { it.isDigit() }.toSet()
		assertEquals(setOf(':', '-', '/', ','), signs)
		assertEquals(' ', NumberMode.DATE_TIME.characterFor(KeyEvent.KEYCODE_SPACE))
	}

	@Test
	fun onlyLettersAndSpaceAreDecidedSoOtherKeysWork() {
		val mode = NumberMode.NUMBER
		for (keyCode in letters + KeyEvent.KEYCODE_SPACE) assertTrue(mode.decides(keyCode))
		for (keyCode in listOf(
			KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_ALT_LEFT,
			KeyEvent.KEYCODE_SYM, KeyEvent.KEYCODE_PERIOD, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_7
		)) assertFalse(mode.decides(keyCode))
	}

	@Test
	fun theFieldSaysWhichKind() {
		val app = "com.example.shop"
		assertEquals(NumberMode.NUMBER, NumberMode.forEditor(InputType.TYPE_CLASS_NUMBER, app))
		assertEquals(NumberMode.NUMBER, NumberMode.forEditor(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD, app))
		assertEquals(NumberMode.NUMBER, NumberMode.forEditor(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL, app))
		assertEquals(NumberMode.PHONE, NumberMode.forEditor(InputType.TYPE_CLASS_PHONE, app))
		assertEquals(NumberMode.DATE_TIME, NumberMode.forEditor(InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_DATE, app))
	}

	@Test
	fun textFieldsAndOtherScreensAreNotTouched() {
		val app = "com.example.shop"
		assertNull(NumberMode.forEditor(InputType.TYPE_CLASS_TEXT, app))
		assertNull(NumberMode.forEditor(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD, app))
		assertNull(NumberMode.forEditor(InputType.TYPE_NULL, app))
		assertNull(NumberMode.forEditor(InputType.TYPE_NULL, null))
		// The lock screen and the launcher are never treated as calculators.
		assertNull(NumberMode.forEditor(InputType.TYPE_NULL, "com.android.systemui"))
	}

	@Test
	fun aCalculatorWithNoFieldTypesNumbers() {
		for (name in listOf(
			"com.google.android.calculator", "com.android.calculator2", "com.sec.android.app.popupcalculator",
			"com.simplemobiletools.calculator", "org.fossify.math", "com.miui.calculator", "mobi.calc"
		)) {
			assertEquals(name, NumberMode.CALCULATOR, NumberMode.forEditor(InputType.TYPE_NULL, name))
		}
	}

	@Test
	fun aCalculatorsFieldForNumbersIsStillACalculator() {
		assertEquals(NumberMode.CALCULATOR, NumberMode.forEditor(InputType.TYPE_CLASS_NUMBER, "com.android.calculator2"))
		assertNull(NumberMode.forEditor(InputType.TYPE_CLASS_TEXT, "com.android.calculator2"))
	}

	@Test
	fun namesThatOnlyContainCalcAreNotCalculators() {
		for (name in listOf("com.example.calculus", "com.example.calcium", "com.example.notes", "com.android.chrome")) {
			assertFalse(name, NumberMode.isCalculator(name))
		}
	}
}
