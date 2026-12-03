package com.qshhb.reminder.ui.calendar

import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth

class CalendarStateSaverTest {
    private val saverScope = object : SaverScope {
        override fun canBeSaved(value: Any): Boolean = true
    }

    @Test
    fun `restoring saved december keeps its year and month`() {
        // 旧版已经保存的 2026 年 12 月状态，原恢复算法会把月份算成 0 并抛异常。
        assertEquals(YearMonth.of(2026, 12), YearMonthSaver.restore(24324))
        assertEquals(YearMonth.of(2027, 1), YearMonthSaver.restore(24325))
    }

    @Test
    fun `all months round trip without changing the saved format`() {
        for (year in listOf(2025, 2026, 2027, 2028)) {
            for (month in 1..12) {
                val original = YearMonth.of(year, month)
                val saved = with(YearMonthSaver) { saverScope.save(original) }
                assertEquals(year * 12 + month, saved)
                assertEquals(original, YearMonthSaver.restore(requireNotNull(saved)))
            }
        }
    }

    @Test
    fun `restoring months around year zero preserves the date`() {
        for (year in -1..1) {
            for (month in 1..12) {
                val original = YearMonth.of(year, month)
                val saved = with(YearMonthSaver) { saverScope.save(original) }
                assertEquals(original, YearMonthSaver.restore(requireNotNull(saved)))
            }
        }
    }
}
