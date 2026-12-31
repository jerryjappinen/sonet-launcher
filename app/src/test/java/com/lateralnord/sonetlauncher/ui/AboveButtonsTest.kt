package com.lateralnord.sonetlauncher.ui

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class AboveButtonsTest {
    private fun place(buttons: Int, highest: Int) = placeAboveButtons(buttons, step = 76.dp, buttonsBottom = 24.dp, highest = highest.dp)

    @Test
    fun `it's above the buttons, with room for one more`() {
        assertEquals(AboveButtonsPlace(236.dp, 0.dp), place(1, highest = 800))
        assertEquals(AboveButtonsPlace(464.dp, 0.dp), place(4, highest = 800))
    }

    @Test
    fun `it's as high as it can be on a lower screen`() {
        assertEquals(AboveButtonsPlace(300.dp, 0.dp), place(2, highest = 300))
    }

    @Test
    fun `it's beside them if there's no room above`() {
        // Three and a free place for the fourth are as tall as four.
        assertEquals(AboveButtonsPlace(24.dp, 76.dp), place(3, highest = 311))
        assertEquals(AboveButtonsPlace(24.dp, 76.dp), place(4, highest = 311))
        assertEquals(AboveButtonsPlace(328.dp, 0.dp), place(4, highest = 328))
    }
}
