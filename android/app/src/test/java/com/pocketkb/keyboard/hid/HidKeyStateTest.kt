package com.pocketkb.keyboard.hid

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies how the held keys and the latched modifiers turn into reports.
 */
class HidKeyStateTest {

    @Test
    fun aPressedKeyAppearsInTheReport() {
        val state = HidKeyState()
        val report = state.press(HidUsage.A)

        assertEquals(HidUsage.A.toByte(), report[2])
        assertEquals(0, report[0].toInt())
    }

    @Test
    fun pressingTheSameKeyTwiceKeepsOneKey() {
        val state = HidKeyState()
        state.press(HidUsage.A)
        val report = state.press(HidUsage.A)

        assertEquals(HidUsage.A.toByte(), report[2])
        assertEquals(0, report[3].toInt())
    }

    @Test
    fun aHeldKeyStaysInTheReportUntilItIsReleased() {
        // The host repeats a key on its own while it is held, so the report
        // must not change until the key is released.
        val state = HidKeyState()
        val pressed = state.press(HidUsage.BACKSPACE)

        assertEquals(HidUsage.BACKSPACE.toByte(), pressed[2])
        assertArrayEquals(pressed, state.report())

        state.press(HidUsage.A)
        assertArrayEquals(pressed, state.release(HidUsage.A).single())
        assertEquals(HidUsage.BACKSPACE.toByte(), state.report()[2])

        val released = state.release(HidUsage.BACKSPACE).single()
        assertArrayEquals(ByteArray(HidReport.REPORT_SIZE), released)
    }

    @Test
    fun releasingAKeyClearsItFromTheReport() {
        val state = HidKeyState()
        state.press(HidUsage.A)
        val reports = state.release(HidUsage.A)

        assertEquals(1, reports.size)
        assertArrayEquals(ByteArray(HidReport.REPORT_SIZE), reports.single())
    }

    @Test
    fun aLatchedModifierIsHeldWhileTheKeyIsDown() {
        val state = HidKeyState()
        state.toggleSticky(HidModifier.LEFT_CONTROL)
        val report = state.press(HidUsage.A)

        assertEquals(HidModifier.LEFT_CONTROL, report[0].toInt())
        assertEquals(HidUsage.A.toByte(), report[2])
    }

    @Test
    fun aLatchedModifierIsDroppedAfterTheLastKeyIsReleased() {
        val state = HidKeyState()
        state.toggleSticky(HidModifier.LEFT_CONTROL)
        state.press(HidUsage.A)
        val reports = state.release(HidUsage.A)

        // The chord reaches the host first, then the modifier goes away.
        assertEquals(2, reports.size)
        assertEquals(HidModifier.LEFT_CONTROL, reports[0][0].toInt())
        assertEquals(0, reports[0][2].toInt())
        assertEquals(0, reports[1][0].toInt())
        assertEquals(0, state.stickyMask)
    }

    @Test
    fun aLatchedModifierSurvivesWhileAnotherKeyIsStillDown() {
        val state = HidKeyState()
        state.toggleSticky(HidModifier.LEFT_CONTROL)
        state.press(HidUsage.A)
        state.press(HidUsage.C)
        val reports = state.release(HidUsage.A)

        assertEquals(1, reports.size)
        assertEquals(HidModifier.LEFT_CONTROL, reports.single()[0].toInt())
        assertEquals(HidUsage.C.toByte(), reports.single()[2])
    }

    @Test
    fun togglingAModifierTwiceUnlatchesIt() {
        val state = HidKeyState()

        assertTrue(state.toggleSticky(HidModifier.LEFT_SHIFT))
        assertTrue(state.isStickyActive(HidModifier.LEFT_SHIFT))
        assertFalse(state.toggleSticky(HidModifier.LEFT_SHIFT))
        assertFalse(state.isStickyActive(HidModifier.LEFT_SHIFT))
        assertEquals(0, state.stickyMask)
    }

    @Test
    fun severalModifiersCanBeLatchedAtOnce() {
        val state = HidKeyState()
        state.toggleSticky(HidModifier.LEFT_CONTROL)
        state.toggleSticky(HidModifier.LEFT_SHIFT)

        assertEquals(
            HidModifier.LEFT_CONTROL or HidModifier.LEFT_SHIFT,
            state.report()[0].toInt(),
        )
    }

    @Test
    fun clearingAModifierKeepsTheOtherOnes() {
        val state = HidKeyState()
        state.toggleSticky(HidModifier.LEFT_CONTROL)
        state.toggleSticky(HidModifier.LEFT_SHIFT)
        state.clearSticky(HidModifier.LEFT_SHIFT)

        assertEquals(HidModifier.LEFT_CONTROL, state.report()[0].toInt())
    }

    @Test
    fun aShiftedKeyHoldsShiftOnlyWhileItIsDown() {
        val state = HidKeyState()
        val pressed = state.press(HidUsage.ONE, HidModifier.LEFT_SHIFT)

        assertEquals(HidModifier.LEFT_SHIFT, pressed[0].toInt())
        assertEquals(HidUsage.ONE.toByte(), pressed[2])

        val released = state.release(HidUsage.ONE).single()
        assertEquals(0, released[0].toInt())
    }

    @Test
    fun aShiftedKeyKeepsTheLatchedModifierOfTheChord() {
        val state = HidKeyState()
        state.toggleSticky(HidModifier.LEFT_CONTROL)
        state.press(HidUsage.ONE, HidModifier.LEFT_SHIFT)
        val reports = state.release(HidUsage.ONE)

        assertEquals(2, reports.size)
        assertEquals(HidModifier.LEFT_CONTROL, reports[0][0].toInt())
        assertEquals(0, reports[1][0].toInt())
    }

    @Test
    fun aHeldModifierUsageIsReportedAsItsBit() {
        val state = HidKeyState()
        val report = state.press(HidUsage.LEFT_GUI)

        assertEquals(HidModifier.LEFT_GUI, report[0].toInt())
        // A modifier is never sent as a keycode.
        assertEquals(0, report[2].toInt())

        val released = state.release(HidUsage.LEFT_GUI).single()
        assertEquals(0, released[0].toInt())
    }

    @Test
    fun releasingEveryKeyAlsoDropsTheLatchedModifiers() {
        val state = HidKeyState()
        state.toggleSticky(HidModifier.LEFT_SHIFT)
        state.press(HidUsage.A)
        state.releaseAll()

        assertEquals(0, state.stickyMask)
        assertArrayEquals(ByteArray(HidReport.REPORT_SIZE), state.report())
    }

    @Test
    fun releasingThePressedKeysKeepsTheLatchedModifiers() {
        val state = HidKeyState()
        state.toggleSticky(HidModifier.LEFT_SHIFT)
        state.press(HidUsage.A)
        state.releasePressed()

        val report = state.report()
        assertEquals(HidModifier.LEFT_SHIFT, report[0].toInt())
        assertEquals(0, report[2].toInt())
    }
}
