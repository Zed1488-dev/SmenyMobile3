package ru.bemz.smeny.util

/**
 * Счётчик неудачных попыток входа. В десктопной программе после 5 неверных паролей
 * программа закрывается; в мобильном приложении вход блокируется на минуту.
 */
class LoginAttempts(private val max: Int = 5, private val lockMillis: Long = 60_000) {
    private var failed = 0
    private var lockedUntil = 0L

    fun isLocked(now: Long): Boolean = now < lockedUntil

    fun secondsLeft(now: Long): Long = maxOf(0L, (lockedUntil - now + 999) / 1000)

    /** Регистрирует ошибку и возвращает число оставшихся попыток (0 — вход заблокирован). */
    fun fail(now: Long): Int {
        failed++
        val left = max - failed
        if (left <= 0) {
            lockedUntil = now + lockMillis
            failed = 0
            return 0
        }
        return left
    }

    fun reset() {
        failed = 0
        lockedUntil = 0
    }
}
