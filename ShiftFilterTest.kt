package ru.bemz.smeny

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.bemz.smeny.data.Attendance
import ru.bemz.smeny.data.Shift
import ru.bemz.smeny.data.ShiftRow
import ru.bemz.smeny.data.ShiftStatus
import ru.bemz.smeny.ui.shifts.ShiftFilter
import ru.bemz.smeny.util.Times

class ShiftFilterTest {

    private fun row(n: Int, name: String, tab: String, status: String, worked: Double, dev: Double) = ShiftRow(
        Shift(id = n.toLong(), number = n, date = 0, employeeId = n.toLong(), sectionId = 1, scheduleId = 1,
            startAt = 0, endAt = 0, breakMinutes = 0, attendance = Attendance.PRESENT, status = status,
            workedHours = worked, deviation = dev),
        name, tab, "Механический цех"
    )

    private val rows = listOf(
        row(1, "Алексеев Игорь Петрович", "00101", ShiftStatus.CLOSED, 9.5, 1.5),
        row(2, "Борисова Ольга Николаевна", "00102", ShiftStatus.ISSUED, 8.0, 0.0),
        row(3, "Васильев Денис Андреевич", "00203", ShiftStatus.CANCELLED, 8.0, 0.0)
    )

    @Test
    fun filter() {
        assertEquals(listOf(2), ShiftFilter.apply(rows, "", ShiftStatus.ISSUED).map { it.shift.number })
        assertEquals(listOf(1), ShiftFilter.apply(rows, "алексеев", ShiftFilter.ALL).map { it.shift.number })
        assertEquals(listOf(3), ShiftFilter.apply(rows, "00203", ShiftFilter.ALL).map { it.shift.number })
        // номер смены или часть табельного номера
        assertEquals(listOf(2, 3), ShiftFilter.apply(rows, "2", ShiftFilter.ALL).map { it.shift.number })
    }

    @Test
    fun totals_skipCancelled() {
        val t = ShiftFilter.totals(rows)
        assertEquals(2, t.count)
        assertEquals(17.5, t.hours, 0.001)
        assertEquals(1.5, t.overtime, 0.001)
    }

    @Test
    fun formatting() {
        assertEquals("7,5", Times.hours(7.5))
        assertEquals("+1,5", Times.signed(1.5))
        assertEquals("-8", Times.signed(-8.0))
        assertEquals("сб, 19 декабря 2026", Times.dayTitle(java.time.LocalDate.of(2026, 12, 19).toEpochDay()))
    }
}
