package com.thetriptracker.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptSizingTest {
    @Test fun `long edge is capped and the shape kept`() {
        assertEquals(1600 to 1200, ReceiptSizing.fit(4000, 3000, 1600))
        assertEquals(900 to 1600, ReceiptSizing.fit(2250, 4000, 1600))
    }

    @Test fun `small photos are never scaled up`() {
        assertEquals(800 to 600, ReceiptSizing.fit(800, 600, 1600))
    }

    @Test fun `the first attempt that fits wins, best quality and size first`() {
        val tried = mutableListOf<Pair<Int, Int>>()
        val out = ReceiptSizing.shrink(limit = 100, edges = listOf(1600, 900), qualities = listOf(80, 60)) { e, q ->
            tried += e to q
            ByteArray(if (e == 1600 && q == 60) 90 else 200)
        }
        assertEquals(90, out.size)
        assertEquals(listOf(1600 to 80, 1600 to 60), tried)
    }

    @Test fun `if nothing fits the last and smallest attempt is used`() {
        val out = ReceiptSizing.shrink(limit = 10, edges = listOf(1600, 900), qualities = listOf(80, 60)) { e, q -> ByteArray(e / 100 + q / 10) }
        assertEquals(900 / 100 + 6, out.size)
    }
}
