package com.pocketkb.keyboard.hid

/**
 * USB HID usage IDs used by the boot keyboard report descriptor.
 *
 * Letter and digit usages follow the USB HID Usage Tables (Usage Page 0x07).
 */
object HidUsage {
    const val NONE = 0x00

    // Modifier usages (Usage Page 0x07, 0xE0-0xE7).
    const val LEFT_CONTROL = 0xE0
    const val LEFT_SHIFT = 0xE1
    const val LEFT_ALT = 0xE2
    const val LEFT_GUI = 0xE3
    const val RIGHT_CONTROL = 0xE4
    const val RIGHT_SHIFT = 0xE5
    const val RIGHT_ALT = 0xE6
    const val RIGHT_GUI = 0xE7

    // Letters.
    const val A = 0x04
    const val B = 0x05
    const val C = 0x06
    const val D = 0x07
    const val E = 0x08
    const val F = 0x09
    const val G = 0x0A
    const val H = 0x0B
    const val I = 0x0C
    const val J = 0x0D
    const val K = 0x0E
    const val L = 0x0F
    const val M = 0x10
    const val N = 0x11
    const val O = 0x12
    const val P = 0x13
    const val Q = 0x14
    const val R = 0x15
    const val S = 0x16
    const val T = 0x17
    const val U = 0x18
    const val V = 0x19
    const val W = 0x1A
    const val X = 0x1B
    const val Y = 0x1C
    const val Z = 0x1D

    // Digits.
    const val ONE = 0x1E
    const val TWO = 0x1F
    const val THREE = 0x20
    const val FOUR = 0x21
    const val FIVE = 0x22
    const val SIX = 0x23
    const val SEVEN = 0x24
    const val EIGHT = 0x25
    const val NINE = 0x26
    const val ZERO = 0x27

    // Control and punctuation.
    const val ENTER = 0x28
    const val ESCAPE = 0x29
    const val BACKSPACE = 0x2A
    const val TAB = 0x2B
    const val SPACE = 0x2C
    const val MINUS = 0x2D
    const val EQUAL = 0x2E
    const val LEFT_BRACKET = 0x2F
    const val RIGHT_BRACKET = 0x30
    const val BACKSLASH = 0x31
    const val SEMICOLON = 0x33
    const val APOSTROPHE = 0x34
    const val GRAVE = 0x35
    const val COMMA = 0x36
    const val PERIOD = 0x37
    const val SLASH = 0x38
    const val CAPS_LOCK = 0x39

    // Function keys.
    const val F1 = 0x3A
    const val F2 = 0x3B
    const val F3 = 0x3C
    const val F4 = 0x3D
    const val F5 = 0x3E
    const val F6 = 0x3F
    const val F7 = 0x40
    const val F8 = 0x41
    const val F9 = 0x42
    const val F10 = 0x43
    const val F11 = 0x44
    const val F12 = 0x45

    // Navigation and lock keys.
    const val PRINT_SCREEN = 0x46
    const val SCROLL_LOCK = 0x47
    const val PAUSE = 0x48
    const val INSERT = 0x49
    const val HOME = 0x4A
    const val PAGE_UP = 0x4B
    const val DELETE = 0x4C
    const val END = 0x4D
    const val PAGE_DOWN = 0x4E
    const val RIGHT = 0x4F
    const val LEFT = 0x50
    const val DOWN = 0x51
    const val UP = 0x52
    const val NUM_LOCK = 0x53

    // Numeric keypad.
    const val KP_DIVIDE = 0x54
    const val KP_MULTIPLY = 0x55
    const val KP_SUBTRACT = 0x56
    const val KP_ADD = 0x57
    const val KP_ENTER = 0x58
    const val KP_1 = 0x59
    const val KP_2 = 0x5A
    const val KP_3 = 0x5B
    const val KP_4 = 0x5C
    const val KP_5 = 0x5D
    const val KP_6 = 0x5E
    const val KP_7 = 0x5F
    const val KP_8 = 0x60
    const val KP_9 = 0x61
    const val KP_0 = 0x62
    const val KP_DOT = 0x63

    /** True when [usage] addresses a modifier rather than a regular key. */
    fun isModifier(usage: Int): Boolean = usage in LEFT_CONTROL..RIGHT_GUI
}
