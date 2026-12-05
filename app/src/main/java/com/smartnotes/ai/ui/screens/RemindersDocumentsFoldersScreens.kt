package com.smartnotes.ai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartnotes.ai.domain.SmartFolderEngine
import com.smartnotes.ai.viewmodel.SmartNotesViewModel
import java.time.LocalDate

@Composable
fun RemindersScreen(viewModel: SmartNotesViewModel) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    var titleInput by remember { mutableStateOf("") }
    var dateInput by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    val today = LocalDate.now().toString()

    val overdue = reminders.filter { !it.completed && it.dueDateIso < today }
    val upcoming = reminders.filter { !it.completed && it.dueDateIso >= today }
    val completed = reminders.filter { it.completed }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Smart Reminders", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        placeholder = { Text("New reminder title...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = dateInput,
                            onValueChange = { dateInput = it },
                            label = { Text("Due (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (titleInput.isNotBlank()) {
                                viewModel.addReminder(titleInput, dateInput.ifBlank { today })
                                titleInput = ""
                            }
                        }) { Text("Add") }
                    }
                }
            }
        }

        if (overdue.isNotEmpty()) {
            item { Text("Overdue (${overdue.size})", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error) }
            items(overdue, key = { it.id }) { rem ->
                ReminderCard(rem.title, rem.dueDateIso, rem.completed, { viewModel.toggleReminder(rem) }, { viewModel.deleteReminder(rem.id) })
            }
        }

        item { Text("Upcoming (${upcoming.size})", fontWeight = FontWeight.SemiBold) }
        items(upcoming, key = { it.id }) { rem ->
            ReminderCard(rem.title, rem.dueDateIso, rem.completed, { viewModel.toggleReminder(rem) }, { viewModel.deleteReminder(rem.id) })
        }

        if (completed.isNotEmpty()) {
            item { Text("Completed (${completed.size})", fontWeight = FontWeight.SemiBold) }
            items(completed, key = { it.id }) { rem ->
                ReminderCard(rem.title, rem.dueDateIso, rem.completed, { viewModel.toggleReminder(rem) }, { viewModel.deleteReminder(rem.id) })
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun ReminderCard(
    title: String,
    dueDateIso: String,
    completed: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Checkbox(checked = completed, onCheckedChange = { onToggle() })
                Column {
                    Text(title, fontWeight = FontWeight.Medium)
                    Text("Due: $dueDateIso", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            TextButton(onClick = onDelete) { Text("Delete") }
        }
    }
}

@Composable
fun DocumentsScreen(viewModel: SmartNotesViewModel) {
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast("/") ?: "Scanned_Document.pdf"
            viewModel.addDocument(
                fileName = fileName,
                docType = if (fileName.endsWith(".pdf", true)) "PDF Document" else "Receipt / Scan",
                folderName = "Finance",
                summary = "Imported via Android Storage Access Framework."
            )
        }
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
                Text("Document Organizer", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Button(onClick = { docPicker.launch(arrayOf("application/pdf", "image/*")) }) {
                    Text("Import File")
                }
            }
        }
        items(documents, key = { it.id }) { doc ->
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(doc.fileName, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.deleteDocument(doc.id) }) { Text("Remove") }
                    }
                    Text("${doc.docType} · Folder: ${doc.folderName}", style = MaterialTheme.typography.bodySmall)
                    Text(doc.summary, style = MaterialTheme.typography.bodyMedium)
                    if (!doc.warrantyExpiryIso.isNullOrBlank()) {
                        Text("Warranty Expiry: ${doc.warrantyExpiryIso}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
fun SmartFoldersScreen(
    viewModel: SmartNotesViewModel,
    onBack: () -> Unit
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val rules by viewModel.smartFolderRules.collectAsStateWithLifecycle()
    val suggestions = remember(notes, folders, rules) {
        SmartFolderEngine.computeSuggestions(notes, folders, rules)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Text("Smart Folders", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                "Confirmation-gated organization rules — notes are only moved when you approve.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (suggestions.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("All notes are cleanly organized in their matching folders.", modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(suggestions, key = { it.note.id }) { s ->
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(s.note.title, fontWeight = FontWeight.SemiBold)
                        Text("Matched keyword \"${s.matchedKeyword}\" -> Suggested folder: ${s.targetFolder.name}", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { viewModel.moveNoteToFolder(s.note, s.targetFolder.id) }) {
                            Text("Approve Move to ${s.targetFolder.name}")
                        }
                    }
                }
            }
        }

        item { Text("Active Rules (${rules.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        items(rules, key = { it.id }) { rule ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(rule.name, fontWeight = FontWeight.Medium)
                    Text("Keywords: ${rule.keywordsCsv}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
