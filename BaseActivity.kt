package ru.bemz.smeny.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import ru.bemz.smeny.R
import ru.bemz.smeny.Session
import ru.bemz.smeny.SmenyApp
import ru.bemz.smeny.data.ShiftRepository
import ru.bemz.smeny.ui.login.LoginActivity

/** Родитель экранов, доступных только после входа. */
abstract class BaseActivity : AppCompatActivity() {

    protected val repository: ShiftRepository
        get() = (application as SmenyApp).repository

    /** true, если пользователь не вошёл и экран закрыт. */
    protected var redirected = false
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Session.isLoggedIn) {
            redirected = true
            startActivity(
                Intent(this, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    protected fun showMessage(text: String) {
        Snackbar.make(findViewById<View>(R.id.root), text, Snackbar.LENGTH_LONG).show()
    }
}
