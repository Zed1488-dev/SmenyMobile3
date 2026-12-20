package ru.bemz.smeny.ui.shift

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import ru.bemz.smeny.R
import ru.bemz.smeny.Session
import ru.bemz.smeny.data.Attendance
import ru.bemz.smeny.data.Employee
import ru.bemz.smeny.data.Schedule
import ru.bemz.smeny.data.ShiftStatus
import ru.bemz.smeny.ui.BaseActivity
import ru.bemz.smeny.ui.Pickers
import ru.bemz.smeny.ui.VmFactory
import ru.bemz.smeny.util.Field
import ru.bemz.smeny.util.FieldError
import ru.bemz.smeny.util.ShiftCalc
import ru.bemz.smeny.util.ShiftInput
import ru.bemz.smeny.util.ShiftRules
import ru.bemz.smeny.util.StatusStyle
import ru.bemz.smeny.util.Times

/** Карточка смены: создание, изменение, выдача, закрытие и отмена. */
class ShiftActivity : BaseActivity() {

    companion object {
        const val EXTRA_ID = "shift_id"
        const val EXTRA_DAY = "day"
    }

    private val viewModel: ShiftViewModel by viewModels {
        VmFactory {
            ShiftViewModel(repository, intent.getLongExtra(EXTRA_ID, 0), intent.getLongExtra(EXTRA_DAY, Times.today()))
        }
    }

    private lateinit var etDate: EditText
    private lateinit var etStart: EditText
    private lateinit var etEnd: EditText
    private lateinit var etBreak: EditText
    private lateinit var etNote: EditText
    private lateinit var spEmployee: Spinner
    private lateinit var spSection: Spinner
    private lateinit var spSchedule: Spinner
    private lateinit var spAttendance: Spinner
    private lateinit var spSubstitute: Spinner
    private lateinit var tvCalc: TextView
    private lateinit var tvDeviation: TextView

    private var employees: List<Employee> = emptyList()
    private var schedules: List<Schedule> = emptyList()
    private var employeeIds: List<Long> = emptyList()
    private var sectionIds: List<Long> = emptyList()
    private var scheduleIds: List<Long> = emptyList()
    private var substituteIds: List<Long> = emptyList()

    /** Выбранные значения. Позиции списков запоминаются, чтобы отличать выбор пользователя от заполнения. */
    private var date = Times.today()
    private var start = 0L
    private var end = 0L
    private val lastPos = HashMap<Int, Int>()
    private var status = ShiftStatus.DRAFT
    private var isNew = true
    private var editable = false
    private var loading = false
    private var dirty = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (redirected) return
        setContentView(R.layout.activity_shift)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        bindViews()
        spAttendance.adapter = adapterOf(Attendance.all)

        etDate.setOnClickListener {
            Pickers.day(this, date, Times.today()) { d ->
                date = d
                etDate.setText(Times.date(d))
                markDirty()
                applySchedule()
            }
        }
        etStart.setOnClickListener {
            Pickers.dateTime(this, start) { start = it; etStart.setText(Times.dateTime(it)); markDirty(); recalc() }
        }
        etEnd.setOnClickListener {
            Pickers.dateTime(this, end) { end = it; etEnd.setText(Times.dateTime(it)); markDirty(); recalc() }
        }
        etBreak.doAfterTextChanged { markDirty(); recalc() }
        etNote.doAfterTextChanged { markDirty() }

        spEmployee.onItemSelectedListener = selection(spEmployee) { pos -> onEmployeeChosen(pos) }
        spSchedule.onItemSelectedListener = selection(spSchedule) { markDirty(); applySchedule() }
        spAttendance.onItemSelectedListener = selection(spAttendance) { markDirty(); recalc() }
        spSection.onItemSelectedListener = selection(spSection) { markDirty() }
        spSubstitute.onItemSelectedListener = selection(spSubstitute) { markDirty() }

