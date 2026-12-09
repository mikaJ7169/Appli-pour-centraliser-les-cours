package com.mistral.studentcompanion.data

data class Course(
    val id: Long = 0,
    val name: String,
    val teacher: String = "",
    val color: Long = 0xFF1E6E5C
)

data class CourseDocument(
    val id: Long = 0,
    val courseId: Long,
    val kind: String = "doc",
    val folder: String = "Général",
    val title: String,
    val fileUrl: String = "",
    val ocrText: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class ScheduleSlot(
    val id: Long = 0,
    val courseId: Long,
    val dayOfWeek: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val room: String = ""
)

data class OneOffEvent(
    val id: Long = 0,
    val title: String,
    val timestamp: Long,
    val endTimestamp: Long,
    val room: String = ""
)

data class Exam(
    val id: Long = 0,
    val courseId: Long,
    val title: String,
    val timestamp: Long,
    val room: String = "",
    val endTimestamp: Long = 0L
)

data class Reminder(
    val id: Long = 0,
    val title: String,
    val message: String = "",
    val timestamp: Long,
    val examId: Long? = null
)

data class WorkPeriod(
    val id: Long = 0,
    val title: String,
    val company: String = "",
    val startDate: Long,
    val endDate: Long,
    val coverUrl: String = ""
)

data class WorkItem(
    val id: Long = 0,
    val periodId: Long,
    val kind: String,
    val folder: String = "Général",
    val title: String,
    val fileUrl: String = "",
    val text: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class WorkTask(
    val id: Long = 0,
    val periodId: Long,
    val title: String,
    val done: Boolean = false
)

enum class Kind { COURSE, DOCUMENT, SLOT, EVENT, EXAM, REMINDER, WORK_PERIOD, WORK_ITEM, WORK_TASK }
