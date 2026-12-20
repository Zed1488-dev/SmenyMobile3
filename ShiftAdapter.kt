package ru.bemz.smeny.ui.shifts

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import ru.bemz.smeny.R
import ru.bemz.smeny.data.ShiftRow
import ru.bemz.smeny.data.ShiftStatus
import ru.bemz.smeny.util.StatusStyle
import ru.bemz.smeny.util.Times

class ShiftAdapter(private val onClick: (ShiftRow) -> Unit) : ListAdapter<ShiftRow, ShiftAdapter.Holder>(Diff) {

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val number: TextView = view.findViewById(R.id.tvNumber)
        val employee: TextView = view.findViewById(R.id.tvEmployee)
        val status: TextView = view.findViewById(R.id.tvStatus)
        val details: TextView = view.findViewById(R.id.tvDetails)
        val hours: TextView = view.findViewById(R.id.tvHours)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_shift, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val row = getItem(position)
        val s = row.shift
        val context = holder.itemView.context
        holder.number.text = s.number.toString()
        holder.employee.text = row.employeeName
        // Статус дополнен текстом, чтобы информация не зависела только от цвета
        holder.status.text = if (s.deviation > 0 && s.status != ShiftStatus.CANCELLED) "${s.status} · переработка" else s.status
        holder.status.setBackgroundColor(StatusStyle.background(context, s.status))
        holder.details.text = "${row.sectionName} · ${Times.time(s.startAt)}–${Times.time(s.endAt)} · ${s.attendance}"
        holder.hours.text = "Отработано ${Times.hours(s.workedHours)} ч · ночные ${Times.hours(s.nightHours)} ч · " +
            "отклонение ${Times.signed(s.deviation)} ч"
        holder.hours.setTextColor(
            ContextCompat.getColor(context, if (s.deviation > 0) R.color.overtime else android.R.color.black)
        )
        holder.itemView.setOnClickListener { onClick(row) }
    }

    private object Diff : DiffUtil.ItemCallback<ShiftRow>() {
        override fun areItemsTheSame(a: ShiftRow, b: ShiftRow) = a.shift.id == b.shift.id
        override fun areContentsTheSame(a: ShiftRow, b: ShiftRow) = a == b
    }
}