        findViewById<Button>(R.id.btnSave).setOnClickListener { viewModel.save(input(), Action.SAVE, null) }
        findViewById<Button>(R.id.btnIssue).setOnClickListener { viewModel.save(input(), Action.ISSUE, ShiftStatus.ISSUED) }
        findViewById<Button>(R.id.btnClose).setOnClickListener { confirmClose() }
        findViewById<Button>(R.id.btnCancelShift).setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setMessage("Отменить смену? Отменённая смена не учитывается в отчётах.")
                .setPositiveButton("Отменить смену") { _, _ -> viewModel.cancelShift() }
                .setNegativeButton("Нет", null)
                .show()
        }

        // Защита от потери введённых данных
        onBackPressedDispatcher.addCallback(this) {
            if (dirty && editable) {
                MaterialAlertDialogBuilder(this@ShiftActivity)
                    .setMessage("Изменения не сохранены. Выйти без сохранения?")
                    .setPositiveButton("Выйти") { _, _ -> finish() }
                    .setNegativeButton("Остаться", null)
                    .show()
            } else {
                finish()
            }
        }

        viewModel.form.observe(this) { fill(it) }
        viewModel.result.observe(this) { event -> event.take()?.let { handleResult(it) } }
    }

    private fun bindViews() {
        etDate = findViewById(R.id.etDate)
        etStart = findViewById(R.id.etStart)
        etEnd = findViewById(R.id.etEnd)
        etBreak = findViewById(R.id.etBreak)
        etNote = findViewById(R.id.etNote)
        spEmployee = findViewById(R.id.spEmployee)
        spSection = findViewById(R.id.spSection)
        spSchedule = findViewById(R.id.spSchedule)
        spAttendance = findViewById(R.id.spAttendance)
        spSubstitute = findViewById(R.id.spSubstitute)
        tvCalc = findViewById(R.id.tvCalc)
        tvDeviation = findViewById(R.id.tvDeviation)
    }

    /** Обработчик выбора: срабатывает только при выборе пользователем, а не при заполнении карточки. */
    private fun selection(spinner: Spinner, onSelected: (Int) -> Unit) = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
            if (lastPos[spinner.id] == position) return
            lastPos[spinner.id] = position
            onSelected(position)
        }
        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
    }

    /** Программный выбор элемента списка без вызова обработчика. */
    private fun select(spinner: Spinner, position: Int) {
        lastPos[spinner.id] = position
        spinner.setSelection(position)
    }

    private fun adapterOf(items: List<String>) =
        ArrayAdapter(this, android.R.layout.simple_spinner_item, items).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

    private fun markDirty() {
        if (!loading) dirty = true
    }

    /** Заполнение карточки данными смены или значениями по умолчанию для новой смены. */
    private fun fill(form: ShiftForm) {
        loading = true
        val d = form.dictionaries
        val shift = form.shift
        isNew = shift == null
        status = shift?.status ?: ShiftStatus.DRAFT
        employees = d.employees
        schedules = d.schedules

        val shownEmployees = d.employees.filter { !it.archived || it.id == shift?.employeeId }
        employeeIds = listOf(0L) + shownEmployees.map { it.id }
        spEmployee.adapter = adapterOf(listOf("(выберите сотрудника)") + shownEmployees.map { "${it.fullName} (${it.tabNumber})" })
        val shownSections = d.sections.filter { !it.archived || it.id == shift?.sectionId }
        sectionIds = listOf(0L) + shownSections.map { it.id }
        spSection.adapter = adapterOf(listOf("(выберите участок)") + shownSections.map { it.name })
        val shownSchedules = d.schedules.filter { !it.archived || it.id == shift?.scheduleId }
        scheduleIds = listOf(0L) + shownSchedules.map { it.id }
        spSchedule.adapter = adapterOf(listOf("(выберите график)") + shownSchedules.map { it.label() })
        val substitutes = d.employees.filter { !it.archived }
        substituteIds = listOf(0L) + substitutes.map { it.id }
        spSubstitute.adapter = adapterOf(listOf("(нет подмены)") + substitutes.map { it.fullName })
        listOf(spEmployee, spSection, spSchedule, spAttendance, spSubstitute).forEach { select(it, 0) }

        if (shift == null) {
            date = intent.getLongExtra(EXTRA_DAY, Times.today())
            start = Times.at(date, 8 * 60)
            end = Times.at(date, 17 * 60)
            etBreak.setText("60")
            title = "Новая смена"
            findViewById<TextView>(R.id.tvHeader).text = "Смена №${form.nextNumber} от ${Times.date(date)}"
        } else {
            date = shift.date
            start = shift.startAt
            end = shift.endAt
            select(spEmployee, employeeIds.indexOf(shift.employeeId).coerceAtLeast(0))
            select(spSection, sectionIds.indexOf(shift.sectionId).coerceAtLeast(0))
            select(spSchedule, scheduleIds.indexOf(shift.scheduleId).coerceAtLeast(0))
            select(spAttendance, Attendance.all.indexOf(shift.attendance).coerceAtLeast(0))
            select(spSubstitute, substituteIds.indexOf(shift.substituteForId).coerceAtLeast(0))
            etBreak.setText(shift.breakMinutes.toString())
            etNote.setText(shift.note)
            title = "Смена №${shift.number}"
            findViewById<TextView>(R.id.tvHeader).text = "Смена №${shift.number} от ${Times.date(shift.date)}"
        }
        etDate.setText(Times.date(date))
        etStart.setText(Times.dateTime(start))
        etEnd.setText(Times.dateTime(end))
        updateState()
        recalc()
        loading = false
        dirty = false
    }

    /** Доступность полей и кнопок в зависимости от статуса и роли. */
    private fun updateState() {
        editable = Session.canEdit && (isNew || status == ShiftStatus.DRAFT || status == ShiftStatus.ISSUED)
        listOf(spEmployee, spSection, spSchedule, spAttendance, spSubstitute).forEach { it.isEnabled = editable }
        listOf(etStart, etEnd, etBreak, etNote).forEach { it.isEnabled = editable }
        // Дату можно менять только у черновика
        etDate.isEnabled = editable && status == ShiftStatus.DRAFT

        findViewById<View>(R.id.btnSave).visibility = if (editable) View.VISIBLE else View.GONE
        findViewById<View>(R.id.btnIssue).visibility = if (Session.canEdit && status == ShiftStatus.DRAFT) View.VISIBLE else View.GONE
        findViewById<View>(R.id.btnClose).visibility = if (Session.canEdit && status == ShiftStatus.ISSUED) View.VISIBLE else View.GONE
        findViewById<View>(R.id.btnCancelShift).visibility =
            if (Session.canEdit && !isNew && (status == ShiftStatus.DRAFT || status == ShiftStatus.ISSUED)) View.VISIBLE else View.GONE
        findViewById<View>(R.id.tvReadOnly).visibility = if (editable) View.GONE else View.VISIBLE

        findViewById<TextView>(R.id.tvStatus).apply {
            text = status
            setBackgroundColor(StatusStyle.background(this@ShiftActivity, status))
        }
    }

    /** Выбор сотрудника: подставляются его участок, график и плановое время. */
    private fun onEmployeeChosen(pos: Int) {
        markDirty()
        clearErrors()
        val emp = employees.firstOrNull { it.id == employeeIds.getOrNull(pos) } ?: return
        select(spSection, sectionIds.indexOf(emp.sectionId).coerceAtLeast(0))
        val schedulePos = scheduleIds.indexOf(emp.scheduleId).coerceAtLeast(0)
        select(spSchedule, schedulePos)
        applySchedule(scheduleIds.getOrNull(schedulePos))
    }

    /** Плановое начало, окончание и перерыв из графика. */
    private fun applySchedule(scheduleId: Long? = scheduleIds.getOrNull(spSchedule.selectedItemPosition)) {
        val sch = schedules.firstOrNull { it.id == scheduleId }
        if (sch != null) {
            start = Times.at(date, sch.startMinutes)
            end = start + sch.lengthMinutes() * 60_000L
            etStart.setText(Times.dateTime(start))
            etEnd.setText(Times.dateTime(end))
            etBreak.setText(sch.breakMinutes.toString())
        }
        recalc()
    }

    private fun currentNorm(): Double = ShiftRules.norm(
        employees.firstOrNull { it.id == employeeIds.getOrNull(spEmployee.selectedItemPosition) },
        schedules.firstOrNull { it.id == scheduleIds.getOrNull(spSchedule.selectedItemPosition) }
    )

    /** Пересчёт показателей смены при каждом изменении. */
    private fun recalc() {
        val norm = currentNorm()
        val attendance = Attendance.all.getOrElse(spAttendance.selectedItemPosition) { Attendance.PRESENT }
        val breakMinutes = etBreak.text?.toString()?.toIntOrNull() ?: 0
        try {
            val c = ShiftCalc.calculate(start, end, breakMinutes, norm, attendance)
            tvCalc.text = "Норма: ${Times.hours(norm)} ч\nОтработано: ${Times.hours(c.workedHours)} ч\n" +
                "Ночные (22:00–06:00): ${Times.hours(c.nightHours)} ч"
            val hint = when {
                c.overtime > 0 -> "переработка"
                c.overtime < 0 -> "недоработка"
                else -> "по норме"
            }
            tvDeviation.text = "Отклонение: ${Times.signed(c.overtime)} ч ($hint)"
            tvDeviation.setTextColor(ContextCompat.getColor(this, when {
                c.overtime > 0 -> R.color.overtime
                c.overtime < 0 -> R.color.undertime
                else -> android.R.color.black
            }))
        } catch (e: IllegalArgumentException) {
            tvCalc.text = "Отработано: —"
            tvDeviation.text = ""
        }
    }

    private fun input() = ShiftInput(
        date = date,
        employeeId = employeeIds.getOrElse(spEmployee.selectedItemPosition) { 0L },
        sectionId = sectionIds.getOrElse(spSection.selectedItemPosition) { 0L },
        scheduleId = scheduleIds.getOrElse(spSchedule.selectedItemPosition) { 0L },
        start = start,
        end = end,
        breakMinutes = etBreak.text?.toString()?.toIntOrNull() ?: 0,
        attendance = Attendance.all.getOrElse(spAttendance.selectedItemPosition) { Attendance.PRESENT },
        substituteForId = substituteIds.getOrElse(spSubstitute.selectedItemPosition) { 0L },
        note = etNote.text?.toString().orEmpty()
    )

    /** Закрытие смены: проверка часов, предупреждение о большом отклонении и подтверждение. */
    private fun confirmClose() {
        val data = input()
        val calc = try {
            ShiftCalc.calculate(data.start, data.end, data.breakMinutes, currentNorm(), data.attendance)
        } catch (e: IllegalArgumentException) {
            showErrors(listOf(FieldError(Field.END, "Время ухода должно быть позже времени начала")))
            return
        }
        ShiftRules.closeError(calc, data.attendance)?.let { showMessage(it); return }
        val finalStep = {
            MaterialAlertDialogBuilder(this)
                .setMessage("После закрытия смену нельзя будет изменить. Закрыть смену?")
                .setPositiveButton("Закрыть") { _, _ -> viewModel.save(data, Action.CLOSE, ShiftStatus.CLOSED) }
                .setNegativeButton("Отмена", null)
                .show()
        }
        if (ShiftRules.needsDeviationWarning(calc, currentNorm())) {
            MaterialAlertDialogBuilder(this)
                .setMessage("Отклонение от нормы составляет ${Times.signed(calc.overtime)} ч. " +
                    "Проверьте время начала и ухода.\nВсё равно закрыть смену?")
                .setPositiveButton("Да") { _, _ -> finalStep() }
                .setNegativeButton("Нет", null)
                .show()
        } else {
            finalStep()
        }
    }

    private fun handleResult(r: ActionResult) {
        val save = r.result
        if (save != null && !save.ok) {
            showErrors(save.errors)
            return
        }
        clearErrors()
        dirty = false
        val verb = when (r.action) {
            Action.SAVE -> "сохранена"
            Action.ISSUE -> "выдана"
            Action.CLOSE -> "закрыта"
            Action.CANCEL -> ""
        }
        showMessage(if (verb.isEmpty()) r.message else "${r.message} $verb")
    }

    private fun errorView(field: Field): Any? = when (field) {
        Field.DATE -> findViewById<TextInputLayout>(R.id.tilDate)
        Field.START -> findViewById<TextInputLayout>(R.id.tilStart)
        Field.END -> findViewById<TextInputLayout>(R.id.tilEnd)
        Field.BREAK -> findViewById<TextInputLayout>(R.id.tilBreak)
        Field.NOTE -> findViewById<TextInputLayout>(R.id.tilNote)
        Field.EMPLOYEE -> findViewById<TextView>(R.id.tvEmployeeError)
        Field.SECTION -> findViewById<TextView>(R.id.tvSectionError)
        Field.SCHEDULE -> findViewById<TextView>(R.id.tvScheduleError)
        Field.ATTENDANCE -> findViewById<TextView>(R.id.tvAttendanceError)
        Field.SUBSTITUTE -> findViewById<TextView>(R.id.tvSubstituteError)
        Field.GENERAL -> null
    }

    /** Ошибки показываются под соответствующими полями. */
    private fun showErrors(errors: List<FieldError>) {
        clearErrors()
        for (e in errors) {
            when (val v = errorView(e.field)) {
                is TextInputLayout -> v.error = e.message
                is TextView -> { v.text = e.message; v.visibility = View.VISIBLE }
                else -> Unit
            }
        }
        val general = errors.firstOrNull { it.field == Field.GENERAL }
        showMessage(general?.message ?: "Исправьте поля, отмеченные красным")
    }

    private fun clearErrors() {
        for (f in Field.values()) {
            when (val v = errorView(f)) {
                is TextInputLayout -> v.error = null
                is TextView -> v.visibility = View.GONE
                else -> Unit
            }
        }
    }
}
