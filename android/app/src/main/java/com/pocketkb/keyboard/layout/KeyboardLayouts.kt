package com.pocketkb.keyboard.layout

import com.pocketkb.keyboard.hid.HidModifier
import com.pocketkb.keyboard.hid.HidUsage

/**
 * The keyboard layouts of the app.
 *
 * The letter layer only contains letters so that a pinyin IME on the host can
 * compose them. Everything else lives on the two symbol layers.
 */
object KeyboardLayouts {

    val LETTERS: KeyboardLayout = KeyboardLayout(
        KeyboardLayer.LETTERS,
        listOf(
            KeyboardRow(letterRow("qwertyuiop").keys),
            KeyboardRow(letterRow("asdfghjkl").keys),
            KeyboardRow(
                listOf(
                    KeySpec(
                        id = "letter_shift",
                        label = "⇧",
                        action = KeyAction.Modifier(HidModifier.LEFT_SHIFT, HidUsage.LEFT_SHIFT),
                        weight = 1.5f,
                    ),
                ) + letterRow("zxcvbnm").keys.map { it.copy(id = "letter_${it.id}") } + listOf(
                    KeySpec(
                        id = "letter_backspace",
                        label = "⌫",
                        action = KeyAction.Press(HidUsage.BACKSPACE),
                        weight = 1.5f,
                    ),
                ),
            ),
            commonRow(layer = KeyboardLayer.LETTERS),
            modifierRow(),
        ),
    )

    val SYMBOLS_ONE: KeyboardLayout = KeyboardLayout(
        KeyboardLayer.SYMBOLS_ONE,
        listOf(
            KeyboardRow(
                listOf(
                    plain("sym1_1", "1", HidUsage.ONE),
                    plain("sym1_2", "2", HidUsage.TWO),
                    plain("sym1_3", "3", HidUsage.THREE),
                    plain("sym1_4", "4", HidUsage.FOUR),
                    plain("sym1_5", "5", HidUsage.FIVE),
                    plain("sym1_6", "6", HidUsage.SIX),
                    plain("sym1_7", "7", HidUsage.SEVEN),
                    plain("sym1_8", "8", HidUsage.EIGHT),
                    plain("sym1_9", "9", HidUsage.NINE),
                    plain("sym1_0", "0", HidUsage.ZERO),
                ),
            ),
            KeyboardRow(
                listOf(
                    shifted("sym1_excl", "!", HidUsage.ONE),
                    shifted("sym1_at", "@", HidUsage.TWO),
                    shifted("sym1_hash", "#", HidUsage.THREE),
                    shifted("sym1_dollar", "$", HidUsage.FOUR),
                    shifted("sym1_percent", "%", HidUsage.FIVE),
                    shifted("sym1_caret", "^", HidUsage.SIX),
                    shifted("sym1_amp", "&", HidUsage.SEVEN),
                    shifted("sym1_star", "*", HidUsage.EIGHT),
                    shifted("sym1_lparen", "(", HidUsage.NINE),
                    shifted("sym1_rparen", ")", HidUsage.ZERO),
                ),
            ),
            KeyboardRow(
                listOf(
                    shifted("sym1_question", "?", HidUsage.SLASH),
                    shifted("sym1_less", "<", HidUsage.COMMA),
                    shifted("sym1_greater", ">", HidUsage.PERIOD),
                    shifted("sym1_tilde", "~", HidUsage.GRAVE),
                    plain("sym1_grave", "`", HidUsage.GRAVE),
                    shifted("sym1_pipe", "|", HidUsage.BACKSLASH),
                    plain("sym1_backslash", "\\", HidUsage.BACKSLASH),
                    plain("sym1_lbracket", "[", HidUsage.LEFT_BRACKET),
                    plain("sym1_rbracket", "]", HidUsage.RIGHT_BRACKET),
                    shifted("sym1_lbrace", "{", HidUsage.LEFT_BRACKET),
                ),
            ),
            commonRow(layer = KeyboardLayer.SYMBOLS_ONE),
            modifierRow(),
        ),
    )

    val SYMBOLS_TWO: KeyboardLayout = KeyboardLayout(
        KeyboardLayer.SYMBOLS_TWO,
        listOf(
            KeyboardRow(
                listOf(
                    shifted("sym2_dquote", "\"", HidUsage.APOSTROPHE),
                    plain("sym2_quote", "'", HidUsage.APOSTROPHE),
                    shifted("sym2_plus", "+", HidUsage.EQUAL),
                    plain("sym2_comma", ",", HidUsage.COMMA),
                    plain("sym2_minus", "-", HidUsage.MINUS),
                    plain("sym2_period", ".", HidUsage.PERIOD),
                    plain("sym2_slash", "/", HidUsage.SLASH),
                    shifted("sym2_colon", ":", HidUsage.SEMICOLON),
                    plain("sym2_semicolon", ";", HidUsage.SEMICOLON),
                    plain("sym2_equal", "=", HidUsage.EQUAL),
                ),
            ),
            KeyboardRow(
                listOf(
                    KeySpec(
                        id = "sym2_underscore",
                        label = "_",
                        action = KeyAction.Press(HidUsage.MINUS, shifted = true),
                        weight = 5f,
                    ),
                    KeySpec(
                        id = "sym2_rbrace",
                        label = "}",
                        action = KeyAction.Press(HidUsage.RIGHT_BRACKET, shifted = true),
                        weight = 5f,
                    ),
                ),
            ),
            KeyboardRow(List(10) { KeySpec(id = "sym2_blank_$it", label = "", action = KeyAction.None) }),
            commonRow(layer = KeyboardLayer.SYMBOLS_TWO),
            modifierRow(),
        ),
    )

