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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartnotes.ai.viewmodel.SmartNotesViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotesScreen(
    viewModel: SmartNotesViewModel,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onCreateNote: () -> Unit,
    onOpenSmartFolders: () -> Unit
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val notebooks by viewModel.notebooks.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()

    var selectedNotebookId by remember { mutableStateOf<String?>(null) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var showAddNotebookDialog by remember { mutableStateOf(false) }
    var newNotebookName by remember { mutableStateOf("") }

    val filteredNotes = notes.filter { note ->
        val matchesNb = selectedNotebookId == null || note.notebookId == selectedNotebookId
        val matchesFolder = selectedFolderId == null || note.folderId == selectedFolderId
        val matchesQuery = searchQuery.isBlank() ||
            note.title.contains(searchQuery, ignoreCase = true) ||
            note.content.contains(searchQuery, ignoreCase = true) ||
            note.tagsCsv.contains(searchQuery, ignoreCase = true)
        matchesNb && matchesFolder && matchesQuery
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d", Locale.ENGLISH) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateNote) {
                Icon(Icons.Outlined.Add, contentDescription = "Create New Note")
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Smart Notes AI",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Standalone local-first notes & notebooks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onOpenSmartFolders) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Smart Folders")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search notes, topics, tags...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Notebooks Shelf (with Add & Remove Notebook)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notebooks (${notebooks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { showAddNotebookDialog = true }) {
                        Text("+ Add Notebook")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedNotebookId == null,
                            onClick = { selectedNotebookId = null },
                            label = { Text("All Notes (${notes.size})") }
                        )
                    }
                    items(notebooks, key = { it.id }) { nb ->
                        val count = notes.count { it.notebookId == nb.id }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.clickable {
                                selectedNotebookId = if (selectedNotebookId == nb.id) null else nb.id
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                            ) {
                                Text(
                                    text = "${nb.name} ($count)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selectedNotebookId == nb.id) FontWeight.Bold else FontWeight.Normal
                                )
                                IconButton(
                                    onClick = {
                                        if (selectedNotebookId == nb.id) selectedNotebookId = null
                                        viewModel.removeNotebook(nb.id)
                                    }
                                ) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Remove ${nb.name}")
                                }
                            }
                        }
                    }
                }
            }

            // Folders Filter Row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFolderId == null,
                            onClick = { selectedFolderId = null },
                            label = { Text("All Folders") }
                        )
                    }
                    items(folders, key = { it.id }) { folder ->
                        FilterChip(
                            selected = selectedFolderId == folder.id,
                            onClick = {
                                selectedFolderId = if (selectedFolderId == folder.id) null else folder.id
                            },
                            label = { Text(folder.name) }
                        )
                    }
                }
            }

            items(filteredNotes, key = { it.id }) { note ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNote(note.id) }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = note.title.ifBlank { "Untitled Note" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (note.pinned) {
                                Icon(Icons.Outlined.PushPin, contentDescription = "Pinned")
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = note.content.ifBlank { "Tap to start writing..." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Updated ${dateFormatter.format(Date(note.updatedAtEpochMs))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAddNotebookDialog) {
        AlertDialog(
            onDismissRequest = { showAddNotebookDialog = false },
            title = { Text("Create Notebook") },
            text = {
                OutlinedTextField(
                    value = newNotebookName,
                    onValueChange = { newNotebookName = it },
                    placeholder = { Text("e.g. Personal Journal") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newNotebookName.isNotBlank()) {
                        viewModel.addNotebook(newNotebookName)
                        newNotebookName = ""
                        showAddNotebookDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddNotebookDialog = false }) { Text("Cancel") }
            }
        )
    }
}
