package ru.bemz.smeny.ui.shifts

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import ru.bemz.smeny.data.ShiftRepository
import ru.bemz.smeny.data.ShiftRow
import ru.bemz.smeny.util.Times

@OptIn(ExperimentalCoroutinesApi::class)
class ShiftsViewModel(repository: ShiftRepository) : ViewModel() {

    private val day = MutableStateFlow(Times.today())
    private val query = MutableStateFlow("")
    private val status = MutableStateFlow(ShiftFilter.ALL)

    val selectedDay: LiveData<Long> = day.asLiveData()

    val rows: LiveData<List<ShiftRow>> =
        combine(day.flatMapLatest { repository.observeDay(it) }, query, status) { list, q, s ->
            ShiftFilter.apply(list, q, s)
        }.asLiveData()

    init {
        viewModelScope.launch { repository.ensureData() }
    }

    val currentDay: Long get() = day.value

    /** Будущие дни не открываются: смену нельзя оформить на дату позже текущей. */
    fun shiftDay(delta: Long) = setDay(day.value + delta)

    fun setDay(value: Long) { day.value = minOf(value, Times.today()) }

    fun setQuery(text: String) { query.value = text }

    fun setStatus(value: String) { status.value = value }
}
