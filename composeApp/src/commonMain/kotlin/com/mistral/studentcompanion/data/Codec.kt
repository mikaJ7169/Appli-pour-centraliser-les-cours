package com.mistral.studentcompanion.data

fun kindOf(value: Any): Kind? = when (value) {
    is Course -> Kind.COURSE
    is CourseDocument -> Kind.DOCUMENT
    is ScheduleSlot -> Kind.SLOT
    is OneOffEvent -> Kind.EVENT
    is Exam -> Kind.EXAM
    is Reminder -> Kind.REMINDER
    is WorkPeriod -> Kind.WORK_PERIOD
    is WorkItem -> Kind.WORK_ITEM
    is WorkTask -> Kind.WORK_TASK
    else -> null
}

fun entityToMap(value: Any): Map<String, Any?> = when (value) {
    is Course -> mapOf(
        "id" to value.id, "name" to value.name, "teacher" to value.teacher, "color" to value.color
    )
    is CourseDocument -> mapOf(
        "id" to value.id, "courseId" to value.courseId, "kind" to value.kind,
        "folder" to value.folder, "title" to value.title,
        "fileUrl" to value.fileUrl, "ocrText" to value.ocrText, "createdAt" to value.createdAt
    )
    is ScheduleSlot -> mapOf(
        "id" to value.id, "courseId" to value.courseId, "dayOfWeek" to value.dayOfWeek,
        "startMinutes" to value.startMinutes, "endMinutes" to value.endMinutes, "room" to value.room
    )
    is OneOffEvent -> mapOf(
        "id" to value.id, "title" to value.title, "timestamp" to value.timestamp,
        "endTimestamp" to value.endTimestamp, "room" to value.room
    )
    is Exam -> mapOf(
        "id" to value.id, "courseId" to value.courseId, "title" to value.title,
        "timestamp" to value.timestamp, "room" to value.room, "endTimestamp" to value.endTimestamp)
    is Reminder -> mapOf(
        "id" to value.id, "title" to value.title, "message" to value.message,
        "timestamp" to value.timestamp, "examId" to value.examId
    )
    is WorkPeriod -> mapOf(
        "id" to value.id, "title" to value.title, "company" to value.company,
        "startDate" to value.startDate, "endDate" to value.endDate,
        "coverUrl" to value.coverUrl
    )
    is WorkItem -> mapOf(
        "id" to value.id, "periodId" to value.periodId, "kind" to value.kind,
        "folder" to value.folder, "title" to value.title, "fileUrl" to value.fileUrl,
        "text" to value.text, "createdAt" to value.createdAt
    )
    is WorkTask -> mapOf(
        "id" to value.id, "periodId" to value.periodId, "title" to value.title,
        "done" to value.done
    )
    else -> emptyMap()
}

fun courseFromMap(m: Map<String, Any?>) = Course(
    id = m["id"] as? Long ?: 0L,
    name = m["name"] as? String ?: "",
    teacher = m["teacher"] as? String ?: "",
    color = m["color"] as? Long ?: 0xFF1E6E5C
)

fun documentFromMap(m: Map<String, Any?>) = CourseDocument(
    id = m["id"] as? Long ?: 0L,
    courseId = m["courseId"] as? Long ?: 0L,
    kind = m["kind"] as? String ?: "doc",
    folder = m["folder"] as? String ?: "Général",
    title = m["title"] as? String ?: "",
    fileUrl = m["fileUrl"] as? String ?: "",
    ocrText = m["ocrText"] as? String ?: "",
    createdAt = m["createdAt"] as? Long ?: 0L
)

fun slotFromMap(m: Map<String, Any?>) = ScheduleSlot(
    id = m["id"] as? Long ?: 0L,
    courseId = m["courseId"] as? Long ?: 0L,
    dayOfWeek = (m["dayOfWeek"] as? Long)?.toInt() ?: 0,
    startMinutes = (m["startMinutes"] as? Long)?.toInt() ?: 0,
    endMinutes = (m["endMinutes"] as? Long)?.toInt() ?: 0,
    room = m["room"] as? String ?: ""
)

fun eventFromMap(m: Map<String, Any?>) = OneOffEvent(
    id = m["id"] as? Long ?: 0L,
    title = m["title"] as? String ?: "",
    timestamp = m["timestamp"] as? Long ?: 0L,
    endTimestamp = m["endTimestamp"] as? Long ?: 0L,
    room = m["room"] as? String ?: ""
)

fun examFromMap(m: Map<String, Any?>) = Exam(
    id = m["id"] as? Long ?: 0L,
    courseId = m["courseId"] as? Long ?: 0L,
    title = m["title"] as? String ?: "",
    timestamp = m["timestamp"] as? Long ?: 0L,
    room = m["room"] as? String ?: "",
    endTimestamp = m["endTimestamp"] as? Long ?: 0L
)

fun reminderFromMap(m: Map<String, Any?>) = Reminder(
    id = m["id"] as? Long ?: 0L,
    title = m["title"] as? String ?: "",
    message = m["message"] as? String ?: "",
    timestamp = m["timestamp"] as? Long ?: 0L,
    examId = m["examId"] as? Long?
)

fun periodFromMap(m: Map<String, Any?>) = WorkPeriod(
    id = m["id"] as? Long ?: 0L,
    title = m["title"] as? String ?: "",
    company = m["company"] as? String ?: "",
    startDate = m["startDate"] as? Long ?: 0L,
    endDate = m["endDate"] as? Long ?: 0L,
    coverUrl = m["coverUrl"] as? String ?: ""
)

fun taskFromMap(m: Map<String, Any?>) = WorkTask(
    id = m["id"] as? Long ?: 0L,
    periodId = m["periodId"] as? Long ?: 0L,
    title = m["title"] as? String ?: "",
    done = m["done"] as? Boolean ?: false
)

fun workItemFromMap(m: Map<String, Any?>) = WorkItem(
    id = m["id"] as? Long ?: 0L,
    periodId = m["periodId"] as? Long ?: 0L,
    kind = m["kind"] as? String ?: "note",
    folder = m["folder"] as? String ?: "Général",
    title = m["title"] as? String ?: "",
    fileUrl = m["fileUrl"] as? String ?: "",
    text = m["text"] as? String ?: "",
    createdAt = m["createdAt"] as? Long ?: 0L
)
