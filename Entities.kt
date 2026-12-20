package ru.bemz.smeny.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.bemz.smeny.util.Times

/** Роли пользователей — как в десктопной программе «Учёт смен». */
object Roles {
    const val ADMIN = "Администратор"
    const val TIMEKEEPER = "Табельщик"
    const val ACCOUNTANT = "Бухгалтер"

    fun canEdit(role: String): Boolean = role == ADMIN || role == TIMEKEEPER
}

/** Статусы смены. */
object ShiftStatus {
    const val DRAFT = "Черновик"
    const val ISSUED = "Выдана"
    const val CLOSED = "Закрыта"
    const val CANCELLED = "Отменена"

    val all = listOf(DRAFT, ISSUED, CLOSED, CANCELLED)
}

/** Виды явки и отсутствия. */
object Attendance {
    const val PRESENT = "Явка"
    const val SICK = "Больничный"
    const val VACATION = "Отпуск"
    const val ABSENT = "Прогул"
    const val TRIP = "Командировка"

    val all = listOf(PRESENT, SICK, VACATION, ABSENT, TRIP)

    /** Виды, при которых сотрудник работает и часы считаются. */
    fun isWorking(type: String): Boolean = type == PRESENT || type == TRIP
}

@Entity(tableName = "users")
data class User(
    @PrimaryKey val login: String,
    val passwordHash: String,
    val fullName: String,
    val role: String,
    val blocked: Boolean = false
)

@Entity(tableName = "schedules")
data class Schedule(
    @PrimaryKey val id: Long,
    val name: String,
    /** Начало смены, минуты от полуночи. */
    val startMinutes: Int,
    /** Окончание смены, минуты от полуночи (меньше начала — смена через полночь). */
    val endMinutes: Int,
    val breakMinutes: Int,
    val normHours: Double,
    val archived: Boolean = false
) {
    fun label(): String = "$name (${Times.hm(startMinutes)}–${Times.hm(endMinutes)})"

    /** Продолжительность смены по графику в минутах. */
    fun lengthMinutes(): Int {
        val length = endMinutes - startMinutes
        return if (length <= 0) length + 24 * 60 else length
    }
}

@Entity(tableName = "sections")
data class Section(
    @PrimaryKey val id: Long,
    val code: String,
    val name: String,
    val responsible: String,
    val scheduleId: Long,
    val archived: Boolean = false
)

@Entity(tableName = "employees")
data class Employee(
    @PrimaryKey val id: Long,
    val tabNumber: String,
    val fullName: String,
    val position: String,
    val sectionId: Long,
    val scheduleId: Long,
    val normHours: Double,
    val archived: Boolean = false
)

@Entity(
    tableName = "shifts",
    indices = [Index("employeeId"), Index(value = ["date", "number"], unique = true)]
)
data class Shift(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Номер смены, уникален в рамках даты. */
    val number: Int,
    /** Дата смены — номер дня от 01.01.1970. */
    val date: Long,
    val employeeId: Long,
    val sectionId: Long,
    val scheduleId: Long,
    /** Время начала и окончания — миллисекунды. */
    val startAt: Long,
    val endAt: Long,
    val breakMinutes: Int,
    val attendance: String,
    /** Кого подменяет сотрудник (0 — подмены нет). */
    val substituteForId: Long = 0,
    val note: String = "",
    val status: String = ShiftStatus.DRAFT,
    val workedHours: Double = 0.0,
    val nightHours: Double = 0.0,
    /** Отклонение от нормы: плюс — переработка, минус — недоработка. */
    val deviation: Double = 0.0,
    val createdBy: String = "",
    val createdAt: Long = 0
)

/** Смена вместе с ФИО сотрудника и названием участка (строка журнала). */
data class ShiftRow(
    @Embedded val shift: Shift,
    val employeeName: String,
    val tabNumber: String,
    val sectionName: String
)

/** Итоги сотрудника за период. */
data class EmployeeTotals(
    val employeeId: Long,
    val shifts: Int,
    val hours: Double,
    val night: Double,
    val overtime: Double
)
