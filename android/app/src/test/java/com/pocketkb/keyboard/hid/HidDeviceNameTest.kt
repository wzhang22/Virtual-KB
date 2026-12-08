package com.pocketkb.keyboard.hid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Tests the validation of the advertised device names.
 */
class HidDeviceNameTest {

    @Test
    fun `trims the surrounding whitespace`() {
        assertEquals("PocketKB", HidDeviceName.normalize("  PocketKB  "))
    }

    @Test
    fun `keeps a chinese name unchanged`() {
        assertEquals("随身键盘", HidDeviceName.normalize("随身键盘"))
    }

    @Test
    fun `rejects an empty name`() {
        assertNull(HidDeviceName.normalize(""))
        assertNull(HidDeviceName.normalize("   "))
    }

    @Test
    fun `accepts a name of the maximum length`() {
        val name = "a".repeat(HidDeviceName.MAX_LENGTH)
        assertEquals(name, HidDeviceName.normalize(name))
    }

    @Test
    fun `rejects a name that is too long`() {
        assertNull(HidDeviceName.normalize("a".repeat(HidDeviceName.MAX_LENGTH + 1)))
    }
}
