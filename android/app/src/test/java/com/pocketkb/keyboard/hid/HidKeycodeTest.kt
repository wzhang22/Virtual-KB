package com.pocketkb.keyboard.hid

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val UNMAPPED_KEY_CODE = 99999

/**
 * Verifies the Android key code to HID usage mapping.
 */
class HidKeycodeTest {

    @Test
    fun lettersMapToTheirUsagesInAlphabeticalOrder() {
        assertEquals(HidUsage.A, HidKeycode.toHid(KeyEvent.KEYCODE_A))
        assertEquals(HidUsage.M, HidKeycode.toHid(KeyEvent.KEYCODE_M))
        assertEquals(HidUsage.Z, HidKeycode.toHid(KeyEvent.KEYCODE_Z))
    }

    @Test
    fun lettersAreMappedConsecutively() {
        for (index in 0..25) {
            val keyCode = KeyEvent.KEYCODE_A + index
            assertEquals(HidUsage.A + index, HidKeycode.toHid(keyCode))
        }
    }

    @Test
    fun digitsMapToTheNumberRow() {
        assertEquals(HidUsage.ONE, HidKeycode.toHid(KeyEvent.KEYCODE_1))
        assertEquals(HidUsage.NINE, HidKeycode.toHid(KeyEvent.KEYCODE_9))
        assertEquals(HidUsage.ZERO, HidKeycode.toHid(KeyEvent.KEYCODE_0))
    }

    @Test
    fun editingKeysMapToTheUsagesTheHostExpects() {
        assertEquals(HidUsage.ENTER, HidKeycode.toHid(KeyEvent.KEYCODE_ENTER))
        assertEquals(HidUsage.ESCAPE, HidKeycode.toHid(KeyEvent.KEYCODE_ESCAPE))
        assertEquals(HidUsage.BACKSPACE, HidKeycode.toHid(KeyEvent.KEYCODE_DEL))
        assertEquals(HidUsage.TAB, HidKeycode.toHid(KeyEvent.KEYCODE_TAB))
        assertEquals(HidUsage.SPACE, HidKeycode.toHid(KeyEvent.KEYCODE_SPACE))
    }

    @Test
    fun punctuationMapsToThePunctuationBlock() {
        assertEquals(HidUsage.MINUS, HidKeycode.toHid(KeyEvent.KEYCODE_MINUS))
        assertEquals(HidUsage.EQUAL, HidKeycode.toHid(KeyEvent.KEYCODE_EQUALS))
        assertEquals(HidUsage.LEFT_BRACKET, HidKeycode.toHid(KeyEvent.KEYCODE_LEFT_BRACKET))
        assertEquals(HidUsage.RIGHT_BRACKET, HidKeycode.toHid(KeyEvent.KEYCODE_RIGHT_BRACKET))
        assertEquals(HidUsage.BACKSLASH, HidKeycode.toHid(KeyEvent.KEYCODE_BACKSLASH))
        assertEquals(HidUsage.SEMICOLON, HidKeycode.toHid(KeyEvent.KEYCODE_SEMICOLON))
        assertEquals(HidUsage.APOSTROPHE, HidKeycode.toHid(KeyEvent.KEYCODE_APOSTROPHE))
        assertEquals(HidUsage.GRAVE, HidKeycode.toHid(KeyEvent.KEYCODE_GRAVE))
        assertEquals(HidUsage.COMMA, HidKeycode.toHid(KeyEvent.KEYCODE_COMMA))
        assertEquals(HidUsage.PERIOD, HidKeycode.toHid(KeyEvent.KEYCODE_PERIOD))
        assertEquals(HidUsage.SLASH, HidKeycode.toHid(KeyEvent.KEYCODE_SLASH))
    }

