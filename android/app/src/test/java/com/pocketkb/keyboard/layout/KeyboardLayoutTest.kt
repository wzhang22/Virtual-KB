package com.pocketkb.keyboard.layout

import com.pocketkb.keyboard.hid.HidModifier
import com.pocketkb.keyboard.hid.HidUsage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies the key layouts, in particular that the symbol layers express
 * punctuation as a base usage plus the Shift modifier.
 */
class KeyboardLayoutTest {

    private fun allKeys(layout: KeyboardLayout): List<KeySpec> =
        layout.rows.flatMap { it.keys }

    private fun key(layout: KeyboardLayout, id: String): KeySpec =
        allKeys(layout).first { it.id == id }

    private fun press(layout: KeyboardLayout, id: String): KeyAction.Press =
        key(layout, id).action as KeyAction.Press

    @Test
    fun theLetterLayerIsAUsQwertyKeyboard() {
        val layout = KeyboardLayouts.LETTERS
        val topRow = layout.rows[0].keys.map { (it.action as KeyAction.Press).usage }
        assertEquals(
            listOf(
                HidUsage.Q, HidUsage.W, HidUsage.E, HidUsage.R, HidUsage.T,
                HidUsage.Y, HidUsage.U, HidUsage.I, HidUsage.O, HidUsage.P,
            ),
            topRow,
        )
        val homeRow = layout.rows[1].keys.map { (it.action as KeyAction.Press).usage }
        assertEquals(
            listOf(
                HidUsage.A, HidUsage.S, HidUsage.D, HidUsage.F, HidUsage.G,
                HidUsage.H, HidUsage.J, HidUsage.K, HidUsage.L,
            ),
            homeRow,
        )
    }

    @Test
    fun theLetterRowsOnlyHoldLetters() {
        val layout = KeyboardLayouts.LETTERS
        val letterUsages = layout.rows[0].keys.mapNotNull { (it.action as? KeyAction.Press)?.usage } +
            layout.rows[1].keys.mapNotNull { (it.action as? KeyAction.Press)?.usage } +
            layout.rows[2].keys
                .mapNotNull { (it.action as? KeyAction.Press)?.usage }
                .filter { it != HidUsage.BACKSPACE }
        assertTrue(letterUsages.all { it in HidUsage.A..HidUsage.Z })
        assertEquals(26, letterUsages.size)
    }

    @Test
    fun theThirdLetterRowIsShiftZToMBackspace() {
        val row = KeyboardLayouts.LETTERS.rows[2].keys
        assertTrue(row.first().action is KeyAction.Modifier)
        assertEquals(HidModifier.LEFT_SHIFT, (row.first().action as KeyAction.Modifier).bit)
        val letters = row.drop(1).dropLast(1).map { (it.action as KeyAction.Press).usage }
        assertEquals(
            listOf(
                HidUsage.Z, HidUsage.X, HidUsage.C, HidUsage.V, HidUsage.B,
                HidUsage.N, HidUsage.M,
            ),
            letters,
        )
        assertEquals(HidUsage.BACKSPACE, (row.last().action as KeyAction.Press).usage)
    }

    @Test
    fun theBottomRowHoldsTheStickyModifiersAndTheArrows() {
        val row = KeyboardLayouts.LETTERS.rows[4].keys
        val modifiers = row.filter { it.action is KeyAction.Modifier }
        assertEquals(3, modifiers.size)
        assertEquals(HidModifier.LEFT_CONTROL, (modifiers[0].action as KeyAction.Modifier).bit)
        assertEquals(HidModifier.LEFT_ALT, (modifiers[1].action as KeyAction.Modifier).bit)
        assertEquals(HidModifier.LEFT_GUI, (modifiers[2].action as KeyAction.Modifier).bit)
        val arrows = row.drop(3).map { (it.action as KeyAction.Press).usage }
        assertEquals(
            listOf(HidUsage.LEFT, HidUsage.UP, HidUsage.DOWN, HidUsage.RIGHT),
            arrows,
        )
    }

    @Test
    fun theSpaceRowIsSharedByEveryLayer() {
        val layout = KeyboardLayouts.LETTERS
        assertEquals(HidUsage.SPACE, press(layout, "common_space").usage)
        assertEquals(HidUsage.COMMA, press(layout, "common_comma").usage)
        assertEquals(HidUsage.PERIOD, press(layout, "common_period").usage)
        assertEquals(HidUsage.ENTER, press(layout, "common_enter").usage)
    }

