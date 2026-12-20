package ru.bemz.smeny.ui.employees

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.activity.viewModels
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import ru.bemz.smeny.R
import ru.bemz.smeny.ui.BaseActivity
import ru.bemz.smeny.ui.VmFactory
import ru.bemz.smeny.util.Times

/** Итоги по сотрудникам за месяц: смены, часы, ночные часы, переработка. */
class EmployeesActivity : BaseActivity() {

    private val viewModel: EmployeesViewModel by viewModels { VmFactory { EmployeesViewModel(repository) } }
    private val adapter = LineAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (redirected) return
        setContentView(R.layout.activity_employees)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val list = findViewById<RecyclerView>(R.id.rvEmployees)
        list.adapter = adapter
        list.addItemDecoration(DividerItemDecoration(this, DividerItemDecoration.VERTICAL))
        val btnNext = findViewById<Button>(R.id.btnNext)
        findViewById<Button>(R.id.btnPrev).setOnClickListener { viewModel.shiftMonth(-1) }
        btnNext.setOnClickListener { viewModel.shiftMonth(1) }

        viewModel.selectedMonth.observe(this) { m ->
            findViewById<TextView>(R.id.tvMonth).text = Times.month(m)
            btnNext.isEnabled = Times.addMonths(m, 1) <= Times.today()
        }
        viewModel.lines.observe(this) { lines ->
            adapter.submitList(lines)
            val shifts = lines.sumOf { it.totals?.shifts ?: 0 }
            val hours = lines.sumOf { it.totals?.hours ?: 0.0 }
            val over = lines.sumOf { it.totals?.overtime ?: 0.0 }
            findViewById<TextView>(R.id.tvSummary).text =
                "Всего: смен $shifts · часов ${Times.hours(hours)} · переработка ${Times.hours(over)} ч"
        }
    }

    private class LineAdapter : ListAdapter<EmployeeLine, LineAdapter.Holder>(Diff) {
        class Holder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(R.id.tvName)
            val info: TextView = view.findViewById(R.id.tvInfo)
            val totals: TextView = view.findViewById(R.id.tvTotals)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_employee, parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val line = getItem(position)
            val e = line.employee
            val t = line.totals
            holder.name.text = e.fullName
            holder.info.text = "Таб. № ${e.tabNumber} · ${e.position} · норма ${Times.hours(e.normHours)} ч"
            holder.totals.text = if (t == null) "Смен за месяц нет" else
                "Смен: ${t.shifts} · часов: ${Times.hours(t.hours)} · ночных: ${Times.hours(t.night)} · " +
                    "переработка: ${Times.hours(t.overtime)}"
        }

        object Diff : DiffUtil.ItemCallback<EmployeeLine>() {
            override fun areItemsTheSame(a: EmployeeLine, b: EmployeeLine) = a.employee.id == b.employee.id
            override fun areContentsTheSame(a: EmployeeLine, b: EmployeeLine) = a == b
        }
    }
}