    @Test
    fun functionAndNavigationKeysAreMapped() {
        assertEquals(HidUsage.F1, HidKeycode.toHid(KeyEvent.KEYCODE_F1))
        assertEquals(HidUsage.F12, HidKeycode.toHid(KeyEvent.KEYCODE_F12))
        assertEquals(HidUsage.PRINT_SCREEN, HidKeycode.toHid(KeyEvent.KEYCODE_SYSRQ))
        assertEquals(HidUsage.SCROLL_LOCK, HidKeycode.toHid(KeyEvent.KEYCODE_SCROLL_LOCK))
        assertEquals(HidUsage.PAUSE, HidKeycode.toHid(KeyEvent.KEYCODE_BREAK))
        assertEquals(HidUsage.INSERT, HidKeycode.toHid(KeyEvent.KEYCODE_INSERT))
        assertEquals(HidUsage.HOME, HidKeycode.toHid(KeyEvent.KEYCODE_HOME))
        assertEquals(HidUsage.PAGE_UP, HidKeycode.toHid(KeyEvent.KEYCODE_PAGE_UP))
        assertEquals(HidUsage.DELETE, HidKeycode.toHid(KeyEvent.KEYCODE_FORWARD_DEL))
        assertEquals(HidUsage.END, HidKeycode.toHid(KeyEvent.KEYCODE_MOVE_END))
        assertEquals(HidUsage.PAGE_DOWN, HidKeycode.toHid(KeyEvent.KEYCODE_PAGE_DOWN))
        assertEquals(HidUsage.RIGHT, HidKeycode.toHid(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertEquals(HidUsage.LEFT, HidKeycode.toHid(KeyEvent.KEYCODE_DPAD_LEFT))
        assertEquals(HidUsage.DOWN, HidKeycode.toHid(KeyEvent.KEYCODE_DPAD_DOWN))
        assertEquals(HidUsage.UP, HidKeycode.toHid(KeyEvent.KEYCODE_DPAD_UP))
        assertEquals(HidUsage.NUM_LOCK, HidKeycode.toHid(KeyEvent.KEYCODE_NUM_LOCK))
    }

    @Test
    fun numericKeypadIsMapped() {
        assertEquals(HidUsage.KP_DIVIDE, HidKeycode.toHid(KeyEvent.KEYCODE_NUMPAD_DIVIDE))
        assertEquals(HidUsage.KP_MULTIPLY, HidKeycode.toHid(KeyEvent.KEYCODE_NUMPAD_MULTIPLY))
        assertEquals(HidUsage.KP_SUBTRACT, HidKeycode.toHid(KeyEvent.KEYCODE_NUMPAD_SUBTRACT))
        assertEquals(HidUsage.KP_ADD, HidKeycode.toHid(KeyEvent.KEYCODE_NUMPAD_ADD))
        assertEquals(HidUsage.KP_ENTER, HidKeycode.toHid(KeyEvent.KEYCODE_NUMPAD_ENTER))
        assertEquals(HidUsage.KP_0, HidKeycode.toHid(KeyEvent.KEYCODE_NUMPAD_0))
        assertEquals(HidUsage.KP_9, HidKeycode.toHid(KeyEvent.KEYCODE_NUMPAD_9))
        assertEquals(HidUsage.KP_DOT, HidKeycode.toHid(KeyEvent.KEYCODE_NUMPAD_DOT))
    }

    @Test
    fun leftAndRightModifiersUseDistinctUsages() {
        assertEquals(HidUsage.LEFT_CONTROL, HidKeycode.toHid(KeyEvent.KEYCODE_CTRL_LEFT))
        assertEquals(HidUsage.RIGHT_CONTROL, HidKeycode.toHid(KeyEvent.KEYCODE_CTRL_RIGHT))
        assertEquals(HidUsage.LEFT_SHIFT, HidKeycode.toHid(KeyEvent.KEYCODE_SHIFT_LEFT))
        assertEquals(HidUsage.RIGHT_SHIFT, HidKeycode.toHid(KeyEvent.KEYCODE_SHIFT_RIGHT))
        assertEquals(HidUsage.LEFT_ALT, HidKeycode.toHid(KeyEvent.KEYCODE_ALT_LEFT))
        assertEquals(HidUsage.RIGHT_ALT, HidKeycode.toHid(KeyEvent.KEYCODE_ALT_RIGHT))
        assertEquals(HidUsage.LEFT_GUI, HidKeycode.toHid(KeyEvent.KEYCODE_META_LEFT))
        assertEquals(HidUsage.RIGHT_GUI, HidKeycode.toHid(KeyEvent.KEYCODE_META_RIGHT))
    }

    @Test
    fun leftAndRightModifiersMapToDifferentModifierBits() {
        assertEquals(
            HidModifier.LEFT_CONTROL,
            HidModifier.bitFor(HidKeycode.toHid(KeyEvent.KEYCODE_CTRL_LEFT)!!),
        )
        assertEquals(
            HidModifier.RIGHT_CONTROL,
            HidModifier.bitFor(HidKeycode.toHid(KeyEvent.KEYCODE_CTRL_RIGHT)!!),
        )
    }

    @Test
    fun unsupportedKeysReturnNull() {
        assertNull(HidKeycode.toHid(KeyEvent.KEYCODE_CAMERA))
        assertNull(HidKeycode.toHid(UNMAPPED_KEY_CODE))
        assertNull(HidKeycode.toHid(-1))
    }
}
