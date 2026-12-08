package com.example.client

import com.example.client.ui.components.RapidDuplicateCharGuard
import org.junit.Assert.assertEquals
import org.junit.Test

class InputDebounceRobolectricTest {

    @Test
    fun rapidDuplicateCharGuard_blocksIdenticalCharacterWithin60Ms() {
        var fakeTimeMs = 1000L
        val guard = RapidDuplicateCharGuard(windowMs = 60L, nowMs = { fakeTimeMs })

        var text = ""
        text = guard.filterChange(text, "h")
        assertEquals("h", text)

        // Browser emulator fires a duplicate 'h' 15ms later -> rejected
        fakeTimeMs = 1015L
        text = guard.filterChange(text, "hh")
        assertEquals("h", text)

        // Next different character 'e' arrives 10ms later -> accepted
        fakeTimeMs = 1025L
        text = guard.filterChange(text, "he")
        assertEquals("he", text)

        // First 'l' arrives
        fakeTimeMs = 1100L
        text = guard.filterChange(text, "hel")
        assertEquals("hel", text)

        // Duplicate 'l' bounce 25ms later -> rejected
        fakeTimeMs = 1125L
        text = guard.filterChange(text, "hell")
        assertEquals("hel", text)

        // Intentional second 'l' typed after >= 60ms -> accepted ("hell")
        fakeTimeMs = 1180L
        text = guard.filterChange(text, "hell")
        assertEquals("hell", text)
    }

    @Test
    fun rapidDuplicateCharGuard_allowsBackspaceAndMiddleEditDeduplication() {
        var fakeTimeMs = 2000L
        val guard = RapidDuplicateCharGuard(windowMs = 60L, nowMs = { fakeTimeMs })

        var text = guard.filterChange("", "abc")
        assertEquals("abc", text)

        // Inserting duplicate 'a' right after 'a' within 20ms -> "aabc" rejected
        fakeTimeMs = 2020L
        text = guard.filterChange(text, "aabc")
        assertEquals("abc", text)

        // Backspace always allowed immediately
        fakeTimeMs = 2030L
        text = guard.filterChange(text, "ab")
        assertEquals("ab", text)
    }
}
