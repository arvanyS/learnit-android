package com.mctech.learnit.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class DeckColorTest {
    @Test
    fun presetsKeepTheirIndex() = (0..7).forEach { assertEquals(it, storedDeckColor(deckColor(it))) }

    @Test
    fun customColorSurvivesStorage() {
        val custom = 0xFFF7C36FL
        assertEquals(custom, deckColor(storedDeckColor(custom)))
    }
}
