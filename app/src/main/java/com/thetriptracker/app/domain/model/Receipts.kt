package com.thetriptracker.app.domain.model

/**
 * Receipt photo sizing (docs/offline-and-sync.md, "Receipt photos"): about 300 KB per photo, so it
 * uploads quickly on a weak signal and stays inside the free Storage quota.
 */
object ReceiptSizing {
    /** The one receipt per expense, stored under this name (firebase/storage.rules). */
    const val FILE_NAME = "receipt.jpg"
    const val TARGET_BYTES = 300 * 1024
    val EDGES = listOf(1600, 1200, 900)
    val QUALITIES = listOf(85, 75, 65, 55, 45)

    /** Width and height scaled so the long edge is at most [maxEdge]; never scaled up. */
    fun fit(width: Int, height: Int, maxEdge: Int): Pair<Int, Int> {
        val long = maxOf(width, height)
        if (long <= maxEdge || long <= 0) return width to height
        val scale = maxEdge.toDouble() / long
        return maxOf(1, Math.round(width * scale).toInt()) to maxOf(1, Math.round(height * scale).toInt())
    }

    /**
     * The best encoding that fits in [limit]: the largest edge first, then lower qualities, then
     * smaller edges. If nothing fits, the smallest attempt is used.
     */
    fun shrink(
        limit: Int = TARGET_BYTES,
        edges: List<Int> = EDGES,
        qualities: List<Int> = QUALITIES,
        encode: (edge: Int, quality: Int) -> ByteArray,
    ): ByteArray {
        var last = ByteArray(0)
        for (edge in edges) {
            for (q in qualities) {
                last = encode(edge, q)
                if (last.size <= limit) return last
            }
        }
        return last
    }
}
