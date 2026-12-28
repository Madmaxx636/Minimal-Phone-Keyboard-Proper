package io.github.rickybrent.minimal_symlayer_keyboard

/**
 * A virtual modifier that can be used in the following ways:
 *  - hold to activate, release to deactivate
 *  - press to activate until the next printing key press
 *  - double press to lock until the next press of this modifier
 *
 * Times are those of the key events (uptime in milliseconds), not of when the keyboard got round to them, so that a
 * slow moment on the phone does not turn a double press into two single ones.
 */
class Modifier {
	/**
	 * The longest time from letting go of a tap to pressing again that still makes a double press, which locks.
	 */
	var lockThreshold = 300

	/**
	 * The longest a press can last and still count as a tap, which applies to the next key only, in milliseconds.
	 */
	var nextThreshold = 350

	private var held = false
	private var lock = false
	private var next = false
	private var preventNext = false
	private var downTime = 0L
	// When the last tap ended, if the next press would make a double press with it.
	private var tapEndTime: Long? = null
	// The press that is down now can't be the first half of a double press.
	private var noDoubleTap = false

	fun reset() {
		held = false
		lock = false
		next = false
		preventNext = false
		downTime = 0
		tapEndTime = null
		noDoubleTap = false
	}

	fun get() : Boolean {
		return lock || held || next
	}
	fun isLocked(): Boolean {
		return lock
	}
	fun isHeld(): Boolean {
		return held
	}

	/**
	 * @param turnsOffAutoCapital The press turns off an automatic capital. It does not also apply to the next key,
	 * but it still counts as the first half of a double press.
	 */
	fun onKeyDown(time: Long, turnsOffAutoCapital: Boolean = false) {
		held = true
		downTime = time
		val secondTap = tapEndTime?.let { time - it < lockThreshold } == true
		tapEndTime = null
		if (secondTap) {
			lock = !lock
			preventNext = true
			noDoubleTap = true
		} else {
			// A press that lets go of the lock, or of a tap that was waiting for a key, only turns it off.
			noDoubleTap = lock
			preventNext = lock || next || turnsOffAutoCapital
			lock = false
		}
	}

	fun onKeyUp(time: Long) {
		val tap = time - downTime < nextThreshold
		next = !lock && tap && !preventNext
		tapEndTime = if (tap && !noDoubleTap) time else null
		preventNext = false
		held = false
	}

	/** A press and release at once, for the Shift key shown on the screen. */
	fun tap(time: Long) {
		onKeyDown(time)
		onKeyUp(time)
	}

	/** Another key was used, so a press of this modifier does not make a double press with one before it. */
	fun interrupt() {
		tapEndTime = null
		if (held) noDoubleTap = true
	}

	fun nextDidConsume() {
		next = false
		preventNext = true
	}
}

/**
 * A virtual modifier that can be used in the following ways:
 *  - hold to activate, release to deactivate
 *  - press to lock until the next press of this modifier
 */
class SimpleModifier {
	var lockThreshold = 350

	private var held = false
	private var lock = false
	private var downTime = 0L

	fun reset() {
		held = false
		lock = false
		downTime = 0
	}

	fun get() : Boolean {
		return lock || held
	}
	fun isLocked(): Boolean {
		return lock
	}
	fun isHeld(): Boolean {
		return held
	}

	fun onKeyDown(time: Long) {
		held = true
		lock = !lock
		downTime = time
	}
	fun onKeyUp(time: Long) {
		if (time - downTime > lockThreshold) {
			lock = false
		}
		held = false
	}
}

/**
 * A key that does different things: a tap or a long press types or does something of its own (its short and long
 * press keys), and holding it while pressing other keys makes it a modifier for them (its mod key).
 */
class TripleModifier {
	/**
	 * The keycode to send when held and other keys are input.
	 */
	var modKeyCode: Int = 0
	var shortPressKeyCode: Int = 0
	var longPressKeyCode: Int = 0

	private var held = false
	private var longPress = false
	private var modMode = false
	private var preventKeyUp = false

	fun reset() {
		held = false
		longPress = false
		modMode = false
	}

	fun get(): Boolean {
		return held
	}

	fun isLongPress(): Boolean {
		return longPress
	}

	fun getModKey(): Int {
		return if (modMode) modKeyCode else 0
	}

	fun getKey(): Int {
		return if (longPress) longPressKeyCode else shortPressKeyCode
	}

	fun getAltKey(): Int {
		return longPressKeyCode
	}

	fun onKeyDown() {
		held = true
		preventKeyUp = false
	}

	fun activateLongPress() {
		longPress = true
	}

	fun activateModKey() {
		if (modKeyCode != 0)
			modMode = true
	}

	fun activateSkipKeyUp() {
		preventKeyUp = true
	}

	fun skipKeyUp() : Boolean{
		return preventKeyUp
	}
}

/**
 * A modifier that manages the Cyrillic layout layer.
 * Activated by long pressing the right shift key.
 * Provides Cyrillic character input while maintaining access to modifier keys.
 */
class CyrillicLayerModifier {
	/**
	 * Whether the Cyrillic layer is currently active
	 */
	private var isActive = false
	
	/**
	 * Whether the right shift key is currently pressed
	 */
	private var rightShiftPressed = false
	
