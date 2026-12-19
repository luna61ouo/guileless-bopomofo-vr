/*
 * Guileless Bopomofo
 * Copyright (C) 2025.  YOU, Hui-Hong <hiroshi@miyabi-hiroshi.com>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.ghostsinthelab.apps.guilelessbopomofo

import android.content.SharedPreferences
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.IBinder
import android.text.InputType
import android.util.Log
import android.view.KeyEvent
import android.view.KeyEvent.ACTION_DOWN
import android.view.KeyEvent.ACTION_UP
import android.view.KeyEvent.KEYCODE_A
import android.view.KeyEvent.KEYCODE_C
import android.view.KeyEvent.KEYCODE_DPAD_LEFT
import android.view.KeyEvent.KEYCODE_DPAD_RIGHT
import android.view.KeyEvent.KEYCODE_ENTER
import android.view.KeyEvent.KEYCODE_GRAVE
import android.view.KeyEvent.KEYCODE_I
import android.view.KeyEvent.KEYCODE_R
import android.view.KeyEvent.KEYCODE_SHIFT_LEFT
import android.view.KeyEvent.KEYCODE_SHIFT_RIGHT
import android.view.KeyEvent.KEYCODE_V
import android.view.KeyEvent.KEYCODE_X
import android.view.KeyEvent.KEYCODE_Z
import android.view.KeyEvent.META_SHIFT_ON
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.APP_SHARED_PREFERENCES
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.SAME_HAPTIC_FEEDBACK_TO_FUNCTION_BUTTONS
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_CANDIDATE_SELECTION_KEYS_OPTION
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_ENABLE_FLOATING_IME
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_CONVERSION_ENGINE
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_CONVERSION_ENGINE_WHEN_USING_PHYSICAL_KEYBOARD
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_DISPLAY_ETEN26_QWERTY_LAYOUT
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_DISPLAY_HSU_QWERTY_LAYOUT
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_ENABLE_DOUBLE_TOUCH_IME_SWITCH
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_ENABLE_IME_SWITCH
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_ENABLE_SINGLE_SHIFT_MODE_SWITCH
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_ENABLE_MIXED_INPUT
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_ENABLE_SPACE_AS_SELECTION
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_FULLSCREEN_WHEN_IN_LANDSCAPE
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_FULLSCREEN_WHEN_IN_PORTRAIT
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_HAPTIC_FEEDBACK_STRENGTH
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_KEY_BUTTON_HEIGHT
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_PHRASE_CHOICE_REARWARD
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_PHYSICAL_KEYBOARD_LAYOUT
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.USER_SOFT_KEYBOARD_LAYOUT
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.deviceIsEmulator
import org.ghostsinthelab.apps.guilelessbopomofo.GuilelessBopomofoEnv.physicalKeyboardPresented
import org.ghostsinthelab.apps.guilelessbopomofo.buffers.PreEditBufferTextView
import org.ghostsinthelab.apps.guilelessbopomofo.databinding.ImeLayoutBinding
import org.ghostsinthelab.apps.guilelessbopomofo.enums.DirectionKey
import org.ghostsinthelab.apps.guilelessbopomofo.enums.Layout
import org.ghostsinthelab.apps.guilelessbopomofo.mixed.Dachen
import org.ghostsinthelab.apps.guilelessbopomofo.mixed.MixedAction
import org.ghostsinthelab.apps.guilelessbopomofo.mixed.MixedInput
import org.ghostsinthelab.apps.guilelessbopomofo.enums.SelectionKeys
import org.ghostsinthelab.apps.guilelessbopomofo.events.Events
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.CapsLock
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.Del
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.Down
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.End
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.Enter
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.Escape
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.Home
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.Left
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.LeftAlt
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.PhysicalKeyHandler
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.Right
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.RightShift
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.Space
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.Up
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.VolumeDown
import org.ghostsinthelab.apps.guilelessbopomofo.keys.physical.VolumeUp
import org.ghostsinthelab.apps.guilelessbopomofo.utils.EdgeToEdge
import org.ghostsinthelab.apps.guilelessbopomofo.utils.KeyEventExtension
import org.ghostsinthelab.apps.guilelessbopomofo.utils.Vibratable
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import java.io.File
import kotlin.coroutines.CoroutineContext

class GuilelessBopomofoService : InputMethodService(), CoroutineScope, SharedPreferences.OnSharedPreferenceChangeListener,
    KeyEventExtension, EdgeToEdge {
    private val logTag = "GuilelessBopomofoSvc"
    @Volatile
    private var shiftKeyIsLocked: Boolean = false

    @Volatile
    private var shiftKeyIsActive: Boolean = false

    // Luna Feature 2: single-tap-SHIFT detection — true once SHIFT was combined with another key
    private var shiftConsumed: Boolean = false

    private lateinit var viewBinding: ImeLayoutBinding
    private lateinit var physicalKeyDispatcher: Map<Int, PhysicalKeyHandler>
    private lateinit var sharedPreferences: SharedPreferences
    private val chewingDataFiles = ChewingUtil.listOfDataFiles()

    companion object {
        private const val CANDIDATES_PER_PAGE = 10
        private const val SINGLE_SHIFT_MAX_MS = 200L

        val defaultHapticFeedbackStrength: Int = Vibratable.VibrationStrength.NORMAL.strength

        @Volatile
        var userHapticFeedbackStrength: Int = Vibratable.VibrationStrength.NORMAL.strength
    }

    override fun onCreate() {
        Log.d(logTag, "onCreate()")
        super.onCreate()
        MixedInput.init(applicationContext)

        if (Build.MANUFACTURER == "Google" && Build.BOARD.startsWith("goldfish_")) {
            deviceIsEmulator = true
        }

        // register physical key handlers
        initializePhysicalKeyDispatcher()

        // set Back key disposition
        backDisposition = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            BACK_DISPOSITION_ADJUST_NOTHING
        } else {
            BACK_DISPOSITION_DEFAULT
        }

        sharedPreferences = getSharedPreferences(APP_SHARED_PREFERENCES, MODE_PRIVATE)
        sharedPreferences.registerOnSharedPreferenceChangeListener(this)

        // Initializing Chewing
        try {
            val dataPath = applicationInfo.dataDir
            ChewingUtil.setupChewingData(this, dataPath)
            ChewingBridge.chewing.connect(dataPath)
            ChewingBridge.chewing.context.let {
                Log.d(logTag, "Chewing context ptr: $it")
            }

            applyChewingEngineConfig()
            ChewingBridge.chewing.setChiEngMode(ChiEngMode.CHINESE.mode)
        } catch (exception: UnsatisfiedLinkError) {
            ChewingBridge.chewing.context = 0
            val exceptionDescription: String = getString(R.string.libchewing_init_fail, exception.message)
            Toast.makeText(applicationContext, exceptionDescription, Toast.LENGTH_LONG).show()
            Log.e(logTag, "Failed to load native library", exception)
        } catch (exception: Chewing.ChewingInitException) {
            ChewingBridge.chewing.context = 0
            val exceptionDescription: String = getString(R.string.libchewing_init_fail, exception.message)
            Toast.makeText(applicationContext, exceptionDescription, Toast.LENGTH_LONG).show()
            Log.e(logTag, "Failed to initialize Chewing", exception)
        } catch (exception: java.io.IOException) {
            ChewingBridge.chewing.context = 0
            val exceptionDescription: String = getString(R.string.libchewing_init_fail, exception.message)
            Toast.makeText(applicationContext, exceptionDescription, Toast.LENGTH_LONG).show()
            Log.e(logTag, "Failed to setup Chewing data", exception)
        }

        // Register EventBus after initialization so handlers won't fire on uninitialized state
        EventBus.getDefault().register(this)

        userHapticFeedbackStrength =
            sharedPreferences.getInt(USER_HAPTIC_FEEDBACK_STRENGTH, defaultHapticFeedbackStrength)
    }


    override fun onCreateCandidatesView(): View? {
        // I want to implement my own candidate selection UI
        Log.d(logTag, "onCreateCandidatesView()")
        return null
    }

    // Disable fullscreen mode when device's orientation is landscape
    override fun onEvaluateFullscreenMode(): Boolean {
        Log.d(logTag, "onEvaluateFullscreenMode()")

        if (sharedPreferences.getBoolean(
                USER_FULLSCREEN_WHEN_IN_LANDSCAPE, true
            ) && resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        ) {
            Log.d(logTag, "Now on landscape orientation.")
            return true
        }

        if (sharedPreferences.getBoolean(
                USER_FULLSCREEN_WHEN_IN_PORTRAIT, false
            ) && resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        ) {
            Log.d(logTag, "Now on portrait orientation.")
            return true
        }

        return false
    }

    // Luna Feature 5: floating IME — report zero insets so the app window is never
    // resized/panned while typing (the composing/candidate area grows the IME window,
    // which on Quest squeezes the app panel upward and hides its toolbar). Touches are
    // confined to the actual keyboard view; everything above it passes through.
    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        if (!sharedPreferences.getBoolean(USER_ENABLE_FLOATING_IME, true)) return
        if (!::viewBinding.isInitialized) return
        val decorHeight = window?.window?.decorView?.height ?: return
        val root = viewBinding.root
        val location = IntArray(2)
        root.getLocationInWindow(location)
        outInsets.contentTopInsets = decorHeight
        outInsets.visibleTopInsets = decorHeight
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
        outInsets.touchableRegion.set(
            location[0], location[1], location[0] + root.width, location[1] + root.height
        )
    }

    override fun onCreateInputView(): View {
        Log.d(logTag, "onCreateInputView()")
        viewBinding = ImeLayoutBinding.inflate(this.layoutInflater)

        applyInputViewBottomEdgeWithGradient(viewBinding.root, viewBinding.imeBottomGradientSpacer)

        return viewBinding.root
    }

    override fun onInitializeInterface() {
        Log.d(logTag, "onInitializeInterface()")
        super.onInitializeInterface()
    }

    override fun onEvaluateInputViewShown(): Boolean {
        Log.d(logTag, "onEvaluateInputViewShown()")
        super.onEvaluateInputViewShown()
        // always show the input view whether physical keyboard is connected or not
        return true
    }

    override fun onBindInput() {
        Log.d(logTag, "onBindInput()")
        super.onBindInput()
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        Log.d(logTag, "onStartInput()")
        super.onStartInput(attribute, restarting)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        Log.d(logTag, "onStartInputView()")

        // detect if physical keyboard is presented
        physicalKeyboardPresented =
            (resources.configuration.keyboard == Configuration.KEYBOARD_QWERTY) && (resources.configuration.hardKeyboardHidden ==
                    Configuration.HARDKEYBOARDHIDDEN_NO) && (!deviceIsEmulator)

        // re-apply the conversion engine to match the just-detected keyboard state
        applyConversionEngine()

        val inputType = info?.inputType?.and(InputType.TYPE_MASK_CLASS)
        // if the input type is phone or number, switch to symbol (alphanumeric) mode
        when (inputType) {
            InputType.TYPE_CLASS_PHONE, InputType.TYPE_CLASS_NUMBER -> {
                ChewingBridge.chewing.setChiEngMode(ChiEngMode.SYMBOL.mode)
            }
        }

        MixedInput.composer?.reset()
        viewBinding.keyboardPanel.switchToLayout(Layout.MAIN)
        EventBus.getDefault().post(Events.UpdateBufferViews())
    }

    override fun onFinishInput() {
        super.onFinishInput()
        MixedInput.composer?.reset()
        Log.d(logTag, "onFinishInput()")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(logTag, "onDestroy()")
        sharedPreferences.unregisterOnSharedPreferenceChangeListener(this)
        try {
            ChewingBridge.chewing.delete()
        } catch (e: Exception) {
            Log.e(logTag, "Failed to cleanup Chewing context", e)
        }
        EventBus.getDefault().unregister(this)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        Log.d(logTag, "onKeyDown()")

        if (!isInputViewShown) {
            return super.onKeyDown(keyCode, event)
        }

        // have to make Back key work as is at very first, or some back operations will be blocked
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            Log.d(logTag, "Back key pressed")
            this@GuilelessBopomofoService.requestHideSelf(0)
            return super.onKeyDown(keyCode, event)
        }

        assureViewBindingInitialized()

        // Luna Feature 2: track whether SHIFT was combined with another key (for single-tap detection)
        if (keyCode == KEYCODE_SHIFT_LEFT || keyCode == KEYCODE_SHIFT_RIGHT) {
            shiftConsumed = false
        } else if (event?.isShiftPressed == true) {
            shiftConsumed = true
        }

        // Luna: ALT/SHIFT/CTRL + ENTER -> passthrough so the app handles modified-enter
        // (editor/Discord = newline; terminal/TUI = its own convention). Plain ENTER untouched.
        if (keyCode == KEYCODE_ENTER && event != null &&
            (event.isAltPressed || event.isShiftPressed || event.isCtrlPressed)
        ) {
            return super.onKeyDown(keyCode, event)
        }

        // Luna mixed input: Space / Enter / Backspace act on the English buffer first.
        if (event != null && handleMixedFunctionKey(keyCode, event)) {
            return true
        }

        // handles physical functional keys
        val handler = physicalKeyDispatcher[keyCode]
        if (handler != null) {
            if (handler.onKeyDown(this, keyCode, event)) {
                return true // Event was handled by our specific class
            }
        }

        // handles printing (character) keys
        if (event != null && event.isPrintingKey) {
            // if a printing key has been pressed, assume that user have a physical keyboard connected anyway...
            val wasPhysicalKeyboardPresented = physicalKeyboardPresented
            physicalKeyboardPresented = true
            if (!wasPhysicalKeyboardPresented) {
                applyConversionEngine()
            }
            onPrintingKeyDown(event)
            return true
        }

        // pass-through other KeyEvent, or we will make some physical keys like volume keys invalid
        if (event != null) {
            currentInputConnection?.sendKeyEvent(event)
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        Log.d(logTag, "onKeyUp()")

        if (!isInputViewShown) {
            return super.onKeyUp(keyCode, event)
        }

        if (keyCode == KeyEvent.KEYCODE_BACK) {
            return super.onKeyUp(keyCode, event)
        }

        assureViewBindingInitialized()

        // Luna Feature 2: single-tap SHIFT (L or R, press+release < 200ms, no other key) toggles 中/英, if enabled.
        // Right SHIFT short-tap = toggle; long-press still triggers RightShift's frequent-candidates (time-distinguished).
        if (keyCode == KEYCODE_SHIFT_LEFT || keyCode == KEYCODE_SHIFT_RIGHT) {
            val heldMs = (event?.eventTime ?: 0L) - (event?.downTime ?: 0L)
            if (sharedPreferences.getBoolean(USER_ENABLE_SINGLE_SHIFT_MODE_SWITCH, GuilelessBopomofoEnv.DEFAULT_ENABLE_SINGLE_SHIFT_MODE_SWITCH) &&
                !shiftConsumed && heldMs in 0..SINGLE_SHIFT_MAX_MS
            ) {
                EventBus.getDefault().post(Events.ToggleKeyboardMainLayoutMode())
            }
            shiftConsumed = false
        }

        // handles physical functional keys
        val handler = physicalKeyDispatcher[keyCode]
        if (handler != null) {
            if (handler.onKeyUp(this, keyCode, event)) {
                return true // Event was handled by our specific class
            }
        }

        if (event?.isPrintingKey == true) {
            // Detect if a candidate had been chosen by user
            viewBinding.keyboardPanel.let {
                if (it.currentLayout == Layout.CANDIDATES) {
                    if (ChewingUtil.candidateWindowClosed()) {
                        it.candidateKeySelected(event)
                    } else {
                        it.renderCandidatesLayout()
                    }
                }
            }
            return true
        }

        return super.onKeyUp(keyCode, event)
    }

    override fun onKeyLongPress(keyCode: Int, event: KeyEvent?): Boolean {
        Log.d(logTag, "onKeyLongPress()")

        if (!isInputViewShown) {
            super.onKeyLongPress(keyCode, event)
            return false
        }

        assureViewBindingInitialized()

        // handles physical functional keys
        val handler = physicalKeyDispatcher[keyCode]
        if (handler != null) {
            if (handler.onKeyLongPress(this, keyCode, event)) {
                return true // Event was handled by our specific class
            }
        }

        return super.onKeyLongPress(keyCode, event)
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        Log.d(logTag, "onWindowHidden()")
        flushUserDictIfDirty()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        Log.d(logTag, "onWindowShown()")
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        physicalKeyboardPresented = false
        // restore the soft-keyboard conversion engine for the next session
        if (ChewingBridge.chewing.context != 0L) {
            applyConversionEngine()
        }
        Log.d(logTag, "onFinishInputView()")
    }

    // Engine options reset on every chewing connect(); shared by onCreate and the
    // user-dictionary flush reconnect below.
    private fun applyChewingEngineConfig() {
        if (sharedPreferences.getBoolean(USER_ENABLE_SPACE_AS_SELECTION, true)) {
            ChewingBridge.chewing.setSpaceAsSelection(1)
        }

        if (sharedPreferences.getBoolean(USER_PHRASE_CHOICE_REARWARD, false)) {
            ChewingBridge.chewing.setPhraseChoiceRearward(1)
        }

        // set conversion engine (traditional, fuzzy or default (chewing))
        applyConversionEngine()

        ChewingBridge.chewing.setCandPerPage(CANDIDATES_PER_PAGE)
        ChewingBridge.chewing.configSetInt("chewing.sort_candidates_by_frequency", 1)

        sharedPreferences.getString(
            USER_CANDIDATE_SELECTION_KEYS_OPTION, SelectionKeys.NUMBER_ROW.set
        )?.let {
            ChewingBridge.chewing.setSelKey(SelectionKeys.valueOf(it).keys, CANDIDATES_PER_PAGE)
        }
    }

    // Luna Feature 4: libchewing 0.13 only writes the user dictionary (learned
    // character/phrase choices) to disk on a graceful chewing_delete(). On Quest the
    // IME service is usually killed without onDestroy(), so selections were never
    // persisted. Flush by delete+reconnect at a safe moment: keyboard hidden, buffers
    // empty, and only when something was committed since the last flush.
    private fun flushUserDictIfDirty() {
        if (!ChewingUtil.userDictDirty) return
        if (ChewingBridge.chewing.context == 0L) return
        if (ChewingUtil.anyBufferIsNotEmpty()) return
        try {
            val chiEngMode = ChewingBridge.chewing.getChiEngMode()
            val shapeMode = ChewingBridge.chewing.getShapeMode()
            val kbType = ChewingBridge.chewing.getKBType()
            ChewingBridge.chewing.delete()
            ChewingBridge.chewing.context = 0
            ChewingBridge.chewing.connect(applicationInfo.dataDir)
            applyChewingEngineConfig()
            ChewingBridge.chewing.setChiEngMode(chiEngMode)
            ChewingBridge.chewing.setShapeMode(shapeMode)
            ChewingBridge.chewing.setKBType(kbType)
            ChewingUtil.userDictDirty = false
            Log.d(logTag, "user dictionary flushed to disk")
        } catch (e: Exception) {
            Log.e(logTag, "Failed to flush user dictionary", e)
        }
    }

    private fun applyConversionEngine() {
        val key = if (physicalKeyboardPresented)
            USER_CONVERSION_ENGINE_WHEN_USING_PHYSICAL_KEYBOARD
        else
            USER_CONVERSION_ENGINE
        val mode = sharedPreferences.getInt(
            key, ConversionEngines.CHEWING_CONVERSION_ENGINE.mode
        )
        ChewingBridge.chewing.configSetInt("chewing.conversion_engine", mode)
    }

    private fun initializePhysicalKeyDispatcher() {
        physicalKeyDispatcher = mapOf(
            KeyEvent.KEYCODE_DPAD_DOWN to Down(),
            KeyEvent.KEYCODE_DPAD_UP to Up(),
            KeyEvent.KEYCODE_DPAD_LEFT to Left(),
            KeyEvent.KEYCODE_DPAD_RIGHT to Right(),
            KeyEvent.KEYCODE_ALT_LEFT to LeftAlt(),
            KeyEvent.KEYCODE_SHIFT_RIGHT to RightShift(),
            KeyEvent.KEYCODE_ENTER to Enter(),
            KeyEvent.KEYCODE_SPACE to Space(),
            KeyEvent.KEYCODE_ESCAPE to Escape(),
            KeyEvent.KEYCODE_DEL to Del(),
            KeyEvent.KEYCODE_CAPS_LOCK to CapsLock(),
            KeyEvent.KEYCODE_MOVE_END to End(),
            KeyEvent.KEYCODE_MOVE_HOME to Home(),
            KeyEvent.KEYCODE_VOLUME_UP to VolumeUp(),
            KeyEvent.KEYCODE_VOLUME_DOWN to VolumeDown(),
            // Add more mappings here for each physical key you want to handle separately
        )
    }

    // handles both physical and virtual printing key-down events, routes to chewing.handleDefault()
    private fun onPrintingKeyDown(event: KeyEvent) {
        Log.d(logTag, "onPrintingKeyDown()")

        // Switch to compact layout if physical keyboard is present and current layout is not compact.
        // Skip while the candidates window is shown (e.g. the `‵` symbol picker): a printing key here
        // is a selection key, and switching away would tear down the candidates view before onKeyUp()
        // can render the next-level list, leaving sub-menus invisible (still effective in libchewing).
        if (physicalKeyboardPresented &&
            viewBinding.keyboardPanel.currentLayout != Layout.COMPACT &&
            viewBinding.keyboardPanel.currentLayout != Layout.CANDIDATES
        ) {
            viewBinding.keyboardPanel.switchToCompactLayout()
        }

        if (handleNumPadKey(event)) return
        if (handleGraveKeyForSymbols(event)) return
        if (handleAltIForImePicker(event)) return

        var keyPressed: Char = event.unicodeChar.toChar()

        if (shiftKeyIsActive) {
            currentInputConnection?.sendKeyEvent(KeyEvent(ACTION_DOWN, KEYCODE_SHIFT_LEFT))
            keyPressed = event.getUnicodeChar(META_SHIFT_ON).toChar()
        }

        // Luna Feature 1: CTRL + symbol/number -> full-width Chinese punctuation (mirrors physical-SHIFT).
        // Guard !isLetter so CTRL+A/C/V/X/Z/R editing shortcuts still fall through to handleCtrlKeySequence().
        if (event.isCtrlPressed && !keyPressed.isLetter()) {
            val shifted = event.getUnicodeChar(META_SHIFT_ON)
            if (shifted != 0) {
                keyPressed = shifted.toChar()
                ChewingBridge.chewing.handleDefault(keyPressed)
                EventBus.getDefault().post(Events.UpdateBufferViews())
                EventBus.getDefault().post(Events.UpdateCursorPosition())
                return
            }
        }

        if (handleCtrlKeySequence(event)) return

        if (handleMixedChar(event, keyPressed)) {
            releaseShiftKeyIfNeeded()
            return
        }

        // If in candidate selection window, the selection keys have to be mapped to DVORAK layout
        // TODO: This should be resolved in the future, in libchewing.
        if (ChewingBridge.chewing.getKBString() == BopomofoPhysicalKeyboards.KB_DVORAK_HSU.layout && viewBinding.keyboardPanel.currentLayout == Layout.CANDIDATES) {
            keyPressed = ChewingUtil.qwertyToDvorakKeyMapping(keyPressed)
        }

        // Luna Feature 3: if this key completed a syllable that has no matching character,
        // libchewing drops it silently — restore it so it stays visible like Microsoft Zhuyin.
        val syllableSnapshot = ChewingUtil.snapshotSyllable()
        ChewingBridge.chewing.handleDefault(keyPressed)
        ChewingUtil.restoreSyllableIfSwallowed(syllableSnapshot)
        EventBus.getDefault().post(Events.UpdateBufferViews())
        EventBus.getDefault().post(Events.UpdateCursorPosition())

        releaseShiftKeyIfNeeded()
    }

    private fun handleNumPadKey(event: KeyEvent): Boolean {
        if (!event.isNumPadKey()) return false
        currentInputConnection?.sendKeyEvent(event)
        EventBus.getDefault().post(Events.UpdateBufferViews())
        return true
    }

    private fun handleGraveKeyForSymbols(event: KeyEvent): Boolean {
        if (event.keyCode == KEYCODE_GRAVE && ChewingBridge.chewing.getChiEngMode() == ChiEngMode.CHINESE.mode && !event.isShiftPressed) {
            viewBinding.keyboardPanel.switchToLayout(Layout.SYMBOLS)
            return true
        }
        return false
    }

    private fun handleAltIForImePicker(event: KeyEvent): Boolean {
        if (event.keyCode == KEYCODE_I && event.isAltPressed) {
            (this.getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager)?.showInputMethodPicker()
            return true
        }
        return false
    }

    private fun handleCtrlKeySequence(event: KeyEvent): Boolean {
        if (!event.isCtrlPressed) return false
        currentInputConnection?.apply {
            when (event.keyCode) {
                KEYCODE_A -> performContextMenuAction(android.R.id.selectAll)
                KEYCODE_Z -> performContextMenuAction(android.R.id.undo)
                KEYCODE_X -> performContextMenuAction(android.R.id.cut)
                KEYCODE_C -> performContextMenuAction(android.R.id.copy)
                KEYCODE_V -> performContextMenuAction(android.R.id.paste)
                KEYCODE_R -> performContextMenuAction(android.R.id.redo)
            }
        }
        return true
    }

    // ---- Luna mixed input（中英混打，規則見 FORK-NOTES.md 第 9 項）----
    private fun mixedActive(): Boolean =
        MixedInput.composer != null &&
            sharedPreferences.getBoolean(USER_ENABLE_MIXED_INPUT, false) &&
            physicalKeyboardPresented &&
            ChewingBridge.chewing.getChiEngMode() == ChiEngMode.CHINESE.mode &&
            ChewingBridge.chewing.getKBString() == BopomofoPhysicalKeyboards.KB_DEFAULT.layout &&
            viewBinding.keyboardPanel.currentLayout != Layout.CANDIDATES &&
            viewBinding.keyboardPanel.currentLayout != Layout.SYMBOLS

    private fun handleMixedChar(event: KeyEvent, c: Char): Boolean {
        if (event.isAltPressed || event.isMetaPressed || !mixedActive()) return false
        val composer = MixedInput.composer ?: return false
        // 緩衝區空的時候，標點交給原本的流程（Shift+符號 → 全形中文標點）
        if (composer.isEmpty && c !in Dachen.keyToSymbol && !c.isLetterOrDigit()) return false
        // 保險：注音區還有半個音時走原流程
        if (ChewingBridge.chewing.bopomofoStringStatic().isNotEmpty()) return false
        return applyMixedAction(composer.onChar(c))
    }

    private fun handleMixedFunctionKey(keyCode: Int, event: KeyEvent): Boolean {
        if (event.isAltPressed || event.isShiftPressed || event.isCtrlPressed) return false
        if (keyCode != KeyEvent.KEYCODE_SPACE && keyCode != KEYCODE_ENTER && keyCode != KeyEvent.KEYCODE_DEL) return false
        if (!mixedActive()) return false
        val composer = MixedInput.composer ?: return false
        if (composer.isEmpty) return false
        val action = when (keyCode) {
            KeyEvent.KEYCODE_SPACE -> composer.onSpace()
            KEYCODE_ENTER -> composer.onEnter()
            else -> composer.onBackspace()
        }
        return applyMixedAction(action)
    }

    private fun applyMixedAction(action: MixedAction): Boolean {
        when (action) {
            is MixedAction.Pending -> {}
            is MixedAction.Convert -> action.syllable.keys.forEach {
                if (it == ' ') ChewingBridge.chewing.handleSpace() else ChewingBridge.chewing.handleDefault(it)
            }
            is MixedAction.CommitText -> {
                commitChewingPreeditNow()
                currentInputConnection?.commitText(action.text, 1)
            }
            MixedAction.PassThrough -> return false
        }
        EventBus.getDefault().post(Events.UpdateBufferViews())
        EventBus.getDefault().post(Events.UpdateCursorPosition())
        return true
    }

    /** 已轉好的中文要先同步送出，英文才會接在後面（UpdateBufferViews 是非同步的）。 */
    private fun commitChewingPreeditNow() {
        val chewing = ChewingBridge.chewing
        if (chewing.commitCheck() == 1) {
            currentInputConnection?.commitText(chewing.commitString(), 1)
            chewing.ack()
        }
        if (chewing.bufferLen() == 0) return
        chewing.commitPreeditBuf()
        if (chewing.commitCheck() == 1) {
            currentInputConnection?.commitText(chewing.commitString(), 1)
            chewing.ack()
            ChewingUtil.userDictDirty = true
        }
    }

    private fun releaseShiftKeyIfNeeded() {
        if (shiftKeyIsActive && !shiftKeyIsLocked) {
            Log.d(logTag, "Release Shift key")
            viewBinding.keyboardPanel.releaseShiftKey()
            currentInputConnection?.sendKeyEvent(KeyEvent(ACTION_UP, KEYCODE_SHIFT_LEFT))
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onUpdateBufferViews(event: Events.UpdateBufferViews) {
        Log.d(logTag, event::class.simpleName ?: "Event")
        viewBinding.apply {
            launch { textViewPreEditBuffer.update() }
            launch { textViewBopomofoBuffer.update() }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onUpdateCursorPosition(event: Events.UpdateCursorPosition) {
        Log.d(logTag, event::class.simpleName ?: "Event")
        viewBinding.textViewPreEditBuffer.updateCursorPosition()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onUpdateCursorPositionToBegin(event: Events.UpdateCursorPositionToBegin) {
        Log.d(logTag, event::class.simpleName ?: "Event")
        viewBinding.textViewPreEditBuffer.updateCursorPositionToBegin()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onUpdateCursorPositionToEnd(event: Events.UpdateCursorPositionToEnd) {
        Log.d(logTag, event::class.simpleName ?: "Event")
        viewBinding.textViewPreEditBuffer.updateCursorPositionToEnd()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSwitchToLayout(event: Events.SwitchToLayout) {
        viewBinding.apply {
            keyboardPanel.switchToLayout(event.layout)
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onRequestHideIme(event: Events.RequestHideIme) {
        viewBinding.keyboardPanel.apply {
            if (this.currentLayout in listOf(
                    Layout.MAIN, Layout.COMPACT, Layout.QWERTY
                )
            ) {
                this@GuilelessBopomofoService.requestHideSelf(0)
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onExitKeyboardSubLayouts(event: Events.ExitKeyboardSubLayouts) {
        Log.d(logTag, event::class.simpleName ?: "Event")
        viewBinding.keyboardPanel.apply {
            if (this.currentLayout in listOf(
                    Layout.SYMBOLS, Layout.CANDIDATES
                )
            ) {
                ChewingBridge.chewing.candClose()
                // reset last cursor position
                this.lastChewingCursor = 0
                this.switchToLayout(Layout.MAIN)
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onCommitTextInChewingCommitBuffer(event: Events.CommitTextInChewingCommitBuffer) {
        Log.d(logTag, event::class.simpleName ?: "Event")
        currentInputConnection?.commitText(
            ChewingBridge.chewing.commitString(), 1
        )
        ChewingUtil.userDictDirty = true
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSwitchToNextInputMethod(event: Events.SwitchToNextInputMethod) {
        Log.d(logTag, event::class.simpleName ?: "Event")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            switchToNextInputMethod(false)
        } else {
            // backward compatibility, support IME switch on legacy devices
            val imm = applicationContext.getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                ?: return
            val imeToken: IBinder? = viewBinding.root.windowToken
            @Suppress("DEPRECATION") imm.switchToNextInputMethod(imeToken, false)
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSendDownUpKeyEvents(event: Events.SendDownUpKeyEvents) {
        sendDownUpKeyEvents(event.keycode)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onCandidateButtonSelected(event: Events.CandidateButtonSelected) {
        viewBinding.keyboardPanel.candidateButtonSelected(event.candidate)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onPrintingKeyDown(event: Events.PrintingKeyDown) {
        event.characterKey.keyCodeString?.let { keycodeString ->
            val keyEvent = KeyEvent(
                ACTION_DOWN, KeyEvent.keyCodeFromString(keycodeString)
            )
            this@GuilelessBopomofoService.onPrintingKeyDown(keyEvent)
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onUpdateShiftKeyState(event: Events.UpdateShiftKeyState) {
        shiftKeyIsActive = event.isActive
        shiftKeyIsLocked = event.isLocked
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onToggleKeyboardMainLayoutMode(event: Events.ToggleKeyboardMainLayoutMode) {
        Log.d(logTag, event::class.simpleName ?: "Event")
        // Always reset Shift state when switching main layouts.
        viewBinding.keyboardPanel.releaseShiftKey()
        currentInputConnection?.sendKeyEvent(KeyEvent(ACTION_UP, KEYCODE_SHIFT_LEFT))
        viewBinding.keyboardPanel.toggleMainLayoutMode()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onToggleFullOrHalfWidthMode(event: Events.ToggleFullOrHalfWidthMode) {
        var shapeMode: String = ""
        when (ChewingBridge.chewing.getShapeMode()) {
            ShapeMode.HALF.mode -> {
                ChewingBridge.chewing.setShapeMode(ShapeMode.FULL.mode)
                shapeMode = getString(R.string.full_width_mode)
            }

            ShapeMode.FULL.mode -> {
                ChewingBridge.chewing.setShapeMode(ShapeMode.HALF.mode)
                shapeMode = getString(R.string.half_width_mode)
            }
        }

        if (viewBinding.keyboardPanel.currentLayout == Layout.COMPACT) {
            viewBinding.keyboardPanel.setShapeMode(shapeMode)
        } else {
            Toast.makeText(
                applicationContext, getString(R.string.shape_mode_changed, shapeMode), Toast.LENGTH_SHORT
            ).show()
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onEnterKeyDownWhenBufferIsEmpty(event: Events.EnterKeyDownWhenBufferIsEmpty) {
        Log.d(logTag, event::class.simpleName ?: "Event")

        var multiLineEditText = false

        currentInputEditorInfo?.apply {
            // Is it a multiple line text field?
            if ((this.inputType and InputType.TYPE_MASK_CLASS and InputType.TYPE_CLASS_TEXT) == InputType.TYPE_CLASS_TEXT) {
                if ((this.inputType and InputType.TYPE_MASK_FLAGS and InputType.TYPE_TEXT_FLAG_MULTI_LINE) == InputType.TYPE_TEXT_FLAG_MULTI_LINE) {
                    multiLineEditText = true
                }
            }

            // Just do as press Enter, never care about the defined action if we are now in a multiple line text field
            if (multiLineEditText) {
                this@GuilelessBopomofoService.sendDownUpKeyEvents(KEYCODE_ENTER)
                return
            }

            when (val imeAction = (this.imeOptions and EditorInfo.IME_MASK_ACTION)) {
                EditorInfo.IME_ACTION_GO, EditorInfo.IME_ACTION_NEXT, EditorInfo.IME_ACTION_SEARCH, EditorInfo.IME_ACTION_SEND -> {
                    // The current EditText has a specified android:imeOptions attribute.
                    this@GuilelessBopomofoService.currentInputConnection?.performEditorAction(
                        imeAction
                    )
                }

                else -> {
                    // The current EditText has no android:imeOptions attribute, or I don't want to make it act as is.
                    this@GuilelessBopomofoService.sendDownUpKeyEvents(KEYCODE_ENTER)
                }
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onDirectionKeyDown(event: Events.DirectionKeyDown) {
        if (ChewingBridge.chewing.bufferLen() > 0) {
            viewBinding.textViewPreEditBuffer.cursorMovedBy(PreEditBufferTextView.CursorMovedFrom.PHYSICAL_KEYBOARD)
        } else {
            if (ChewingUtil.candidateWindowClosed()) {
                when (event.direction) {
                    DirectionKey.LEFT -> {
                        sendDownUpKeyEvents(KEYCODE_DPAD_LEFT)
                    }

                    DirectionKey.RIGHT -> {
                        sendDownUpKeyEvents(KEYCODE_DPAD_RIGHT)
                    }
                }
            }
        }

        // toggle to next page of candidates
        viewBinding.keyboardPanel.apply {
            if (this.currentLayout == Layout.CANDIDATES && ChewingUtil.candidateWindowOpened()) {
                this.renderCandidatesLayout()
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        Log.d(logTag, "onConfigurationChanged()")
        super.onConfigurationChanged(newConfig)
        assureViewBindingInitialized()

        if (isInputViewShown) {
            Log.d(logTag, "onConfigurationChanged(): refresh the input view.")
            // toggle main layout automatically between physical keyboard being connected and disconnected
            viewBinding.keyboardPanel.switchToLayout(Layout.MAIN)
            // there will be a short (time) window that InputMethod.hideSoftInput() will be called when user turn own physical keyboard on/off,
            // so have to call showWindow() here to make the soft input visible:
            showWindow(true)
        }

        if (physicalKeyboardPresented) {
            viewBinding.keyboardPanel.switchToCompactLayout()
        }
    }

    private fun assureViewBindingInitialized() {
        Log.d(logTag, "assureViewBindingInitialized()")
        if (!this@GuilelessBopomofoService::viewBinding.isInitialized) {
            Log.d(logTag, "initialize viewBinding")
            setInputView(onCreateInputView())
        }
    }

    // triggered if any sharedPreference has been changed
    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (key == USER_ENABLE_MIXED_INPUT) MixedInput.composer?.reset()
        when (key) {
            // Reload the main layout
            USER_SOFT_KEYBOARD_LAYOUT,
            USER_PHYSICAL_KEYBOARD_LAYOUT,
            USER_DISPLAY_HSU_QWERTY_LAYOUT,
            USER_DISPLAY_ETEN26_QWERTY_LAYOUT,
            USER_KEY_BUTTON_HEIGHT,
            USER_ENABLE_IME_SWITCH,
            USER_ENABLE_DOUBLE_TOUCH_IME_SWITCH,
                -> {
                if (this@GuilelessBopomofoService::viewBinding.isInitialized) {
                    viewBinding.keyboardPanel.switchToLayout(Layout.MAIN)
                }
            }

            USER_ENABLE_SPACE_AS_SELECTION -> {
                val enabled = sharedPreferences?.getBoolean(key, true) ?: true
                ChewingBridge.chewing.setSpaceAsSelection(if (enabled) 1 else 0)
            }

            USER_PHRASE_CHOICE_REARWARD -> {
                val enabled = sharedPreferences?.getBoolean(key, false) ?: false
                ChewingBridge.chewing.setPhraseChoiceRearward(if (enabled) 1 else 0)
            }

            USER_HAPTIC_FEEDBACK_STRENGTH -> {
                sharedPreferences?.apply {
                    userHapticFeedbackStrength = this.getInt(
                        key, defaultHapticFeedbackStrength
                    )
                }
            }

            // No-op: handled elsewhere (onEvaluateFullscreenMode, Vibratable)
            SAME_HAPTIC_FEEDBACK_TO_FUNCTION_BUTTONS,
            USER_FULLSCREEN_WHEN_IN_LANDSCAPE,
            USER_FULLSCREEN_WHEN_IN_PORTRAIT,
                -> {}

            USER_CANDIDATE_SELECTION_KEYS_OPTION -> {
                sharedPreferences?.getString(
                    key, SelectionKeys.NUMBER_ROW.set
                )?.let {
                    ChewingBridge.chewing.setSelKey(
                        SelectionKeys.valueOf(it).keys, CANDIDATES_PER_PAGE
                    )
                }
            }

            USER_CONVERSION_ENGINE,
            USER_CONVERSION_ENGINE_WHEN_USING_PHYSICAL_KEYBOARD -> {
                applyConversionEngine()
            }
        }
    }

    override val coroutineContext: CoroutineContext
        get() = Dispatchers.Main
}