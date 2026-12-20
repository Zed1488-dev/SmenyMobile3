package ru.bemz.smeny

import android.app.Application
import ru.bemz.smeny.data.AppDatabase
import ru.bemz.smeny.data.ShiftRepository

/** Класс приложения: один экземпляр хранилища и репозитория на всё приложение. */
class SmenyApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.build(this) }
    val repository: ShiftRepository by lazy { ShiftRepository(database) }
}
