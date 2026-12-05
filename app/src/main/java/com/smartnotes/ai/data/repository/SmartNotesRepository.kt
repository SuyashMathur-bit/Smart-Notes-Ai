package com.smartnotes.ai.data.repository

import android.content.Context
import com.smartnotes.ai.data.local.AppSettings
import com.smartnotes.ai.data.local.AppSettingsStore
import com.smartnotes.ai.data.local.BankRoutingRuleEntity
import com.smartnotes.ai.data.local.DocumentEntity
import com.smartnotes.ai.data.local.FolderEntity
import com.smartnotes.ai.data.local.NoteEntity
import com.smartnotes.ai.data.local.NotebookEntity
import com.smartnotes.ai.data.local.ReminderEntity
import com.smartnotes.ai.data.local.SmartFolderRuleEntity
import com.smartnotes.ai.data.local.SmartNotesDatabase
import com.smartnotes.ai.data.local.TransactionEntity
import com.smartnotes.ai.data.local.WidgetPrefs
import com.smartnotes.ai.data.local.WidgetPrefsStore
import com.smartnotes.ai.data.remote.BixbyAskResult
import com.smartnotes.ai.data.remote.BixbyBackendClient
import com.smartnotes.ai.widget.WidgetRefreshCoordinator
import kotlinx.coroutines.flow.Flow

class SmartNotesRepository(private val appContext: Context) {
    private val db = SmartNotesDatabase.getInstance(appContext)
    private val dao = db.dao()
    private val widgetPrefsStore = WidgetPrefsStore(appContext)
    private val appSettingsStore = AppSettingsStore(appContext)
    private val bixbyClient = BixbyBackendClient()

    val notebooks: Flow<List<NotebookEntity>> = dao.observeNotebooks()
    val folders: Flow<List<FolderEntity>> = dao.observeFolders()
    val notes: Flow<List<NoteEntity>> = dao.observeNotes()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()
    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val bankRules: Flow<List<BankRoutingRuleEntity>> = dao.observeBankRules()
    val documents: Flow<List<DocumentEntity>> = dao.observeDocuments()
    val smartFolderRules: Flow<List<SmartFolderRuleEntity>> = dao.observeSmartFolderRules()
    val widgetPrefs: Flow<WidgetPrefs> = widgetPrefsStore.prefsFlow
    val appSettings: Flow<AppSettings> = appSettingsStore.settingsFlow

    suspend fun upsertNotebook(notebook: NotebookEntity) {
        dao.upsertNotebook(notebook)
    }

    suspend fun deleteNotebook(notebookId: String) {
        dao.deleteNotebookById(notebookId)
        WidgetRefreshCoordinator.notifyNotesChanged(appContext)
    }

    suspend fun upsertFolder(folder: FolderEntity) {
        dao.upsertFolder(folder)
    }

    suspend fun saveNote(note: NoteEntity) {
        dao.upsertNote(note)
        WidgetRefreshCoordinator.notifyNotesChanged(appContext)
    }

    suspend fun deleteNote(noteId: String) {
        dao.deleteNoteById(noteId)
        WidgetRefreshCoordinator.notifyNotesChanged(appContext)
    }

    suspend fun upsertReminder(reminder: ReminderEntity) {
        dao.upsertReminder(reminder)
    }

    suspend fun deleteReminder(reminderId: String) {
        dao.deleteReminderById(reminderId)
    }

    suspend fun upsertTransaction(txn: TransactionEntity) {
        dao.upsertTransaction(txn)
    }

    suspend fun updateTransaction(txn: TransactionEntity) {
        dao.updateTransaction(txn)
    }

    suspend fun deleteTransaction(txnId: String) {
        dao.deleteTransactionById(txnId)
    }

    suspend fun getBankRulesSnapshot(): List<BankRoutingRuleEntity> = dao.getBankRulesSnapshot()

    suspend fun upsertBankRule(rule: BankRoutingRuleEntity) {
        dao.upsertBankRule(rule)
    }

    suspend fun deleteBankRule(ruleId: String) {
        dao.deleteBankRuleById(ruleId)
    }

    suspend fun upsertDocument(document: DocumentEntity) {
        dao.upsertDocument(document)
    }

    suspend fun deleteDocument(docId: String) {
        dao.deleteDocumentById(docId)
    }

    suspend fun upsertSmartFolderRule(rule: SmartFolderRuleEntity) {
        dao.upsertSmartFolderRule(rule)
    }

    suspend fun deleteSmartFolderRule(ruleId: String) {
        dao.deleteSmartFolderRuleById(ruleId)
    }

    suspend fun saveWidgetPrefs(prefs: WidgetPrefs) {
        widgetPrefsStore.saveConfig(prefs)
        WidgetRefreshCoordinator.notifyNotesChanged(appContext)
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        appSettingsStore.update(transform)
    }

    suspend fun askBixby(baseUrl: String, question: String, notes: List<NoteEntity>): BixbyAskResult {
        return bixbyClient.askNotes(baseUrl, question, notes)
    }

    suspend fun runBixbyNoteAction(baseUrl: String, action: String, title: String, content: String): String {
        return bixbyClient.runNoteAction(baseUrl, action, title, content)
    }

    suspend fun restoreSampleData() {
        SmartNotesDatabase.seedSampleData(dao)
        WidgetRefreshCoordinator.notifyNotesChanged(appContext)
    }

    suspend fun clearAllUserData() {
        dao.clearNotes()
        dao.clearReminders()
        dao.clearTransactions()
        dao.clearDocuments()
        WidgetRefreshCoordinator.notifyNotesChanged(appContext)
    }
}
