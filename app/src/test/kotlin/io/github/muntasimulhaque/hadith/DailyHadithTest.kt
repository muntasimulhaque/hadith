package io.github.muntasimulhaque.hadith

import io.github.muntasimulhaque.hadith.daily.DailyHadithScheduler
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class DailyHadithTest {

    private val zone: ZoneId = ZoneId.systemDefault()

    private fun millis(time: LocalTime): Long =
        LocalDate.now(zone).atTime(time).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `an hour later today is the next occurrence`() {
        assertEquals(
            60 * 60 * 1000L,
            DailyHadithScheduler.nextOccurrence(7 * 60, millis(LocalTime.of(6, 0))),
        )
    }

    @Test
    fun `an hour already passed waits for tomorrow`() {
        assertEquals(
            23 * 60 * 60 * 1000L,
            DailyHadithScheduler.nextOccurrence(7 * 60, millis(LocalTime.of(8, 0))),
        )
    }
}
