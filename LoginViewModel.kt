package ru.bemz.smeny.ui.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.bemz.smeny.Session
import ru.bemz.smeny.data.LoginResult
import ru.bemz.smeny.data.ShiftRepository
import ru.bemz.smeny.util.Event
import ru.bemz.smeny.util.LoginAttempts

sealed class LoginState {
    object Idle : LoginState()
    object Loading : LoginState()
    data class FieldError(val loginError: String?, val passwordError: String?) : LoginState()
    data class Failed(val message: String) : LoginState()
}

class LoginViewModel(
    private val repository: ShiftRepository,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val attempts = LoginAttempts()

    private val _state = MutableLiveData<LoginState>(LoginState.Idle)
    val state: LiveData<LoginState> = _state

    private val _success = MutableLiveData<Event<Unit>>()
    val success: LiveData<Event<Unit>> = _success

    fun login(login: String, password: String) {
        if (_state.value == LoginState.Loading) return
        if (attempts.isLocked(clock())) {
            _state.value = LoginState.Failed("Вход заблокирован. Повторите через ${attempts.secondsLeft(clock())} с.")
            return
        }
        if (login.isBlank()) { _state.value = LoginState.FieldError("Введите логин", null); return }
        if (password.isEmpty()) { _state.value = LoginState.FieldError(null, "Введите пароль"); return }

        _state.value = LoginState.Loading
        viewModelScope.launch {
            when (val result = repository.login(login, password)) {
                is LoginResult.Ok -> {
                    attempts.reset()
                    Session.start(result.user)
                    _state.value = LoginState.Idle
                    _success.value = Event(Unit)
                }
                LoginResult.Blocked -> _state.value =
                    LoginState.Failed("Учётная запись заблокирована. Обратитесь к администратору.")
                LoginResult.Wrong -> {
                    val left = attempts.fail(clock())
                    _state.value = if (left == 0) {
                        LoginState.Failed("Превышено число попыток входа. Вход заблокирован на 1 минуту.")
                    } else {
                        LoginState.Failed("Неверный логин или пароль. Осталось попыток: $left")
                    }
                }
            }
        }
    }
}
