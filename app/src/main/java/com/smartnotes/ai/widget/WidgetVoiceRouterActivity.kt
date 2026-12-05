package com.smartnotes.ai.widget

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import com.smartnotes.ai.data.local.NoteEntity
import com.smartnotes.ai.data.local.ReminderEntity
import com.smartnotes.ai.data.local.SmartNotesDatabase
import com.smartnotes.ai.data.local.TransactionEntity
import com.smartnotes.ai.domain.FinanceRoutingEngine
import com.smartnotes.ai.domain.VoiceCommandParser
import com.smartnotes.ai.domain.WidgetVoiceIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

class WidgetVoiceRouterActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Create note, add expense, set reminder, or search notes")
        }
        runCatching { startActivityForResult(speechIntent, REQ_VOICE) }
            .onFailure {
                Toast.makeText(this, "Speech recognizer not available on device", Toast.LENGTH_SHORT).show()
                finish()
            }
    }

    @Deprecated("Lightweight trampoline activity result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_VOICE || resultCode != RESULT_OK) {
            finish()
            return
        }
        val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (spoken.isNullOrBlank()) {
            finish()
            return
        }

        val parsed = VoiceCommandParser.parse(spoken)
        val appContext = applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            val dao = SmartNotesDatabase.getInstance(appContext).dao()
            var message = "Done"
            var deepLinkUri: String? = null

            when (parsed) {
                is WidgetVoiceIntent.CreateNote -> {
                    val noteId = "note-${UUID.randomUUID()}"
                    dao.upsertNote(
                        NoteEntity(
                            id = noteId,
                            title = parsed.title,
                            content = parsed.content,
                            notebookId = "nb-daily",
                            folderId = "folder-personal",
                            updatedAtEpochMs = System.currentTimeMillis()
                        )
                    )
                    WidgetRefreshCoordinator.notifyNotesChanged(appContext)
                    message = "Created note: ${parsed.title}"
                    deepLinkUri = "smartnotes://note/$noteId"
                }

                is WidgetVoiceIntent.AddExpense -> {
                    val rules = dao.getBankRulesSnapshot()
                    val routing = FinanceRoutingEngine.resolveBankRouting(parsed.rawText, rules)
                    val today = LocalDate.now().toString()
                    dao.upsertTransaction(
                        TransactionEntity(
                            id = "txn-${UUID.randomUUID()}",
                            amount = parsed.amount,
                            bankAccount = routing.matchedBankName,
                            paymentApp = "UPI Direct",
                            merchant = parsed.merchant,
                            paidDateIso = today,
                            billingMonth = today.take(7),
                            ledger = routing.ledger,
                            category = routing.defaultCategory,
                            pendingCategorySelection = routing.requiresCategoryPrompt,
                            detectedAtEpochMs = System.currentTimeMillis()
                        )
                    )
                    message = "Logged ₹${parsed.amount.toInt()} to ${routing.ledger}"
                }

                is WidgetVoiceIntent.CreateReminder -> {
                    dao.upsertReminder(
                        ReminderEntity(
                            id = "rem-${UUID.randomUUID()}",
                            title = parsed.title,
                            dueDateIso = parsed.dueDateIso
                        )
                    )
                    message = "Reminder set: ${parsed.title}"
                }

                is WidgetVoiceIntent.SearchNotes -> {
                    message = "Searching notes for: ${parsed.query}"
                    deepLinkUri = "smartnotes://search?q=${Uri.encode(parsed.query)}"
                }
            }

            withContext(Dispatchers.Main) {
                Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
                if (deepLinkUri != null) {
                    startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(deepLinkUri)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
                finish()
            }
        }
    }

    companion object {
        private const val REQ_VOICE = 4102
    }
}
