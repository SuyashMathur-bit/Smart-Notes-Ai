package com.smartnotes.ai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.smartnotes.ai.data.local.NoteEntity
import com.smartnotes.ai.domain.DeadlineExtractor
import com.smartnotes.ai.viewmodel.SmartNotesViewModel
import java.util.UUID

@Composable
fun NoteEditorScreen(
    viewModel: SmartNotesViewModel,
    noteId: String,
    onBack: () -> Unit
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val notebooks by viewModel.notebooks.collectAsStateWithLifecycle()
    val existing = remember(notes, noteId) { notes.firstOrNull { it.id == noteId } }

    val resolvedId = remember(noteId) {
        if (noteId == "new") "note-${UUID.randomUUID()}" else noteId
    }
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var content by remember(existing?.id) { mutableStateOf(existing?.content.orEmpty()) }
    var pinned by remember(existing?.id) { mutableStateOf(existing?.pinned ?: false) }
    var favorite by remember(existing?.id) { mutableStateOf(existing?.favorite ?: false) }
    var aiPreview by remember { mutableStateOf<String?>(null) }

    val extractedDeadlines = remember(content) { DeadlineExtractor.extract(content) }

    fun currentEntity(): NoteEntity {
        return NoteEntity(
            id = existing?.id ?: resolvedId,
            title = title.ifBlank { "Untitled Note" },
            content = content,
            notebookId = existing?.notebookId ?: notebooks.firstOrNull()?.id ?: "nb-daily",
            folderId = existing?.folderId ?: "folder-personal",
            tagsCsv = existing?.tagsCsv.orEmpty(),
            pinned = pinned,
            favorite = favorite,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { pinned = !pinned }) {
                    Icon(
                        Icons.Outlined.PushPin,
                        contentDescription = if (pinned) "Unpin" else "Pin",
                        tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { favorite = !favorite }) {
                    Icon(
                        Icons.Outlined.Star,
                        contentDescription = if (favorite) "Unfavorite" else "Favorite",
                        tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (existing != null) {
                    IconButton(onClick = {
                        viewModel.deleteNote(existing.id)
                        onBack()
                    }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete Note")
                    }
                }
                Button(onClick = {
                    viewModel.saveNote(currentEntity())
                    onBack()
                }) {
                    Text("Save")
                }
            }
        }

        // Bixby AI Quick Actions Bar
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = {
                    viewModel.runNoteAiAction("summarize", currentEntity()) { aiPreview = it }
                },
                leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                label = { Text("Summarize") }
            )
            AssistChip(
                onClick = {
                    viewModel.runNoteAiAction("extract_points", currentEntity()) { aiPreview = it }
                },
                label = { Text("Key Points") }
            )
        }

        if (aiPreview != null) {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Bixby Intelligence Preview", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(aiPreview.orEmpty(), style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            content = "$content\n\n${aiPreview.orEmpty()}".trim()
                            aiPreview = null
                        }) { Text("Append to Note") }
                        TextButton(onClick = { aiPreview = null }) { Text("Dismiss") }
                    }
                }
            }
        }

        if (extractedDeadlines.isNotEmpty()) {
            val first = extractedDeadlines.first()
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Detected Deadline: ${first.dueDateIso}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                        Text(first.label, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = {
                        viewModel.addReminder(first.label, first.dueDateIso, resolvedId)
                    }) {
                        Text("Add Reminder")
                    }
                }
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            placeholder = { Text("Note title") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            placeholder = { Text("Write your note...") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}
