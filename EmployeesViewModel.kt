package ru.bemz.smeny.ui.employees

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import ru.bemz.smeny.data.Employee
import ru.bemz.smeny.data.EmployeeTotals
import ru.bemz.smeny.data.ShiftRepository
import ru.bemz.smeny.util.Times

/** Сотрудник и его итоги за месяц. */
data class EmployeeLine(val employee: Employee, val totals: EmployeeTotals?)

@OptIn(ExperimentalCoroutinesApi::class)
class EmployeesViewModel(repository: ShiftRepository) : ViewModel() {

    private val month = MutableStateFlow(Times.firstOfMonth(Times.today()))

    val selectedMonth: LiveData<Long> = month.asLiveData()

    val lines: LiveData<List<EmployeeLine>> = combine(
        repository.observeEmployees(),
        month.flatMapLatest { repository.observeTotals(it, Times.lastOfMonth(it)) }
    ) { employees, totals ->
        employees.map { e -> EmployeeLine(e, totals.firstOrNull { it.employeeId == e.id }) }
    }.asLiveData()

    fun shiftMonth(delta: Long) {
        val next = Times.addMonths(month.value, delta)
        if (next <= Times.today()) month.value = next
    }
}
