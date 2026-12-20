package ru.bemz.smeny

import ru.bemz.smeny.data.Roles
import ru.bemz.smeny.data.User

/** Пользователь, выполнивший вход. */
object Session {
    var login: String = ""
        private set
    var fullName: String = ""
        private set
    var role: String = ""
        private set

    val isLoggedIn: Boolean get() = login.isNotEmpty()

    /** Бухгалтер только просматривает смены, табельщик и администратор их ведут. */
    val canEdit: Boolean get() = Roles.canEdit(role)

    fun start(user: User) {
        login = user.login
        fullName = user.fullName
        role = user.role
    }

    fun clear() {
        login = ""
        fullName = ""
        role = ""
    }
}
