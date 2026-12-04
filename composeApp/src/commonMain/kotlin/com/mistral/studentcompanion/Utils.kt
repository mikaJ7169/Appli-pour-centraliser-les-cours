package com.mistral.studentcompanion

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRENCH)
private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.FRENCH)

fun formatTimestamp(timestamp: Long): String = dateTimeFormat.format(Date(timestamp))

fun parseTimestamp(text: String): Long? =
    try { dateTimeFormat.parse(text.trim())?.time } catch (e: Exception) { null }

fun formatDateShort(timestamp: Long): String = dateFormat.format(Date(timestamp))

fun parseDateOnly(text: String): Long? =
    try { dateFormat.parse(text.trim())?.time } catch (e: Exception) { null }

fun formatMinutes(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

fun parseMinutes(text: String): Int? {
    val parts = text.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

fun formatNowShort(): String = SimpleDateFormat("dd/MM HH:mm", Locale.FRENCH).format(Date())

fun minutesOfDay(timestamp: Long): Int {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
    return cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
}

fun shortCourseName(name: String): String {
    val tokens = cleanCourseTokens(name)
    val code = tokens.firstOrNull {
        Regex("^[A-Za-z]{2,5}$").matches(it) &&
            it.lowercase() !in courseTypes &&
            it.lowercase() !in genericTokens
    }
    return when {
        code != null -> code.uppercase()
        tokens.isNotEmpty() -> tokens.first().uppercase()
        else -> cleanCourseName(name)
    }
}

private fun cleanCourseTokens(name: String): List<String> =
    name.split(Regex("[\\s/:]+")).filter { it.isNotBlank() }
        .filter { !Regex("^R\\d", RegexOption.IGNORE_CASE).matches(it) }
        .filter { it.lowercase() !in noiseTokens }

fun cleanCourseName(name: String): String =
    cleanCourseTokens(name).joinToString(" ").ifBlank { name }

private val courseTypes = setOf("cm", "tp", "td", "tdm", "amphi")
private val noiseTokens = setOf(
    "alt", "altn", "alternant", "ie", "ie1", "ie2", "ie3", "ds", "cc",
    "du", "de", "la", "le", "les", "des", "et", "en", "a", "au", "aux"
)
private val genericTokens = setOf(
    "presentation", "projet", "cours", "intro", "introduction", "soutenance",
    "rendu", "accueil", "reunion", "module", "bilan", "suivi", "tutorat"
)

fun displayCourseLabel(name: String): String {
    val tokens = cleanCourseTokens(name)
    val type = tokens.firstOrNull { it.lowercase() in courseTypes }?.uppercase()
    val code = tokens.firstOrNull {
        Regex("^[A-Za-z]{2,5}$").matches(it) && it.lowercase() !in courseTypes
    }?.uppercase()
    val subject = tokens.firstOrNull {
        it.lowercase() !in courseTypes && it.lowercase() !in genericTokens
    }?.uppercase()
    val label = when {
        type != null && code != null -> "$type $code"
        type != null && subject != null -> "$type $subject"
        type != null && tokens.isNotEmpty() -> "$type " + cleanCourseName(name).uppercase()
        code != null -> code
        subject != null -> subject
        tokens.isNotEmpty() -> cleanCourseName(name).uppercase()
        else -> name
    }
    return label.trim()
}
