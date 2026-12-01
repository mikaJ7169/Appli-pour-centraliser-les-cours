package com.mistral.studentcompanion

import com.mistral.studentcompanion.data.Backend
import com.mistral.studentcompanion.data.Course
import com.mistral.studentcompanion.data.CourseDocument
import com.mistral.studentcompanion.data.Exam
import com.mistral.studentcompanion.data.OneOffEvent
import com.mistral.studentcompanion.data.Reminder
import com.mistral.studentcompanion.data.ScheduleSlot
import com.mistral.studentcompanion.data.WorkItem
import com.mistral.studentcompanion.data.WorkPeriod
import com.mistral.studentcompanion.data.courseFromMap
import com.mistral.studentcompanion.data.documentFromMap
import com.mistral.studentcompanion.data.entityToMap
import com.mistral.studentcompanion.data.eventFromMap
import com.mistral.studentcompanion.data.examFromMap
import com.mistral.studentcompanion.data.ics.IcsParser
import com.mistral.studentcompanion.data.kindOf
import com.mistral.studentcompanion.data.periodFromMap
import com.mistral.studentcompanion.data.reminderFromMap
import com.mistral.studentcompanion.data.slotFromMap
import com.mistral.studentcompanion.data.workItemFromMap
import com.mistral.studentcompanion.notifications.ExamPlanner
import com.mistral.studentcompanion.platform.FileGateway
import com.mistral.studentcompanion.platform.Notifier
import com.mistral.studentcompanion.platform.Ocr
import com.mistral.studentcompanion.platform.UrlOpener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AppViewModel(
    val backend: Backend,
    private val notifier: Notifier,
    val files: FileGateway,
    private val ocr: Ocr,
    private val opener: UrlOpener
) {

    fun openFile(url: String) {
        if (url.isNotBlank()) opener.open(url)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _courses = MutableStateFlow<List<Course>>(emptyList())
    val courses: StateFlow<List<Course>> = _courses

    private val _documents = MutableStateFlow<List<CourseDocument>>(emptyList())
    val documents: StateFlow<List<CourseDocument>> = _documents

    private val _schedule = MutableStateFlow<List<ScheduleSlot>>(emptyList())
    val schedule: StateFlow<List<ScheduleSlot>> = _schedule

    private val _oneOffEvents = MutableStateFlow<List<OneOffEvent>>(emptyList())
    val oneOffEvents: StateFlow<List<OneOffEvent>> = _oneOffEvents

    private val _exams = MutableStateFlow<List<Exam>>(emptyList())
    val exams: StateFlow<List<Exam>> = _exams

    private val _reminders = MutableStateFlow<List<Reminder>>(emptyList())
    val reminders: StateFlow<List<Reminder>> = _reminders

    private val _workPeriods = MutableStateFlow<List<WorkPeriod>>(emptyList())
    val workPeriods: StateFlow<List<WorkPeriod>> = _workPeriods

    private val _workItems = MutableStateFlow<List<WorkItem>>(emptyList())
    val workItems: StateFlow<List<WorkItem>> = _workItems

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning

    val isCloud: Boolean = backend !is com.mistral.studentcompanion.data.LocalFileBackend

    init {
        refresh()
    }

    fun documentsFor(courseId: Long) = _documents
    fun workItemsFor(periodId: Long) = _workItems

    fun refresh() = scope.launch {
        _courses.value = backend.list(com.mistral.studentcompanion.data.Kind.COURSE).map { courseFromMap(it) }
        _documents.value = backend.list(com.mistral.studentcompanion.data.Kind.DOCUMENT).map { documentFromMap(it) }
        _schedule.value = backend.list(com.mistral.studentcompanion.data.Kind.SLOT).map { slotFromMap(it) }
        _oneOffEvents.value = backend.list(com.mistral.studentcompanion.data.Kind.EVENT).map { eventFromMap(it) }
        _exams.value = backend.list(com.mistral.studentcompanion.data.Kind.EXAM).map { examFromMap(it) }
        _reminders.value = backend.list(com.mistral.studentcompanion.data.Kind.REMINDER).map { reminderFromMap(it) }
        _workPeriods.value = backend.list(com.mistral.studentcompanion.data.Kind.WORK_PERIOD).map { periodFromMap(it) }
        _workItems.value = backend.list(com.mistral.studentcompanion.data.Kind.WORK_ITEM).map { workItemFromMap(it) }
        notifier.rescheduleAll(_reminders.value.filter { it.timestamp > System.currentTimeMillis() })
    }

    private suspend fun put(entity: Any): Any {
        val kind = kindOf(entity)!!
        val id = if (entityToMap(entity)["id"] as? Long == 0L) backend.nextId() else entityToMap(entity)["id"] as Long
        val map = entityToMap(entity).toMutableMap()
        fun withId(v: Any): Any {
            return when (v) {
                is Course -> v.copy(id = id)
                is CourseDocument -> v.copy(id = id)
                is ScheduleSlot -> v.copy(id = id)
                is OneOffEvent -> v.copy(id = id)
                is Exam -> v.copy(id = id)
                is Reminder -> v.copy(id = id)
                is WorkPeriod -> v.copy(id = id)
                is WorkItem -> v.copy(id = id)
                else -> v
            }
        }
        map["id"] = id
        backend.put(kind, id, map)
        return withId(entity)
    }

    private suspend fun remove(entity: Any) {
        val kind = kindOf(entity)!!
        backend.delete(kind, entityToMap(entity)["id"] as Long)
    }

    fun addCourse(course: Course) = scope.launch {
        val saved = put(course) as Course
        _courses.value = listOf(saved) + _courses.value
    }

    fun deleteDocument(document: CourseDocument) = scope.launch {
        remove(document)
        _documents.value = _documents.value.filter { it.id != document.id }
    }

    fun deleteCourse(course: Course) = scope.launch {
        remove(course)
        _courses.value = _courses.value.filter { it.id != course.id }
    }

    fun scanCourse(course: Course, bytes: ByteArray?) = scope.launch {
        if (bytes == null) return@launch
        _scanning.value = true
        try {
            val text = runCatching { ocr.recognize(bytes) }.getOrDefault("")
            val url = backend.uploadFile("scan_${System.currentTimeMillis()}.jpg", bytes)
            put(
                CourseDocument(
                    courseId = course.id,
                    title = "Scan ${formatNowShort()}",
                    fileUrl = url,
                    ocrText = text
                )
            )
            refresh()
        } finally {
            _scanning.value = false
        }
    }

    fun importIcs(bytes: ByteArray?, onDone: (slots: Int, events: Int, exams: Int) -> Unit) = scope.launch {
        if (bytes == null) return@launch
        val result = IcsParser.parse(String(bytes))
        val byName = _courses.value.associate { it.name to it.id }.toMutableMap()
        var examCount = 0
        suspend fun courseIdFor(name: String): Long = byName.getOrPut(name) {
            val saved = put(Course(name = name)) as Course
            _courses.value = listOf(saved) + _courses.value
            saved.id
        }
        for (slot in result.weeklySlots) {
            val courseId = courseIdFor(slot.courseName)
            put(
                ScheduleSlot(
                    courseId = courseId,
                    dayOfWeek = slot.dayOfWeek,
                    startMinutes = slot.startMinutes,
                    endMinutes = slot.endMinutes,
                    room = slot.room
                )
            )
        }
        for (event in result.oneOffEvents) {
            val isExam = event.title.contains("IE", ignoreCase = true)
            if (isExam) {
                val courseName = event.title
                    .replace(Regex("\\bIE\\b", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("[-–:;,]+"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .ifBlank { "Évaluations" }
                val courseId = courseIdFor(courseName)
                val exam = Exam(
                    courseId = courseId,
                    title = event.title,
                    timestamp = event.timestamp,
                    room = event.room
                )
                val saved = put(exam) as Exam
                _exams.value = (_exams.value + saved).sortedBy { it.timestamp }
                ExamPlanner.revisionRemindersFor(saved, courseName).forEach { addReminderInternal(it) }
                examCount++
            } else {
                put(event)
            }
        }
        refresh()
        onDone(result.weeklySlots.size, result.oneOffEvents.size - examCount, examCount)
    }

    fun addScheduleSlot(slot: ScheduleSlot) = scope.launch {
        put(slot)
        refresh()
    }

    fun deleteScheduleSlot(slot: ScheduleSlot) = scope.launch {
        remove(slot)
        refresh()
    }

    fun addExam(exam: Exam, courseName: String) = scope.launch {
        val saved = put(exam) as Exam
        _exams.value = (_exams.value + saved).sortedBy { it.timestamp }
        ExamPlanner.revisionRemindersFor(saved, courseName).forEach { addReminderInternal(it) }
    }

    fun deleteExam(exam: Exam) = scope.launch {
        remove(exam)
        _exams.value = _exams.value.filter { it.id != exam.id }
        _reminders.value.filter { it.examId == exam.id }.forEach {
            _reminders.value = _reminders.value - it
            notifier.cancel(it)
        }
    }

    fun addReminder(reminder: Reminder) = scope.launch {
        addReminderInternal(reminder)
    }

    private suspend fun addReminderInternal(reminder: Reminder) {
        val saved = put(reminder) as Reminder
        _reminders.value = (_reminders.value + saved).sortedBy { it.timestamp }
        notifier.schedule(saved)
    }

    fun deleteReminder(reminder: Reminder) = scope.launch {
        remove(reminder)
        _reminders.value = _reminders.value.filter { it.id != reminder.id }
        notifier.cancel(reminder)
    }

    fun addWorkPeriod(period: WorkPeriod) = scope.launch {
        val saved = put(period) as WorkPeriod
        _workPeriods.value = listOf(saved) + _workPeriods.value
    }

    fun deleteWorkPeriod(period: WorkPeriod) = scope.launch {
        remove(period)
        _workPeriods.value = _workPeriods.value.filter { it.id != period.id }
        _workItems.value = _workItems.value.filter { it.periodId != period.id }
    }

    fun addWorkItem(item: WorkItem) = scope.launch {
        val saved = put(item) as WorkItem
        _workItems.value = listOf(saved) + _workItems.value
    }

    fun deleteWorkItem(item: WorkItem) = scope.launch {
        remove(item)
        _workItems.value = _workItems.value.filter { it.id != item.id }
    }

    fun attachWorkMedia(period: WorkPeriod, bytes: ByteArray?, isVideo: Boolean) = scope.launch {
        if (bytes == null) return@launch
        val ext = if (isVideo) "mp4" else "jpg"
        val kind = if (isVideo) "video" else "photo"
        val url = backend.uploadFile("work_${System.currentTimeMillis()}.$ext", bytes)
        addWorkItem(
            WorkItem(
                periodId = period.id,
                kind = kind,
                title = if (isVideo) "Vidéo" else "Photo",
                fileUrl = url
            )
        )
    }

    fun attachWorkFile(period: WorkPeriod, bytes: ByteArray?, fileName: String?) = scope.launch {
        if (bytes == null) return@launch
        val ext = fileName?.substringAfterLast('.', "bin") ?: "bin"
        val url = backend.uploadFile("work_${System.currentTimeMillis()}.$ext", bytes)
        addWorkItem(
            WorkItem(
                periodId = period.id,
                kind = "file",
                title = fileName ?: "Fichier",
                fileUrl = url
            )
        )
    }
}
