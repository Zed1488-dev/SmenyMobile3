package ru.bemz.smeny.data

import ru.bemz.smeny.util.PasswordHash
import ru.bemz.smeny.util.ShiftCalc
import ru.bemz.smeny.util.Times
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Random

/** Начальные данные — те же справочники, что в десктопной программе. */
object SeedData {

    private fun user(login: String, password: String, name: String, role: String) =
        User(login, PasswordHash.sha256(password), name, role)

    val schedules = listOf(
        Schedule(1, "Дневная смена", 8 * 60, 17 * 60, 60, 8.0),
        Schedule(2, "Вечерняя смена", 16 * 60, 0, 30, 7.5),
        Schedule(3, "Ночная смена", 22 * 60, 7 * 60, 60, 8.0),
        Schedule(4, "Сутки через трое", 8 * 60, 8 * 60, 120, 22.0)
    )

    val employees = listOf(
        Employee(1, "00101", "Алексеев Игорь Петрович", "Токарь", 1, 1, 8.0),
        Employee(2, "00102", "Борисова Ольга Николаевна", "Фрезеровщик", 1, 1, 8.0),
        Employee(3, "00203", "Васильев Денис Андреевич", "Слесарь-сборщик", 2, 1, 8.0),
        Employee(4, "00204", "Григорьева Анна Сергеевна", "Слесарь-сборщик", 2, 3, 8.0),
        Employee(5, "00305", "Дмитриев Павел Олегович", "Монтажник РЭА", 3, 2, 7.5),
        Employee(6, "00306", "Егорова Мария Викторовна", "Монтажник РЭА", 3, 2, 7.5),
        Employee(7, "00407", "Жуков Роман Ильич", "Контролёр ОТК", 4, 1, 8.0),
        Employee(8, "00508", "Зайцев Николай Ефимович", "Охранник", 5, 4, 22.0)
    )

    suspend fun fillIfEmpty(dao: ShiftDao, today: LocalDate = LocalDate.now()) {
        if (dao.countUsers() > 0) return

        dao.insertUsers(listOf(
            user("admin", "admin", "Администратор системы", Roles.ADMIN),
            user("tabel", "1234", "Иванова Е.П.", Roles.TIMEKEEPER),
            user("buh", "1234", "Сидорова Н.А.", Roles.ACCOUNTANT)
        ))
        dao.insertSchedules(schedules)
        dao.insertSections(listOf(
            Section(1, "МЦ-1", "Механический цех", "Петров А.В.", 1),
            Section(2, "СЦ-2", "Сборочный цех", "Кузьмин Д.С.", 1),
            Section(3, "ЦМ-3", "Цех монтажа печатных плат", "Орлова Т.И.", 2),
            Section(4, "ОТК", "Отдел технического контроля", "Белов С.Н.", 1),
            Section(5, "ОХР", "Служба охраны", "Громов В.П.", 4)
        ))
        dao.insertEmployees(employees)
        dao.insertShifts(history(today))
    }

    /** Закрытые и выданные смены за последний месяц и черновики на сегодня. */
    fun history(today: LocalDate): List<Shift> {
        val rnd = Random(7)
        val result = mutableListOf<Shift>()
        for (back in 30 downTo 0) {
            val date = today.minusDays(back.toLong())
            if (back > 0 && (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY)) continue
            var number = 1
            for (emp in employees) {
                if (emp.scheduleId == 4L && back % 4 != 0) continue
                val sch = schedules.first { it.id == emp.scheduleId }
                val day = date.toEpochDay()
                val planStart = Times.at(day, sch.startMinutes)
                val status: String
                val start: Long
                val end: Long
                var attendance = Attendance.PRESENT
                if (back == 0) {
                    status = ShiftStatus.DRAFT
                    start = planStart
                    end = planStart + sch.lengthMinutes() * 60_000L
                } else {
                    status = if (back > 2) ShiftStatus.CLOSED else ShiftStatus.ISSUED
                    start = planStart + (rnd.nextInt(15) - 5) * 60_000L
                    val extra = if (rnd.nextInt(10) < 3) 30 + rnd.nextInt(90) else rnd.nextInt(35) - 20
                    end = planStart + (sch.lengthMinutes() + extra) * 60_000L
                    when (rnd.nextInt(40)) {
                        0 -> attendance = Attendance.SICK
                        1 -> attendance = Attendance.VACATION
                    }
                }
                val calc = ShiftCalc.calculate(start, end, sch.breakMinutes, emp.normHours, attendance)
                result += Shift(
                    number = number++, date = day, employeeId = emp.id, sectionId = emp.sectionId,
                    scheduleId = sch.id, startAt = start, endAt = end, breakMinutes = sch.breakMinutes,
                    attendance = attendance, status = status, workedHours = calc.workedHours,
                    nightHours = calc.nightHours, deviation = calc.overtime, createdBy = "tabel",
                    createdAt = Times.at(day, 0)
                )
            }
        }
        return result
    }
}
