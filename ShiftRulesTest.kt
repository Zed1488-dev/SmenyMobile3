package ru.bemz.smeny

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.bemz.smeny.data.Attendance
import ru.bemz.smeny.data.Employee
import ru.bemz.smeny.data.Shift
import ru.bemz.smeny.util.CalcResult
import ru.bemz.smeny.util.Field
import ru.bemz.smeny.util.ShiftInput
import ru.bemz.smeny.util.ShiftRules
import ru.bemz.smeny.util.Times
import java.time.LocalDate

class ShiftRulesTest {

    private val day = LocalDate.of(2026, 12, 18).toEpochDay()
    private val emp = Employee(3, "00203", "Васильев Денис Андреевич", "Слесарь-сборщик", 2, 1, 8.0)
    private val ok = ShiftInput(day, 3, 2, 1, Times.at(day, 8 * 60), Times.at(day, 17 * 60), 60, Attendance.PRESENT, 0, "")

    private fun fields(input: ShiftInput, overlap: Shift? = null, today: Long = day) =
        ShiftRules.validate(input, emp, overlap, today, isNew = true).map { it.field to it.message }

    @Test
    fun correctShift_hasNoErrors() = assertTrue(fields(ok).isEmpty())

    @Test
    fun checks() {
        assertEquals(listOf(Field.END to "Время ухода должно быть позже времени начала"),
            fields(ok.copy(end = ok.start)))
        assertEquals(listOf(Field.DATE to "Дата смены не может быть больше текущей"), fields(ok, today = day - 1))
        assertEquals(listOf(Field.BREAK to "Перерыв не может быть больше продолжительности смены"),
            fields(ok.copy(breakMinutes = 540)))
        assertEquals(listOf(Field.SUBSTITUTE to "Сотрудник не может подменять сам себя"),
            fields(ok.copy(substituteForId = 3)))
        assertEquals(listOf(Field.START to "Начало смены должно приходиться на дату смены"),
            fields(ok.copy(start = Times.at(day + 1, 8 * 60), end = Times.at(day + 1, 17 * 60))))
        assertEquals(listOf(Field.END to "Смена не может длиться больше 24 часов"),
            fields(ok.copy(end = Times.at(day + 1, 9 * 60))))
        assertEquals(Field.SECTION, fields(ok.copy(sectionId = 0)).single().first)
    }

    @Test
    fun overlap_isReported() {
        val other = Shift(id = 5, number = 2, date = day, employeeId = 3, sectionId = 2, scheduleId = 1,
            startAt = Times.at(day, 7 * 60), endAt = Times.at(day, 12 * 60), breakMinutes = 0, attendance = Attendance.PRESENT)
        assertEquals(listOf(Field.EMPLOYEE to "Пересечение со сменой №2 от 18.12.2026 (07:00–12:00)"), fields(ok, other))
    }

    @Test
    fun closeChecks() {
        assertEquals("При явке отработанное время должно быть больше нуля.",
            ShiftRules.closeError(CalcResult(0.0, 0.0, -8.0), Attendance.PRESENT))
        assertEquals(null, ShiftRules.closeError(CalcResult(0.0, 0.0, 0.0), Attendance.SICK))
        assertTrue(ShiftRules.needsDeviationWarning(CalcResult(13.0, 0.0, 5.0), 8.0))
        assertFalse(ShiftRules.needsDeviationWarning(CalcResult(9.0, 0.0, 1.0), 8.0))
    }
}
