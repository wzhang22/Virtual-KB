package com.pocketkb.keyboard.hid

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Verifies the layout of the boot keyboard input report.
 */
class HidReportTest {

    @Test
    fun reportIsEightBytesLong() {
        assertEquals(8, HidReport(0, emptyList()).toBytes().size)
        assertEquals(8, HidReport.REPORT_SIZE)
    }

    @Test
    fun modifierIsStoredInTheFirstByte() {
        val bytes = HidReport(HidModifier.LEFT_CONTROL, emptyList()).toBytes()
        assertEquals(HidModifier.LEFT_CONTROL.toByte(), bytes[0])
    }

    @Test
    fun modifierBitsCombine() {
        val bytes = HidReport(
            HidModifier.LEFT_CONTROL or HidModifier.LEFT_SHIFT or
                HidModifier.LEFT_ALT or HidModifier.LEFT_GUI,
            emptyList(),
        ).toBytes()
        assertEquals(0x0F, bytes[0].toInt())
    }

    @Test
    fun leftAndRightModifiersUseDifferentBits() {
        assertEquals(1, HidModifier.LEFT_CONTROL)
        assertEquals(2, HidModifier.LEFT_SHIFT)
        assertEquals(4, HidModifier.LEFT_ALT)
        assertEquals(8, HidModifier.LEFT_GUI)
        assertEquals(16, HidModifier.RIGHT_CONTROL)
        assertEquals(32, HidModifier.RIGHT_SHIFT)
        assertEquals(64, HidModifier.RIGHT_ALT)
        assertEquals(128, HidModifier.RIGHT_GUI)
    }

    @Test
    fun theSecondByteStaysReserved() {
        val bytes = HidReport(HidModifier.LEFT_SHIFT, listOf(HidUsage.A)).toBytes()
        assertEquals(0, bytes[1].toInt())
    }

    @Test
    fun keysStartAtTheThirdByte() {
        val bytes = HidReport(0, listOf(HidUsage.A)).toBytes()
        assertEquals(HidUsage.A.toByte(), bytes[2])
    }

    @Test
    fun anEmptyReportIsAllZero() {
        assertArrayEquals(ByteArray(8), HidReport(0, emptyList()).toBytes())
    }

    @Test
    fun atMostSixKeysAreSent() {
        val usages = (HidUsage.A..HidUsage.F).toList()
        val bytes = HidReport(0, usages).toBytes()
        assertEquals(6, HidReport.MAX_KEYS)
        assertEquals(
            usages.map { it.toByte() },
            bytes.copyOfRange(2, 8).toList(),
        )
    }

    @Test
    fun keysBeyondTheSixthAreDropped() {
        val usages = (HidUsage.A..HidUsage.Z).toList()
        val bytes = HidReport(0, usages).toBytes()
        assertEquals(HidUsage.A.toByte(), bytes[2])
        assertEquals(HidUsage.F.toByte(), bytes[7])
    }

    @Test
    fun keysAreSortedByUsage() {
        val bytes = HidReport(0, listOf(HidUsage.LEFT, HidUsage.A, HidUsage.C)).toBytes()
        assertEquals(HidUsage.A.toByte(), bytes[2])
        assertEquals(HidUsage.C.toByte(), bytes[3])
        assertEquals(HidUsage.LEFT.toByte(), bytes[4])
    }

    @Test
    fun duplicateKeysAreCollapsed() {
        val bytes = HidReport(0, listOf(HidUsage.A, HidUsage.A)).toBytes()
        assertEquals(HidUsage.A.toByte(), bytes[2])
        assertEquals(0, bytes[3].toInt())
    }

    @Test
    fun theNoneUsageIsIgnored() {
        val bytes = HidReport(0, listOf(HidUsage.NONE, HidUsage.A)).toBytes()
        assertEquals(HidUsage.A.toByte(), bytes[2])
    }

    @Test
    fun theDescriptorIsAWellFormedBootKeyboard() {
        assertEquals(63, HidDescriptor.BOOT_KEYBOARD.size)
        // Usage Page (Generic Desktop), Usage (Keyboard), Collection (Application)
        assertEquals(0x05, HidDescriptor.BOOT_KEYBOARD[0].toInt() and 0xFF)
        assertEquals(0x01, HidDescriptor.BOOT_KEYBOARD[1].toInt() and 0xFF)
        assertEquals(0x09, HidDescriptor.BOOT_KEYBOARD[2].toInt() and 0xFF)
        assertEquals(0x06, HidDescriptor.BOOT_KEYBOARD[3].toInt() and 0xFF)
        // End Collection
        assertEquals(0xC0, HidDescriptor.BOOT_KEYBOARD.last().toInt() and 0xFF)
    }
}
