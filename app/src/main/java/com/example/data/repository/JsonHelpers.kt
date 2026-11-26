package com.example.data.repository

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import org.json.JSONArray
import org.json.JSONObject

object AlgiersCalendar {
  private val tz: TimeZone = TimeZone.getTimeZone("Africa/Algiers")

  fun todayIso(): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
    return fmt.format(Calendar.getInstance(tz).time)
  }

  fun dateIsoOffset(daysOffset: Int): String {
    val cal = Calendar.getInstance(tz).apply { add(Calendar.DAY_OF_YEAR, daysOffset) }
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
    return fmt.format(cal.time)
  }

  fun dayRangeStartIso(dayIso: String): String = "${dayIso}T00:00:00+01:00"
  fun dayRangeEndIso(dayIso: String): String = "${dayIso}T23:59:59+01:00"

  fun weekDaysStartingFrom(anchorIso: String): List<DayPillInfo> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
    val dayNameFmt = SimpleDateFormat("EEE", Locale.FRANCE).apply { timeZone = tz }
    val dayNumFmt = SimpleDateFormat("dd", Locale.US).apply { timeZone = tz }
    val monthFmt = SimpleDateFormat("MMMM yyyy", Locale.FRANCE).apply { timeZone = tz }

    val parsed = runCatching { fmt.parse(anchorIso) }.getOrNull()
    val cal = Calendar.getInstance(tz).apply {
      if (parsed != null) time = parsed
      add(Calendar.DAY_OF_YEAR, -2)
    }

    return (0 until 7).map { i ->
      val d = cal.time
      val iso = fmt.format(d)
      val weekday = dayNameFmt.format(d).replace(".", "").replaceFirstChar { it.uppercase() }
      val num = dayNumFmt.format(d)
      val monthLabel = monthFmt.format(d).replaceFirstChar { it.uppercase() }
      cal.add(Calendar.DAY_OF_YEAR, 1)
      DayPillInfo(isoDate = iso, weekdayShort = weekday, dayNumber = num, monthLabel = monthLabel)
    }
  }
}

data class DayPillInfo(
  val isoDate: String,
  val weekdayShort: String,
  val dayNumber: String,
  val monthLabel: String,
)

fun JSONObject.optStr(key: String): String? {
  if (!has(key) || isNull(key)) return null
  val v = optString(key, "")
  return v.takeIf { it.isNotEmpty() && it != "null" }
}

fun JSONObject.optIntNullable(key: String): Int? {
  if (!has(key) || isNull(key)) return null
  val raw = opt(key)
  return when (raw) {
    is Number -> raw.toInt()
    is String -> raw.toIntOrNull()
    else -> null
  }
}

fun JSONObject.optDoubleNullable(key: String): Double? {
  if (!has(key) || isNull(key)) return null
  val raw = opt(key)
  return when (raw) {
    is Number -> raw.toDouble()
    is String -> raw.toDoubleOrNull()
    else -> null
  }
}

fun JSONObject.optLongNum(key: String, default: Long = 0L): Long {
  if (!has(key) || isNull(key)) return default
  val raw = opt(key)
  return when (raw) {
    is Number -> raw.toLong()
    is String -> raw.toDoubleOrNull()?.toLong() ?: default
    else -> default
  }
}

fun JSONObject.optLongNullable(key: String): Long? {
  if (!has(key) || isNull(key)) return null
  val raw = opt(key)
  return when (raw) {
    is Number -> raw.toLong()
    is String -> raw.toDoubleOrNull()?.toLong()
    else -> null
  }
}

fun JSONArray.toStringList(): List<String> = buildList {
  for (i in 0 until length()) {
    val s = optString(i, "")
    if (s.isNotBlank() && s != "null") add(s)
  }
}
