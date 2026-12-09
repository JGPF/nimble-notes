package com.jg.nimble.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String? = null,
    val dateTime: Long? = null,
    val done: Boolean = false,
    val calendarEventId: Long? = null
)