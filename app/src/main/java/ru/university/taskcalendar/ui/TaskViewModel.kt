package ru.university.taskcalendar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.university.taskcalendar.TaskCalendarApp
import ru.university.taskcalendar.data.DayTaskCount
import ru.university.taskcalendar.data.SortOrder
import ru.university.taskcalendar.data.Task
import ru.university.taskcalendar.data.TaskRepository
import ru.university.taskcalendar.notifications.ReminderScheduler
import ru.university.taskcalendar.prefs.AppPreferences
import ru.university.taskcalendar.util.parseIsoDate
import ru.university.taskcalendar.util.toIso
import java.time.LocalDate
import java.time.YearMonth


@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModel(
    private val repository: TaskRepository,
    private val reminderScheduler: ReminderScheduler,
    private val preferences: AppPreferences
) : ViewModel() {


    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()


    private val _visibleMonth = MutableStateFlow(YearMonth.now())
    val visibleMonth: StateFlow<YearMonth> = _visibleMonth.asStateFlow()


    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()


    private val _sortOrder = MutableStateFlow(preferences.sortOrder)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }


    fun reloadPreferences() {
        _sortOrder.value = preferences.sortOrder
    }


    val tasksForSelectedDate: StateFlow<List<Task>> =
        combine(_selectedDate, _sortOrder) { date, order -> date to order }
            .flatMapLatest { (date, order) ->
                repository.observeTasksByDate(date.toIso(), order)
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000L),
                emptyList()
            )


    private val allTasks: StateFlow<List<Task>> = repository.allTasks
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000L),
            emptyList()
        )


    val visibleTasks: StateFlow<List<Task>> =
        combine(
            tasksForSelectedDate,
            allTasks,
            _searchQuery,
            _sortOrder
        ) { dayTasks, all, query, order ->
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                dayTasks
            } else {
                sortTasks(
                    all.filter { it.title.contains(trimmed, ignoreCase = true) },
                    order
                )
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000L),
            emptyList()
        )

    private fun sortTasks(tasks: List<Task>, order: SortOrder): List<Task> = when (order) {
        SortOrder.BY_DATE ->
            tasks.sortedWith(compareBy({ it.date }, { it.time }, { it.id }))

        SortOrder.BY_TITLE ->
            tasks.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })

        SortOrder.UNFINISHED_FIRST ->
            tasks.sortedWith(compareBy({ it.isDone }, { it.date }, { it.time }))
    }


    private val dayCounts: StateFlow<Map<LocalDate, Int>> = _visibleMonth
        .flatMapLatest { month ->
            repository.observeDayCounts(
                startIso = month.atDay(1).toIso(),
                endIso = month.atEndOfMonth().toIso()
            )
        }
        .map { rows: List<DayTaskCount> ->
            rows.mapNotNull { row -> row.date.parseIsoDate()?.let { it to row.count } }.toMap()
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000L),
            emptyMap()
        )


    val calendarDays: StateFlow<List<CalendarDay>> =
        combine(_visibleMonth, dayCounts) { month, counts ->
            buildMonthGrid(month, counts)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000L),
            buildMonthGrid(YearMonth.now(), emptyMap())
        )


    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        val month = YearMonth.from(date)
        if (month != _visibleMonth.value) {
            _visibleMonth.value = month
        }
    }

    fun showPreviousMonth() {
        _visibleMonth.value = _visibleMonth.value.minusMonths(1)
    }

    fun showNextMonth() {
        _visibleMonth.value = _visibleMonth.value.plusMonths(1)
    }

    fun goToToday() {
        selectDate(LocalDate.now())
    }



    private val _currentTask = MutableStateFlow<Task?>(null)
    val currentTask: StateFlow<Task?> = _currentTask.asStateFlow()


    private var loadedTaskId: Long? = null


    fun loadTask(id: Long) {
        if (loadedTaskId == id) return
        loadedTaskId = id
        viewModelScope.launch {
            _currentTask.value = withContext(Dispatchers.IO) { repository.getById(id) }
        }
    }


    fun addTask(
        title: String,
        description: String,
        dateIso: String,
        time: String,
        onSaved: (reminderScheduled: Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val newTask = Task(
                title = title,
                description = description,
                date = dateIso,
                time = time
            )


            val id = withContext(Dispatchers.IO) { repository.add(newTask) }


            val savedTask = newTask.copy(id = id)
            val scheduled = withContext(Dispatchers.IO) {
                reminderScheduler.schedule(savedTask)
            }

            dateIso.parseIsoDate()?.let { selectDate(it) }
            onSaved(scheduled)
        }
    }


    fun updateTask(
        task: Task,
        onUpdated: (reminderScheduled: Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val scheduled = withContext(Dispatchers.IO) {
                reminderScheduler.cancel(task)
                repository.update(task)
                if (!task.isDone) reminderScheduler.schedule(task) else false
            }

            if (loadedTaskId == task.id) {
                _currentTask.value = task
            }
            task.date.parseIsoDate()?.let { selectDate(it) }
            onUpdated(scheduled)
        }
    }


    fun deleteTask(task: Task, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                reminderScheduler.cancel(task)
                repository.delete(task)
            }
            if (loadedTaskId == task.id) {
                _currentTask.value = null
                loadedTaskId = null
            }
            onDeleted()
        }
    }


    fun toggleDone(task: Task) {
        val newValue = !task.isDone
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.setDone(task.id, newValue)
                if (newValue) {
                    reminderScheduler.cancel(task)
                } else {
                    reminderScheduler.schedule(task)
                }
            }
            if (loadedTaskId == task.id) {
                _currentTask.value = task.copy(isDone = newValue)
            }
        }
    }

    companion object {

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                        as TaskCalendarApp
                TaskViewModel(
                    repository = app.repository,
                    reminderScheduler = app.reminderScheduler,
                    preferences = app.preferences
                )
            }
        }
    }
}