package com.thetriptracker.app.domain.money

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MinorUnitsTest {

    @Test
    fun decimalsComeFromTheCurrency() {
        assertEquals(2, MinorUnits.decimalsFor("INR"))
        assertEquals(2, MinorUnits.decimalsFor("USD"))
        assertEquals(0, MinorUnits.decimalsFor("JPY"))
        assertEquals(3, MinorUnits.decimalsFor("KWD"))
        assertEquals(2, MinorUnits.decimalsFor("not-a-code"))
    }

    @Test
    fun parsesTypedAmountsWithoutFloatingPoint() {
        assertEquals(10000L, MinorUnits.parse("100", 2))
        assertEquals(10050L, MinorUnits.parse("100.5", 2))
        assertEquals(10005L, MinorUnits.parse("100.05", 2))
        assertEquals(123456789L, MinorUnits.parse("1,234,567.89", 2))
        assertEquals(50L, MinorUnits.parse(".5", 2))
        assertEquals(1200L, MinorUnits.parse(" 12. ", 2))
        assertEquals(0L, MinorUnits.parse("0", 2))
        assertEquals(1500L, MinorUnits.parse("1500", 0))
        // 0.1 + 0.2 style float errors cannot happen
        assertEquals(30L, MinorUnits.parse("0.30", 2))
    }

    @Test
    fun rejectsWhatIsNotAnAmount() {
        assertNull(MinorUnits.parse("", 2))
        assertNull(MinorUnits.parse(".", 2))
        assertNull(MinorUnits.parse("abc", 2))
        assertNull(MinorUnits.parse("-5", 2))
        assertNull(MinorUnits.parse("1.234", 2))
        assertNull(MinorUnits.parse("1.5", 0))
        assertNull(MinorUnits.parse("1.2.3", 2))
        assertNull(MinorUnits.parse("9999999999999999", 2)) // too large to be a real expense
    }

    @Test
    fun formatsForDisplay() {
        assertEquals("100.00", MinorUnits.format(10000, 2))
        assertEquals("0.05", MinorUnits.format(5, 2))
        assertEquals("-33.34", MinorUnits.format(-3334, 2))
        assertEquals("1500", MinorUnits.format(1500, 0))
        assertEquals("1.005", MinorUnits.format(1005, 3))
    }
}
