package io.github.rickybrent.minimal_symlayer_keyboard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.text.TextUtils
import android.util.Log
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethod.SHOW_FORCED
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.preference.PreferenceManager
import java.util.Locale
import android.inputmethodservice.InputMethodService as AndroidInputMethodService

/**
 * MP01 keycode sent instead of KeyEvent.KEYCODE_EMOJI_PICKER.
 */
const val MP01_KEYCODE_EMOJI_PICKER = 666

/**
 * MP01 keycode sent instead of KeyEvent.KEYCODE_DICTATE.
 */
const val MP01_KEYCODE_DICTATE = 667

private const val TAG = "InputMethodService"

// Only for modifier keys we want to force when using sym+keys to navigate.
val forceModifierPairs = listOf(
		KeyEvent.META_SHIFT_ON to KeyEvent.KEYCODE_SHIFT_LEFT,
		KeyEvent.META_META_ON to KeyEvent.KEYCODE_META_LEFT,
		KeyEvent.META_CTRL_ON to KeyEvent.KEYCODE_CTRL_LEFT,
	)

/**
 * @return true if it is suitable to provide suggestions or text transforms in the given editor.
 */
fun canUseSuggestions(editorInfo: EditorInfo): Boolean {
	if(editorInfo.inputType == InputType.TYPE_NULL) {
		return false
	}

	return when(editorInfo.inputType and InputType.TYPE_MASK_VARIATION) {
		InputType.TYPE_TEXT_VARIATION_PASSWORD -> false
		InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD -> false
		InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD -> false
		InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS -> false
		InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> false
		InputType.TYPE_TEXT_VARIATION_URI -> false
		else -> true
	}
}

/**
 * @return A KeyEvent made from the given one, but with the given key code.
 */
fun makeKeyEvent(original: KeyEvent, code: Int): KeyEvent {
	return makeKeyEvent(original, code, original.metaState, original.action, original.source, KeyCharacterMap.VIRTUAL_KEYBOARD)
}

/**
 * @return A KeyEvent made from the given one, but with the given key code, meta state, action, and source.
 */
fun makeKeyEvent(original: KeyEvent, code: Int, metaState: Int, action: Int, source: Int): KeyEvent {
	return makeKeyEvent(original, code, metaState, action, source, KeyCharacterMap.VIRTUAL_KEYBOARD)
}

/**
 * @return A KeyEvent made from the given one, but with the given key code, meta state, action, source, and deviceId.
 */
fun makeKeyEvent(original: KeyEvent, code: Int, metaState: Int, action: Int, source: Int, deviceId: Int): KeyEvent {
	return KeyEvent(original.downTime, original.eventTime, action, code, original.repeatCount, metaState, deviceId, code, 0, source)
}

