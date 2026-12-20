package ru.bemz.smeny.ui.shifts

import ru.bemz.smeny.data.ShiftRow
import ru.bemz.smeny.data.ShiftStatus

/** Итоги по отобранным сменам. */
data class DayTotals(val count: Int, val hours: Double, val overtime: Double)

/** Отбор смен дня по статусу и строке поиска. */
object ShiftFilter {
    const val ALL = ""

    fun apply(items: List<ShiftRow>, query: String, status: String): List<ShiftRow> {
        val q = query.trim().lowercase()
        return items.filter { r ->
            (status == ALL || r.shift.status == status) &&
                (q.isEmpty() || r.shift.number.toString() == q || r.employeeName.lowercase().contains(q) ||
                    r.tabNumber.contains(q) || r.shift.note.lowercase().contains(q))
        }
    }

    /** Отменённые смены в итоги не входят. */
    fun totals(items: List<ShiftRow>): DayTotals {
        val active = items.filter { it.shift.status != ShiftStatus.CANCELLED }
        return DayTotals(active.size, active.sumOf { it.shift.workedHours },
            active.sumOf { maxOf(0.0, it.shift.deviation) })
    }
}
