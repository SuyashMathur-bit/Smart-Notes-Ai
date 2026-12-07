package com.smartnotes.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartNotesDao {
    // Notebooks (Add & Remove)
    @Query("SELECT * FROM notebooks ORDER BY updatedAtEpochMs DESC")
    fun observeNotebooks(): Flow<List<NotebookEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotebook(notebook: NotebookEntity)

    @Query("DELETE FROM notebooks WHERE id = :notebookId")
    suspend fun deleteNotebookById(notebookId: String)

    // Folders & Subfolders
    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: String)

    // Notes
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAtEpochMs DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAtEpochMs DESC LIMIT :limit")
    suspend fun getRecentNotesSnapshot(limit: Int): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE notebookId = :notebookId ORDER BY pinned DESC, updatedAtEpochMs DESC LIMIT :limit")
    suspend fun getNotesByNotebookSnapshot(notebookId: String, limit: Int): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE folderId = :folderId ORDER BY pinned DESC, updatedAtEpochMs DESC LIMIT :limit")
    suspend fun getNotesByFolderSnapshot(folderId: String, limit: Int): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getNoteById(noteId: String): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: String)

    // Reminders
    @Query("SELECT * FROM reminders ORDER BY completed ASC, dueDateIso ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :reminderId")
    suspend fun deleteReminderById(reminderId: String)

    // Smart Finance Transactions
    @Query("SELECT * FROM transactions ORDER BY billingMonth DESC, paidDateIso DESC, detectedAtEpochMs DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :txnId LIMIT 1")
    suspend fun getTransactionById(txnId: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE pendingCategorySelection = 1")
    suspend fun getPendingTransactionsSnapshot(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("SELECT COUNT(*) FROM transactions WHERE transactionRef = :ref")
    suspend fun countTransactionsByRef(ref: String): Int

    @Query("SELECT * FROM transactions WHERE detectedAtEpochMs >= :sinceEpochMs ORDER BY detectedAtEpochMs DESC")
    suspend fun getRecentTransactionsSince(sinceEpochMs: Long): List<TransactionEntity>

    @Query("DELETE FROM transactions WHERE id = :txnId")
    suspend fun deleteTransactionById(txnId: String)

    // Bank Routing Rules
    @Query("SELECT * FROM bank_routing_rules")
    fun observeBankRules(): Flow<List<BankRoutingRuleEntity>>

    @Query("SELECT * FROM bank_routing_rules")
    suspend fun getBankRulesSnapshot(): List<BankRoutingRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBankRule(rule: BankRoutingRuleEntity)

    @Query("DELETE FROM bank_routing_rules WHERE id = :ruleId")
    suspend fun deleteBankRuleById(ruleId: String)

    // Documents
    @Query("SELECT * FROM documents ORDER BY addedAtEpochMs DESC")
    fun observeDocuments(): Flow<List<DocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocument(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :docId")
    suspend fun deleteDocumentById(docId: String)

    // Smart Folder Rules
    @Query("SELECT * FROM smart_folder_rules ORDER BY name ASC")
    fun observeSmartFolderRules(): Flow<List<SmartFolderRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSmartFolderRule(rule: SmartFolderRuleEntity)

    @Query("DELETE FROM smart_folder_rules WHERE id = :ruleId")
    suspend fun deleteSmartFolderRuleById(ruleId: String)

    // Data Wipe
    @Query("DELETE FROM notes")
    suspend fun clearNotes()

    @Query("DELETE FROM reminders")
    suspend fun clearReminders()

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    @Query("DELETE FROM documents")
    suspend fun clearDocuments()
}
