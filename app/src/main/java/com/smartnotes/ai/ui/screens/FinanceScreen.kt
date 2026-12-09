package com.smartnotes.ai.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartnotes.ai.data.local.TransactionEntity
import com.smartnotes.ai.domain.CategoryBreakdownRow
import com.smartnotes.ai.domain.FinanceRoutingEngine
import com.smartnotes.ai.viewmodel.SmartNotesViewModel
import java.time.LocalDate

private val QUICK_FLAT_CATEGORIES = listOf("Food", "Rent", "Groceries", "Electricity", "Maintenance", "Miscellaneous")
private val QUICK_PERSONAL_CATEGORIES = listOf("Food", "Shopping", "Transport", "Tech & Books", "Bills", "Health", "Other")

/**
 * Smart Finance Manager:
 * - Zero graphs & zero raw Transaction History table.
 * - Tapping Personal Expense or Flat Expense opens its dedicated Expense Note (FinanceLedgerNoteScreen).
 * - Month-Wise Expenditure allows adding, editing, 1-click moving bills to the previous billing month, and removing expenses.
 */
@Composable
fun FinanceScreen(
    viewModel: SmartNotesViewModel,
    onOpenLedgerNote: (String) -> Unit
) {
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val bankRules by viewModel.bankRules.collectAsStateWithLifecycle()

    var selectedMonthKey by remember { mutableStateOf<String?>(null) }
    var changingAccountLedger by remember { mutableStateOf<String?>(null) }
    var accountNameInput by remember { mutableStateOf("") }

    var showAddToMonthDialog by remember { mutableStateOf(false) }
    var editingTxn by remember { mutableStateOf<TransactionEntity?>(null) }
    var formLedger by remember { mutableStateOf("Flat Expense") }
    var formMerchant by remember { mutableStateOf("") }
    var formAmount by remember { mutableStateOf("") }
    var formCategory by remember { mutableStateOf("Electricity") }
    var formBillingMonth by remember { mutableStateOf("") }
    var formNote by remember { mutableStateOf("") }

    val personalAccount = bankRules.firstOrNull { it.targetLedger == "Personal Expense" }?.displayBankName ?: "ICICI Bank"
    val flatAccount = bankRules.firstOrNull { it.targetLedger == "Flat Expense" }?.displayBankName ?: "Kotak Mahindra Bank"

    val personalTotal = transactions.filter { it.ledger == "Personal Expense" }.sumOf { it.amount }
    val flatTotal = transactions.filter { it.ledger == "Flat Expense" }.sumOf { it.amount }
    val pendingTxns = transactions.filter { it.pendingCategorySelection }
    val monthlyGroups = remember(transactions) { FinanceRoutingEngine.computeMonthlyExpenditures(transactions) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Smart Finance", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Bank-priority routing ($personalAccount & $flatAccount)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Pending Phone Notification Categorization Queue
        if (pendingTxns.isNotEmpty()) {
            items(pendingTxns, key = { it.id }) { pending ->
                val quickCategories = if (pending.ledger == "Personal Expense") {
                    QUICK_PERSONAL_CATEGORIES
                } else {
                    QUICK_FLAT_CATEGORIES
                }
                val fallbackLabel = if (pending.ledger == "Personal Expense") "Other" else "Miscellaneous"
                Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Action Required: ₹${pending.amount.toInt()} · ${pending.merchant}",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${pending.ledger} · ${pending.bankAccount} via ${pending.paymentApp} · Auto-saves as $fallbackLabel after 24h",
                            style = MaterialTheme.typography.bodySmall
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickCategories) { cat ->
                                AssistChip(
                                    onClick = { viewModel.categorizeTransaction(pending, cat) },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Personal Expense & Flat Expense Cards (Open Dedicated Note Screen)
        item {
            LedgerNoteCard(
                title = "Personal Expense",
                total = personalTotal,
                accountName = personalAccount,
                count = transactions.count { it.ledger == "Personal Expense" },
                onOpen = { onOpenLedgerNote("Personal Expense") },
                onChangeAccount = {
                    changingAccountLedger = "Personal Expense"
                    accountNameInput = personalAccount
                }
            )
        }

        item {
            LedgerNoteCard(
                title = "Flat Expense",
                total = flatTotal,
                accountName = flatAccount,
                count = transactions.count { it.ledger == "Flat Expense" },
                onOpen = { onOpenLedgerNote("Flat Expense") },
                onChangeAccount = {
                    changingAccountLedger = "Flat Expense"
                    accountNameInput = flatAccount
                }
            )
        }

        // Month-Wise Expenditure (Text Form + Add / Edit / Move Previous Month / Remove)
        item {
            Spacer(Modifier.height(4.dp))
            Text("Month-Wise Expenditure", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Tap any month to add, edit, remove, or move early-month bills to the previous billing month.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(monthlyGroups, key = { it.monthKey }) { group ->
            val expanded = selectedMonthKey == group.monthKey
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMonthKey = if (expanded) null else group.monthKey },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(group.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Personal: ₹${group.personalTotal.toInt()} · Flat: ₹${group.flatTotal.toInt()} · ${group.transactions.size} items",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "₹${group.grandTotal.toInt()}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (expanded) {
                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(onClick = {
                                formLedger = "Flat Expense"
                                formMerchant = ""
                                formAmount = ""
                                formCategory = "Electricity"
                                formBillingMonth = group.monthKey
                                formNote = ""
                                showAddToMonthDialog = true
                            }) {
                                Text("+ Add to ${group.label}")
                            }
                        }

                        group.transactions.forEach { txn ->
                            val prevMonthName = FinanceRoutingEngine.formatMonthLabel(
                                FinanceRoutingEngine.getPreviousMonthKey(txn.billingMonth)
                            ).substringBefore(" ")
                            val movedNotice = if (txn.paidDateIso.take(7) != txn.billingMonth) {
                                " (Moved to ${group.label})"
                            } else ""

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(txn.merchant, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${txn.category} · ${txn.ledger} · Paid ${txn.paidDateIso}$movedNotice",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (txn.note.isNotBlank()) {
                                            Text(
                                                "Note: ${txn.note}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Text("₹${txn.amount.toInt()}", fontWeight = FontWeight.Bold)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { viewModel.moveTransactionToPreviousMonth(txn) }) {
                                        Text("Move to $prevMonthName")
                                    }
                                    TextButton(onClick = {
                                        editingTxn = txn
                                        formMerchant = txn.merchant
                                        formAmount = txn.amount.toInt().toString()
                                        formCategory = txn.category
                                        formBillingMonth = txn.billingMonth
                                        formNote = txn.note
                                    }) { Text("Edit") }
                                    TextButton(onClick = { viewModel.deleteTransaction(txn.id) }) {
                                        Text("Remove")
                                    }
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (changingAccountLedger != null) {
        ChangeAccountDialog(
            ledger = changingAccountLedger!!,
            initialName = accountNameInput,
            onDismiss = { changingAccountLedger = null },
            onSave = { bankName ->
                val keyword = bankName.split(" ").first().lowercase()
                viewModel.changeLedgerAccount(changingAccountLedger!!, bankName, keyword)
                changingAccountLedger = null
            }
        )
    }

    if (showAddToMonthDialog && selectedMonthKey != null) {
        AlertDialog(
            onDismissRequest = { showAddToMonthDialog = false },
            title = { Text("Add to ${FinanceRoutingEngine.formatMonthLabel(selectedMonthKey!!)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Personal Expense", "Flat Expense").forEach { ledgerOption ->
                            FilterChip(
                                selected = formLedger == ledgerOption,
                                onClick = { formLedger = ledgerOption },
                                label = { Text(ledgerOption) }
                            )
                        }
                    }
                    OutlinedTextField(value = formMerchant, onValueChange = { formMerchant = it }, label = { Text("Merchant / Bill") }, singleLine = true)
                    OutlinedTextField(
                        value = formAmount,
                        onValueChange = { formAmount = it },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = formCategory, onValueChange = { formCategory = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(
                        value = formNote,
                        onValueChange = { formNote = it },
                        label = { Text("Small Note (optional)") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = formAmount.toDoubleOrNull()
                    if (amt != null && amt > 0 && formMerchant.isNotBlank()) {
                        viewModel.addExpenseToMonth(
                            merchant = formMerchant,
                            amount = amt,
                            ledger = formLedger,
                            category = formCategory.ifBlank { "Other" },
                            billingMonth = selectedMonthKey!!,
                            note = formNote
                        )
                        showAddToMonthDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddToMonthDialog = false }) { Text("Cancel") } }
        )
    }

    if (editingTxn != null) {
        AlertDialog(
            onDismissRequest = { editingTxn = null },
            title = { Text("Edit Expense & Billing Month") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = formMerchant, onValueChange = { formMerchant = it }, label = { Text("Merchant") }, singleLine = true)
                    OutlinedTextField(value = formAmount, onValueChange = { formAmount = it }, label = { Text("Amount (₹)") }, singleLine = true)
                    OutlinedTextField(value = formCategory, onValueChange = { formCategory = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = formBillingMonth, onValueChange = { formBillingMonth = it }, label = { Text("Billing Month (YYYY-MM)") }, singleLine = true)
                    OutlinedTextField(
                        value = formNote,
                        onValueChange = { formNote = it },
                        label = { Text("Small Note (optional)") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = formAmount.toDoubleOrNull()
                    val current = editingTxn!!
                    if (amt != null && amt > 0 && formMerchant.isNotBlank()) {
                        viewModel.updateTransaction(
                            current.copy(
                                merchant = formMerchant.trim(),
                                amount = amt,
                                category = formCategory.trim().ifBlank { current.category },
                                billingMonth = formBillingMonth.trim().ifBlank { current.billingMonth },
                                note = formNote.trim(),
                                pendingCategorySelection = false
                            )
                        )
                        editingTxn = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingTxn = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun FinanceLedgerNoteScreen(
    viewModel: SmartNotesViewModel,
    ledger: String,
    onBack: () -> Unit
) {
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val bankRules by viewModel.bankRules.collectAsStateWithLifecycle()
    var monthFilter by remember { mutableStateOf<String?>(null) }
    var showChangeAccount by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var categoryExpansionOverrides by remember { mutableStateOf(mapOf<String, Boolean>()) }
    var pendingDeleteCategory by remember { mutableStateOf<CategoryBreakdownRow?>(null) }
    var editingNoteTxn by remember { mutableStateOf<TransactionEntity?>(null) }
    var noteDraft by remember { mutableStateOf("") }

    var newCategory by remember { mutableStateOf("") }
    var newAmount by remember { mutableStateOf("") }
    var newMerchant by remember { mutableStateOf("") }
    var newBillingMonth by remember { mutableStateOf("") }
    var newNote by remember { mutableStateOf("") }

    val linkedBank = bankRules.firstOrNull { it.targetLedger == ledger }?.displayBankName
        ?: if (ledger == "Personal Expense") "ICICI Bank" else "Kotak Mahindra Bank"
    val months = remember(transactions) { FinanceRoutingEngine.computeMonthlyExpenditures(transactions) }
    val (total, breakdown) = FinanceRoutingEngine.computeLedgerCategoryBreakdown(transactions, ledger, monthFilter)
    val scopedTransactions = remember(transactions, ledger, monthFilter) {
        transactions.filter { txn ->
            txn.ledger == ledger && (monthFilter == null || txn.billingMonth == monthFilter)
        }
    }
    val presetCategories = remember(ledger, breakdown) {
        val base = if (ledger == "Personal Expense") QUICK_PERSONAL_CATEGORIES else QUICK_FLAT_CATEGORIES
        (base + breakdown.map { it.category }.filter { it != "Uncategorized" }).distinct()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                OutlinedButton(onClick = { showChangeAccount = true }) {
                    Text("Change Account")
                }
            }
            Text("Expense & Flat Notes · Auto-Synced Note", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(ledger, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Linked Account: $linkedBank", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${if (monthFilter == null) "All Months" else FinanceRoutingEngine.formatMonthLabel(monthFilter!!)}: ₹${total.toInt()}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = monthFilter == null,
                        onClick = { monthFilter = null },
                        label = { Text("All Months") }
                    )
                }
                items(months, key = { it.monthKey }) { m ->
                    FilterChip(
                        selected = monthFilter == m.monthKey,
                        onClick = { monthFilter = m.monthKey },
                        label = { Text(m.label) }
                    )
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Category-Wise Spending", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        FilledTonalButton(onClick = {
                            newCategory = presetCategories.firstOrNull() ?: "Other"
                            newAmount = ""
                            newMerchant = ""
                            newBillingMonth = monthFilter ?: LocalDate.now().toString().take(7)
                            newNote = ""
                            showAddCategoryDialog = true
                        }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add category spending")
                            Text(" Add")
                        }
                    }
                    if (breakdown.isEmpty()) {
                        Text("No expenses logged for this period. Tap + Add to add category-wise spending.")
                    } else {
                        breakdown.forEachIndexed { idx, row ->
                            val categoryTxns = scopedTransactions.filter {
                                val resolved = if (it.pendingCategorySelection) "Uncategorized" else it.category
                                resolved == row.category
                            }
                            val hasWrittenNotes = categoryTxns.any { it.note.isNotBlank() }
                            val isExpanded = categoryExpansionOverrides[row.category] ?: hasWrittenNotes
                            val toggleCategory = {
                                categoryExpansionOverrides = categoryExpansionOverrides + (row.category to !isExpanded)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { toggleCategory() },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${idx + 1}. ${row.category}", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${row.count} expense(s) · ${String.format("%.1f", row.sharePercent)}% of $ledger",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("₹${row.total.toInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        IconButton(onClick = { toggleCategory() }) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                contentDescription = if (isExpanded) "Collapse" else "Expand"
                                            )
                                        }
                                        IconButton(onClick = { pendingDeleteCategory = row }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "Delete ${row.category}",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }

                                if (isExpanded) {
                                    categoryTxns.forEach { txn ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    editingNoteTxn = txn
                                                    noteDraft = txn.note
                                                }
                                                .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(txn.merchant, style = MaterialTheme.typography.bodyMedium)
                                                Text(
                                                    "${txn.paidDateIso} · ${FinanceRoutingEngine.formatMonthLabel(txn.billingMonth)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (txn.note.isNotBlank()) {
                                                    Text(
                                                        "Note: ${txn.note}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                } else {
                                                    Text(
                                                        "Tap to add small note",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontStyle = FontStyle.Italic,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("₹${txn.amount.toInt()}", fontWeight = FontWeight.Medium)
                                                IconButton(onClick = {
                                                    editingNoteTxn = txn
                                                    noteDraft = txn.note
                                                }) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.EditNote,
                                                        contentDescription = "Add or edit note for ${txn.merchant}",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                IconButton(onClick = { viewModel.deleteTransaction(txn.id) }) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Delete,
                                                        contentDescription = "Delete ${txn.merchant}",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (idx < breakdown.lastIndex) HorizontalDivider()
                        }
                    }
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Add $ledger Spending") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(presetCategories) { preset ->
                            FilterChip(
                                selected = newCategory.equals(preset, ignoreCase = true),
                                onClick = { newCategory = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newCategory,
                        onValueChange = { newCategory = it },
                        label = { Text("Category") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newAmount,
                        onValueChange = { newAmount = it },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newMerchant,
                        onValueChange = { newMerchant = it },
                        label = { Text("Merchant / Description (optional)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newBillingMonth,
                        onValueChange = { newBillingMonth = it },
                        label = { Text("Billing Month (YYYY-MM)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newNote,
                        onValueChange = { newNote = it },
                        label = { Text("Small Note (optional)") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = newAmount.toDoubleOrNull()
                    val cat = newCategory.trim()
                    val month = newBillingMonth.trim().ifBlank { LocalDate.now().toString().take(7) }
                    if (amt != null && amt > 0 && cat.isNotEmpty()) {
                        viewModel.addExpenseToMonth(
                            merchant = newMerchant.trim().ifBlank { cat },
                            amount = amt,
                            ledger = ledger,
                            category = cat,
                            billingMonth = month,
                            note = newNote
                        )
                        showAddCategoryDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddCategoryDialog = false }) { Text("Cancel") } }
        )
    }

    if (editingNoteTxn != null) {
        val targetTxn = editingNoteTxn!!
        AlertDialog(
            onDismissRequest = { editingNoteTxn = null },
            title = { Text("Transaction Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${targetTxn.merchant} · ₹${targetTxn.amount.toInt()} (${targetTxn.category})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        label = { Text("Write a small note") },
                        placeholder = { Text("e.g., Split with roommate / cash paid") },
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateTransactionNote(targetTxn, noteDraft)
                    if (noteDraft.isNotBlank()) {
                        val targetCategory = if (targetTxn.pendingCategorySelection) "Uncategorized" else targetTxn.category
                        categoryExpansionOverrides = categoryExpansionOverrides + (targetCategory to true)
                    }
                    editingNoteTxn = null
                }) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (targetTxn.note.isNotBlank()) {
                        TextButton(onClick = {
                            viewModel.updateTransactionNote(targetTxn, "")
                            val targetCategory = if (targetTxn.pendingCategorySelection) "Uncategorized" else targetTxn.category
                            categoryExpansionOverrides = categoryExpansionOverrides - targetCategory
                            editingNoteTxn = null
                        }) { Text("Clear") }
                    }
                    TextButton(onClick = { editingNoteTxn = null }) { Text("Cancel") }
                }
            }
        )
    }

    if (pendingDeleteCategory != null) {
        val targetRow = pendingDeleteCategory!!
        val scopeLabel = monthFilter?.let { FinanceRoutingEngine.formatMonthLabel(it) } ?: "All Months"
        AlertDialog(
            onDismissRequest = { pendingDeleteCategory = null },
            title = { Text("Delete ${targetRow.category}?") },
            text = {
                Text("Remove ${targetRow.count} expense(s) totaling ₹${targetRow.total.toInt()} under ${targetRow.category} from $ledger ($scopeLabel)?")
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteLedgerCategory(ledger, targetRow.category, monthFilter)
                    categoryExpansionOverrides = categoryExpansionOverrides - targetRow.category
                    pendingDeleteCategory = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteCategory = null }) { Text("Cancel") } }
        )
    }

    if (showChangeAccount) {
        ChangeAccountDialog(
            ledger = ledger,
            initialName = linkedBank,
            onDismiss = { showChangeAccount = false },
            onSave = { bankName ->
                val keyword = bankName.split(" ").first().lowercase()
                viewModel.changeLedgerAccount(ledger, bankName, keyword)
                showChangeAccount = false
            }
        )
    }
}

@Composable
private fun LedgerNoteCard(
    title: String,
    total: Double,
    accountName: String,
    count: Int,
    onOpen: () -> Unit,
    onChangeAccount: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onChangeAccount) { Text("Change Account") }
            }
            Text("₹${total.toInt()}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Account: $accountName · $count entries · Tap to open note",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChangeAccountDialog(
    ledger: String,
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var bankInput by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Account · $ledger") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("ICICI Bank", "Kotak Mahindra Bank", "HDFC Bank", "SBI", "Axis Bank")) { preset ->
                        AssistChip(onClick = { bankInput = preset }, label = { Text(preset) })
                    }
                }
                OutlinedTextField(
                    value = bankInput,
                    onValueChange = { bankInput = it },
                    label = { Text("Bank Account Name") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (bankInput.isNotBlank()) onSave(bankInput.trim())
            }) { Text("Save Account") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
