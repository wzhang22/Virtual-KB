package com.pocketkb.keyboard.hid

import android.view.KeyEvent

/**
 * Maps Android key codes onto USB HID keyboard usages.
 *
 * Only the keys that exist on a physical keyboard are mapped; anything else
 * returns `null` and is ignored by the caller.
 */
object HidKeycode {

    /** Returns the HID usage for [keyCode], or `null` when the key is not supported. */
    fun toHid(keyCode: Int): Int? = when (keyCode) {
        KeyEvent.KEYCODE_A -> HidUsage.A
        KeyEvent.KEYCODE_B -> HidUsage.B
        KeyEvent.KEYCODE_C -> HidUsage.C
        KeyEvent.KEYCODE_D -> HidUsage.D
        KeyEvent.KEYCODE_E -> HidUsage.E
        KeyEvent.KEYCODE_F -> HidUsage.F
        KeyEvent.KEYCODE_G -> HidUsage.G
        KeyEvent.KEYCODE_H -> HidUsage.H
        KeyEvent.KEYCODE_I -> HidUsage.I
        KeyEvent.KEYCODE_J -> HidUsage.J
        KeyEvent.KEYCODE_K -> HidUsage.K
        KeyEvent.KEYCODE_L -> HidUsage.L
        KeyEvent.KEYCODE_M -> HidUsage.M
        KeyEvent.KEYCODE_N -> HidUsage.N
        KeyEvent.KEYCODE_O -> HidUsage.O
        KeyEvent.KEYCODE_P -> HidUsage.P
        KeyEvent.KEYCODE_Q -> HidUsage.Q
        KeyEvent.KEYCODE_R -> HidUsage.R
        KeyEvent.KEYCODE_S -> HidUsage.S
        KeyEvent.KEYCODE_T -> HidUsage.T
        KeyEvent.KEYCODE_U -> HidUsage.U
        KeyEvent.KEYCODE_V -> HidUsage.V
        KeyEvent.KEYCODE_W -> HidUsage.W
        KeyEvent.KEYCODE_X -> HidUsage.X
        KeyEvent.KEYCODE_Y -> HidUsage.Y
        KeyEvent.KEYCODE_Z -> HidUsage.Z

        KeyEvent.KEYCODE_0 -> HidUsage.ZERO
        KeyEvent.KEYCODE_1 -> HidUsage.ONE
        KeyEvent.KEYCODE_2 -> HidUsage.TWO
        KeyEvent.KEYCODE_3 -> HidUsage.THREE
        KeyEvent.KEYCODE_4 -> HidUsage.FOUR
        KeyEvent.KEYCODE_5 -> HidUsage.FIVE
        KeyEvent.KEYCODE_6 -> HidUsage.SIX
        KeyEvent.KEYCODE_7 -> HidUsage.SEVEN
        KeyEvent.KEYCODE_8 -> HidUsage.EIGHT
        KeyEvent.KEYCODE_9 -> HidUsage.NINE

        KeyEvent.KEYCODE_ENTER -> HidUsage.ENTER
        KeyEvent.KEYCODE_ESCAPE -> HidUsage.ESCAPE
        KeyEvent.KEYCODE_DEL -> HidUsage.BACKSPACE
        KeyEvent.KEYCODE_TAB -> HidUsage.TAB
        KeyEvent.KEYCODE_SPACE -> HidUsage.SPACE
        KeyEvent.KEYCODE_MINUS -> HidUsage.MINUS
        KeyEvent.KEYCODE_EQUALS -> HidUsage.EQUAL
        KeyEvent.KEYCODE_LEFT_BRACKET -> HidUsage.LEFT_BRACKET
        KeyEvent.KEYCODE_RIGHT_BRACKET -> HidUsage.RIGHT_BRACKET
        KeyEvent.KEYCODE_BACKSLASH -> HidUsage.BACKSLASH
        KeyEvent.KEYCODE_SEMICOLON -> HidUsage.SEMICOLON
        KeyEvent.KEYCODE_APOSTROPHE -> HidUsage.APOSTROPHE
        KeyEvent.KEYCODE_GRAVE -> HidUsage.GRAVE
        KeyEvent.KEYCODE_COMMA -> HidUsage.COMMA
        KeyEvent.KEYCODE_PERIOD -> HidUsage.PERIOD
        KeyEvent.KEYCODE_SLASH -> HidUsage.SLASH
        KeyEvent.KEYCODE_CAPS_LOCK -> HidUsage.CAPS_LOCK

        KeyEvent.KEYCODE_F1 -> HidUsage.F1
        KeyEvent.KEYCODE_F2 -> HidUsage.F2
        KeyEvent.KEYCODE_F3 -> HidUsage.F3
        KeyEvent.KEYCODE_F4 -> HidUsage.F4
        KeyEvent.KEYCODE_F5 -> HidUsage.F5
        KeyEvent.KEYCODE_F6 -> HidUsage.F6
        KeyEvent.KEYCODE_F7 -> HidUsage.F7
        KeyEvent.KEYCODE_F8 -> HidUsage.F8
        KeyEvent.KEYCODE_F9 -> HidUsage.F9
        KeyEvent.KEYCODE_F10 -> HidUsage.F10
        KeyEvent.KEYCODE_F11 -> HidUsage.F11
        KeyEvent.KEYCODE_F12 -> HidUsage.F12

        KeyEvent.KEYCODE_SYSRQ -> HidUsage.PRINT_SCREEN
        KeyEvent.KEYCODE_SCROLL_LOCK -> HidUsage.SCROLL_LOCK
        KeyEvent.KEYCODE_BREAK -> HidUsage.PAUSE
        KeyEvent.KEYCODE_INSERT -> HidUsage.INSERT
        KeyEvent.KEYCODE_HOME -> HidUsage.HOME
        KeyEvent.KEYCODE_PAGE_UP -> HidUsage.PAGE_UP
        KeyEvent.KEYCODE_FORWARD_DEL -> HidUsage.DELETE
        KeyEvent.KEYCODE_MOVE_END -> HidUsage.END
        KeyEvent.KEYCODE_PAGE_DOWN -> HidUsage.PAGE_DOWN
        KeyEvent.KEYCODE_DPAD_RIGHT -> HidUsage.RIGHT
        KeyEvent.KEYCODE_DPAD_LEFT -> HidUsage.LEFT
        KeyEvent.KEYCODE_DPAD_DOWN -> HidUsage.DOWN
        KeyEvent.KEYCODE_DPAD_UP -> HidUsage.UP
        KeyEvent.KEYCODE_NUM_LOCK -> HidUsage.NUM_LOCK

        KeyEvent.KEYCODE_NUMPAD_DIVIDE -> HidUsage.KP_DIVIDE
        KeyEvent.KEYCODE_NUMPAD_MULTIPLY -> HidUsage.KP_MULTIPLY
        KeyEvent.KEYCODE_NUMPAD_SUBTRACT -> HidUsage.KP_SUBTRACT
        KeyEvent.KEYCODE_NUMPAD_ADD -> HidUsage.KP_ADD
        KeyEvent.KEYCODE_NUMPAD_ENTER -> HidUsage.KP_ENTER
        KeyEvent.KEYCODE_NUMPAD_1 -> HidUsage.KP_1
        KeyEvent.KEYCODE_NUMPAD_2 -> HidUsage.KP_2
        KeyEvent.KEYCODE_NUMPAD_3 -> HidUsage.KP_3
        KeyEvent.KEYCODE_NUMPAD_4 -> HidUsage.KP_4
        KeyEvent.KEYCODE_NUMPAD_5 -> HidUsage.KP_5
        KeyEvent.KEYCODE_NUMPAD_6 -> HidUsage.KP_6
        KeyEvent.KEYCODE_NUMPAD_7 -> HidUsage.KP_7
        KeyEvent.KEYCODE_NUMPAD_8 -> HidUsage.KP_8
        KeyEvent.KEYCODE_NUMPAD_9 -> HidUsage.KP_9
        KeyEvent.KEYCODE_NUMPAD_0 -> HidUsage.KP_0
        KeyEvent.KEYCODE_NUMPAD_DOT -> HidUsage.KP_DOT

        KeyEvent.KEYCODE_CTRL_LEFT -> HidUsage.LEFT_CONTROL
        KeyEvent.KEYCODE_CTRL_RIGHT -> HidUsage.RIGHT_CONTROL
        KeyEvent.KEYCODE_SHIFT_LEFT -> HidUsage.LEFT_SHIFT
        KeyEvent.KEYCODE_SHIFT_RIGHT -> HidUsage.RIGHT_SHIFT
        KeyEvent.KEYCODE_ALT_LEFT -> HidUsage.LEFT_ALT
        KeyEvent.KEYCODE_ALT_RIGHT -> HidUsage.RIGHT_ALT
        KeyEvent.KEYCODE_META_LEFT -> HidUsage.LEFT_GUI
        KeyEvent.KEYCODE_META_RIGHT -> HidUsage.RIGHT_GUI

        else -> null
    }
}
