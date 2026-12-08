package com.pocketkb.keyboard.hid

/**
 * Bit positions of the modifier byte in the boot keyboard input report.
 */
object HidModifier {
    const val LEFT_CONTROL = 1 shl 0
    const val LEFT_SHIFT = 1 shl 1
    const val LEFT_ALT = 1 shl 2
    const val LEFT_GUI = 1 shl 3
    const val RIGHT_CONTROL = 1 shl 4
    const val RIGHT_SHIFT = 1 shl 5
    const val RIGHT_ALT = 1 shl 6
    const val RIGHT_GUI = 1 shl 7

    /** Maps a modifier usage to its bit in the modifier byte. */
    fun bitFor(usage: Int): Int = when (usage) {
        HidUsage.LEFT_CONTROL -> LEFT_CONTROL
        HidUsage.LEFT_SHIFT -> LEFT_SHIFT
        HidUsage.LEFT_ALT -> LEFT_ALT
        HidUsage.LEFT_GUI -> LEFT_GUI
        HidUsage.RIGHT_CONTROL -> RIGHT_CONTROL
        HidUsage.RIGHT_SHIFT -> RIGHT_SHIFT
        HidUsage.RIGHT_ALT -> RIGHT_ALT
        HidUsage.RIGHT_GUI -> RIGHT_GUI
        else -> 0
    }
}
