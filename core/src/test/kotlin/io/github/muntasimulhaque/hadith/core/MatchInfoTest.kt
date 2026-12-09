package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class MatchInfoTest {

    @Test
    fun `one count per phrase is summed`() {
        val buffer = ByteBuffer.allocate(12).order(ByteOrder.nativeOrder())
        buffer.putInt(1)
        buffer.putInt(2)
        buffer.putInt(0)
        assertEquals(3, MatchInfo.hits(buffer.array()))
        assertEquals(0, MatchInfo.hits(ByteArray(0)))
    }
}
