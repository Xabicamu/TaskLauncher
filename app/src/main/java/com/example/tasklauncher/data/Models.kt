package com.example.tasklauncher.data

import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable

enum class AppCategory {
    HOME,
    UTILITY,
    LEISURE,
    HIDDEN,
    UNCATEGORIZED
}

@Immutable
data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable,
    val category: AppCategory = AppCategory.UNCATEGORIZED
)

enum class TaskUrgency { LOW, NORMAL, HIGH }
enum class TaskRecurrence { NONE, DAILY, WEEKLY, BIWEEKLY, MONTHLY }
enum class TaskSortOption { DUE_DATE, URGENCY, CREATION_DATE }

@Immutable
data class Task(
    val id: String,
    val title: String,
    val isCompleted: Boolean = false,
    val date: String? = null,
    val time: String? = null,
    val urgency: TaskUrgency = TaskUrgency.NORMAL,
    val recurrence: TaskRecurrence = TaskRecurrence.NONE,
    val timestamp: Long = System.currentTimeMillis(),
    val isHidden: Boolean = false
)

@Immutable
data class Idea(
    val id: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)
