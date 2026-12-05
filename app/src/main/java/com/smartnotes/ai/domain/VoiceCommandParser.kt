package com.smartnotes.ai.domain

import java.time.LocalDate
import java.util.Locale

sealed class WidgetVoiceIntent {
    data class CreateNote(val title: String, val content: String) : WidgetVoiceIntent()
    data class AddExpense(val amount: Double, val merchant: String, val rawText: String) : WidgetVoiceIntent()
    data class CreateReminder(val title: String, val dueDateIso: String) : WidgetVoiceIntent()
    data class SearchNotes(val query: String) : WidgetVoiceIntent()
}

object VoiceCommandParser {
    private val expenseRegex = Regex("""(?i)(?:add|log|spent|pay|paid).*?(?:rs\.?|inr|₹)?\s*([0-9]+(?:\.[0-9]{1,2})?)""")

    fun parse(spokenText: String, today: LocalDate = LocalDate.now()): WidgetVoiceIntent {
        val trimmed = spokenText.trim()
        val lower = trimmed.lowercase(Locale.ROOT)

        if (lower.startsWith("search ") || lower.startsWith("find ")) {
            val query = trimmed.replace(Regex("(?i)^(search|find)\\s+(notes?\\s+(for|about)\\s+)?"), "").trim()
            return WidgetVoiceIntent.SearchNotes(query.ifBlank { trimmed })
        }

        if (lower.contains("remind") || lower.startsWith("set reminder") || lower.startsWith("create reminder")) {
            val title = trimmed.replace(Regex("(?i)^(set|create|add)\\s+(a\\s+)?reminder\\s*(to|for)?\\s*"), "").trim()
            val extractedDate = DeadlineExtractor.extract(trimmed, today.year).firstOrNull()?.dueDateIso
                ?: today.plusDays(1).toString()
            return WidgetVoiceIntent.CreateReminder(
                title = title.ifBlank { "Voice Reminder" },
                dueDateIso = extractedDate
            )
        }

        val expenseMatch = expenseRegex.find(trimmed)
        if ((lower.contains("expense") || lower.contains("spent") || lower.contains("kotak") || lower.contains("icici")) && expenseMatch != null) {
            val amount = expenseMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            if (amount > 0.0) {
                return WidgetVoiceIntent.AddExpense(
                    amount = amount,
                    merchant = trimmed.take(48),
                    rawText = trimmed
                )
            }
        }

        val cleanNote = trimmed.replace(Regex("(?i)^(create|new|add)\\s+(a\\s+)?note\\s*[:\\-]?\\s*"), "").trim()
        return WidgetVoiceIntent.CreateNote(
            title = cleanNote.take(42).ifBlank { "Quick Voice Note" },
            content = cleanNote.ifBlank { trimmed }
        )
    }
}
