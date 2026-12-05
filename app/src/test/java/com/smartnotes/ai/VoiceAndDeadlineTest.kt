package com.smartnotes.ai

import com.smartnotes.ai.domain.DeadlineExtractor
import com.smartnotes.ai.domain.VoiceCommandParser
import com.smartnotes.ai.domain.WidgetVoiceIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VoiceAndDeadlineTest {

    @Test
    fun extractsNaturalLanguageDeadlineFromNote() {
        val deadlines = DeadlineExtractor.extract(
            content = "Submit the computer vision project on 15 December.",
            referenceYear = 2026
        )
        assertEquals(1, deadlines.size)
        assertEquals("2026-12-15", deadlines.first().dueDateIso)
    }

    @Test
    fun parsesVoiceCommandsForExpenseReminderAndSearch() {
        val today = LocalDate.of(2026, 12, 5)
        val expense = VoiceCommandParser.parse("Add expense 500 from Kotak for food", today)
        assertTrue(expense is WidgetVoiceIntent.AddExpense)
        assertEquals(500.0, (expense as WidgetVoiceIntent.AddExpense).amount, 0.01)

        val search = VoiceCommandParser.parse("Search notes about CNN", today)
        assertTrue(search is WidgetVoiceIntent.SearchNotes)
        assertEquals("CNN", (search as WidgetVoiceIntent.SearchNotes).query)
    }
}
