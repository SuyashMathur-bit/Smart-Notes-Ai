package com.smartnotes.ai.domain

import java.time.LocalDate
import java.time.Month
import java.util.Locale

data class ExtractedDeadline(
    val label: String,
    val dueDateIso: String
)

object DeadlineExtractor {
    private val dayMonthRegex = Regex(
        """(?i)(?:on|by|before|due)\s+(\d{1,2})\s+(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)(?:\s+(\d{4}))?"""
    )

    fun extract(content: String, referenceYear: Int = LocalDate.now().year): List<ExtractedDeadline> {
        val results = mutableListOf<ExtractedDeadline>()
        val seen = mutableSetOf<String>()
        content.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val match = dayMonthRegex.find(trimmed) ?: return@forEach
            val day = match.groupValues[1].toIntOrNull() ?: return@forEach
            val month = parseMonth(match.groupValues[2]) ?: return@forEach
            val year = match.groupValues[3].toIntOrNull() ?: referenceYear
            val date = runCatching { LocalDate.of(year, month, day) }.getOrNull() ?: return@forEach
            val iso = date.toString()
            val key = "$trimmed|$iso"
            if (seen.add(key)) {
                results.add(ExtractedDeadline(label = trimmed.take(90), dueDateIso = iso))
            }
        }
        return results
    }

    private fun parseMonth(token: String): Month? {
        return when (token.lowercase(Locale.ROOT).take(3)) {
            "jan" -> Month.JANUARY
            "feb" -> Month.FEBRUARY
            "mar" -> Month.MARCH
            "apr" -> Month.APRIL
            "may" -> Month.MAY
            "jun" -> Month.JUNE
            "jul" -> Month.JULY
            "aug" -> Month.AUGUST
            "sep" -> Month.SEPTEMBER
            "oct" -> Month.OCTOBER
            "nov" -> Month.NOVEMBER
            "dec" -> Month.DECEMBER
            else -> null
        }
    }
}
