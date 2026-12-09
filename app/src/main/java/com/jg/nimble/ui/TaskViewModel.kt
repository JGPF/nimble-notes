package com.jg.nimble.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jg.nimble.data.Task
import com.jg.nimble.data.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(private val repository: TaskRepository) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortAscending = MutableStateFlow(true)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    val tasks: StateFlow<List<Task>> = combine(
        repository.tasks,
        _searchQuery,
        _sortAscending
    ) { allTasks, query, ascending ->
        val filtered = if (query.isBlank()) {
            allTasks
        } else {
            allTasks.filter {
                it.title.contains(query, ignoreCase = true) ||
                        (it.description?.contains(query, ignoreCase = true) == true)
            }
        }
        if (ascending) {
            filtered.sortedWith(compareBy(nullsLast()) { it.dateTime })
        } else {
            filtered.sortedWith(compareByDescending(nullsFirst()) { it.dateTime })
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun toggleSortOrder() {
        _sortAscending.value = !_sortAscending.value
    }

    fun saveTask(existingTask: Task?, title: String, description: String?, dateTime: Long?) {
        viewModelScope.launch {
            val cleanTitle = title.trim()
            val cleanDesc = description?.trim()?.takeIf { it.isNotEmpty() }

            if (existingTask == null) {
                repository.add(
                    Task(
                        title = cleanTitle,
                        description = cleanDesc,
                        dateTime = dateTime
                    )
                )
            } else {
                repository.update(
                    existingTask.copy(
                        title = cleanTitle,
                        description = cleanDesc,
                        dateTime = dateTime
                    )
                )
            }
        }
    }

    fun toggleDone(task: Task) {
        viewModelScope.launch {
            repository.update(task.copy(done = !task.done))
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.delete(task)
        }
    }

    class Factory(private val repository: TaskRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TaskViewModel(repository) as T
        }
    }
}