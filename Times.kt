package ru.bemz.smeny.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Работа с датами и временем смен. */
object Times {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val ru = Locale("ru", "RU")
    private val dateFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy", ru)
    private val weekdays = listOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")
    private val monthsOf = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля",
        "августа", "сентября", "октября", "ноября", "декабря")
    private val months = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль",
        "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", ru)
    private val dateTimeFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", ru)

    fun today(): Long = LocalDate.now().toEpochDay()

    /** Момент времени: дата смены плюс минуты от полуночи. */
    fun at(day: Long, minutes: Int): Long =
        LocalDate.ofEpochDay(day).atStartOfDay(zone).plusMinutes(minutes.toLong()).toInstant().toEpochMilli()

    fun local(ms: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), zone)

    fun millis(dt: LocalDateTime): Long = dt.atZone(zone).toInstant().toEpochMilli()

    fun dayOf(ms: Long): Long = local(ms).toLocalDate().toEpochDay()

    fun hm(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

    fun date(day: Long): String = LocalDate.ofEpochDay(day).format(dateFmt)

    /** «сб, 19 декабря 2026» */
    fun dayTitle(day: Long): String {
        val d = LocalDate.ofEpochDay(day)
        return "${weekdays[d.dayOfWeek.value - 1]}, ${d.dayOfMonth} ${monthsOf[d.monthValue - 1]} ${d.year}"
    }

    /** «Декабрь 2026» */
    fun month(day: Long): String {
        val d = LocalDate.ofEpochDay(day)
        return "${months[d.monthValue - 1]} ${d.year}"
    }

    fun time(ms: Long): String = local(ms).format(timeFmt)

    fun dateTime(ms: Long): String = local(ms).format(dateTimeFmt)

    fun firstOfMonth(day: Long): Long = LocalDate.ofEpochDay(day).withDayOfMonth(1).toEpochDay()

    fun lastOfMonth(day: Long): Long = LocalDate.ofEpochDay(day).let { it.withDayOfMonth(it.lengthOfMonth()) }.toEpochDay()

    fun addMonths(day: Long, months: Long): Long = LocalDate.ofEpochDay(day).plusMonths(months).toEpochDay()

    /** Часы без лишних нулей: 8, 7,5, 1,88. */
    fun hours(value: Double): String {
        val rounded = Math.round(value * 100) / 100.0
        return if (rounded == Math.floor(rounded)) rounded.toLong().toString()
        else String.format(ru, "%.2f", rounded).trimEnd('0').trimEnd(',')
    }

    /** Отклонение со знаком: +1,5 / -0,25 / 0. */
    fun signed(value: Double): String = (if (value > 0) "+" else "") + hours(value)
}
