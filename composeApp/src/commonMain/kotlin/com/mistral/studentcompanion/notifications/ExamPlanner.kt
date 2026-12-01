package com.mistral.studentcompanion.notifications

import com.mistral.studentcompanion.data.Exam
import com.mistral.studentcompanion.data.Reminder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExamPlanner {

    private const val DAY_MS = 24 * 60 * 60 * 1000L
    private const val HOUR_MS = 60 * 60 * 1000L

    fun revisionRemindersFor(exam: Exam, courseName: String): List<Reminder> {
        val offsets = listOf(
            7 * DAY_MS to "Réviser $courseName",
            3 * DAY_MS to "Réviser $courseName",
            1 * DAY_MS to "Réviser $courseName",
            2 * HOUR_MS to exam.title
        )
        return offsets.mapNotNull { (offset, title) ->
            val triggerAt = exam.timestamp - offset
            if (triggerAt <= System.currentTimeMillis()) return@mapNotNull null
            Reminder(
                title = title,
                message = "Évaluation « ${exam.title} » le ${formatDate(exam.timestamp)}",
                timestamp = triggerAt,
                examId = exam.id
            )
        }
    }

    fun formatDate(timestamp: Long): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRENCH).format(Date(timestamp))
}
