package ru.bemz.smeny.util

import ru.bemz.smeny.data.Employee
import ru.bemz.smeny.data.Schedule
import ru.bemz.smeny.data.Shift

/** Поля карточки смены, к которым относятся ошибки. */
enum class Field { GENERAL, DATE, EMPLOYEE, SECTION, SCHEDULE, START, END, BREAK, ATTENDANCE, SUBSTITUTE, NOTE }

data class FieldError(val field: Field, val message: String) {
    companion object {
        fun general(message: String) = FieldError(Field.GENERAL, message)
    }
}

/** Данные смены, введённые на экране. */
data class ShiftInput(
    val date: Long,
    val employeeId: Long,
    val sectionId: Long,
    val scheduleId: Long,
    val start: Long,
    val end: Long,
    val breakMinutes: Int,
    val attendance: String,
    val substituteForId: Long,
    val note: String
)

/** Правила проверки смены — перенос ValidateForm, CheckTimes и btnCloseShift_Click десктопной программы. */
object ShiftRules {
    const val MAX_NOTE = 255
    const val WARN_DEVIATION = 4.0

    fun norm(employee: Employee?, schedule: Schedule?): Double = when {
        employee != null && employee.normHours > 0 -> employee.normHours
        schedule != null -> schedule.normHours
        else -> 0.0
    }

    /** Проверка хронологии времени начала и ухода. */
    fun timeErrors(date: Long, start: Long, end: Long): List<FieldError> = when {
        end <= start -> listOf(FieldError(Field.END, "Время ухода должно быть позже времени начала"))
        Times.dayOf(start) != date -> listOf(FieldError(Field.START, "Начало смены должно приходиться на дату смены"))
        end - start > 24 * 3_600_000L -> listOf(FieldError(Field.END, "Смена не может длиться больше 24 часов"))
        else -> emptyList()
    }

    fun validate(input: ShiftInput, employee: Employee?, overlap: Shift?, today: Long, isNew: Boolean): List<FieldError> {
        val errors = mutableListOf<FieldError>()
        if (input.date > today) errors += FieldError(Field.DATE, "Дата смены не может быть больше текущей")
        when {
            employee == null -> errors += FieldError(Field.EMPLOYEE, "Выберите сотрудника")
            employee.archived && isNew -> errors += FieldError(Field.EMPLOYEE, "Сотрудник уволен (в архиве)")
        }
        if (input.sectionId == 0L) errors += FieldError(Field.SECTION, "Выберите участок")
        if (input.scheduleId == 0L) errors += FieldError(Field.SCHEDULE, "Выберите график")
        if (input.attendance.isBlank()) errors += FieldError(Field.ATTENDANCE, "Выберите вид явки")

        val timeErrors = timeErrors(input.date, input.start, input.end)
        errors += timeErrors
        if (timeErrors.isEmpty() && input.breakMinutes >= (input.end - input.start) / 60_000) {
            errors += FieldError(Field.BREAK, "Перерыв не может быть больше продолжительности смены")
        }
        if (input.breakMinutes < 0) errors += FieldError(Field.BREAK, "Перерыв не может быть отрицательным")
        if (employee != null && input.substituteForId == employee.id) {
            errors += FieldError(Field.SUBSTITUTE, "Сотрудник не может подменять сам себя")
        }
        if (input.note.length > MAX_NOTE) errors += FieldError(Field.NOTE, "Не более 255 символов")
        if (overlap != null) {
            errors += FieldError(
                Field.EMPLOYEE,
                "Пересечение со сменой №${overlap.number} от ${Times.date(overlap.date)} " +
                    "(${Times.time(overlap.startAt)}–${Times.time(overlap.endAt)})"
            )
        }
        return errors
    }

    /** Проверка перед закрытием: при явке часы должны быть больше нуля. */
    fun closeError(calc: CalcResult, attendance: String): String? =
        if (ru.bemz.smeny.data.Attendance.isWorking(attendance) && calc.workedHours <= 0)
            "При явке отработанное время должно быть больше нуля." else null

    /** Нужно ли предупреждение о большом отклонении от нормы. */
    fun needsDeviationWarning(calc: CalcResult, norm: Double): Boolean =
        norm > 0 && Math.abs(calc.overtime) > WARN_DEVIATION
}
