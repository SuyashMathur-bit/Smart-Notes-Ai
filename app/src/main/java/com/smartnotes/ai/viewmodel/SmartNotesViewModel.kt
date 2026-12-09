package com.smartnotes.ai.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartnotes.ai.data.local.AppSettings
import com.smartnotes.ai.data.local.BankRoutingRuleEntity
import com.smartnotes.ai.data.local.DocumentEntity
import com.smartnotes.ai.data.local.FolderEntity
import com.smartnotes.ai.data.local.NoteEntity
import com.smartnotes.ai.data.local.NotebookEntity
import com.smartnotes.ai.data.local.ReminderEntity
import com.smartnotes.ai.data.local.SmartFolderRuleEntity
import com.smartnotes.ai.data.local.TransactionEntity
import com.smartnotes.ai.data.local.WidgetPrefs
import com.smartnotes.ai.data.repository.SmartNotesRepository
import com.smartnotes.ai.domain.FinanceRoutingEngine
import com.smartnotes.ai.domain.VoiceCommandParser
import com.smartnotes.ai.domain.WidgetVoiceIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class BixbyChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String
)

class SmartNotesViewModel(
    application: Application,
    private val repository: SmartNotesRepository = SmartNotesRepository(application)
) : AndroidViewModel(application) {

    val notebooks = repository.notebooks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val folders = repository.folders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notes = repository.notes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val reminders = repository.reminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val transactions = repository.transactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val bankRules = repository.bankRules.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val documents = repository.documents.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val smartFolderRules = repository.smartFolderRules.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val widgetPrefs = repository.widgetPrefs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WidgetPrefs())
    val appSettings = repository.appSettings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _bixbyMessages = MutableStateFlow(
        listOf(
            BixbyChatMessage(
                id = "welcome",
                fromUser = false,
                text = "Hi, I am Bixby Intelligence. Ask questions across your saved notebooks, summarize notes, or tap Voice to dictate notes, reminders, and expenses."
            )
        )
    )
    val bixbyMessages: StateFlow<List<BixbyChatMessage>> = _bixbyMessages.asStateFlow()

    private val _bixbyBusy = MutableStateFlow(false)
    val bixbyBusy: StateFlow<Boolean> = _bixbyBusy.asStateFlow()

    // Notebooks (Add & Remove)
    fun addNotebook(name: String, colorHex: String = "#1A73E8", folderId: String = "folder-personal") {
        viewModelScope.launch {
            repository.upsertNotebook(
                NotebookEntity(
                    id = "nb-${UUID.randomUUID()}",
                    name = name.trim(),
                    colorHex = colorHex,
                    folderId = folderId,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun removeNotebook(notebookId: String) {
        viewModelScope.launch {
            repository.deleteNotebook(notebookId)
        }
    }

    fun addFolder(name: String, parentId: String? = null) {
        viewModelScope.launch {
            repository.upsertFolder(
                FolderEntity(
                    id = "folder-${UUID.randomUUID()}",
                    name = name.trim(),
                    parentId = parentId
                )
            )
        }
    }

    // Notes
    fun saveNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.saveNote(note.copy(updatedAtEpochMs = System.currentTimeMillis()))
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
        }
    }

    fun moveNoteToFolder(note: NoteEntity, targetFolderId: String) {
        viewModelScope.launch {
            repository.saveNote(note.copy(folderId = targetFolderId, updatedAtEpochMs = System.currentTimeMillis()))
        }
    }

    // Reminders
    fun addReminder(title: String, dueDateIso: String, noteId: String? = null, recurrence: String = "none") {
        viewModelScope.launch {
            repository.upsertReminder(
                ReminderEntity(
                    id = "rem-${UUID.randomUUID()}",
                    title = title.trim(),
                    dueDateIso = dueDateIso,
                    noteId = noteId,
                    recurrence = recurrence,
                    completed = false
                )
            )
        }
    }

    fun toggleReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.upsertReminder(reminder.copy(completed = !reminder.completed))
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            repository.deleteReminder(reminderId)
        }
    }

    // Smart Finance + Month-Wise Expenditure
    fun addExpenseToMonth(
        merchant: String,
        amount: Double,
        ledger: String,
        category: String,
        billingMonth: String,
        paidDateIso: String = LocalDate.now().toString(),
        note: String = ""
    ) {
        viewModelScope.launch {
            val rules = repository.getBankRulesSnapshot()
            val bankName = rules.firstOrNull { it.targetLedger == ledger }?.displayBankName
                ?: if (ledger == "Flat Expense") "Kotak Mahindra Bank" else "ICICI Bank"
            repository.upsertTransaction(
                TransactionEntity(
                    id = "txn-${UUID.randomUUID()}",
                    amount = amount,
                    bankAccount = bankName,
                    paymentApp = "UPI Direct",
                    merchant = merchant.trim(),
                    paidDateIso = paidDateIso,
                    billingMonth = billingMonth,
                    ledger = ledger,
                    category = category,
                    pendingCategorySelection = false,
                    detectedAtEpochMs = System.currentTimeMillis(),
                    note = note.trim()
                )
            )
        }
    }

    fun updateTransaction(txn: TransactionEntity) {
        viewModelScope.launch {
            repository.updateTransaction(txn)
        }
    }

    fun updateTransactionNote(txn: TransactionEntity, note: String) {
        viewModelScope.launch {
            repository.updateTransaction(txn.copy(note = note.trim()))
        }
    }

    fun moveTransactionToPreviousMonth(txn: TransactionEntity) {
        viewModelScope.launch {
            val prev = FinanceRoutingEngine.getPreviousMonthKey(txn.billingMonth)
            repository.updateTransaction(txn.copy(billingMonth = prev))
        }
    }

    fun categorizeTransaction(txn: TransactionEntity, category: String) {
        viewModelScope.launch {
            repository.updateTransaction(txn.copy(category = category, pendingCategorySelection = false))
        }
    }

    fun deleteTransaction(txnId: String) {
        viewModelScope.launch {
            repository.deleteTransaction(txnId)
        }
    }

    fun deleteLedgerCategory(ledger: String, category: String, monthFilter: String? = null) {
        viewModelScope.launch {
            val matching = transactions.value.filter { txn ->
                val resolvedCategory = if (txn.pendingCategorySelection) "Uncategorized" else txn.category
                txn.ledger == ledger &&
                    resolvedCategory == category &&
                    (monthFilter == null || txn.billingMonth == monthFilter)
            }
            matching.forEach { repository.deleteTransaction(it.id) }
        }
    }

    fun changeLedgerAccount(ledger: String, displayBankName: String, bankKeyword: String) {
        viewModelScope.launch {
            val existing = repository.getBankRulesSnapshot().firstOrNull { it.targetLedger == ledger }
            repository.upsertBankRule(
                BankRoutingRuleEntity(
                    id = existing?.id ?: "rule-${UUID.randomUUID()}",
                    bankKeyword = bankKeyword.trim().lowercase(),
                    displayBankName = displayBankName.trim(),
                    targetLedger = ledger,
                    requiresCategoryPrompt = true,
                    defaultCategory = if (ledger == "Flat Expense") "Miscellaneous" else "Shopping"
                )
            )
        }
    }

    // Documents & Smart Folders
    fun addDocument(fileName: String, docType: String, folderName: String, summary: String, warrantyExpiry: String? = null) {
        viewModelScope.launch {
            repository.upsertDocument(
                DocumentEntity(
                    id = "doc-${UUID.randomUUID()}",
                    fileName = fileName.trim(),
                    docType = docType,
                    folderName = folderName,
                    summary = summary,
                    extractedText = summary,
                    warrantyExpiryIso = warrantyExpiry,
                    addedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteDocument(docId: String) {
        viewModelScope.launch { repository.deleteDocument(docId) }
    }

    fun addSmartFolderRule(name: String, keywordsCsv: String, targetFolderId: String) {
        viewModelScope.launch {
            repository.upsertSmartFolderRule(
                SmartFolderRuleEntity(
                    id = "sf-${UUID.randomUUID()}",
                    name = name.trim(),
                    keywordsCsv = keywordsCsv.trim(),
                    targetFolderId = targetFolderId,
                    autoApply = false
                )
            )
        }
    }

    // Bixby Intelligence & Voice Commands
    fun askBixby(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        _bixbyMessages.value = _bixbyMessages.value + BixbyChatMessage(UUID.randomUUID().toString(), true, trimmed)
        _bixbyBusy.value = true

        viewModelScope.launch {
            val currentSettings = appSettings.value
            val responseText = if (!currentSettings.allowBixbyNoteAccess) {
                "Bixby note access is turned off in Settings & Privacy. Enable it to query your notebooks."
            } else {
                repository.askBixby(currentSettings.bixbyProxyBaseUrl, trimmed, notes.value).answer
            }
            _bixbyMessages.value = _bixbyMessages.value + BixbyChatMessage(UUID.randomUUID().toString(), false, responseText)
            _bixbyBusy.value = false
        }
    }

    fun executeVoiceCommand(spokenText: String) {
        when (val intent = VoiceCommandParser.parse(spokenText)) {
            is WidgetVoiceIntent.CreateNote -> {
                saveNote(
                    NoteEntity(
                        id = "note-${UUID.randomUUID()}",
                        title = intent.title,
                        content = intent.content,
                        notebookId = notebooks.value.firstOrNull()?.id ?: "nb-daily",
                        folderId = "folder-personal",
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
                _bixbyMessages.value = _bixbyMessages.value + BixbyChatMessage(
                    UUID.randomUUID().toString(),
                    false,
                    "Voice note created: \"${intent.title}\"."
                )
            }
            is WidgetVoiceIntent.AddExpense -> {
                val routing = FinanceRoutingEngine.resolveBankRouting(intent.rawText, bankRules.value)
                addExpenseToMonth(
                    merchant = intent.merchant,
                    amount = intent.amount,
                    ledger = routing.ledger,
                    category = routing.defaultCategory,
                    billingMonth = LocalDate.now().toString().take(7)
                )
                _bixbyMessages.value = _bixbyMessages.value + BixbyChatMessage(
                    UUID.randomUUID().toString(),
                    false,
                    "Logged ₹${intent.amount.toInt()} into ${routing.ledger}."
                )
            }
            is WidgetVoiceIntent.CreateReminder -> {
                addReminder(intent.title, intent.dueDateIso)
                _bixbyMessages.value = _bixbyMessages.value + BixbyChatMessage(
                    UUID.randomUUID().toString(),
                    false,
                    "Reminder created for ${intent.dueDateIso}: ${intent.title}."
                )
            }
            is WidgetVoiceIntent.SearchNotes -> {
                askBixby("Find notes about ${intent.query}")
            }
        }
    }

    fun runNoteAiAction(action: String, note: NoteEntity, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.runBixbyNoteAction(
                baseUrl = appSettings.value.bixbyProxyBaseUrl,
                action = action,
                title = note.title,
                content = note.content
            )
            onResult(result)
        }
    }

    // Widget & Settings
    fun saveWidgetPrefs(prefs: WidgetPrefs) {
        viewModelScope.launch { repository.saveWidgetPrefs(prefs) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { repository.updateSettings(transform) }
    }

    fun restoreSampleData() {
        viewModelScope.launch { repository.restoreSampleData() }
    }

    fun clearAllUserData() {
        viewModelScope.launch { repository.clearAllUserData() }
    }
}

class SmartNotesViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SmartNotesViewModel::class.java)) {
            return SmartNotesViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
