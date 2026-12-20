package ru.bemz.smeny.util

import android.content.Context
import androidx.core.content.ContextCompat
import ru.bemz.smeny.R
import ru.bemz.smeny.data.ShiftStatus

/** Цвет фона статуса — как в карточке смены десктопной программы. */
object StatusStyle {
    fun background(context: Context, status: String): Int = ContextCompat.getColor(
        context,
        when (status) {
            ShiftStatus.DRAFT -> R.color.status_draft_bg
            ShiftStatus.ISSUED -> R.color.status_issued_bg
            ShiftStatus.CLOSED -> R.color.status_closed_bg
            else -> R.color.status_cancelled_bg
        }
    )
}
