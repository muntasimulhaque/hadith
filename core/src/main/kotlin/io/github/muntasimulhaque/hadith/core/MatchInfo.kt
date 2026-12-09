package io.github.muntasimulhaque.hadith.core

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The hits an FTS4 matchinfo blob reports for one row, in the machine's own
 * byte order. With the 'y' flag the blob holds one count per phrase and
 * column, in query order, so the sum is every hit the row carries for the
 * query (owner decision, 0.3).
 */
object MatchInfo {
    fun hits(blob: ByteArray): Int {
        if (blob.size < 4) return 0
        val buffer = ByteBuffer.wrap(blob).order(ByteOrder.nativeOrder())
        var sum = 0
        for (offset in 0 until blob.size step 4) sum += buffer.getInt(offset)
        return sum
    }
}