    /** Returns the layout that belongs to [layer]. */
    fun forLayer(layer: KeyboardLayer): KeyboardLayout = when (layer) {
        KeyboardLayer.LETTERS -> LETTERS
        KeyboardLayer.SYMBOLS_ONE -> SYMBOLS_ONE
        KeyboardLayer.SYMBOLS_TWO -> SYMBOLS_TWO
    }

    /** The layer that follows [layer] when the layer key is tapped. */
    fun nextLayer(layer: KeyboardLayer): KeyboardLayer = when (layer) {
        KeyboardLayer.LETTERS -> KeyboardLayer.SYMBOLS_ONE
        KeyboardLayer.SYMBOLS_ONE -> KeyboardLayer.SYMBOLS_TWO
        KeyboardLayer.SYMBOLS_TWO -> KeyboardLayer.LETTERS
    }

    private fun letterRow(letters: String): KeyboardRow =
        KeyboardRow(
            letters.map { letter ->
                KeySpec(
                    id = letter.toString(),
                    label = letter.uppercase(),
                    action = KeyAction.Press(HidUsage.A + (letter - 'a')),
                )
            },
        )

    private fun commonRow(layer: KeyboardLayer): KeyboardRow {
        val layerKey = when (layer) {
            KeyboardLayer.LETTERS -> KeySpec(
                id = "layer_next",
                label = "?123",
                action = KeyAction.Layer(KeyboardLayer.SYMBOLS_ONE),
                weight = 1.5f,
            )

            KeyboardLayer.SYMBOLS_ONE -> KeySpec(
                id = "layer_next",
                label = "123",
                action = KeyAction.Layer(KeyboardLayer.SYMBOLS_TWO),
                weight = 1.5f,
            )

            KeyboardLayer.SYMBOLS_TWO -> KeySpec(
                id = "layer_next",
                label = "ABC",
                action = KeyAction.Layer(KeyboardLayer.LETTERS),
                weight = 1.5f,
            )
        }
        return KeyboardRow(
            listOf(
                layerKey,
                KeySpec(id = "common_comma", label = ",", action = KeyAction.Press(HidUsage.COMMA)),
                KeySpec(
                    id = "common_space",
                    label = "空格",
                    action = KeyAction.Press(HidUsage.SPACE),
                    weight = 4.5f,
                ),
                KeySpec(id = "common_period", label = ".", action = KeyAction.Press(HidUsage.PERIOD)),
                KeySpec(
                    id = "common_enter",
                    label = "↵",
                    action = KeyAction.Press(HidUsage.ENTER),
                    weight = 1.5f,
                ),
            ),
        )
    }

    private fun modifierRow(): KeyboardRow = KeyboardRow(
        listOf(
            KeySpec(
                id = "mod_ctrl",
                label = "Ctrl",
                action = KeyAction.Modifier(HidModifier.LEFT_CONTROL, HidUsage.LEFT_CONTROL),
                weight = 1.4f,
            ),
            KeySpec(
                id = "mod_alt",
                label = "Alt",
                action = KeyAction.Modifier(HidModifier.LEFT_ALT, HidUsage.LEFT_ALT),
                weight = 1.2f,
            ),
            KeySpec(
                id = "mod_win",
                label = "Win",
                action = KeyAction.Modifier(HidModifier.LEFT_GUI, HidUsage.LEFT_GUI),
                weight = 1.2f,
            ),
            KeySpec(
                id = "nav_left",
                label = "←",
                action = KeyAction.Press(HidUsage.LEFT),
            ),
            KeySpec(
                id = "nav_up",
                label = "↑",
                action = KeyAction.Press(HidUsage.UP),
            ),
            KeySpec(
                id = "nav_down",
                label = "↓",
                action = KeyAction.Press(HidUsage.DOWN),
            ),
            KeySpec(
                id = "nav_right",
                label = "→",
                action = KeyAction.Press(HidUsage.RIGHT),
            ),
        ),
    )

    private fun plain(id: String, label: String, usage: Int) =
        KeySpec(id, label, KeyAction.Press(usage))

    private fun shifted(id: String, label: String, usage: Int) =
        KeySpec(id, label, KeyAction.Press(usage, shifted = true))
}
