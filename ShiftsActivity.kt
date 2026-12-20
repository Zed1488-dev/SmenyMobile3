package ru.bemz.smeny.ui.shifts

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.viewModels
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import ru.bemz.smeny.R
import ru.bemz.smeny.Session
import ru.bemz.smeny.data.ShiftStatus
import ru.bemz.smeny.ui.BaseActivity
import ru.bemz.smeny.ui.Pickers
import ru.bemz.smeny.ui.VmFactory
import ru.bemz.smeny.ui.employees.EmployeesActivity
import ru.bemz.smeny.ui.login.LoginActivity
import ru.bemz.smeny.ui.shift.ShiftActivity
import ru.bemz.smeny.util.Times

/** Журнал смен за выбранный день. */
class ShiftsActivity : BaseActivity() {

    private val viewModel: ShiftsViewModel by viewModels { VmFactory { ShiftsViewModel(repository) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (redirected) return
        setContentView(R.layout.activity_shifts)

        findViewById<TextView>(R.id.tvUser).text = "${Session.role}: ${Session.fullName}"
        val tvDay = findViewById<TextView>(R.id.tvDay)
        val btnNext = findViewById<Button>(R.id.btnNext)
        val tvTotals = findViewById<TextView>(R.id.tvTotals)
        val tvEmpty = findViewById<TextView>(R.id.tvEmpty)
        val fab = findViewById<ExtendedFloatingActionButton>(R.id.fabNew)

        val adapter = ShiftAdapter { row ->
            startActivity(Intent(this, ShiftActivity::class.java).putExtra(ShiftActivity.EXTRA_ID, row.shift.id))
        }
        val list = findViewById<RecyclerView>(R.id.rvShifts)
        list.adapter = adapter
        list.addItemDecoration(DividerItemDecoration(this, DividerItemDecoration.VERTICAL))

        findViewById<Button>(R.id.btnPrev).setOnClickListener { viewModel.shiftDay(-1) }
        btnNext.setOnClickListener { viewModel.shiftDay(1) }
        tvDay.setOnClickListener { Pickers.day(this, viewModel.currentDay, Times.today()) { viewModel.setDay(it) } }
        findViewById<EditText>(R.id.etSearch).doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }
        findViewById<ChipGroup>(R.id.chipStatus).setOnCheckedStateChangeListener { _, ids ->
            viewModel.setStatus(
                when (ids.firstOrNull()) {
                    R.id.chipDraft -> ShiftStatus.DRAFT
                    R.id.chipIssued -> ShiftStatus.ISSUED
                    R.id.chipClosed -> ShiftStatus.CLOSED
                    R.id.chipCancelled -> ShiftStatus.CANCELLED
                    else -> ShiftFilter.ALL
                }
            )
        }

        // Бухгалтер только просматривает смены
        fab.visibility = if (Session.canEdit) View.VISIBLE else View.GONE
        fab.setOnClickListener {
            startActivity(Intent(this, ShiftActivity::class.java).putExtra(ShiftActivity.EXTRA_DAY, viewModel.currentDay))
        }

        viewModel.selectedDay.observe(this) { day ->
            tvDay.text = Times.dayTitle(day)
            btnNext.isEnabled = day < Times.today()
        }
        viewModel.rows.observe(this) { rows ->
            adapter.submitList(rows)
            tvEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
            val t = ShiftFilter.totals(rows)
            tvTotals.text = "Смен: ${t.count} · Часов: ${Times.hours(t.hours)} · Переработка: ${Times.hours(t.overtime)} ч"
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_shifts, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_employees -> {
            startActivity(Intent(this, EmployeesActivity::class.java)); true
        }
        R.id.action_logout -> {
            MaterialAlertDialogBuilder(this)
                .setMessage("Выйти из учётной записи?")
                .setPositiveButton("Выйти") { _, _ ->
                    Session.clear()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }
                .setNegativeButton("Отмена", null)
                .show()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }
}
