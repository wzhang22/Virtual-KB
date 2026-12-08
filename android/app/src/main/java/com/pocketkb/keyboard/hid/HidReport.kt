package com.pocketkb.keyboard.hid

/**
 * A single boot keyboard input report.
 *
 * @param modifier bitmap of the modifier byte, see [HidModifier].
 * @param keys the usages of the keys that are currently held down.
 */
data class HidReport(val modifier: Int, val keys: List<Int>) {

    /** Serialises the report into the 8 byte payload expected by the host. */
    fun toBytes(): ByteArray {
        val bytes = ByteArray(REPORT_SIZE)
        bytes[0] = (modifier and 0xFF).toByte()
        keys.asSequence()
            .filter { it != HidUsage.NONE }
            .distinct()
            .sorted()
            .take(MAX_KEYS)
            .forEachIndexed { index, usage -> bytes[KEY_OFFSET + index] = usage.toByte() }
        return bytes
    }

    companion object {
        const val REPORT_SIZE = 8
        const val MAX_KEYS = 6
        private const val KEY_OFFSET = 2
    }
}
