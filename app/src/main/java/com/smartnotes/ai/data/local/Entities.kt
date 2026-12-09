package com.smartnotes.ai.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notebooks")
data class NotebookEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String,
    val folderId: String,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val parentId: String? = null
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val notebookId: String,
    val folderId: String,
    val tagsCsv: String = "",
    val pinned: Boolean = false,
    val favorite: Boolean = false,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dueDateIso: String,
    val noteId: String? = null,
    val recurrence: String = "none", // none, daily, weekly, monthly
    val completed: Boolean = false
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val amount: Double,
    val bankAccount: String,
    val paymentApp: String,
    val merchant: String,
    val paidDateIso: String,
    val billingMonth: String, // YYYY-MM (allows moving early-month utility bills to prior month)
    val ledger: String, // "Personal Expense" or "Flat Expense"
    val category: String,
    val pendingCategorySelection: Boolean = false,
    val detectedAtEpochMs: Long,
    val transactionRef: String? = null,
    val note: String = ""
)

@Entity(tableName = "bank_routing_rules")
data class BankRoutingRuleEntity(
    @PrimaryKey val id: String,
    val bankKeyword: String,
    val displayBankName: String,
    val targetLedger: String,
    val requiresCategoryPrompt: Boolean,
    val defaultCategory: String
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val docType: String,
    val folderName: String,
    val summary: String,
    val extractedText: String,
    val amount: Double? = null,
    val warrantyExpiryIso: String? = null,
    val addedAtEpochMs: Long
)

@Entity(tableName = "smart_folder_rules")
data class SmartFolderRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val keywordsCsv: String,
    val targetFolderId: String,
    val autoApply: Boolean = false
)
