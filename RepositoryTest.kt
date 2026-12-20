package ru.bemz.smeny

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.bemz.smeny.data.AppDatabase
import ru.bemz.smeny.data.Attendance
import ru.bemz.smeny.data.LoginResult
import ru.bemz.smeny.data.ShiftRepository
import ru.bemz.smeny.data.ShiftStatus
import ru.bemz.smeny.util.ShiftInput
import ru.bemz.smeny.util.Times

/** Интеграционные тесты репозитория на временном хранилище в оперативной памяти. */
@RunWith(AndroidJUnit4::class)
class RepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: ShiftRepository
    private val today = Times.today()

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = ShiftRepository(db)
        repo.ensureData()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun seed_createsTodayDrafts() = runBlocking {
        val day = repo.observeDay(today).first()
        assertEquals(8, day.size)
        assertTrue(day.all { it.shift.status == ShiftStatus.DRAFT })
    }

    @Test
    fun login() = runBlocking {
        assertTrue(repo.login("tabel", "1234") is LoginResult.Ok)
        assertTrue(repo.login("TABEL", "1234") is LoginResult.Ok)
        assertEquals(LoginResult.Wrong, repo.login("tabel", "0000"))
    }

    @Test
    fun issueAndClose() = runBlocking {
        val draft = repo.observeDay(today).first().first { it.shift.employeeId == 1L }.shift
        val input = ShiftInput(today, 1, 1, 1, draft.startAt, draft.startAt + 9 * 3_600_000L + 30 * 60_000L, 60,
            Attendance.PRESENT, 0, "")
        assertTrue(repo.save(draft.id, input, ShiftStatus.ISSUED, "tabel").ok)
        assertTrue(repo.save(draft.id, input, ShiftStatus.CLOSED, "tabel").ok)
        val closed = repo.getShift(draft.id)!!
        assertEquals(ShiftStatus.CLOSED, closed.status)
        assertEquals(8.5, closed.workedHours, 0.001)
        assertEquals(0.5, closed.deviation, 0.001)
        assertFalse(repo.save(draft.id, input, null, "tabel").ok)
    }

    @Test
    fun overlap_isRejected() = runBlocking {
        val draft = repo.observeDay(today).first().first { it.shift.employeeId == 2L }.shift
        val input = ShiftInput(today, 2, 1, 1, draft.startAt + 3_600_000L, draft.endAt, 60, Attendance.PRESENT, 0, "")
        val r = repo.save(0, input, null, "tabel")
        assertFalse(r.ok)
        assertTrue(r.errors.single().message.startsWith("Пересечение со сменой №2"))
    }

    @Test
    fun cancel() = runBlocking {
        val draft = repo.observeDay(today).first().first { it.shift.employeeId == 3L }.shift
        assertEquals("Смена №3 отменена", repo.cancel(draft.id))
        assertEquals(ShiftStatus.CANCELLED, repo.getShift(draft.id)!!.status)
    }
}
