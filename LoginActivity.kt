package ru.bemz.smeny.ui.login

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textfield.TextInputLayout
import ru.bemz.smeny.R
import ru.bemz.smeny.SmenyApp
import ru.bemz.smeny.ui.VmFactory
import ru.bemz.smeny.ui.shifts.ShiftsActivity

class LoginActivity : AppCompatActivity() {

    private val viewModel: LoginViewModel by viewModels {
        VmFactory { LoginViewModel((application as SmenyApp).repository) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        supportActionBar?.hide()

        val tilLogin = findViewById<TextInputLayout>(R.id.tilLogin)
        val tilPassword = findViewById<TextInputLayout>(R.id.tilPassword)
        val etLogin = findViewById<EditText>(R.id.etLogin)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val progress = findViewById<ProgressBar>(R.id.progress)

        etLogin.doAfterTextChanged { tilLogin.error = null }
        etPassword.doAfterTextChanged { tilPassword.error = null }
        btnLogin.setOnClickListener { viewModel.login(etLogin.text.toString(), etPassword.text.toString()) }
        etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { btnLogin.performClick(); true } else false
        }

        viewModel.state.observe(this) { state ->
            val loading = state == LoginState.Loading
            progress.visibility = if (loading) View.VISIBLE else View.GONE
            btnLogin.isEnabled = !loading
            tvStatus.visibility = View.GONE
            when (state) {
                is LoginState.FieldError -> {
                    tilLogin.error = state.loginError
                    tilPassword.error = state.passwordError
                }
                is LoginState.Failed -> {
                    tvStatus.text = state.message
                    tvStatus.visibility = View.VISIBLE
                    etPassword.setText("")
                }
                else -> Unit
            }
        }
        viewModel.success.observe(this) { event ->
            event.take()?.let {
                startActivity(Intent(this, ShiftsActivity::class.java))
                finish()
            }
        }
    }
}
