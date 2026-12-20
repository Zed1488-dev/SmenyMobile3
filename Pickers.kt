package ru.bemz.smeny.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import ru.bemz.smeny.util.Times
import java.time.LocalDate

/** Выбор даты и времени системными диалогами. */
object Pickers {

    /** Выбор дня; результат — номер дня от 01.01.1970. */
    fun day(context: Context, current: Long, maxDay: Long?, onPicked: (Long) -> Unit) {
        val d = LocalDate.ofEpochDay(current)
        val dialog = DatePickerDialog(context, { _, y, m, dayOfMonth ->
            onPicked(LocalDate.of(y, m + 1, dayOfMonth).toEpochDay())
        }, d.year, d.monthValue - 1, d.dayOfMonth)
        if (maxDay != null) dialog.datePicker.maxDate = Times.at(maxDay, 23 * 60 + 59)
        dialog.show()
    }

    /** Выбор даты и времени; результат — миллисекунды. */
    fun dateTime(context: Context, current: Long, onPicked: (Long) -> Unit) {
        val t = Times.local(current)
        DatePickerDialog(context, { _, y, m, dayOfMonth ->
            TimePickerDialog(context, { _, h, min ->
                onPicked(Times.millis(LocalDate.of(y, m + 1, dayOfMonth).atTime(h, min)))
            }, t.hour, t.minute, true).show()
        }, t.year, t.monthValue - 1, t.dayOfMonth).show()
    }
}
