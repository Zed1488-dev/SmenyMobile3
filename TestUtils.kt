package ru.bemz.smeny

/** Повторяет проверку, пока она не выполнится: данные загружаются в фоновом потоке. */
fun waitUntil(timeoutMs: Long = 8000, check: () -> Unit) {
    val end = System.currentTimeMillis() + timeoutMs
    while (true) {
        try {
            check()
            return
        } catch (e: Throwable) {
            if (System.currentTimeMillis() > end) throw e
            Thread.sleep(100)
        }
    }
}