	/**
	 * Time threshold for long press detection (in milliseconds)
	 */
	private val longPressThreshold = 500L
	
	/**
	 * Time when right shift was first pressed
	 */
	private var rightShiftPressTime = 0L

	/**
	 * When true, the next right-shift key up will not trigger a long-press toggle.
	 */
	private var suppressNextUp = false
	
	/**
	 * Returns true if the Cyrillic layer is currently active
	 */
	fun isActive(): Boolean = isActive
	
	/**
	 * Returns true if the right shift key is currently pressed
	 */
	fun isRightShiftPressed(): Boolean = rightShiftPressed
	
	/**
	 * Handle right shift key press
	 */
	fun onRightShiftDown() {
		rightShiftPressed = true
		rightShiftPressTime = System.currentTimeMillis()
	}
	
	/**
	 * Handle right shift key release
	 */
	fun onRightShiftUp() {
		val pressDuration = System.currentTimeMillis() - rightShiftPressTime
		if (suppressNextUp) {
			// Skip long-press evaluation because we already toggled via a combo.
			suppressNextUp = false
			rightShiftPressed = false
			rightShiftPressTime = 0L
			return
		}
		
		if (pressDuration >= longPressThreshold) {
			// Long press detected - toggle Cyrillic layer
			isActive = !isActive
			wasJustToggled = true
		}
		
		rightShiftPressed = false
	}
	
	/**
	 * Check if the layer was just toggled in the last call
	 */
	private var wasJustToggled = false
	
	/**
	 * Returns true if the layer was just toggled and resets the flag
	 */
	fun wasJustToggled(): Boolean {
		val result = wasJustToggled
		wasJustToggled = false
		return result
	}
	
	/**
	 * Reset the Cyrillic layer state
	 */
	fun reset() {
		isActive = false
		rightShiftPressed = false
		rightShiftPressTime = 0L
		suppressNextUp = false
	}
	
	/**
	 * Force activate the Cyrillic layer
	 */
	fun activate() {
		isActive = true
	}
	
	/**
	 * Force deactivate the Cyrillic layer
	 */
	fun deactivate() {
		isActive = false
	}

	/**
	 * Instantly toggle the Cyrillic layer (e.g., when using a combo like Right Shift + Space)
	 * and ensure the next right-shift key up does not also toggle.
	 */
	fun instantToggle() {
		isActive = !isActive
		wasJustToggled = true
		// Prevent a subsequent key-up from also toggling
		suppressNextUp = true
	}
}

/**
 * A modifier that manages the Korean (Hangul) input mode.
 * Activated by long pressing the right shift key.
 * Architecturally mirrors CyrillicLayerModifier for consistency.
 */
class KoreanInputModifier {
	/**
	 * Whether Korean input is currently active
	 */
	private var isActive = false

	/**
	 * Whether the right shift key is currently pressed
	 */
	private var rightShiftPressed = false

	/**
	 * Time threshold for long press detection (in milliseconds)
	 */
	private val longPressThreshold = 500L

	/**
	 * Time when right shift was first pressed
	 */
	private var rightShiftPressTime = 0L

	/**
	 * When true, the next right-shift key up will not trigger a long-press toggle.
	 */
	private var suppressNextUp = false

	/**
	 * Returns true if Korean input is currently active
	 */
	fun isActive(): Boolean = isActive

	/**
	 * Returns true if the right shift key is currently pressed
	 */
	fun isRightShiftPressed(): Boolean = rightShiftPressed

	/**
	 * Handle right shift key press
	 */
	fun onRightShiftDown() {
		rightShiftPressed = true
		rightShiftPressTime = System.currentTimeMillis()
	}

	/**
	 * Handle right shift key release
	 */
	fun onRightShiftUp() {
		val pressDuration = System.currentTimeMillis() - rightShiftPressTime
		if (suppressNextUp) {
			// Skip long-press evaluation because we already toggled via a combo.
			suppressNextUp = false
			rightShiftPressed = false
			rightShiftPressTime = 0L
			return
		}
		if (pressDuration >= longPressThreshold) {
			// Long press detected - toggle Korean input
			isActive = !isActive
			wasJustToggled = true
		}
		rightShiftPressed = false
	}

	/**
	 * Check if the mode was just toggled in the last call
	 */
	private var wasJustToggled = false

	/**
	 * Returns true if the mode was just toggled and resets the flag
	 */
	fun wasJustToggled(): Boolean {
		val result = wasJustToggled
		wasJustToggled = false
		return result
	}

	/**
	 * Reset state
	 */
	fun reset() {
		isActive = false
		rightShiftPressed = false
		rightShiftPressTime = 0L
		wasJustToggled = false
		suppressNextUp = false
	}

	/**
	 * Force activate the Korean input
	 */
	fun activate() { isActive = true }

	/**
	 * Force deactivate the Korean input
	 */
	fun deactivate() { isActive = false }

	/**
	 * Instantly toggle the Korean input mode (e.g., when using a combo like Right Shift + Space)
	 * and ensure the next right-shift key up does not also toggle.
	 */
	fun instantToggle() {
		isActive = !isActive
		wasJustToggled = true
		// Prevent a subsequent key-up from also toggling
		suppressNextUp = true
	}
}