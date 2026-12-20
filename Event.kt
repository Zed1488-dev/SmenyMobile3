package ru.bemz.smeny.util

/** Однократное событие для LiveData. */
class Event<out T>(private val content: T) {
    private var handled = false

    fun take(): T? = if (handled) null else { handled = true; content }
}
