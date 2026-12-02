package com.mistral.studentcompanion.data.ics

import com.mistral.studentcompanion.data.OneOffEvent
import java.util.Calendar
import java.util.Locale
import java.util.Date
import java.util.TimeZone

data class IcsImportResult(
    val weeklySlots: List<ParsedSlot>,
    val oneOffEvents: List<OneOffEvent>,
    val parsedEvents: Int = 0,
    val droppedEvents: Int = 0
)

data class ParsedSlot(
    val courseName: String,
    val dayOfWeek: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val room: String,
    val firstStart: Long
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
        var parsed = 0
        var dropped = 0

        val unfold = content.replace("\r\n ", "").replace("\n ", "")
        val lines = unfold.lines()
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("BEGIN:VEVENT", ignoreCase = true)) {
                var end = i
                while (end < lines.size && !lines[end].trim().startsWith("END:VEVENT", ignoreCase = true)) end++
                val body = lines.subList(i + 1, end.coerceAtMost(lines.size))
                val before = weekly.size + oneOff.size
                parseEvent(body, weekly, oneOff)
                if (weekly.size + oneOff.size > before) parsed++ else dropped++
                i = end
            }
            i++
        }
        return IcsImportResult(weekly, oneOff, parsed, dropped)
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
        if (start == null) return
        val end = props.entries.firstOrNull { it.key.startsWith("DTEND") }?.value?.let { parseIcsDate(it) }
        val durationMinutes = when {
            end != null -> ((end.time - start.time) / 60000L).toInt().coerceAtLeast(15)
            else -> parseIcsDuration(props["DURATION"]) ?: 90
        }

        val summary = props["SUMMARY"]?.trim().orEmpty().ifBlank { "Cours" }
        val location = props["LOCATION"]?.trim().orEmpty()
        val rrule = props["RRULE"]?.trim()?.uppercase(Locale.ROOT) ?: ""

        if (rrule.contains("FREQ=WEEKLY")) {
            val byday = Regex("BYDAY=([A-Z,]+)").find(rrule)?.groupValues?.get(1)?.split(",") ?: emptyList()
            val days = byday.mapNotNull {
                dayCodes[it.trim()] ?: dayCodes[it.trim().takeLast(2)]
            }.ifEmpty {
                val cal = Calendar.getInstance().apply { time = start }
                listOf(cal.get(Calendar.DAY_OF_WEEK))
            }
            val startCal = Calendar.getInstance().apply { time = start }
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
                        room = location,
                        firstStart = start.time
                    )
                )
            }
        } else {
            oneOff.add(
                OneOffEvent(
                    title = summary,
                    timestamp = start.time,
                    endTimestamp = start.time + durationMinutes * 60000L,
                    room = location
                )
            )
        }
    }

    private fun parseIcsDuration(value: String?): Int? {
        if (value.isNullOrBlank()) return null
        val m = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""").find(value.uppercase(Locale.ROOT)) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: 0
        val mi = m.groupValues[2].toIntOrNull() ?: 0
        val sec = m.groupValues[3].toIntOrNull() ?: 0
        val total = h * 60 + mi + sec / 60
        return if (total > 0) total else null
    }

    private val compactDateTime = Regex("""(\d{4})(\d{2})(\d{2})T(\d{2})(\d{2})(\d{2})""")
    private val isoDateTime = Regex("""(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2}):(\d{2})""")
    private val compactDateOnly = Regex("""(\d{4})(\d{2})(\d{2})""")

    private fun parseIcsDate(value: String): Date? {
        val isUtc = value.trim().endsWith("Z", ignoreCase = true)

        fun buildDate(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Int, utc: Boolean): Date {
            val cal = Calendar.getInstance()
            if (utc) cal.timeZone = TimeZone.getTimeZone("UTC")
            cal.set(y, mo - 1, d, h, mi, s)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.time
        }

        compactDateTime.find(value)?.let { m ->
            return buildDate(
                m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt(),
                m.groupValues[4].toInt(), m.groupValues[5].toInt(), m.groupValues[6].toInt(), isUtc
            )
        }
        isoDateTime.find(value)?.let { m ->
            return buildDate(
                m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt(),
                m.groupValues[4].toInt(), m.groupValues[5].toInt(), m.groupValues[6].toInt(), isUtc
            )
        }
        compactDateOnly.find(value)?.let { m ->
            return buildDate(
                m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt(),
                0, 0, 0, false
            )
        }
        return null
    }
}
