package com.smartnotes.ai.domain

import com.smartnotes.ai.data.local.FolderEntity
import com.smartnotes.ai.data.local.NoteEntity
import com.smartnotes.ai.data.local.SmartFolderRuleEntity
import java.util.Locale

data class FolderMoveSuggestion(
    val note: NoteEntity,
    val ruleName: String,
    val targetFolder: FolderEntity,
    val matchedKeyword: String
)

object SmartFolderEngine {
    fun computeSuggestions(
        notes: List<NoteEntity>,
        folders: List<FolderEntity>,
        rules: List<SmartFolderRuleEntity>
    ): List<FolderMoveSuggestion> {
        val folderById = folders.associateBy { it.id }
        val suggestions = mutableListOf<FolderMoveSuggestion>()

        for (note in notes) {
            val haystack = "${note.title} ${note.content} ${note.tagsCsv}".lowercase(Locale.ROOT)
            for (rule in rules) {
                if (note.folderId == rule.targetFolderId) continue
                val targetFolder = folderById[rule.targetFolderId] ?: continue
                // Never suggest moving a child subfolder note upward to its parent folder
                val currentFolder = folderById[note.folderId]
                if (currentFolder?.parentId == targetFolder.id) continue

                val keyword = rule.keywordsCsv
                    .split(",")
                    .map { it.trim().lowercase(Locale.ROOT) }
                    .firstOrNull { it.isNotEmpty() && haystack.contains(it) }

                if (keyword != null) {
                    suggestions.add(
                        FolderMoveSuggestion(
                            note = note,
                            ruleName = rule.name,
                            targetFolder = targetFolder,
                            matchedKeyword = keyword
                        )
                    )
                    break
                }
            }
        }
        return suggestions
    }
}
