package com.jg.nimble.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class TaskRepository(
    private val taskDao: TaskDao,
    private val calendarHelper: CalendarSyncHelper
) {

    val tasks: Flow<List<Task>> = taskDao.observeAll()

    suspend fun getById(id: Long): Task? = taskDao.getById(id)

    suspend fun add(task: Task): Long = withContext(Dispatchers.IO) {
        val eventId = if (task.dateTime != null) {
            calendarHelper.insertEvent(task)
        } else {
            null
        }
        taskDao.insert(task.copy(calendarEventId = eventId))
    }

    suspend fun update(task: Task) = withContext(Dispatchers.IO) {
        val updatedEventId = when {
            task.dateTime != null && task.calendarEventId != null -> {
                calendarHelper.updateEvent(task.calendarEventId, task)
                task.calendarEventId
            }
            task.dateTime != null && task.calendarEventId == null -> {
                calendarHelper.insertEvent(task)
            }
            task.dateTime == null && task.calendarEventId != null -> {
                calendarHelper.deleteEvent(task.calendarEventId)
                null
            }
            else -> null
        }
        taskDao.update(task.copy(calendarEventId = updatedEventId))
    }

    suspend fun delete(task: Task) = withContext(Dispatchers.IO) {
        task.calendarEventId?.let { eventId ->
            calendarHelper.deleteEvent(eventId)
        }
        taskDao.delete(task)
    }
}