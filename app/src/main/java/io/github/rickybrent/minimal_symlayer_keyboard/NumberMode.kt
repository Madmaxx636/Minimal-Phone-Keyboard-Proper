package io.github.rickybrent.minimal_symlayer_keyboard

import android.text.InputType
import android.view.KeyEvent

/**
 * Where only numbers make sense, in a field for numbers or in a calculator, the letter keys type the numbers and
 * signs on them (the ones that Alt gives) without Alt, and no letters.
 *
 * @param signs The signs that are typed here, besides the digits.
 */
enum class NumberMode(private val signs: String) {
	NUMBER("-+.,"),
	PHONE("+*#-.,; "),
	DATE_TIME(":-./, "),
	CALCULATOR("+-*/=%.,");

	/**
	 * @return true if what [keyCode] types is decided here: a letter key or the space bar. Every other key, such as
	 * Enter, Backspace, the modifiers and the period key, works as usual.
	 */
	fun decides(keyCode: Int): Boolean =
		keyCode in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z || keyCode == KeyEvent.KEYCODE_SPACE

	/** @return What [keyCode], a key that [decides] is true for, types here, or null if it types nothing. */
	fun characterFor(keyCode: Int): Char? {
		val character = when {
			keyCode == KeyEvent.KEYCODE_SPACE -> ' '
			// There is no slash on the Alt layer. N, which has the ?, gives it where it is used, as on a computer keyboard.
			keyCode == KeyEvent.KEYCODE_N && '/' in signs -> '/'
			else -> AltKeyMappings.getAltKeyChar(keyCode, false)
		}
		return character?.takeIf { it in '0'..'9' || it in signs }
	}

	companion object {
		// Calculators whose package name does not say what they are.
		private val otherCalculators = setOf("org.fossify.math")

		/** @return How the keys type in the editor with this input type, in this app, or null to type as usual. */
		fun forEditor(inputType: Int, packageName: String?): NumberMode? {
			val type = inputType and InputType.TYPE_MASK_CLASS
			return when {
				// A field for text is for letters, in a calculator too (its search box).
				type == InputType.TYPE_CLASS_TEXT -> null
				isCalculator(packageName) -> CALCULATOR
				type == InputType.TYPE_CLASS_NUMBER -> NUMBER
				type == InputType.TYPE_CLASS_PHONE -> PHONE
				type == InputType.TYPE_CLASS_DATETIME -> DATE_TIME
				else -> null
			}
		}

		fun isCalculator(packageName: String?): Boolean {
			val name = packageName?.lowercase() ?: return false
			return name in otherCalculators || name.split('.').any { it == "calc" || "calculator" in it }
		}
	}
}
