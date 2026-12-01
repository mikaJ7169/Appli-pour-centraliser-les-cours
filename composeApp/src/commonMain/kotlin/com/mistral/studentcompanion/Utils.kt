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
