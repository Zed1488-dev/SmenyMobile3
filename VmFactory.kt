package ru.bemz.smeny.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/** Фабрика ViewModel с передачей репозитория и параметров экрана. */
class VmFactory(private val creator: () -> ViewModel) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
}
