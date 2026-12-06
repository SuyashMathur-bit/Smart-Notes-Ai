package com.smartnotes.ai.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.smartnotes.ai.ui.screens.DocumentsScreen
import com.smartnotes.ai.ui.screens.FinanceLedgerNoteScreen
import com.smartnotes.ai.ui.screens.FinanceScreen
import com.smartnotes.ai.ui.screens.NoteEditorScreen
import com.smartnotes.ai.ui.screens.NotesScreen
import com.smartnotes.ai.ui.screens.RemindersScreen
import com.smartnotes.ai.ui.screens.SettingsScreen
import com.smartnotes.ai.ui.screens.SmartFoldersScreen
import com.smartnotes.ai.ui.screens.WidgetCustomizerScreen
import com.smartnotes.ai.viewmodel.SmartNotesViewModel

object Routes {
    const val NOTES = "notes"
    const val NOTE_EDITOR = "note_editor/{noteId}"
    const val REMINDERS = "reminders"
    const val FINANCE = "finance"
    const val FINANCE_NOTE = "finance_note/{ledger}"
    const val DOCUMENTS = "documents"
    const val SMART_FOLDERS = "smart_folders"
    const val SETTINGS = "settings"
    const val WIDGET_CUSTOMIZER = "widget_customizer"

    fun noteEditor(noteId: String) = "note_editor/${Uri.encode(noteId)}"
    fun financeNote(ledger: String) = "finance_note/${Uri.encode(ledger)}"
}

@Composable
fun SmartNotesNavHost(
    navController: NavHostController,
    viewModel: SmartNotesViewModel,
    initialSearchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    deepLinkUri: String?,
    onConsumeDeepLink: () -> Unit,
    modifier: Modifier = Modifier
) {
    val notesState = viewModel.notes.collectAsStateWithLifecycle()

    LaunchedEffect(deepLinkUri) {
        if (deepLinkUri != null) {
            when {
                deepLinkUri.startsWith("smartnotes://note/") -> {
                    val noteId = deepLinkUri.removePrefix("smartnotes://note/")
                    navController.navigate(Routes.noteEditor(noteId))
                }
                deepLinkUri == "smartnotes://editor/new" -> {
                    navController.navigate(Routes.noteEditor("new"))
                }
                deepLinkUri == "smartnotes://editor/latest" -> {
                    val latestId = notesState.value.firstOrNull()?.id ?: "new"
                    navController.navigate(Routes.noteEditor(latestId))
                }
                deepLinkUri.startsWith("smartnotes://search") -> {
                    val q = Uri.parse(deepLinkUri).getQueryParameter("q").orEmpty()
                    onSearchQueryChange(q)
                    navController.navigate(Routes.NOTES)
                }
                deepLinkUri == "smartnotes://finance" -> {
                    navController.navigate(Routes.FINANCE) {
                        launchSingleTop = true
                    }
                }
            }
            onConsumeDeepLink()
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.NOTES,
        modifier = modifier
    ) {
        composable(Routes.NOTES) {
            NotesScreen(
                viewModel = viewModel,
                searchQuery = initialSearchQuery,
                onSearchQueryChange = onSearchQueryChange,
                onOpenNote = { noteId -> navController.navigate(Routes.noteEditor(noteId)) },
                onCreateNote = { navController.navigate(Routes.noteEditor("new")) },
                onOpenSmartFolders = { navController.navigate(Routes.SMART_FOLDERS) }
            )
        }

        composable(
            route = Routes.NOTE_EDITOR,
            arguments = listOf(navArgument("noteId") { type = NavType.StringType })
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId") ?: "new"
            NoteEditorScreen(
                viewModel = viewModel,
                noteId = noteId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.REMINDERS) {
            RemindersScreen(viewModel = viewModel)
        }

        composable(Routes.FINANCE) {
            FinanceScreen(
                viewModel = viewModel,
                onOpenLedgerNote = { ledger -> navController.navigate(Routes.financeNote(ledger)) }
            )
        }

        composable(
            route = Routes.FINANCE_NOTE,
            arguments = listOf(navArgument("ledger") { type = NavType.StringType })
        ) { backStackEntry ->
            val ledger = Uri.decode(backStackEntry.arguments?.getString("ledger") ?: "Personal Expense")
            FinanceLedgerNoteScreen(
                viewModel = viewModel,
                ledger = ledger,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.DOCUMENTS) {
            DocumentsScreen(viewModel = viewModel)
        }

        composable(Routes.SMART_FOLDERS) {
            SmartFoldersScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onOpenWidgetCustomizer = { navController.navigate(Routes.WIDGET_CUSTOMIZER) }
            )
        }

        composable(Routes.WIDGET_CUSTOMIZER) {
            WidgetCustomizerScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