val templates = hashMapOf(
	"fr" to hashMapOf(
		KeyEvent.KEYCODE_A to arrayOf('`', '^', 'æ', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_E to arrayOf('´', '`', '^', '¨', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_I to arrayOf('^', '¨', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_O to arrayOf('^', 'œ', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_U to arrayOf('`', '^', '¨', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_Y to arrayOf('¨', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_C to arrayOf('ç', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"fr-ext" to hashMapOf(
		KeyEvent.KEYCODE_A to arrayOf('`', '^', '´', '¨', 'æ', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_E to arrayOf('´', '`', '^', '¨', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_I to arrayOf('^', '´', '¨', '`', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_O to arrayOf('^', '´', 'œ', '¨', '~', '`', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_U to arrayOf('`', '^', '´', '¨', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_Y to arrayOf('¨', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_C to arrayOf('ç', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"es" to hashMapOf(
		KeyEvent.KEYCODE_A to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_E to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_I to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_O to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_U to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"de" to hashMapOf(
		KeyEvent.KEYCODE_A to arrayOf('¨', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_O to arrayOf('¨', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_U to arrayOf('¨', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_S to arrayOf('ß', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"pt" to hashMapOf(
		KeyEvent.KEYCODE_A to arrayOf('´', '^', '`', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_E to arrayOf('´', '^', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_I to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_O to arrayOf('´', '^', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_U to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_C to arrayOf('ç', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"hu-de" to hashMapOf(
		KeyEvent.KEYCODE_A to arrayOf('´', '¨', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_E to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_I to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_O to arrayOf('´', '¨', 'ő', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_U to arrayOf('´', '¨', 'ű', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_S to arrayOf('ß', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"pl" to hashMapOf(
		KeyEvent.KEYCODE_A to arrayOf('ą', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_E to arrayOf('ę', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_L to arrayOf('ł', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_O to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_C to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_N to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_S to arrayOf('´', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_Z to arrayOf('ż', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_X to arrayOf('ź', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"dk-no" to hashMapOf(
		KeyEvent.KEYCODE_A to arrayOf('å', 'æ', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_O to arrayOf('ø', 'ö', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_S to arrayOf('ß', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"se-fi" to hashMapOf(
		KeyEvent.KEYCODE_Q to arrayOf('å', 'ä', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_A to arrayOf('ä', 'å', 'æ', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_O to arrayOf('ö', 'ø', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_S to arrayOf('ß', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"rom" to hashMapOf(
		KeyEvent.KEYCODE_A to arrayOf('ă', 'â', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_I to arrayOf('î', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_S to arrayOf('ș', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_T to arrayOf('ț', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"lt" to hashMapOf(
		KeyEvent.KEYCODE_A to arrayOf('ą', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_C to arrayOf('č', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_E to arrayOf('ę', 'ė', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_I to arrayOf('į', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_S to arrayOf('š', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_U to arrayOf('ų', 'ū', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_Z to arrayOf('ž', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"order1" to hashMapOf( // áàâäã
		KeyEvent.KEYCODE_A to arrayOf('´', '`', '^', '¨', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_E to arrayOf('´', '`', '^', '¨', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_I to arrayOf('´', '`', '^', '¨', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_O to arrayOf('´', '`', '^', '¨', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_U to arrayOf('´', '`', '^', '¨', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	),
	"order2" to hashMapOf( // àáâäã
		KeyEvent.KEYCODE_A to arrayOf('`', '´', '^', '¨', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_E to arrayOf('`', '´', '^', '¨', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_I to arrayOf('`', '´', '^', '¨', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_O to arrayOf('`', '´', '^', '¨', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_U to arrayOf('`', '´', '^', '¨', '~', MPSUBST_BYPASS),
		KeyEvent.KEYCODE_SPACE to arrayOf(MPSUBST_STR_DOTSPACE)
	)
)

class InputMethodService : AndroidInputMethodService() {
	private lateinit var vibrator: Vibrator
	private var pickerManager: PickerManager? = null

	// The map of the keyboard that appears when Sym is pressed and left alone for a moment.
	private var symMapEnabled = true
	private var symTapWasPageTurn = false
	private var altWasPageTurn = false
	private var symChorded = false
	// The page of symbols that a tap of Sym left on for the next key: the one the map shows, or the first.
	private var symPage = 0
	// Set in number fields and calculators, where the letter keys type numbers, and null elsewhere.
	private var numberMode: NumberMode? = null
	private var typeNumbers = true
	// Keys whose press was used up here, so that their release is too.
	private val swallowedKeys = HashSet<Int>()
	private var mainInputView: View? = null
	private var inputViewStrip: View? = null
	private var stripModifierRow: LinearLayout? = null

	val shift = Modifier()
	private val alt = Modifier()
	private val sym = SimpleModifier()
	private val dotCtrl = TripleModifier()
	private val emojiMeta = TripleModifier()
	// Auto-capitalization is waiting to capitalize the next letter. Shift turns it off.
	private var autoCaps = false
	private val cyrillicLayer = CyrillicLayerModifier()
	private val hangulComposer = HangulComposer()
	private val koreanInput = KoreanInputModifier()
	private var koreanInputToggleEnabled = false

	private val voiceInput = VoiceInput(this)
	private val suggestionController = SuggestionController(
		this,
		isSuppressed = { koreanInput.isActive() },
		autoCorrectBlocked = { koreanInput.isActive() || cyrillicLayer.isActive() },
		onApplied = { vibrate() }
	)
	// Set when Enter was sent by us after a fix, so that the real key's release is not passed on as well.
	private var swallowEnterUp = false
	private var learnedWordsResetTime = -1L
	private var learnedWordsReloadTime = -1L

	private var lastShift = false
	private var lastAlt = false
	private var lastSym = false
	private var lastDotCtrl = false
	private var lastEmojiMeta = false
	private var lastAutoCaps = false
	private var lastCyrillicLayer = false
	private var lastKoreanInput = false

	private var cyrillicLayerToggleEnabled = false

	private var autoCapitalize = false
	private var showToolbar = false
	private var isInputViewActive = false

	enum class DeviceType(val source: Int) {
		MP01(InputDevice.SOURCE_KEYBOARD)
	}
	val deviceType = DeviceType.MP01

	private val multipress = MultipressController(arrayOf(
		templates["fr-ext"]!!,
		hashMapOf(
			KeyEvent.KEYCODE_Q to arrayOf(MPSUBST_TOGGLE_ALT, '°', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_W to arrayOf(MPSUBST_TOGGLE_ALT, '&', '↑', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_E to arrayOf(MPSUBST_TOGGLE_ALT, '€', '∃', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_R to arrayOf(MPSUBST_TOGGLE_ALT, '®', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_T to arrayOf(MPSUBST_TOGGLE_ALT, '[', '{', '<', '≤', '†', '™', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_Y to arrayOf(MPSUBST_TOGGLE_ALT, ']', '}', '>', '≥', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_U to arrayOf(MPSUBST_TOGGLE_ALT, '—', '–', '∪', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_I to arrayOf(MPSUBST_TOGGLE_ALT, '|', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_O to arrayOf(MPSUBST_TOGGLE_ALT, '\\', 'œ', 'º', '÷', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_P to arrayOf(MPSUBST_TOGGLE_ALT, ';', '¶', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_A to arrayOf(MPSUBST_TOGGLE_ALT, 'æ', 'ª', '←', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_S to arrayOf(MPSUBST_TOGGLE_ALT, 'ß', '§', '↓', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_D to arrayOf(MPSUBST_TOGGLE_ALT, '∂', '→', '⇒', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_F to arrayOf(MPSUBST_TOGGLE_ALT, MPSUBST_CIRCUMFLEX, MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_G to arrayOf(MPSUBST_TOGGLE_ALT, '•', '·', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_H to arrayOf(MPSUBST_TOGGLE_ALT, '²', '♯', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_J to arrayOf(MPSUBST_TOGGLE_ALT, '=', '≠', '≈', '±', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_K to arrayOf(MPSUBST_TOGGLE_ALT, '%', '‰', '‱', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_L to arrayOf(MPSUBST_TOGGLE_ALT, MPSUBST_BACKTICK, MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_Z to arrayOf(MPSUBST_TOGGLE_ALT, '¡', '‽', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_X to arrayOf(MPSUBST_TOGGLE_ALT, '×', 'χ', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_C to arrayOf(MPSUBST_TOGGLE_ALT, 'ç', '©', '¢', '⊂', '⊄', '⊃', '⊅', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_V to arrayOf(MPSUBST_TOGGLE_ALT, '∀', '√', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_B to arrayOf(MPSUBST_TOGGLE_ALT, '…', 'ß', '∫', '♭', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_N to arrayOf(MPSUBST_TOGGLE_ALT, '~', '¬', '∩', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_M to arrayOf(MPSUBST_TOGGLE_ALT, '$', '€', '£', '¿', MPSUBST_TOGGLE_SHIFT, MPSUBST_BYPASS),
			MP01_KEYCODE_EMOJI_PICKER to arrayOf(MPSUBST_TOGGLE_ALT, MPSUBST_BYPASS),
			MP01_KEYCODE_DICTATE to arrayOf(MPSUBST_TOGGLE_ALT, MPSUBST_BYPASS),
			KeyEvent.KEYCODE_SPACE to arrayOf('\t', '⇥', MPSUBST_BYPASS)
		)
	))

	// SharedPreferences only keeps a weak reference to its listeners, so this one is held here.
	private val preferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> updateFromPreferences() }

	private val unlockReceiver = object : BroadcastReceiver() {
		override fun onReceive(context: Context?, intent: Intent?) {
			if (intent?.action == Intent.ACTION_USER_UNLOCKED) {
				updateFromPreferences()
			}
		}
	}

	override fun onCreate() {
		super.onCreate()
		val context = createDeviceProtectedStorageContext()
		pickerManager = PickerManager(this, this)

		val preferences = PreferenceManager.getDefaultSharedPreferences(context)
		preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
		updateFromPreferences()
		val filter = IntentFilter(Intent.ACTION_USER_UNLOCKED)
		registerReceiver(unlockReceiver, filter)
		Updates.onKeyboardCreated(this)

		vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
			val mgr = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
			mgr.defaultVibrator
		} else {
			@Suppress("DEPRECATION")
			getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
		}
	}

	override fun onDestroy() {
		super.onDestroy()
		PreferenceManager.getDefaultSharedPreferences(createDeviceProtectedStorageContext())
			.unregisterOnSharedPreferenceChangeListener(preferenceListener)
		suggestionController.onDestroy()
		pickerManager?.hide()
		pickerManager?.destroy()
		unregisterReceiver(unlockReceiver)
		Updates.onKeyboardDestroyed(this)
	}

	override fun onCreateInputView(): View {
		mainInputView = layoutInflater.inflate(R.layout.input_view_container, null)

		val pickerContainer = mainInputView?.findViewById<FrameLayout>(R.id.picker_container_inline)
		pickerManager?.setInlineViewContainer(pickerContainer)

		val inputContainer = mainInputView?.findViewById<FrameLayout>(R.id.input_view_container)
		val strip = layoutInflater.inflate(R.layout.input_view_strip, null)
		this.inputViewStrip = strip
		stripModifierRow = strip.findViewById(R.id.modifier_row)
		strip.findViewById<ImageButton>(R.id.toolbar_emoji).setOnClickListener { showEmojiPicker() }
		strip.findViewById<ImageButton>(R.id.toolbar_clipboard).setOnClickListener { showClipboardHistory() }
		strip.findViewById<ImageButton>(R.id.toolbar_voice).setOnClickListener { startVoiceInput() }
		suggestionController.setViews(listOf(
			strip.findViewById<TextView>(R.id.suggestion_0),
			strip.findViewById<TextView>(R.id.suggestion_1),
			strip.findViewById<TextView>(R.id.suggestion_2)
		))
		inputContainer?.addView(strip)
		strip.visibility = if (showToolbar) View.VISIBLE else View.GONE
		updateToolbarModifiers()

		return mainInputView!!
	}

	override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
		super.onStartInputView(info, restarting)
		isInputViewActive = true
		updateStatusIconIfNeeded()
		suggestionController.onStartInputView(info)
		commitDictatedText()
	}

	/**
	 * Type in what was dictated with the speech dialog, which is shown by another activity and
	 * so can only be typed in once the app being typed into has focus again.
	 */
	private fun commitDictatedText() {
		var text = VoiceInput.takePendingText() ?: return
		val ic = currentInputConnection ?: return
		if (ic.getCursorCapsMode(TextUtils.CAP_MODE_SENTENCES) != 0) {
			text = text.replaceFirstChar { it.uppercase() }
		}
		ic.commitText(text, 1)
	}

	private fun showEmojiPicker() {
		if (isInputViewActive.not()) requestShowSelf(SHOW_FORCED)
		pickerManager?.show()
	}

	private fun showClipboardHistory() {
		if (isInputViewActive.not()) requestShowSelf(SHOW_FORCED)
		pickerManager?.show(PickerManager.ViewType.CLIPBOARD)
	}

	override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
		super.onStartInput(attribute, restarting)

		Updates.onStartInput(this)
		updateFromPreferences()
		suggestionController.onStartInput(attribute)
		setNumberMode(if (typeNumbers && attribute != null) NumberMode.forEditor(attribute.inputType, attribute.packageName) else null)

		// Reset Hangul composer when starting input
		hangulComposer.reset(currentInputConnection)

		if(!sym.get()) {
			updateAutoCapitalization()
		}
	}

	private fun setNumberMode(mode: NumberMode?) {
		if (mode == numberMode) return
		numberMode = mode
		if (mode != null) autoCaps = false
		updateStatusIconIfNeeded(true)
	}

	/**
	 * Reset the shift/caps state when the InputView is closed and update the icons.
	 * Prevents auto-caps's icon from appearing when no text input is active.
	 */
	override fun onFinishInput() {
		super.onFinishInput()
		suggestionController.onFinishInput()
		setNumberMode(null)
	}

	override fun onFinishInputView(finishingInput: Boolean) {
		super.onFinishInputView(finishingInput)
		isInputViewActive = false
		shift.reset()
		autoCaps = false
		// Ensure composer state cleared
		hangulComposer.reset(currentInputConnection)
		updateStatusIconIfNeeded()
		hideSymMap()
		pickerManager?.hide()
		suggestionController.onFinishInputView()
	}

	override fun onUpdateSelection(
		oldSelStart: Int,
		oldSelEnd: Int,
		newSelStart: Int,
		newSelEnd: Int,
		candidatesStart: Int,
		candidatesEnd: Int
	) {
		if(!sym.get()) {
			updateAutoCapitalization()
		}
		suggestionController.onSelectionUpdate(newSelStart, newSelEnd)

		super.onUpdateSelection(
			oldSelStart,
			oldSelEnd,
			newSelStart,
			newSelEnd,
			candidatesStart,
			candidatesEnd
		)
	}

	override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
		// A double press is two presses of one modifier with no other key in between.
		if (event.repeatCount == 0) {
			if (event.keyCode != KeyEvent.KEYCODE_SHIFT_LEFT && event.keyCode != KeyEvent.KEYCODE_SHIFT_RIGHT) shift.interrupt()
			if (event.keyCode != KeyEvent.KEYCODE_ALT_LEFT && event.keyCode != KeyEvent.KEYCODE_ALT_RIGHT) alt.interrupt()
		}
		// A tap of Sym while the map of the keyboard shows goes on to its next page, and Sym stays as it is. On the last
		// page the tap is Sym's own again: it lets go of Sym, which takes the map away.
		if (event.keyCode == KeyEvent.KEYCODE_SYM && event.repeatCount == 0 && !event.isLongPress) {
			symTapWasPageTurn = pickerManager?.showNextMapPage() == true
			if (symTapWasPageTurn) {
				symPage = pickerManager?.mapPageIndex() ?: 0
				return true
			}
		}
		// Alt does what the page key of a BlackBerry symbol keyboard does: it turns to the other page of the map.
		if ((event.keyCode == KeyEvent.KEYCODE_ALT_LEFT || event.keyCode == KeyEvent.KEYCODE_ALT_RIGHT) &&
			event.repeatCount == 0 && pickerManager?.flipMapPage() == true) {
			altWasPageTurn = true
			symPage = pickerManager?.mapPageIndex() ?: 0
			return true
		}
		// Back while the map shows takes away just the map, and the Sym that the tap left on for the next key. It must
		// not also fall through to the Back handling below, which would hide the whole keyboard on the same press.
		if (event.keyCode == KeyEvent.KEYCODE_BACK && event.repeatCount == 0 && pickerManager?.isCharacterMapShowing() == true) {
			hideSymMap()
			sym.reset()
			updateStatusIconIfNeeded(true)
			return true
		}
		if (isInputViewActive && pickerManager?.isShowing() == true) {
			pickerManager!!.handleKeyEvent(event) // always eat
			return true
		} else if (event.keyCode == KeyEvent.KEYCODE_BACK) {
			// While the toolbar is showing, the system gives Back to the keyboard first, and an app that was built
			// for newer Android ignores Back sent as a key. So hide the toolbar like any keyboard does, which lets
			// the next Back go to the app, and still pass this one on for the apps that do take it as a key.
			if (showToolbar && isInputViewShown) requestHideSelf(0)
			sendDownUpKeyEvents(event.keyCode)
			return true
		}

		// Update modifier states
		if(!event.isLongPress && event.repeatCount == 0) {
			when(event.keyCode) {
				KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT -> {
					alt.onKeyDown(event.eventTime)
					updateStatusIconIfNeeded(true)
				}
				KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> {
					// Shift also turns off an automatic capital, and that press still counts towards a double press.
					shift.onKeyDown(event.eventTime, turnsOffAutoCapital = autoCaps)
					autoCaps = false
					if (event.keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT) {
						if (cyrillicLayerToggleEnabled)
							cyrillicLayer.onRightShiftDown()
						if (koreanInputToggleEnabled)
							koreanInput.onRightShiftDown()
					}
					updateStatusIconIfNeeded(true)
				}
				KeyEvent.KEYCODE_SYM -> {
					symChorded = false
					sym.onKeyDown(event.eventTime)
					onSymPossiblyChanged()
					updateStatusIconIfNeeded(true)
				}
				MP01_KEYCODE_DICTATE -> {
					dotCtrl.onKeyDown()
					updateStatusIconIfNeeded(true)
				}
				MP01_KEYCODE_EMOJI_PICKER -> {
					emojiMeta.onKeyDown()
					updateStatusIconIfNeeded(true)
				}
			}
		}

		if(event.isCtrlPressed) {
			return super.onKeyDown(keyCode, event)
		}

		// Apply any special logic for triple modifiers that may modify key handling.
		if (tripleModifierOnKeyDown(keyCode, event)) {
			return true
		}

		// Use special behavior when the SYM modifier is enabled
		if(sym.get()) {
			if (sym.isHeld() && !KeyEvent.isModifierKey(event.keyCode)) symChorded = true
			// Held, Sym is the layer of the cursor and editing keys. After a tap it is the page of symbols.
			return if (sym.isHeld()) onSymKey(event, true) else onSymbolKey(event, true)
		}

		// Instant toggle for language layers when holding Right Shift and pressing Space
		if (!event.isLongPress && event.repeatCount == 0 && event.keyCode == KeyEvent.KEYCODE_SPACE) {
			var handled = false
			// Prefer Korean if both toggles are enabled and both are tracking right-shift
			if (koreanInputToggleEnabled && koreanInput.isRightShiftPressed()) {
				koreanInput.instantToggle()
				// Mutual exclusivity safeguard
				if (koreanInput.isActive() && cyrillicLayer.isActive()) {
					cyrillicLayer.deactivate()
				}
				// Reset composer whenever Korean mode changes
				hangulComposer.reset(currentInputConnection)
				Toast.makeText(this, if (koreanInput.isActive()) "한국" else "ENG", Toast.LENGTH_SHORT).show()
				vibrate()
				updateStatusIconIfNeeded(true)
				handled = true
			} else if (cyrillicLayerToggleEnabled && cyrillicLayer.isRightShiftPressed()) {
				cyrillicLayer.instantToggle()
				// If Cyrillic toggled on, ensure Korean is off
				if (cyrillicLayer.isActive() && koreanInput.isActive()) {
					koreanInput.deactivate()
					// Also reset composer when leaving Korean
					hangulComposer.reset(currentInputConnection)
				}
				Toast.makeText(this, if (cyrillicLayer.isActive()) "РУС" else "ENG", Toast.LENGTH_SHORT).show()
				vibrate()
				updateStatusIconIfNeeded(true)
				handled = true
			}
			if (handled) {
				// Prevent the right-shift key-up from arming a one-shot Shift (capitalizing next char)
				shift.nextDidConsume()
				// Do not treat this SPACE as input when used for toggling
				return true
			}
		}

		// In a number field or a calculator the letter keys type their numbers and signs without Alt, and no letters.
		val numbers = numberMode
		if (numbers != null && numbers.decides(event.keyCode) && !event.isMetaPressed) {
			if (event.repeatCount == 0) {
				numbers.characterFor(event.keyCode)?.let { typeNumber(it) }
				consumeModifierNext()
			}
			swallowedKeys.add(event.keyCode)
			return true
		}

		// Apply multipress substitution (disabled in Korean input mode)
		if(!koreanInput.isActive() && (event.isPrintingKey || event.keyCode == KeyEvent.KEYCODE_SPACE)) {
			val char = multipress.process(event, enhancedMetaState(event))
			if(char != MPSUBST_BYPASS) {
				if(char != MPSUBST_NOTHING) {
					currentInputConnection?.deleteSurroundingText(1, 0)
					updateAutoCapitalization()
					when(char) {
						MPSUBST_STR_DOTSPACE -> currentInputConnection?.commitText(". ", 2)
						else -> sendCharacter(char.toString())
					}

					consumeModifierNext()
					vibrate()
				}
				return true
			}
		}

		// Handle backspace/delete
		if(event.keyCode == KeyEvent.KEYCODE_DEL || event.keyCode == KeyEvent.KEYCODE_FORWARD_DEL) {
			multipress.reset()
			// Backspace right after a typo was fixed puts the word back as it was typed.
			if (event.keyCode == KeyEvent.KEYCODE_DEL && event.repeatCount == 0 && suggestionController.undoAutoCorrect()) {
				consumeModifierNext()
				return true
			}
			if (koreanInput.isActive() && event.keyCode == KeyEvent.KEYCODE_DEL) {
				// Let Hangul composer handle backspace first; if it consumed, stop here
				if (hangulComposer.backspace(currentInputConnection)) {
					consumeModifierNext()
					return true
				}
			}
			consumeModifierNext()

			return super.onKeyDown(keyCode, event)
		}

		// Ignore all long presses after this point
		if(event.isLongPress || event.repeatCount > 0) {
			return true
		}

		// Print something if it is a simple printing key press
		if((event.isPrintingKey || event.keyCode == KeyEvent.KEYCODE_SPACE || (event.keyCode == KeyEvent.KEYCODE_ENTER && shift.get()))) {
			if (koreanInput.isActive()) {
				// In Korean mode, honor Alt overrides before Hangul composition
				val isShifted = shift.get() || autoCaps
				if (alt.get() && multipress.overrideAltKeys) {
					val altChar = AltKeyMappings.getAltKeyChar(event.keyCode, isShifted)
					if (altChar != null) {
						hangulComposer.reset(currentInputConnection)
						currentInputConnection?.commitText(altChar.toString(), 1)
						consumeModifierNext()
						return true
					}
				}
				when (event.keyCode) {
					KeyEvent.KEYCODE_SPACE -> {
						hangulComposer.handleSpaceOrEnter(currentInputConnection, " ")
						consumeModifierNext()
						return true
					}
					KeyEvent.KEYCODE_ENTER -> {
						hangulComposer.handleSpaceOrEnter(currentInputConnection, "\n")
						consumeModifierNext()
						return true
					}
					else -> {
						val ch = event.getUnicodeChar(enhancedMetaState(event)).toChar()
						hangulComposer.inputLatinChar(ch, currentInputConnection)
						consumeModifierNext()
						return true
					}
				}
			}
			val isShifted = shift.get() || autoCaps
			val str = if (cyrillicLayer.isActive()) {
				if (alt.get() && CyrillicMappings.hasAltCyrillicMapping(event.keyCode)) {
					CyrillicMappings.getAltCyrillicChar(event.keyCode, isShifted)?.toString()
						?: event.getUnicodeChar(enhancedMetaState(event)).toChar().toString()
				} else if (CyrillicMappings.hasCyrillicMapping(event.keyCode)) {
					CyrillicMappings.getCyrillicChar(event.keyCode, isShifted)?.toString()
						?: event.getUnicodeChar(enhancedMetaState(event)).toChar().toString()
				} else {
					// No mapping: fall back to default Latin character
					event.getUnicodeChar(enhancedMetaState(event)).toChar().toString()
				}
			} else if (alt.get() && multipress.overrideAltKeys) {
				// temporary workaround with the latest software update.
				AltKeyMappings.getAltKeyChar(event.keyCode, isShifted)?.toString()
					?: event.getUnicodeChar(enhancedMetaState(event)).toChar().toString()
			} else {
				// Cyrillic layer not active: default Latin behavior
				event.getUnicodeChar(enhancedMetaState(event)).toChar().toString()
			}
			currentInputConnection?.commitText(str, 1)

			consumeModifierNext()
			return true
		}

		if(event.keyCode == KeyEvent.KEYCODE_ENTER) {
			// The last word of a message is only fixed if it is done before Enter sends the message. The key is
			// sent again after the fix, in order behind it, as a key press from the physical keyboard, rather than
			// left to race the fix to the app.
			if (!shift.get() && !alt.get() && !event.isCtrlPressed && suggestionController.fixBeforeEnter()) {
				consumeModifierNext()
				swallowEnterUp = true
				sendKey(KeyEvent.KEYCODE_ENTER, event, true)
				sendKey(KeyEvent.KEYCODE_ENTER, event, false)
				return true
			}
			consumeModifierNext()
		}

		return super.onKeyDown(keyCode, event)
	}

	fun tripleModifierOnKeyDown(keyCode: Int, event: KeyEvent): Boolean {
		if (event.keyCode == MP01_KEYCODE_EMOJI_PICKER || event.keyCode == MP01_KEYCODE_DICTATE) {
			val tripleMod =
				if (event.keyCode == MP01_KEYCODE_EMOJI_PICKER) emojiMeta else dotCtrl;
			if (alt.get()) {
				tripleMod.activateSkipKeyUp()
				return false
			}
			if (!tripleMod.get()) {
				tripleMod.onKeyDown();
			}
			if (multipress.process(event, enhancedMetaState(event)) == MPSUBST_BYPASS) {
				return true;
			}
			if (!tripleMod.isLongPress()) {
				tripleMod.activateLongPress()
				vibrate()
			}
			return true
		} else if (KeyEvent.isModifierKey(event.keyCode)) {
			// pass
		} else if (dotCtrl.get() && dotCtrl.getModKey() == 0 && dotCtrl.modKeyCode != 0) {
			// mark that we've activated the mod key, then send ctrl.
			dotCtrl.activateModKey()
			sendKey(dotCtrl.getModKey(), event, true)
		} else if (emojiMeta.get() && emojiMeta.getModKey() == 0 && emojiMeta.modKeyCode != 0) {
			// mark that we've activated the mod key, then send meta.
			emojiMeta.activateModKey()
			sendKey(emojiMeta.getModKey(), event, true)
		}
		// Prioritizing ctrl/meta, so commenting this out:
		// if(sym.get()) { return onSymKey(event, true) }
		// Handle emojiMeta + key shortcuts.
		if (emojiMeta.get() && onEmojiMetaShortcut(event)) {
			emojiMeta.activateSkipKeyUp()
			return true
		}

		// If either modkey is active, send the key as a keypress.
		if (dotCtrl.getModKey() != 0 || emojiMeta.getModKey() != 0) {
			sendKey(keyCode, event, true)
			sendKey(keyCode, event, false)
			return true
		}
		return false
	}

	/**
	 * Overridden to ensure the input view is shown when our inline picker is active,
	 * even when a hardware keyboard is connected.
	 */
	override fun onEvaluateInputViewShown(): Boolean {
		super.onEvaluateInputViewShown()
		return true
	}

	override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
		if (event.keyCode == KeyEvent.KEYCODE_SYM && symTapWasPageTurn) {
			// The press that turned the page was not a press of Sym, so its release is not one either.
			symTapWasPageTurn = false
			return true
		}
		if ((event.keyCode == KeyEvent.KEYCODE_ALT_LEFT || event.keyCode == KeyEvent.KEYCODE_ALT_RIGHT) && altWasPageTurn) {
			altWasPageTurn = false
			return true
		}
		if (swallowedKeys.remove(event.keyCode)) return true
		if (isInputViewActive && pickerManager?.isShowing() == true) {
			pickerManager!!.handleKeyEvent(event) // always eat
			return true
		}
		if (event.keyCode == KeyEvent.KEYCODE_ENTER && swallowEnterUp) {
			swallowEnterUp = false
			return true
		}

		// Update modifier states
		when(event.keyCode) {
			KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT -> {
				alt.onKeyUp(event.eventTime)
				updateStatusIconIfNeeded(true)
			}
			KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> {
				shift.onKeyUp(event.eventTime)
				if (event.keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT) {
					if (cyrillicLayerToggleEnabled)
						cyrillicLayer.onRightShiftUp()
					// Check if Cyrillic layer was toggled and provide haptic feedback
					if (cyrillicLayer.wasJustToggled()) {
						vibrate()
					}
					if (koreanInputToggleEnabled) {
						koreanInput.onRightShiftUp()
						if (koreanInput.wasJustToggled()) {
							hangulComposer.reset(currentInputConnection)
							Toast.makeText(this, if (koreanInput.isActive()) "한국" else "ENG", Toast.LENGTH_SHORT).show()
							vibrate()
						}
					}
				}
				updateStatusIconIfNeeded(true)
			}
			KeyEvent.KEYCODE_SYM -> {
				sym.onKeyUp(event.eventTime)
				// Sym was held for a key, even if only for a moment: that is not a tap.
				if (symChorded) {
					symChorded = false
					sym.reset()
				}
				onSymPossiblyChanged()
				updateStatusIconIfNeeded(true)
				// A tap opens the map of the keyboard and leaves Sym on for the next key only (see below).
				// On the last page the tap switches Sym off again, which takes the map away.
				if (sym.isLocked()) {
					symPage = 0
					showSymMap()
				}
			}
		}

		// Apply any special logic for triple modifiers that may modify key handling.
		if (tripleModifierOnKeyUp(keyCode, event)) {
			return true
		}
		// Use special behavior when the SYM modifier is enabled
		if(sym.get()) {
			val handled = if (sym.isHeld()) onSymKey(event, false) else onSymbolKey(event, false)
			// A tap of Sym is for the next key only. Holding it is for as long as it is held, so nothing here.
			if (sym.isLocked() && !sym.isHeld() && !KeyEvent.isModifierKey(event.keyCode)) {
				sym.reset()
				onSymPossiblyChanged()
				updateStatusIconIfNeeded(true)
			}
			return handled
		}

		return super.onKeyUp(keyCode, event)
	}

	/**
	 * Handle a triple modifier key up, which may send additional key presses or actions depending on if a key was pressed or how long it was held.
	 */
	private fun tripleModifierOnKeyUp(keyCode: Int, event: KeyEvent): Boolean {
		if (keyCode == MP01_KEYCODE_DICTATE || keyCode == MP01_KEYCODE_EMOJI_PICKER) {
			val modifier = if (event.keyCode == MP01_KEYCODE_EMOJI_PICKER) emojiMeta else dotCtrl
			val modKey = modifier.getModKey()
			var kbdKey = modifier.getKey()
			var metaState = event.metaState
			modifier.reset()
			updateStatusIconIfNeeded(true)
			// In a number field or a calculator the Emoji key is the 0 of the number keys.
			if (keyCode == MP01_KEYCODE_EMOJI_PICKER && numberMode != null && modKey == 0 && !modifier.skipKeyUp()) {
				typeNumber('0')
				consumeModifierNext()
				return true
			}
			if (alt.get() && multipress.overrideAltKeys) {
				// TODO: this may not even be correct.
				kbdKey = modifier.getAltKey()
				metaState = metaState and KeyEvent.META_ALT_ON.inv()
			}

			if (modKey != 0) {
				sendKey(modKey, event, false)
				return true
			} else if (kbdKey != 0) {
				// Simulate tapping the shortpress or longpress key.
				simulateKeyTap(kbdKey, event, metaState)
				consumeModifierNext()
				return true
			}
		}

		// Prioritizing ctrl/meta, so commenting this out:
		// if(sym.get()) { return onSymKey(event, false) }

		if (dotCtrl.getModKey() != 0 || emojiMeta.getModKey() != 0) {
			sendKey(keyCode, event, false)
			return true
		}

		return false
	}

	/**
	 * Handle a key down event when the SYM modifier is enabled.
	 */
	fun onSymKey(event: KeyEvent, pressed: Boolean): Boolean {
		// A key of the Sym layer takes the map away. Sym itself does not: its own press comes through here too, right
		// after it scheduled the map, and neither do the other modifier keys.
		if (pressed && event.repeatCount == 0 && !KeyEvent.isModifierKey(event.keyCode)) hideSymMap()
		val mapping = SymKeyMappings.getMapping(event.keyCode, deviceType) ?: return if (!event.isPrintingKey) {
			if (pressed) super.onKeyDown(event.keyCode, event) else super.onKeyUp(event.keyCode, event)
		} else true

		if (pressed && event.repeatCount == 0 && !event.isLongPress) {
			when (val action = mapping.action) {
				is SendKey -> sendKey(action.keyCode, event, true)
				is SendChar -> {
					val char = if (shift.get() && action.shiftedCharacter != null) action.shiftedCharacter else action.character
					sendCharacter(char)
				}
			}
		} else if (!pressed) {
			when (val action = mapping.action) {
				is SendKey -> sendKey(action.keyCode, event, false)
				is SendChar -> { /* No action on key up for characters */ }
			}
		}
		return true
	}

	/**
	 * Handle a key while a tap of Sym has left it on for the next key: it types what the page of symbols that the map
	 * shows has on it, and goes on as usual if there is nothing on it. Any key takes the map away.
	 */
	private fun onSymbolKey(event: KeyEvent, pressed: Boolean): Boolean {
		if (pressed && event.repeatCount == 0 && !KeyEvent.isModifierKey(event.keyCode)) hideSymMap()
		val symbol = SymbolPages.symbol(symPage, event.keyCode) ?: return if (!event.isPrintingKey) {
			if (pressed) super.onKeyDown(event.keyCode, event) else super.onKeyUp(event.keyCode, event)
		} else true
		if (pressed && event.repeatCount == 0 && !event.isLongPress) sendCharacter(symbol)
		return true
	}

	// Event passed back to us from the Popup for sym key presses.
	fun forceSymKeyEvent(event: KeyEvent): Boolean {
		val pressed = event.action == KeyEvent.ACTION_DOWN
		if (event.keyCode == MP01_KEYCODE_DICTATE)
			return onSymKey(makeKeyEvent(event, KeyEvent.KEYCODE_PERIOD), pressed)
		if (onSymKey(event, pressed))
			return true

		return false
	}

	/**
	 * Handle keyboard shortcuts where emojiMeta is held.
	 */
	private fun onEmojiMetaShortcut(event: KeyEvent): Boolean {
		// skip the extra simulateKeyTap logic with sendDownUpKeyEvents.
		emojiMeta.activateSkipKeyUp()
		currentInputConnection?.sendKeyEvent(makeKeyEvent(event, emojiMeta.modKeyCode, 0, KeyEvent.ACTION_UP, InputDevice.SOURCE_KEYBOARD))
		return when (event.keyCode) {
			KeyEvent.KEYCODE_V -> {
				showClipboardHistory()
				true
			}
			KeyEvent.KEYCODE_SPACE -> {
				showEmojiPicker()
				true
			}
			KeyEvent.KEYCODE_M -> {
				sendDownUpKeyEvents(KeyEvent.KEYCODE_MENU)
				true
			}
			KeyEvent.KEYCODE_Q -> {
				sendDownUpKeyEvents(KeyEvent.KEYCODE_TAB)
				true
			}
			KeyEvent.KEYCODE_DEL -> {
				sendDownUpKeyEvents(KeyEvent.KEYCODE_ESCAPE)
				true
			}
			MP01_KEYCODE_DICTATE -> {
				// TODO: latch control, even if disabled from dotCtrl.
				true
			}
			// Use intents in place of system-level key events.
			KeyEvent.KEYCODE_ENTER -> { // Home
				launchApp(Intent.ACTION_MAIN, Intent.CATEGORY_HOME)
				true
			}
			KeyEvent.KEYCODE_E -> { // Email
				launchApp(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL)
				true
			}
			KeyEvent.KEYCODE_A -> { // Assistant (uses a different action)
				launchApp(Intent.ACTION_ASSIST)
				true
			}
			KeyEvent.KEYCODE_S -> { // Messaging
				launchApp(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING )
				true
			}
			KeyEvent.KEYCODE_C -> { // Contacts
				launchApp(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CONTACTS)
				true
			}
			KeyEvent.KEYCODE_B -> { // Browser
				launchApp(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
				true
			}
			KeyEvent.KEYCODE_I -> { // Settings
				launchApp(Settings.ACTION_SETTINGS)
				true
			}
			KeyEvent.KEYCODE_P -> { // Music
				launchApp(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
				true
			}
			KeyEvent.KEYCODE_L -> { // Calendar
				launchApp(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
				true
			}
			// Pick the first, second or third word suggestion, if there is one. These keys are
			// otherwise unused, so they fall through to the normal handling when there is nothing to pick.
			KeyEvent.KEYCODE_F -> suggestionController.applySlot(0)
			KeyEvent.KEYCODE_G -> suggestionController.applySlot(1)
			KeyEvent.KEYCODE_H -> suggestionController.applySlot(2)
			// KeyEvent.KEYCODE_N -> // Notification shade. No standard intent for this.
			// We may be able to use an accessibility service, but it's not a priority for me.
			// Menu and Escape will only work for some apps when sent like this as well.
			else -> false
		}
	}

	/**
	 * Type a character in a number field or a calculator. A field takes it as text, in the order it was typed. A screen
	 * without a field, as many calculators are, only understands key presses, which [sendKeyChar] sends for digits and
	 * the system makes of the other characters.
	 */
	private fun typeNumber(character: Char) {
		if (currentInputEditorInfo?.inputType == InputType.TYPE_NULL) {
			sendKeyChar(character)
		} else {
			currentInputConnection?.commitText(character.toString(), 1)
		}
	}

	/**
	 * Send a key press or release.
	 */
	private fun sendKey(code: Int, original: KeyEvent, pressed: Boolean) {
		val newState = enhancedMetaState(original)
		forceMatchMetaState(original, newState, pressed)
		currentInputConnection?.sendKeyEvent(makeKeyEvent(original, code, newState, if(pressed) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, InputDevice.SOURCE_KEYBOARD))
		forceMatchMetaState(original, newState, false)
	}

	/**
	 * Send a character, possibly uppercased depending on the Shift modifier.
	 */
	private fun sendCharacter(str: String, strict: Boolean = false) {
		var text = str
		if (!strict && (shift.get() || autoCaps)) {
			text = text.uppercase(Locale.getDefault())
		}
		currentInputConnection?.commitText(text, 1)
	}

	private fun simulateKeyTap(code: Int, original: KeyEvent, metaState: Int) {
		if (code == KeyEvent.KEYCODE_PICTSYMBOLS) {
			if (!emojiMeta.skipKeyUp()) {
				showEmojiPicker()
				emojiMeta.reset()
			}
			return
		} else if (code == KeyEvent.KEYCODE_VOICE_ASSIST) {
			startVoiceInput()
			dotCtrl.reset()
			return
		}
		val event = makeKeyEvent(original, code, metaState, original.action, original.source, original.deviceId)
		if (sym.get()) {
			onSymKey(event, true)
			onSymKey(event, false)
		} else {
			val charInt = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD).get(code, 0)
			if (multipress.overrideAltKeys && charInt != 0) {
				currentInputConnection?.commitText(charInt.toChar().toString(), 1)
				return
			}
			sendKey(code, event, true)
			sendKey(code, event, false)
		}
	}

	/**
	 * Forcefully match the metastate by pressing any missing modifier keys.
	 */
	private fun forceMatchMetaState(original: KeyEvent, enhanced: Int, pressed: Boolean) {
		val origMeta = original.metaState
		for ((metaOn, metaKey) in forceModifierPairs) {
			if (origMeta and metaOn == 0 && enhanced and metaOn != 0) {
				currentInputConnection?.sendKeyEvent(makeKeyEvent(original, metaKey, enhanced, if(pressed) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, InputDevice.SOURCE_KEYBOARD))
			}
		}
	}

	/**
	 * Make the device vibrate.
	 */
	private fun vibrate() {
		vibrator.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
	}

	fun updateModStateIcon() {
		updateStatusIconIfNeeded(true)
	}

	/**
	 * Update the icon in the status bar according to modifier states.
	 */
	private fun updateStatusIconIfNeeded(force: Boolean = false) {
		val shiftState = shift.get()
		val altState = alt.get()
		val symState = sym.get()
		val ctrlState = dotCtrl.get()
		val autoCapsState = autoCaps
		val metaState = emojiMeta.get()
		val cyrillicState = cyrillicLayer.isActive()
		val koreanState = koreanInput.isActive()
		if(force || symState != lastSym || altState != lastAlt || shiftState != lastShift || autoCapsState != lastAutoCaps || ctrlState != lastDotCtrl || metaState != lastEmojiMeta || cyrillicState != lastCyrillicLayer || koreanState != lastKoreanInput) {
			if(sym.get()) {
				if (shift.get()) {
					showStatusIcon(R.drawable.symshift)
				} else {
					showStatusIcon(R.drawable.sym)
				}
			} else if(emojiMeta.get()) {
				showStatusIcon(R.drawable.meta)
			} else if (dotCtrl.get()) {
				showStatusIcon(R.drawable.ctrl)
			} else if(cyrillicLayer.isActive() && numberMode == null) {
				if(shift.get() || autoCaps)
					showStatusIcon(if (alt.get()) R.drawable.cyrillicshiftalt else R.drawable.cyrillicshift)
				else
					showStatusIcon(if (alt.get()) R.drawable.cyrillicalt else R.drawable.cyrillic)
			} else if(alt.get()) {
				showStatusIcon(if (alt.isLocked()) R.drawable.altlock else R.drawable.alt)
			} else if(shift.get()) {
				showStatusIcon(if(shift.isLocked()) R.drawable.shiftlock else R.drawable.shift)
			} else if(autoCaps) {
				showStatusIcon(R.drawable.caps)
			} else if(numberMode != null) {
				// Numbers are typed as if Alt were locked.
				showStatusIcon(R.drawable.altlock)
			} else {
				hideStatusIcon()
			}
			updateToolbarModifiers()
		}
		lastShift = shiftState
		lastAlt = altState
		lastSym = symState
		lastDotCtrl = ctrlState
		lastAutoCaps = autoCapsState
		lastEmojiMeta = metaState
		lastCyrillicLayer = cyrillicState
		lastKoreanInput = koreanState
	}

	/**
	 * Show every active modifier in the toolbar, unlike the status bar icon which can only show one.
	 */
	private fun updateToolbarModifiers() {
		val row = stripModifierRow ?: return
		row.removeAllViews()

		fun addIcon(iconResId: Int, description: String) {
			val icon = layoutInflater.inflate(R.layout.toolbar_modifier_icon, row, false) as ImageView
			icon.setImageResource(iconResId)
			icon.contentDescription = description
			row.addView(icon)
		}

		if (koreanInput.isActive()) {
			val badge = layoutInflater.inflate(R.layout.toolbar_modifier_text, row, false) as TextView
			badge.text = "한"
			badge.contentDescription = "Korean input"
			row.addView(badge)
		}
		if (cyrillicLayer.isActive()) addIcon(R.drawable.cyrillic, "Cyrillic layer")
		if (sym.get()) addIcon(R.drawable.sym, "Sym")
		if (emojiMeta.get()) addIcon(R.drawable.meta, "Meta")
		if (dotCtrl.get()) addIcon(R.drawable.ctrl, "Ctrl")
		if (alt.get()) addIcon(if (alt.isLocked()) R.drawable.altlock else R.drawable.alt, "Alt")
		if (shift.get()) addIcon(if (shift.isLocked()) R.drawable.shiftlock else R.drawable.shift, "Shift")
		if (autoCaps) addIcon(R.drawable.caps, "Caps")
		if (numberMode != null) addIcon(R.drawable.altlock, "Numbers")
	}

	/**
	 * Update the Shift modifier state for auto-capitalization.
	 */
	private fun updateAutoCapitalization() {
		if(!autoCapitalize) {
			return
		}
		if(currentInputEditorInfo == null || currentInputConnection == null) {
			return
		}

		if(currentInputConnection.getCursorCapsMode(TextUtils.CAP_MODE_SENTENCES) > 0 && canUseSuggestions(currentInputEditorInfo)) {
			autoCaps = true
			updateStatusIconIfNeeded()
		}
	}

	/**
	 * Inform modifiers that the "next" key press has been consumed.
	 */
	private fun consumeModifierNext() {
		shift.nextDidConsume()
		alt.nextDidConsume()
		autoCaps = false
		updateStatusIconIfNeeded()
	}

	/**
	 * @return The metaState of the given event, enhanced with our own modifiers.
	 */
	private fun enhancedMetaState(original: KeyEvent): Int {
		var metaState = original.metaState
		if(shift.get()) {
			metaState = metaState or KeyEvent.META_SHIFT_ON
		}
		if(autoCaps) {
			metaState = metaState or KeyEvent.META_CAPS_LOCK_ON
		}
		if(alt.get()) {
			metaState = metaState or KeyEvent.META_ALT_ON
		}
		if (dotCtrl.getModKey() != 0) {
			metaState = metaState or KeyEvent.META_CTRL_ON
		}
		if (emojiMeta.getModKey() != 0) {
			metaState = metaState or KeyEvent.META_META_ON
		}
		// Strip the sym state if it is pressed.
		return metaState and KeyEvent.META_SYM_ON.inv()
	}

	/**
	 * Handle what happens when the SYM modifier has possibly changed.
	 */
	private fun onSymPossiblyChanged() {
		if(sym.get() && !lastSym) {
			if(shift.get() && !shift.isHeld()) {
				shift.reset()
			}
		} else if(!sym.get() && lastSym) {
			hideSymMap()
			updateAutoCapitalization()
		}
	}

	/**
	 * Show the map of the keyboard, at its first page. A tap of Sym opens it, and each tap after that goes on to
	 * the next page (see [onKeyDown]).
	 */
	private fun showSymMap() {
		if (!symMapEnabled || !isInputViewActive || !sym.get()) return
		pickerManager?.showCharacterMap(MapPages.build())
	}

	/** Cancel the map of the keyboard, or hide it if it is showing. */
	private fun hideSymMap() {
		pickerManager?.hideCharacterMap()
	}

	/**
	 * Update values from the preferences.
	 */
	private fun updateFromPreferences() {
		val context = createDeviceProtectedStorageContext()
		val preferences = PreferenceManager.getDefaultSharedPreferences(context)

		showToolbar = preferences.getBoolean("pref_show_toolbar", false)
		this.inputViewStrip?.visibility = if (showToolbar) View.VISIBLE else View.GONE

		// Suggestions are shown in the toolbar, so there is nothing to do when it is hidden.
		suggestionController.enabled = showToolbar && preferences.getBoolean("pref_suggestions", true)
		suggestionController.learnWords = preferences.getBoolean("pref_learn_words", true)
		suggestionController.useCommonWords = preferences.getBoolean("pref_common_words", true)
		suggestionController.dictionaryLanguage = preferences.getString("pref_dictionary_language", "en") ?: "en"
		suggestionController.autoCorrectLevel = AutoCorrectLevel.fromPreference(preferences.getString("pref_autocorrect", "medium"))
		suggestionController.grammarLevel = GrammarLevel.fromPreference(preferences.getString("pref_grammar", "full"))
		suggestionController.autoSpace = preferences.getBoolean("pref_autospace", true)
		suggestionController.splitWords = preferences.getBoolean("pref_split_words", true)
		suggestionController.fixOnEnter = preferences.getBoolean("pref_fix_on_enter", true)
		suggestionController.capitalizeSentences = preferences.getBoolean("AutoCapitalize", true)
		suggestionController.personal = PersonalDictionary.parse(preferences.getString("pref_shortcuts", ""))
		val resetTime = preferences.getLong("pref_learned_words_reset", 0L)
		if (learnedWordsResetTime >= 0 && resetTime > learnedWordsResetTime) {
			suggestionController.clearLearnedWords()
		}
		learnedWordsResetTime = resetTime
		val reloadTime = preferences.getLong("pref_learned_words_reload", 0L)
		if (learnedWordsReloadTime >= 0 && reloadTime > learnedWordsReloadTime) {
			suggestionController.reloadLearnedWords()
		}
		learnedWordsReloadTime = reloadTime

		voiceInput.engine = VoiceInput.Engine.fromPreference(preferences.getString("pref_voice_engine", "google"))

		pickerManager?.applySettings(
			skinTone = preferences.getString("pref_emoji_skin_tone", SkinTone.DEFAULT) ?: SkinTone.DEFAULT,
			clipboardMaxUnpinned = preferences.getInt("pref_clipboard_size", ClipboardHistoryModel.DEFAULT_MAX_UNPINNED),
			clipboardExpireMillis = (preferences.getString("pref_clipboard_expire", "0")?.toLongOrNull() ?: 0L) * 60_000L,
			clipboardSkipSensitive = preferences.getBoolean("pref_clipboard_skip_sensitive", true)
		)

		autoCapitalize = preferences.getBoolean("AutoCapitalize", true)

		val lockThreshold = preferences.getInt("ModifierLockThreshold", 300)
		shift.lockThreshold = lockThreshold
		alt.lockThreshold = lockThreshold
		sym.lockThreshold = lockThreshold

		val nextThreshold = preferences.getInt("ModifierNextThreshold", 350)
		shift.nextThreshold = nextThreshold
		alt.nextThreshold = nextThreshold

		typeNumbers = preferences.getBoolean("pref_auto_numbers", true)
		if (!typeNumbers) setNumberMode(null)

		symMapEnabled = preferences.getBoolean("pref_sym_map", true)
		if (!symMapEnabled) hideSymMap()

		multipress.multipressThreshold = preferences.getInt("MultipressThreshold", 750)
		multipress.ignoreDotSpace = !preferences.getBoolean("DotSpace", true)
		multipress.ignoreFirstLevel = !preferences.getBoolean("UseFirstLevel", false)
		multipress.ignoreConsonantsOnFirstLevel = preferences.getBoolean("FirstLevelOnlyVowels", false)
		multipress.ligaturesEnabled = preferences.getBoolean("pref_enable_ligatures", false)
		// The phone's own alt key map is always replaced by ours.
		multipress.overrideAltKeys = true

		cyrillicLayerToggleEnabled = preferences.getBoolean("pref_enable_cyrillic_layer", false)
		koreanInputToggleEnabled = preferences.getBoolean("pref_enable_korean_input", false)

		// Enforce mutual exclusivity at settings level: if both enabled, disable Cyrillic layer
		if (cyrillicLayerToggleEnabled && koreanInputToggleEnabled) {
			preferences.edit().putBoolean("pref_enable_cyrillic_layer", false).apply()
			cyrillicLayerToggleEnabled = false
		}

		// If Cyrillic feature disabled, also deactivate runtime layer
		if (!cyrillicLayerToggleEnabled && cyrillicLayer.isActive()) {
			cyrillicLayer.deactivate()
		}
		// If Korean feature disabled, also deactivate runtime mode and reset composer
		if (!koreanInputToggleEnabled && koreanInput.isActive()) {
			koreanInput.deactivate()
			hangulComposer.reset(currentInputConnection)
		}

		val templateId = preferences.getString("FirstLevelTemplate", "fr-ext")
		if(templates.containsKey(templateId)) {
			multipress.substitutions[0] = templates[templateId]!!
		}

		dotCtrl.shortPressKeyCode = preferenceToKeyCode(preferences.getString("pref_dotctrl_tap", "period"))
		dotCtrl.longPressKeyCode = preferenceToKeyCode(preferences.getString("pref_dotctrl_long_press", "voice"))
		dotCtrl.modKeyCode = preferenceToKeyCode(preferences.getString("pref_dotctrl_hold", "ctrl"))

		emojiMeta.shortPressKeyCode = preferenceToKeyCode(preferences.getString("pref_emojimeta_tap", "emoji"))
		emojiMeta.longPressKeyCode = preferenceToKeyCode(preferences.getString("pref_emojimeta_long_press", "0"))
		emojiMeta.modKeyCode = preferenceToKeyCode(preferences.getString("pref_emojimeta_hold", "meta"))


		// TODO: Separate modifier and special-key logic and add better handling for sym and right shift.
	}

	private fun preferenceToKeyCode(preferenceValue: String?): Int {
		return when (preferenceValue) {
			"period" -> KeyEvent.KEYCODE_PERIOD
			"voice" -> KeyEvent.KEYCODE_VOICE_ASSIST
			"ctrl" -> KeyEvent.KEYCODE_CTRL_RIGHT
			"emoji" -> KeyEvent.KEYCODE_PICTSYMBOLS
			"0" -> KeyEvent.KEYCODE_0
			"meta" -> KeyEvent.KEYCODE_META_LEFT
			else -> 0 // "none" or any other value
		}
	}

	private fun startVoiceInput() {
		voiceInput.start()
	}

	/**
	 * Launches an application using an Intent.
	 */
	private fun launchApp(action: String, category: String? = null) {
		val intent = Intent(action)
		intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
		if (category != null) {
			intent.addCategory(category)
		}
		try {
			startActivity(intent)
		} catch (e: Exception) {
			// The app isn't there, or can't be opened.
			Log.w(TAG, "Could not open $action $category", e)
		}
	}

	/**
	 * Reset only the Emoji Meta modifier state and refresh the status icon.
	 *
	 * This is used by the picker when it gets dismissed via the emoji button
	 * (or close/back). Without this, if the picker was opened using an
	 * emoji meta shortcut (e.g., emoji + space), the modifier could remain
	 * latched, keeping the keyboard in the shortcut mode.
	 */
	fun resetEmojiMeta() {
		emojiMeta.reset()
		updateStatusIconIfNeeded(true)
	}
}