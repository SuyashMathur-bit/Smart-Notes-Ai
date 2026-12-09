package com.smartnotes.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        NotebookEntity::class,
        FolderEntity::class,
        NoteEntity::class,
        ReminderEntity::class,
        TransactionEntity::class,
        BankRoutingRuleEntity::class,
        DocumentEntity::class,
        SmartFolderRuleEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SmartNotesDatabase : RoomDatabase() {
    abstract fun dao(): SmartNotesDao

    companion object {
        @Volatile
        private var INSTANCE: SmartNotesDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE bank_routing_rules SET requiresCategoryPrompt = 1 WHERE targetLedger IN ('Personal Expense', 'Flat Expense')"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN note TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun getInstance(context: Context): SmartNotesDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SmartNotesDatabase::class.java,
                    "smart_notes_ai.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(SeedDatabaseCallback(context.applicationContext))
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun seedSampleData(dao: SmartNotesDao) {
            val now = System.currentTimeMillis()

            // Folders & Subfolders
            dao.upsertFolder(FolderEntity("folder-academics", "Academics", null))
            dao.upsertFolder(FolderEntity("folder-cv", "Computer Vision", "folder-academics"))
            dao.upsertFolder(FolderEntity("folder-ds", "Distributed Systems", "folder-academics"))
            dao.upsertFolder(FolderEntity("folder-finance", "Finance", null))
            dao.upsertFolder(FolderEntity("folder-flat", "Flat Ledger", "folder-finance"))
            dao.upsertFolder(FolderEntity("folder-work", "Projects & Work", null))
            dao.upsertFolder(FolderEntity("folder-personal", "Personal", null))

            // Notebooks
            dao.upsertNotebook(NotebookEntity("nb-cv", "Computer Vision", "#1A73E8", "folder-cv", now))
            dao.upsertNotebook(NotebookEntity("nb-ds", "Distributed Systems", "#7C3AED", "folder-ds", now - 1000))
            dao.upsertNotebook(NotebookEntity("nb-finance", "Expense & Flat Notes", "#16A34A", "folder-finance", now - 2000))
            dao.upsertNotebook(NotebookEntity("nb-work", "Product & Engineering", "#EA580C", "folder-work", now - 3000))
            dao.upsertNotebook(NotebookEntity("nb-daily", "Daily Notes", "#5C6270", "folder-personal", now - 4000))

            // Notes
            dao.upsertNote(
                NoteEntity(
                    id = "note-cnn",
                    title = "Topic 1: Convolutional Neural Networks (CNN) Fundamentals",
                    content = "Convolutional Neural Networks preserve spatial locality using learnable kernels.\n\n1. Convolution Layer: K filters of size F x F with stride S and padding P.\n2. ReLU Activation: Introduces non-linearity.\n3. Pooling Layers: Downsample spatial dimensions.\n\nIncomplete: Finish backprop derivation before quiz on 19 December.",
                    notebookId = "nb-cv",
                    folderId = "folder-cv",
                    tagsCsv = "cnn,deep-learning,vision",
                    pinned = true,
                    favorite = true,
                    updatedAtEpochMs = now
                )
            )
            dao.upsertNote(
                NoteEntity(
                    id = "note-yolo",
                    title = "Topic 3: Object Detection (YOLO & Faster R-CNN)",
                    content = "Two-stage detectors (Faster R-CNN) use an RPN before classifying boxes. Single-stage detectors (YOLO) predict boxes directly on a spatial grid.\n\nProject Milestone: Submit the computer vision project on 15 December.",
                    notebookId = "nb-cv",
                    folderId = "folder-cv",
                    tagsCsv = "yolo,object-detection,vision",
                    pinned = true,
                    favorite = false,
                    updatedAtEpochMs = now - 3600_000L
                )
            )
            dao.upsertNote(
                NoteEntity(
                    id = "note-flat-utils",
                    title = "December Shared Flat Utility Checklist",
                    content = "All shared flat expenses are paid using Kotak Mahindra Bank (even over Google Pay / PhonePe) so they auto-route to Flat Expense.\n\nPay monthly flat electricity bill on 10 December.\nRenew fiber broadband plan on 20 December.",
                    notebookId = "nb-finance",
                    folderId = "folder-flat",
                    tagsCsv = "flat,electricity,rent,kotak",
                    pinned = false,
                    favorite = false,
                    updatedAtEpochMs = now - 7200_000L
                )
            )

            // Reminders
            dao.upsertReminder(ReminderEntity("rem-1", "Pay monthly flat electricity bill", "2026-12-10", "note-flat-utils", "monthly", false))
            dao.upsertReminder(ReminderEntity("rem-2", "Submit Computer Vision project", "2026-12-15", "note-yolo", "none", false))
            dao.upsertReminder(ReminderEntity("rem-3", "Review CNN backprop derivation", "2026-12-19", "note-cnn", "none", false))

            // Bank Routing Rules (Bank priority over UPI app)
            dao.upsertBankRule(
                BankRoutingRuleEntity(
                    id = "rule-icici",
                    bankKeyword = "icici",
                    displayBankName = "ICICI Bank",
                    targetLedger = "Personal Expense",
                    requiresCategoryPrompt = true,
                    defaultCategory = "Shopping"
                )
            )
            dao.upsertBankRule(
                BankRoutingRuleEntity(
                    id = "rule-kotak",
                    bankKeyword = "kotak",
                    displayBankName = "Kotak Mahindra Bank",
                    targetLedger = "Flat Expense",
                    requiresCategoryPrompt = true,
                    defaultCategory = "Miscellaneous"
                )
            )

            // Multi-month Finance Transactions (Dec + Nov) demonstrating editable billingMonth
            dao.upsertTransaction(
                TransactionEntity(
                    id = "txn-dec-1",
                    amount = 1450.0,
                    bankAccount = "Kotak Mahindra Bank",
                    paymentApp = "Google Pay",
                    merchant = "Blinkit Fresh Mart",
                    paidDateIso = "2026-12-05",
                    billingMonth = "2026-12",
                    ledger = "Flat Expense",
                    category = "Pending",
                    pendingCategorySelection = true,
                    detectedAtEpochMs = now - 1800_000L
                )
            )
            dao.upsertTransaction(
                TransactionEntity(
                    id = "txn-dec-2",
                    amount = 18500.0,
                    bankAccount = "Kotak Mahindra Bank",
                    paymentApp = "Google Pay",
                    merchant = "Greenview Apartment Rent",
                    paidDateIso = "2026-12-02",
                    billingMonth = "2026-12",
                    ledger = "Flat Expense",
                    category = "Rent",
                    pendingCategorySelection = false,
                    detectedAtEpochMs = now - 86400_000L * 3
                )
            )
            dao.upsertTransaction(
                TransactionEntity(
                    id = "txn-dec-3",
                    amount = 2180.0,
                    bankAccount = "Kotak Mahindra Bank",
                    paymentApp = "PhonePe",
                    merchant = "BESCOM Electricity",
                    paidDateIso = "2026-12-04",
                    billingMonth = "2026-12",
                    ledger = "Flat Expense",
                    category = "Electricity",
                    pendingCategorySelection = false,
                    detectedAtEpochMs = now - 86400_000L
                )
            )
            dao.upsertTransaction(
                TransactionEntity(
                    id = "txn-dec-4",
                    amount = 1299.0,
                    bankAccount = "ICICI Bank",
                    paymentApp = "Google Pay",
                    merchant = "O'Reilly Tech Books",
                    paidDateIso = "2026-12-05",
                    billingMonth = "2026-12",
                    ledger = "Personal Expense",
                    category = "Tech & Books",
                    pendingCategorySelection = false,
                    detectedAtEpochMs = now - 7200_000L
                )
            )
            dao.upsertTransaction(
                TransactionEntity(
                    id = "txn-nov-1",
                    amount = 18500.0,
                    bankAccount = "Kotak Mahindra Bank",
                    paymentApp = "Google Pay",
                    merchant = "Greenview Apartment Rent (Nov)",
                    paidDateIso = "2026-11-05",
                    billingMonth = "2026-11",
                    ledger = "Flat Expense",
                    category = "Rent",
                    pendingCategorySelection = false,
                    detectedAtEpochMs = now - 86400_000L * 30
                )
            )
            dao.upsertTransaction(
                TransactionEntity(
                    id = "txn-nov-2",
                    amount = 1940.0,
                    bankAccount = "Kotak Mahindra Bank",
                    paymentApp = "PhonePe",
                    merchant = "BESCOM Electricity (Oct-Nov Cycle)",
                    paidDateIso = "2026-11-03",
                    billingMonth = "2026-11",
                    ledger = "Flat Expense",
                    category = "Electricity",
                    pendingCategorySelection = false,
                    detectedAtEpochMs = now - 86400_000L * 32
                )
            )
            dao.upsertTransaction(
                TransactionEntity(
                    id = "txn-nov-3",
                    amount = 2400.0,
                    bankAccount = "ICICI Bank",
                    paymentApp = "UPI Direct",
                    merchant = "Monthly Commute & Metro Pass",
                    paidDateIso = "2026-11-12",
                    billingMonth = "2026-11",
                    ledger = "Personal Expense",
                    category = "Transport",
                    pendingCategorySelection = false,
                    detectedAtEpochMs = now - 86400_000L * 23
                )
            )

            // Sample Document & Smart Folder Rules
            dao.upsertDocument(
                DocumentEntity(
                    id = "doc-1",
                    fileName = "Samsung_Galaxy_A35_Warranty.pdf",
                    docType = "Warranty",
                    folderName = "Finance",
                    summary = "1-year manufacturer warranty for Galaxy A35 5G.",
                    extractedText = "Model SM-A356E. Valid until 2027-06-15.",
                    amount = 30999.0,
                    warrantyExpiryIso = "2027-06-15",
                    addedAtEpochMs = now - 86400_000L * 5
                )
            )
            dao.upsertSmartFolderRule(
                SmartFolderRuleEntity(
                    id = "sf-cv",
                    name = "Computer Vision Notes",
                    keywordsCsv = "cnn,yolo,resnet,vision,convolution",
                    targetFolderId = "folder-cv",
                    autoApply = false
                )
            )
            dao.upsertSmartFolderRule(
                SmartFolderRuleEntity(
                    id = "sf-flat",
                    name = "Flat Bills & Rent",
                    keywordsCsv = "kotak,rent,electricity,broadband,flat",
                    targetFolderId = "folder-flat",
                    autoApply = false
                )
            )
        }
    }

    private class SeedDatabaseCallback(private val appContext: Context) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                seedSampleData(getInstance(appContext).dao())
            }
        }
    }
}
