package ru.bemz.smeny.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

private const val ROW =
    "SELECT s.*, e.fullName AS employeeName, e.tabNumber AS tabNumber, sec.name AS sectionName " +
        "FROM shifts s JOIN employees e ON e.id = s.employeeId JOIN sections sec ON sec.id = s.sectionId"

/** Запросы к хранилищу смен. */
@Dao
interface ShiftDao {

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Query("SELECT * FROM users WHERE login = :login COLLATE NOCASE LIMIT 1")
    suspend fun findUser(login: String): User?

    @Query("$ROW WHERE s.date = :day ORDER BY s.number")
    fun observeDay(day: Long): Flow<List<ShiftRow>>

    @Query("SELECT * FROM shifts WHERE id = :id")
    suspend fun getShift(id: Long): Shift?

    @Query("SELECT MAX(number) FROM shifts WHERE date = :day")
    suspend fun maxNumber(day: Long): Int?

    @Query(
        "SELECT * FROM shifts WHERE employeeId = :employeeId AND id != :exceptId " +
            "AND status != 'Отменена' AND startAt < :end AND :start < endAt LIMIT 1"
    )
    suspend fun findOverlap(employeeId: Long, start: Long, end: Long, exceptId: Long): Shift?

    @Query("SELECT * FROM employees ORDER BY fullName")
    suspend fun employees(): List<Employee>

    @Query("SELECT * FROM sections ORDER BY name")
    suspend fun sections(): List<Section>

    @Query("SELECT * FROM schedules ORDER BY id")
    suspend fun schedules(): List<Schedule>

    @Query("SELECT * FROM employees WHERE archived = 0 ORDER BY fullName")
    fun observeEmployees(): Flow<List<Employee>>

    @Query(
        "SELECT employeeId, COUNT(*) AS shifts, SUM(workedHours) AS hours, SUM(nightHours) AS night, " +
            "SUM(CASE WHEN deviation > 0 THEN deviation ELSE 0 END) AS overtime FROM shifts " +
            "WHERE date BETWEEN :fromDay AND :toDay AND status != 'Отменена' GROUP BY employeeId"
    )
    fun observeTotals(fromDay: Long, toDay: Long): Flow<List<EmployeeTotals>>

    @Insert
    suspend fun insertUsers(items: List<User>)

    @Insert
    suspend fun insertSchedules(items: List<Schedule>)

    @Insert
    suspend fun insertSections(items: List<Section>)

    @Insert
    suspend fun insertEmployees(items: List<Employee>)

    @Insert
    suspend fun insertShifts(items: List<Shift>)

    @Insert
    suspend fun insertShift(shift: Shift): Long

    @Update
    suspend fun updateShift(shift: Shift)
}
