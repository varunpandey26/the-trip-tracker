package com.thetriptracker.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Must agree with functions/src/rules.ts (normalizeCode, formatCode). */
class TripCodeTest {

    @Test
    fun alphabetMatchesTheServer() {
        assertEquals("ABCDEFGHJKMNPQRSTUVWXYZ23456789", TripCode.ALPHABET)
        assertEquals(31, TripCode.ALPHABET.toSet().size)
    }

    @Test
    fun normalizesWhatPeopleType() {
        assertEquals("ABCDEF", TripCode.normalize("abc-def"))
        assertEquals("ABCDEF", TripCode.normalize(" ABC DEF "))
        assertNull(TripCode.normalize("ABCDE"))
        assertNull(TripCode.normalize("ABCDE0"))
        assertNull(TripCode.normalize("ABCDEFG"))
    }

    @Test
    fun formatsAsThreeDashThree() {
        assertEquals("ABC-DEF", TripCode.format("ABCDEF"))
    }

    @Test
    fun typingShowsCapitalsWithTheDash() {
        assertEquals("AB", TripCode.typing("ab"))
        assertEquals("ABC", TripCode.typing("abc"))
        assertEquals("ABC-D", TripCode.typing("abcd"))
        assertEquals("ABC-DEF", TripCode.typing("abc-def-gh"))
        assertEquals("K7M-2P9", TripCode.typing("k7m 2p9"))
        // Look-alikes that are not in the alphabet are dropped as you type.
        assertEquals("ABC", TripCode.typing("a0b1co"))
    }
}
