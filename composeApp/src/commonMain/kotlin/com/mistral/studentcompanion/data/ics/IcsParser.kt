package com.mistral.studentcompanion.data.ics

import com.mistral.studentcompanion.data.OneOffEvent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class IcsImportResult(
    val weeklySlots: List<ParsedSlot>,
    val oneOffEvents: List<OneOffEvent>
)

data class ParsedSlot(
    val courseName: String,
    val dayOfWeek: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val room: String
)

object IcsParser {

    private val dayCodes = mapOf(
        "MO" to Calendar.MONDAY,
        "TU" to Calendar.TUESDAY,
        "WE" to Calendar.WEDNESDAY,
        "TH" to Calendar.THURSDAY,
        "FR" to Calendar.FRIDAY,
        "SA" to Calendar.SATURDAY,
        "SU" to Calendar.SUNDAY
    )

    fun parse(content: String): IcsImportResult {
        val weekly = mutableListOf<ParsedSlot>()
        val oneOff = mutableListOf<OneOffEvent>()

        val unfold = content.replace("\r\n ", "").replace("\n ", "")
        val lines = unfold.lines()
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("BEGIN:VEVENT", ignoreCase = true)) {
                var end = i
                while (end < lines.size && !lines[end].trim().startsWith("END:VEVENT", ignoreCase = true)) end++
                val body = lines.subList(i + 1, end.coerceAtMost(lines.size))
                parseEvent(body, weekly, oneOff)
                i = end
            }
            i++
        }
        return IcsImportResult(weekly, oneOff)
    }

    private fun parseEvent(
        body: List<String>,
        weekly: MutableList<ParsedSlot>,
        oneOff: MutableList<OneOffEvent>
    ) {
        val props = body.mapNotNull { line ->
            val idx = line.indexOf(':')
            if (idx <= 0) null else line.substring(0, idx).uppercase(Locale.ROOT) to line.substring(idx + 1)
        }.toMap()

        val start = props.entries.firstOrNull { it.key.startsWith("DTSTART") }?.value?.let { parseIcsDate(it) }
        val end = props.entries.firstOrNull { it.key.startsWith("DTEND") }?.value?.let { parseIcsDate(it) }
        if (start == null || end == null) return

        val summary = props["SUMMARY"]?.trim().orEmpty().ifBlank { "Cours" }
        val location = props["LOCATION"]?.trim().orEmpty()
        val rrule = props["RRULE"]?.trim()?.uppercase(Locale.ROOT) ?: ""

        if (rrule.contains("FREQ=WEEKLY")) {
            val byday = Regex("BYDAY=([A-Z,]+)").find(rrule)?.groupValues?.get(1)?.split(",") ?: emptyList()
            val days = byday.mapNotNull { dayCodes[it.trim()] }.ifEmpty {
                val cal = Calendar.getInstance().apply { time = start }
                listOf(cal.get(Calendar.DAY_OF_WEEK))
            }
            val startCal = Calendar.getInstance().apply { time = start }
            val durationMinutes = ((end.time - start.time) / 60000L).toInt()
            for (day in days) {
                val dow = when (day) {
                    Calendar.MONDAY -> 0
                    Calendar.TUESDAY -> 1
                    Calendar.WEDNESDAY -> 2
                    Calendar.THURSDAY -> 3
                    Calendar.FRIDAY -> 4
                    Calendar.SATURDAY -> 5
                    else -> 6
                }
                val startMinutes = startCal.get(Calendar.HOUR_OF_DAY) * 60 + startCal.get(Calendar.MINUTE)
                weekly.add(
                    ParsedSlot(
                        courseName = summary,
                        dayOfWeek = dow,
                        startMinutes = startMinutes,
                        endMinutes = startMinutes + durationMinutes,
                        room = location
                    )
                )
            }
        } else {
            oneOff.add(
                OneOffEvent(
                    title = summary,
                    timestamp = start.time,
                    endTimestamp = end.time,
                    room = location
                )
            )
        }
    }

    private fun parseIcsDate(value: String): Date? {
        val v = value.substringAfter(":", "").trim()
        return when {
            v.endsWith("Z") -> SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US)
                .apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(v)
            v.contains("T") -> SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US).parse(v)
            else -> SimpleDateFormat("yyyyMMdd", Locale.US).parse(v)
        }
    }
}
