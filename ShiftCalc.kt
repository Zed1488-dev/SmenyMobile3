package ru.bemz.smeny.util

import ru.bemz.smeny.data.Attendance
import java.time.LocalDateTime

/** Результат расчёта смены. */
data class CalcResult(val workedHours: Double, val nightHours: Double, val overtime: Double)

/**
 * Расчёт показателей смены — перенос функции Calculator.CalculateOvertime десктопной программы:
 * отработанное время, ночные часы с 22:00 до 06:00 (ст. 96, 154 ТК РФ), отклонение от нормы (ст. 99 ТК РФ).
 */
object ShiftCalc {
    const val NIGHT_START_HOUR = 22L
    const val NIGHT_END_HOUR = 6L

    fun calculate(start: Long, end: Long, breakMinutes: Int, normHours: Double, attendance: String): CalcResult {
        if (!Attendance.isWorking(attendance)) {
            // Отсутствие: часов нет, прогул — недоработка на всю норму
            return CalcResult(0.0, 0.0, if (attendance == Attendance.ABSENT) -normHours else 0.0)
        }
        val totalMinutes = (end - start) / 60_000.0
        require(totalMinutes >= 0) { "Время ухода раньше времени начала смены." }

        val worked = maxOf(0.0, totalMinutes - breakMinutes)
        var night = nightMinutes(Times.local(start), Times.local(end))
        // Перерыв вычитается из ночных часов пропорционально их доле в смене
        if (totalMinutes > 0 && breakMinutes > 0) night -= breakMinutes * (night / totalMinutes)
        night = maxOf(0.0, night)

        val workedHours = round2(worked / 60.0)
        val overtime = if (normHours <= 0) 0.0 else round2(workedHours - normHours)
        return CalcResult(workedHours, round2(night / 60.0), overtime)
    }

    /** Сколько минут интервала попадает в ночное время. */
    fun nightMinutes(start: LocalDateTime, end: LocalDateTime): Double {
        var total = 0.0
        var day = start.toLocalDate().minusDays(1)
        while (!day.isAfter(end.toLocalDate())) {
            val nStart = day.atStartOfDay().plusHours(NIGHT_START_HOUR)
            val nEnd = day.plusDays(1).atStartOfDay().plusHours(NIGHT_END_HOUR)
            val a = if (start.isAfter(nStart)) start else nStart
            val b = if (end.isBefore(nEnd)) end else nEnd
            if (b.isAfter(a)) total += java.time.Duration.between(a, b).toMinutes()
            day = day.plusDays(1)
        }
        return total
    }

    private fun round2(v: Double): Double = Math.round(v * 100) / 100.0
}
