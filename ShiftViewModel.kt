package ru.bemz.smeny.ui.shift

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.bemz.smeny.Session
import ru.bemz.smeny.data.Dictionaries
import ru.bemz.smeny.data.SaveResult
import ru.bemz.smeny.data.Shift
import ru.bemz.smeny.data.ShiftRepository
import ru.bemz.smeny.util.Event
import ru.bemz.smeny.util.ShiftInput

/** Данные для заполнения карточки. shift = null — новая смена. */
data class ShiftForm(val dictionaries: Dictionaries, val shift: Shift?, val nextNumber: Int)

/** Действие, выполненное с карточкой. */
enum class Action { SAVE, ISSUE, CLOSE, CANCEL }

data class ActionResult(val action: Action, val result: SaveResult?, val message: String)

class ShiftViewModel(private val repository: ShiftRepository, initialId: Long, private val initialDay: Long) : ViewModel() {

    var shiftId: Long = initialId
        private set

    private val _form = MutableLiveData<ShiftForm>()
    val form: LiveData<ShiftForm> = _form

    private val _result = MutableLiveData<Event<ActionResult>>()
    val result: LiveData<Event<ActionResult>> = _result

    private var busy = false

    init {
        reload()
    }

    private fun reload() {
        viewModelScope.launch {
            val dictionaries = repository.dictionaries()
            val shift = if (shiftId != 0L) repository.getShift(shiftId) else null
            _form.value = ShiftForm(dictionaries, shift, repository.nextNumber(shift?.date ?: initialDay))
        }
    }

    fun save(input: ShiftInput, action: Action, newStatus: String?) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            val r = repository.save(shiftId, input, newStatus, Session.login)
            if (r.ok) {
                shiftId = r.id
                reload()
            }
            _result.value = Event(ActionResult(action, r, r.message))
            busy = false
        }
    }

    fun cancelShift() {
        viewModelScope.launch {
            val message = repository.cancel(shiftId)
            reload()
            _result.value = Event(ActionResult(Action.CANCEL, null, message))
        }
    }
}
