package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** Slots are listed from the bottom up. */
class ButtonSlotsTest {
    @Test
    fun emptySlotAddsOnTop() {
        assertEquals(listOf("camera", "maps"), listOf("camera").withAppInSlot("maps", 2))
        assertEquals(listOf("maps"), emptyList<String>().withAppInSlot("maps", 0))
    }

    @Test
    fun fourthFitsOnTop() {
        assertEquals(listOf("camera", "wallet", "phone", "maps"), listOf("camera", "wallet", "phone").withAppInSlot("maps", 3))
    }

    @Test
    fun occupiedSlotMovesItsAppToTheFreeSlot() {
        assertEquals(listOf("maps", "wallet", "camera"), listOf("camera", "wallet").withAppInSlot("maps", 0))
        assertEquals(listOf("camera", "maps", "wallet"), listOf("camera", "wallet").withAppInSlot("maps", 1))
    }

    @Test
    fun occupiedSlotWithAllFullSendsItsAppBack() {
        assertEquals(
            listOf("camera", "maps", "phone", "music"),
            listOf("camera", "wallet", "phone", "music").withAppInSlot("maps", 1),
        )
    }

    @Test
    fun noRoomOnTopWhenAllFull() {
        val full = listOf("camera", "wallet", "phone", "music")
        assertEquals(full, full.withAppInSlot("maps", 4))
    }

    @Test
    fun buttonOntoOccupiedSlotSwaps() {
        assertEquals(listOf("phone", "wallet", "camera"), listOf("camera", "wallet", "phone").withAppInSlot("phone", 0))
    }

    @Test
    fun buttonOntoEmptySlotMovesToTop() {
        assertEquals(listOf("wallet", "camera"), listOf("camera", "wallet").withAppInSlot("camera", 2))
    }

    @Test
    fun buttonOntoItsOwnSlotStays() {
        val slots = listOf("camera", "wallet")
        assertEquals(slots, slots.withAppInSlot("wallet", 1))
    }
}
