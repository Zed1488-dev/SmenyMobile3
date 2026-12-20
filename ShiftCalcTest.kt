package ru.bemz.smeny

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.bemz.smeny.data.Attendance
import ru.bemz.smeny.util.ShiftCalc
import ru.bemz.smeny.util.Times
import java.time.LocalDateTime

/** Модульные тесты расчёта смены (перенос Calculator.CalculateOvertime). */
class ShiftCalcTest {

    private fun ms(d: Int, h: Int, m: Int = 0) = Times.millis(LocalDateTime.of(2026, 12, d, h, m))

    @Test
    fun dayShift_withOvertime() {
        val c = ShiftCalc.calculate(ms(18, 8), ms(18, 18, 30), 60, 8.0, Attendance.PRESENT)
        assertEquals(9.5, c.workedHours, 0.001)
        assertEquals(0.0, c.nightHours, 0.001)
        assertEquals(1.5, c.overtime, 0.001)
    }

    @Test
    fun nightShift_breakReducesNightHours() {
        // 22:00–07:00, перерыв 60 мин: ночных 480 мин минус 60 × 480 / 540
        val c = ShiftCalc.calculate(ms(17, 22), ms(18, 7), 60, 8.0, Attendance.PRESENT)
        assertEquals(8.0, c.workedHours, 0.001)
        assertEquals(7.11, c.nightHours, 0.001)
        assertEquals(0.0, c.overtime, 0.001)
    }

    @Test
    fun eveningShift_untilMidnight() {
        val c = ShiftCalc.calculate(ms(18, 16), ms(19, 0), 30, 7.5, Attendance.PRESENT)
        assertEquals(7.5, c.workedHours, 0.001)
        assertEquals(1.88, c.nightHours, 0.001)
    }

    @Test
    fun absence() {
        assertEquals(-8.0, ShiftCalc.calculate(ms(18, 8), ms(18, 17), 60, 8.0, Attendance.ABSENT).overtime, 0.0)
        val sick = ShiftCalc.calculate(ms(18, 8), ms(18, 17), 60, 8.0, Attendance.SICK)
        assertEquals(0.0, sick.workedHours, 0.0)
        assertEquals(0.0, sick.overtime, 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun endBeforeStart_isRejected() {
        ShiftCalc.calculate(ms(18, 17), ms(18, 8), 60, 8.0, Attendance.PRESENT)
    }
}