    @Test
    fun theSymbolLayerHoldsTheDigits() {
        val layout = KeyboardLayouts.SYMBOLS_ONE
        val digits = layout.rows[0].keys.map { (it.action as KeyAction.Press).usage }
        assertEquals(
            listOf(
                HidUsage.ONE, HidUsage.TWO, HidUsage.THREE, HidUsage.FOUR, HidUsage.FIVE,
                HidUsage.SIX, HidUsage.SEVEN, HidUsage.EIGHT, HidUsage.NINE, HidUsage.ZERO,
            ),
            digits,
        )
        assertTrue(layout.rows[0].keys.none { (it.action as KeyAction.Press).shifted })
    }

    @Test
    fun shiftedSymbolsUseTheBaseUsagePlusShift() {
        val layout = KeyboardLayouts.SYMBOLS_ONE
        val bang = press(layout, "sym1_excl")
        assertEquals(HidUsage.ONE, bang.usage)
        assertTrue(bang.shifted)

        val at = press(layout, "sym1_at")
        assertEquals(HidUsage.TWO, at.usage)
        assertTrue(at.shifted)

        val tilde = press(layout, "sym1_tilde")
        assertEquals(HidUsage.GRAVE, tilde.usage)
        assertTrue(tilde.shifted)
    }

    @Test
    fun theSecondSymbolLayerHoldsTheRemainingPunctuation() {
        val layout = KeyboardLayouts.SYMBOLS_TWO
        val underscore = press(layout, "sym2_underscore")
        assertEquals(HidUsage.MINUS, underscore.usage)
        assertTrue(underscore.shifted)

        val colon = press(layout, "sym2_colon")
        assertEquals(HidUsage.SEMICOLON, colon.usage)
        assertTrue(colon.shifted)

        val brace = press(layout, "sym2_rbrace")
        assertEquals(HidUsage.RIGHT_BRACKET, brace.usage)
        assertTrue(brace.shifted)

        val quote = press(layout, "sym2_quote")
        assertEquals(HidUsage.APOSTROPHE, quote.usage)
        assertFalse(quote.shifted)
    }

    @Test
    fun everySymbolKeyIsEitherAPlainUsageOrAShiftedUsage() {
        for (layer in listOf(KeyboardLayouts.SYMBOLS_ONE, KeyboardLayouts.SYMBOLS_TWO)) {
            for (spec in allKeys(layer)) {
                val action = spec.action
                if (action is KeyAction.Press) {
                    assertTrue(
                        "${spec.id} must use a real usage",
                        action.usage in HidUsage.ONE..HidUsage.KP_DOT,
                    )
                }
            }
        }
    }

    @Test
    fun theLayersCycleThroughEachOther() {
        assertEquals(KeyboardLayer.SYMBOLS_ONE, KeyboardLayouts.nextLayer(KeyboardLayer.LETTERS))
        assertEquals(KeyboardLayer.SYMBOLS_TWO, KeyboardLayouts.nextLayer(KeyboardLayer.SYMBOLS_ONE))
        assertEquals(KeyboardLayer.LETTERS, KeyboardLayouts.nextLayer(KeyboardLayer.SYMBOLS_TWO))
    }

    @Test
    fun forLayerReturnsTheMatchingLayout() {
        for (layer in KeyboardLayer.entries) {
            assertEquals(layer, KeyboardLayouts.forLayer(layer).layer)
        }
    }

    @Test
    fun theLayerKeyOfEachLayerPointsAtTheNextOne() {
        assertEquals(
            KeyboardLayer.SYMBOLS_ONE,
            (key(KeyboardLayouts.LETTERS, "layer_next").action as KeyAction.Layer).target,
        )
        assertEquals(
            KeyboardLayer.SYMBOLS_TWO,
            (key(KeyboardLayouts.SYMBOLS_ONE, "layer_next").action as KeyAction.Layer).target,
        )
        assertEquals(
            KeyboardLayer.LETTERS,
            (key(KeyboardLayouts.SYMBOLS_TWO, "layer_next").action as KeyAction.Layer).target,
        )
    }
}
