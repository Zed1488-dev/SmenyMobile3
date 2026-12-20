package ru.bemz.smeny.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.bemz.smeny.util.FieldError
import ru.bemz.smeny.util.PasswordHash
import ru.bemz.smeny.util.ShiftCalc
import ru.bemz.smeny.util.ShiftInput
import ru.bemz.smeny.util.ShiftRules
import ru.bemz.smeny.util.Times

/** Результат входа. */
sealed class LoginResult {
    data class Ok(val user: User) : LoginResult()
    object Blocked : LoginResult()
    object Wrong : LoginResult()
}

/** Результат сохранения смены: код смены или список ошибок по полям. */
data class SaveResult(val id: Long, val errors: List<FieldError>, val message: String) {
    val ok: Boolean get() = errors.isEmpty()
}

/** Справочники для карточки смены. */
data class Dictionaries(val employees: List<Employee>, val sections: List<Section>, val schedules: List<Schedule>)

/** Единая точка доступа экранов к данным. */
class ShiftRepository(private val db: AppDatabase) {

    private val dao = db.dao()
    private val seedMutex = Mutex()

    @Volatile
    private var seeded = false

    suspend fun ensureData() {
        if (seeded) return
        seedMutex.withLock {
            if (!seeded) {
                db.withTransaction { SeedData.fillIfEmpty(dao) }
                seeded = true
            }
        }
    }

    suspend fun login(login: String, password: String): LoginResult {
        ensureData()
        val user = dao.findUser(login.trim()) ?: return LoginResult.Wrong
        if (user.blocked) return LoginResult.Blocked
        return if (PasswordHash.sha256(password) == user.passwordHash) LoginResult.Ok(user) else LoginResult.Wrong
    }

    fun observeDay(day: Long): Flow<List<ShiftRow>> = dao.observeDay(day)

    fun observeEmployees(): Flow<List<Employee>> = dao.observeEmployees()

    fun observeTotals(fromDay: Long, toDay: Long): Flow<List<EmployeeTotals>> = dao.observeTotals(fromDay, toDay)

    suspend fun getShift(id: Long): Shift? = dao.getShift(id)

    suspend fun dictionaries(): Dictionaries {
        ensureData()
        return Dictionaries(dao.employees(), dao.sections(), dao.schedules())
    }

    suspend fun nextNumber(day: Long): Int = (dao.maxNumber(day) ?: 0) + 1

    /**
     * Проверка и сохранение смены. newStatus — новый статус (null — оставить прежний).
     * Пересечение смен и номер проверяются внутри одной операции.
     */
    suspend fun save(id: Long, input: ShiftInput, newStatus: String?, userLogin: String): SaveResult =
        db.withTransaction {
            val current = if (id != 0L) dao.getShift(id) else null
            if (id != 0L && current == null) return@withTransaction SaveResult(id, listOf(FieldError.general("Смена не найдена.")), "")
            if (current != null && current.status != ShiftStatus.DRAFT && current.status != ShiftStatus.ISSUED) {
                return@withTransaction SaveResult(id, listOf(FieldError.general("Смену в статусе «${current.status}» изменить нельзя.")), "")
            }
            val employee = dao.employees().firstOrNull { it.id == input.employeeId }
            val schedule = dao.schedules().firstOrNull { it.id == input.scheduleId }
            val overlap = if (employee != null) dao.findOverlap(input.employeeId, input.start, input.end, id) else null
            val errors = ShiftRules.validate(input, employee, overlap, Times.today(), isNew = current == null)
            if (errors.isNotEmpty()) return@withTransaction SaveResult(id, errors, "")

            val norm = ShiftRules.norm(employee, schedule)
            val calc = ShiftCalc.calculate(input.start, input.end, input.breakMinutes, norm, input.attendance)
            val base = current ?: Shift(
                number = (dao.maxNumber(input.date) ?: 0) + 1, date = input.date, employeeId = 0, sectionId = 0,
                scheduleId = 0, startAt = 0, endAt = 0, breakMinutes = 0, attendance = input.attendance,
                createdBy = userLogin, createdAt = System.currentTimeMillis()
            )
            val number = if (current != null && current.date != input.date) (dao.maxNumber(input.date) ?: 0) + 1 else base.number
            val shift = base.copy(
                number = number, date = input.date, employeeId = input.employeeId, sectionId = input.sectionId,
                scheduleId = input.scheduleId, startAt = input.start, endAt = input.end, breakMinutes = input.breakMinutes,
                attendance = input.attendance, substituteForId = input.substituteForId, note = input.note.trim(),
                status = newStatus ?: base.status, workedHours = calc.workedHours, nightHours = calc.nightHours,
                deviation = calc.overtime
            )
            val savedId = if (current == null) dao.insertShift(shift) else { dao.updateShift(shift); id }
            SaveResult(savedId, emptyList(), "Смена №${shift.number} от ${Times.date(shift.date)}")
        }

    /** Отмена смены (только черновик или выданная). */
    suspend fun cancel(id: Long): String = db.withTransaction {
        val shift = dao.getShift(id) ?: return@withTransaction "Смена не найдена."
        if (shift.status == ShiftStatus.CLOSED || shift.status == ShiftStatus.CANCELLED) {
            return@withTransaction "Смену в статусе «${shift.status}» отменить нельзя."
        }
        dao.updateShift(shift.copy(status = ShiftStatus.CANCELLED))
        "Смена №${shift.number} отменена"
    }
}
