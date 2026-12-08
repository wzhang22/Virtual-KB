package com.pocketkb.keyboard.hid

/**
 * The keys and the modifiers that are currently held down.
 *
 * The class owns the whole state that goes into an input report and has no
 * Android dependency, so that the composition of the reports can be checked
 * without a Bluetooth stack. Every method is safe to call from any thread.
 */
class HidKeyState {

    private val pressedUsages = LinkedHashSet<Int>()
    private val heldModifierUsages = LinkedHashSet<Int>()
    private val keyExtraModifiers = mutableMapOf<Int, Int>()

    /** The modifier bits that stay latched until they are used or cleared. */
    var stickyMask: Int = 0
        private set

    /** Presses [usage]; [extraModifiers] holds extra modifier bits while the key is down. */
    @Synchronized
    fun press(usage: Int, extraModifiers: Int = 0): ByteArray {
        if (HidUsage.isModifier(usage)) {
            heldModifierUsages += usage
        } else {
            pressedUsages += usage
            if (extraModifiers != 0) keyExtraModifiers[usage] = extraModifiers
        }
        return report()
    }

    /**
     * Releases [usage] and returns the reports that have to be sent.
     *
     * The key is released while a latched modifier is still held, so that a
     * chord such as Ctrl+A reaches the host in one piece; the modifier is
     * dropped in the following report.
     */
    @Synchronized
    fun release(usage: Int): List<ByteArray> {
        val out = mutableListOf<ByteArray>()
        if (HidUsage.isModifier(usage)) {
            heldModifierUsages -= usage
        } else {
            pressedUsages -= usage
            keyExtraModifiers.remove(usage)
            out += report()
            if (pressedUsages.isEmpty() && stickyMask != 0) {
                stickyMask = 0
                out += report()
            }
        }
        if (out.isEmpty()) out += report()
        return out
    }

    /**
     * Latches or unlatches the sticky modifier [bit].
     *
     * @return true when the modifier is latched after the call.
     */
    @Synchronized
    fun toggleSticky(bit: Int): Boolean {
        stickyMask = stickyMask xor bit
        return stickyMask and bit != 0
    }

    /** Removes the sticky modifier [bit] from the latched modifiers. */
    @Synchronized
    fun clearSticky(bit: Int) {
        stickyMask = stickyMask and bit.inv()
    }

    /** True when the sticky modifier [bit] is currently latched. */
    @Synchronized
    fun isStickyActive(bit: Int): Boolean = stickyMask and bit != 0

    /** Releases every key and every sticky modifier. */
    @Synchronized
    fun releaseAll() {
        pressedUsages.clear()
        heldModifierUsages.clear()
        keyExtraModifiers.clear()
        stickyMask = 0
    }

    /** Releases every key that is down but keeps the sticky modifiers active. */
    @Synchronized
    fun releasePressed() {
        pressedUsages.clear()
        heldModifierUsages.clear()
        keyExtraModifiers.clear()
    }

    /** The report that describes the current state. */
    @Synchronized
    fun report(): ByteArray {
        var mask = stickyMask
        heldModifierUsages.forEach { mask = mask or HidModifier.bitFor(it) }
        keyExtraModifiers.values.forEach { mask = mask or it }
        return HidReport(mask, pressedUsages.toList()).toBytes()
    }
}
