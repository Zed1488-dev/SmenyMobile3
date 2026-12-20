package ru.bemz.smeny

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.bemz.smeny.util.LoginAttempts
import ru.bemz.smeny.util.PasswordHash

class LoginAttemptsTest {

    @Test
    fun fiveFailures_lockForMinute() {
        val a = LoginAttempts()
        assertEquals(listOf(4, 3, 2, 1), (1..4).map { a.fail(1000) })
        assertFalse(a.isLocked(1000))
        assertEquals(0, a.fail(1000))
        assertTrue(a.isLocked(30_000))
        assertEquals(31, a.secondsLeft(30_000))
        assertFalse(a.isLocked(61_001))
    }

    @Test
    fun passwordHash_matchesDesktopSha256() {
        assertEquals("03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4", PasswordHash.sha256("1234"))
    }
}
