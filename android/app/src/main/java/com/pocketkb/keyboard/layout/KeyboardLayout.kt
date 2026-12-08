package com.pocketkb.keyboard.layout

/**
 * The layers that the keyboard can show.
 */
enum class KeyboardLayer {
    /** Pure letters, which is what a pinyin IME expects. */
    LETTERS,

    /** Digits and the most common punctuation. */
    SYMBOLS_ONE,

    /** The remaining ASCII punctuation. */
    SYMBOLS_TWO,
}

/**
 * What a key does when it is tapped.
 */
sealed interface KeyAction {

    /** The key does nothing; it only occupies space. */
    data object None : KeyAction

    /**
     * Sends a key press.
     *
     * @param usage the HID usage of the key.
     * @param shifted whether Shift has to be held while the key is down.
     */
    data class Press(val usage: Int, val shifted: Boolean = false) : KeyAction

    /**
     * A sticky modifier key.
     *
     * @param bit the modifier bit, see `HidModifier`.
     * @param usage the HID usage of the modifier.
     */
    data class Modifier(val bit: Int, val usage: Int) : KeyAction

    /** Switches to another layer. */
    data class Layer(val target: KeyboardLayer) : KeyAction
}

/**
 * A single key on the keyboard.
 *
 * @param id stable identifier, unique inside a layout.
 * @param label the text drawn on the key.
 * @param weight the relative width of the key.
 */
data class KeySpec(
    val id: String,
    val label: String,
    val action: KeyAction,
    val weight: Float = 1f,
)

/** One horizontal row of keys. */
data class KeyboardRow(val keys: List<KeySpec>)

/** A complete keyboard layer. */
data class KeyboardLayout(val layer: KeyboardLayer, val rows: List<KeyboardRow>)
