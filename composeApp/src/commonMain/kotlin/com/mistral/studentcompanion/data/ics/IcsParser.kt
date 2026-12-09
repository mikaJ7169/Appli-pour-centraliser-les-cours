package com.mistral.studentcompanion.data.ics

import com.mistral.studentcompanion.data.OneOffEvent
import java.util.Calendar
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

/**
 * Lecteur .ics (iCalendar) — version 2, volontairement simple et robuste :
 * - lecture par propriétés (SUMMARY, DTSTART, DTEND, DURATION, LOCATION, RRULE)
 * - dates extraites par motif, jamais via DateFormat (aucune erreur de format possible)
 * - les heures sont interprétées en heure locale ; un suffixe Z (UTC) est converti
 * - un événement avec RRULE WEEKLY/DAILY devient des créneaux hebdomadaires,
 *   tout le reste devient un événement daté (affiché tel quel dans la grille)
 */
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
        val lines = unfold(content)
        val weekly = mutableListOf<ParsedSlot>()
        val oneOff = mutableListOf<OneOffEvent>()
        var parsed = 0
        var dropped = 0

        var i = 0
        while (i < lines.size) {
            if (lines[i].startsWith("BEGIN:VEVENT", ignoreCase = true)) {
                var end = i + 1
                while (end < lines.size && !lines[end].startsWith("END:VEVENT", ignoreCase = true)) end++
                val props = parseProps(if (end < lines.size) lines.subList(i + 1, end) else lines.subList(i + 1, lines.size))
                if (buildEvent(props, weekly, oneOff)) parsed++ else dropped++
                i = end
            }
            i++
        }
        return IcsImportResult(weekly, oneOff, parsed, dropped)
    }

    /** Ré-assemble les lignes repliées (continuation commençant par espace ou tabulation). */
    private fun unfold(content: String): List<String> {
        val raw = content.replace("\r\n", "\n").replace("\r", "\n").split('\n')
        val out = ArrayList<String>(raw.size)
        for (line in raw) {
            if ((line.startsWith(" ") || line.startsWith("\t")) && out.isNotEmpty()) {
                out[out.size - 1] = out[out.size - 1] + line.substring(1)
            } else if (line.isNotBlank()) {
                out.add(line)
            }
        }
        return out
    }

    /**
     * Découpe chaque ligne en propriété. Le séparateur est le premier ':'
     * situé hors guillemets (les paramètres du type TZID="...:..." peuvent en contenir).
     */
    private fun parseProps(body: List<String>): Map<String, String> {
        val map = mutableMapOf<String, String>()
        for (line in body) {
            var inQuotes = false
            var colon = -1
            for (i in line.indices) {
                val c = line[i]
                if (c == '"') inQuotes = !inQuotes
                else if (c == ':' && !inQuotes) { colon = i; break }
            }
            if (colon <= 0) continue
            val name = line.substring(0, colon)
            val key = name.substringBefore(';').uppercase().trim()
            if (key.isNotEmpty()) map[key] = line.substring(colon + 1).trim()
        }
        return map
    }

    /**
     * Extrait une date-heure de n'importe quelle valeur DTSTART/DTEND, par motif.
     * Heure locale par défaut ; suffixe Z (UTC) converti vers l'heure locale.
     * Retourne null si aucune date ne s'y trouve.
     */
    private fun parseDateTime(value: String): Long? {
        val full = Regex("(\\d{4})-?(\\d{2})-?(\\d{2})T(\\d{2}):?(\\d{2}):?(\\d{2})(Z?)").find(value)
        if (full != null) {
            val cal = Calendar.getInstance()
            cal.clear()
            cal.set(
                full.groupValues[1].toInt(),
                full.groupValues[2].toInt() - 1,
                full.groupValues[3].toInt(),
                full.groupValues[4].toInt(),
                full.groupValues[5].toInt(),
                full.groupValues[6].toInt()
            )
            if (full.groupValues[7] == "Z") {
                // Les champs ont été interprétés comme heure LOCALE ; l'instant
                // correspondant à l'heure UTC indiquée s'obtient en AJOUTANT le fuseau.
                val offset = TimeZone.getDefault().getOffset(cal.timeInMillis)
                return cal.timeInMillis + offset
            }
            return cal.timeInMillis
        }
        val dateOnly = Regex("(\\d{4})-?(\\d{2})-?(\\d{2})").find(value) ?: return null
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(
            dateOnly.groupValues[1].toInt(),
            dateOnly.groupValues[2].toInt() - 1,
            dateOnly.groupValues[3].toInt(),
            0, 0, 0
        )
        return cal.timeInMillis
    }

    private fun dayOf(millis: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return cal.get(Calendar.DAY_OF_WEEK)
    }

    private fun minutesOfDay(millis: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    private fun buildEvent(
        props: Map<String, String>,
        weekly: MutableList<ParsedSlot>,
        oneOff: MutableList<OneOffEvent>
    ): Boolean {
        val summary = (props["SUMMARY"] ?: "").ifBlank { "Cours" }
        val location = (props["LOCATION"] ?: "").trim()
        val start = parseDateTime(props["DTSTART"] ?: "") ?: return false

        val endValue = props["DTEND"] ?: props["DTSTART"]
        val end = parseDateTime(endValue ?: "")
        var durationMin = if (end != null && end > start) ((end - start) / 60000L).toInt() else -1
        if (durationMin <= 0 && props["DURATION"] != null) {
            durationMin = Regex("PT?(\\d+)H?(\\d+)?M?").find(props["DURATION"]!!)?.let { m ->
                (m.groupValues[1].toIntOrNull() ?: 0) * 60 + (m.groupValues[2].toIntOrNull() ?: 0)
            } ?: -1
        }
        if (durationMin <= 0) durationMin = 60

        val rrule = (props["RRULE"] ?: "").uppercase()
        if (rrule.contains("WEEKLY") || rrule.contains("DAILY")) {
            val byday = Regex("BYDAY=([A-Z,;\\-]+)").find(rrule)?.groupValues?.get(1)
                ?.split(',', ';') ?: emptyList()
            val days = byday.mapNotNull { dayCodes[it.trim().takeLast(2)] }.distinct()
                .ifEmpty { listOf(dayOf(start)) }
            val startMin = minutesOfDay(start)
            val endMin = startMin + durationMin
            for (day in days) {
                weekly.add(ParsedSlot(summary, day, startMin, endMin, location, start))
            }
            return true
        }

        // Événement daté (occurrence unique) : conservé tel quel, heure réelle.
        val endMillis = start + durationMin * 60000L
        oneOff.add(
            OneOffEvent(
                title = summary,
                timestamp = start,
                endTimestamp = endMillis,
                room = location
            )
        )
        return true
    }
}
