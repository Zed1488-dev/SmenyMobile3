package ru.bemz.smeny

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.bemz.smeny.ui.login.LoginActivity

/** Сквозной тест: вход табельщика → поиск сотрудника → карточка смены; бухгалтер не создаёт смены. */
@RunWith(AndroidJUnit4::class)
class JournalFlowTest {

    @Before
    fun setUp() = Session.clear()

    @After
    fun tearDown() = Session.clear()

    private fun login(user: String) {
        onView(withId(R.id.etLogin)).perform(replaceText(user))
        onView(withId(R.id.etPassword)).perform(replaceText("1234"), closeSoftKeyboard())
        onView(withId(R.id.btnLogin)).perform(click())
    }

    @Test
    fun timekeeper_findsShiftAndOpensCard() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            login("tabel")
            waitUntil { onView(withId(R.id.rvShifts)).check(matches(isDisplayed())) }
            onView(withId(R.id.etSearch)).perform(replaceText("Жуков"), closeSoftKeyboard())
            waitUntil { onView(withText("Жуков Роман Ильич")).check(matches(isDisplayed())) }
            onView(withText("Жуков Роман Ильич")).perform(click())
            waitUntil { onView(withId(R.id.btnIssue)).check(matches(isDisplayed())) }
        }
    }

    @Test
    fun accountant_cannotCreateShifts() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            login("buh")
            waitUntil { onView(withId(R.id.rvShifts)).check(matches(isDisplayed())) }
            onView(withId(R.id.fabNew)).check(matches(withEffectiveVisibility(Visibility.GONE)))
        }
    }
}
