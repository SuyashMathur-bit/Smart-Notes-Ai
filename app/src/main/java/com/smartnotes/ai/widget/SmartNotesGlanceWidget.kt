package com.smartnotes.ai.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.smartnotes.ai.R
import com.smartnotes.ai.data.local.NoteEntity
import com.smartnotes.ai.data.local.SmartNotesDatabase
import com.smartnotes.ai.data.local.WidgetButtonStyle
import com.smartnotes.ai.data.local.WidgetPrefs
import com.smartnotes.ai.data.local.WidgetPrefsStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SmartNotesGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = WidgetPrefsStore(context).readConfig()
        val dao = SmartNotesDatabase.getInstance(context).dao()
        val notes = when {
            prefs.sourceFilter.startsWith("notebook:") -> {
                dao.getNotesByNotebookSnapshot(
                    prefs.sourceFilter.removePrefix("notebook:"),
                    prefs.maxNotes
                )
            }
            prefs.sourceFilter.startsWith("folder:") -> {
                dao.getNotesByFolderSnapshot(
                    prefs.sourceFilter.removePrefix("folder:"),
                    prefs.maxNotes
                )
            }
            else -> dao.getRecentNotesSnapshot(prefs.maxNotes)
        }

        provideContent {
            SmartNotesWidgetContent(
                notes = notes,
                prefs = prefs,
                context = context
            )
        }
    }
}

@Composable
private fun SmartNotesWidgetContent(
    notes: List<NoteEntity>,
    prefs: WidgetPrefs,
    context: Context
) {
    val isDark = prefs.themeMode == "dark"
    val alpha = prefs.transparencyPercent.coerceIn(20, 100) / 100f
    val surfaceColor = parseColorHex(prefs.backgroundColorHex, if (isDark) 0xFF17191FL else 0xFFFFFFFFL)
        .copy(alpha = alpha)
    val primaryText = if (isDark) Color(0xFFF4F5F7) else Color(0xFF111318)
    val secondaryText = if (isDark) Color(0xFF9BA1AE) else Color(0xFF5C6270)
    val dividerColor = if (isDark) Color(0xFF262A34) else Color(0xFFE4E6EC)

    val widgetSize = LocalSize.current
    val isSingleRowStrip = prefs.sizePreset.endsWith("x1") || widgetSize.height < 95.dp

    if (isSingleRowStrip) {
        val latestNote = notes.firstOrNull()
        val stripClickIntent = if (latestNote != null) {
            Intent(Intent.ACTION_VIEW, Uri.parse("smartnotes://note/${latestNote.id}"))
        } else {
            Intent(Intent.ACTION_VIEW, Uri.parse("smartnotes://editor/new"))
        }
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(22.dp)
                .background(surfaceColor)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(stripClickIntent))
            ) {
                Text(
                    text = "Smart Notes AI",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(primaryText),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = latestNote?.title?.ifBlank { "Untitled Note" } ?: "Tap + to create a note",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(secondaryText),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
            Spacer(GlanceModifier.width(8.dp))
            WidgetActionButtonsRow(prefs = prefs, context = context)
        }
        return
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(surfaceColor)
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Smart Notes AI",
                    style = TextStyle(
                        color = ColorProvider(primaryText),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "${notes.size} notes",
                    style = TextStyle(
                        color = ColorProvider(secondaryText),
                        fontSize = 12.sp
                    )
                )
            }

            WidgetActionButtonsRow(prefs = prefs, context = context)
        }

        if (notes.isEmpty()) {
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tap + to create a note",
                    style = TextStyle(color = ColorProvider(secondaryText), fontSize = 14.sp)
                )
            }
        } else {
            val dateFmt = SimpleDateFormat("MMM d", Locale.ENGLISH)
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(notes, itemId = { it.id.hashCode().toLong() }) { note ->
                    val openNoteIntent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("smartnotes://note/${note.id}")
                    )
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickable(actionStartActivity(openNoteIntent))
                    ) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = note.title.ifBlank { "Untitled Note" },
                                modifier = GlanceModifier.defaultWeight(),
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(primaryText),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Spacer(GlanceModifier.width(8.dp))
                            Text(
                                text = dateFmt.format(Date(note.updatedAtEpochMs)),
                                style = TextStyle(
                                    color = ColorProvider(secondaryText),
                                    fontSize = 12.sp
                                )
                            )
                        }
                        if (prefs.showContentPreview && prefs.layoutMode == "expanded") {
                            Spacer(GlanceModifier.height(2.dp))
                            Text(
                                text = note.content.replace("\n", " ").take(90),
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(secondaryText),
                                    fontSize = 13.sp
                                )
                            )
                        }
                        Spacer(GlanceModifier.height(6.dp))
                        Box(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(dividerColor)
                        ) {}
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetActionButtonsRow(
    prefs: WidgetPrefs,
    context: Context
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        WidgetActionButton(
            iconRes = R.drawable.ic_widget_edit,
            contentDescription = "Edit latest note",
            style = prefs.editButton,
            intent = Intent(Intent.ACTION_VIEW, Uri.parse("smartnotes://editor/latest"))
        )
        Spacer(GlanceModifier.width(6.dp))
        WidgetActionButton(
            iconRes = R.drawable.ic_widget_add,
            contentDescription = "New note",
            style = prefs.addButton,
            intent = Intent(Intent.ACTION_VIEW, Uri.parse("smartnotes://editor/new"))
        )
        Spacer(GlanceModifier.width(6.dp))
        WidgetActionButton(
            iconRes = R.drawable.ic_widget_mic,
            contentDescription = "Voice note",
            style = prefs.voiceButton,
            intent = Intent(context, WidgetVoiceRouterActivity::class.java)
        )
    }
}

@Composable
private fun WidgetActionButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    style: WidgetButtonStyle,
    intent: Intent
) {
    val bg = parseColorHex(style.backgroundColorHex, 0xFF1A73E8L)
    val fg = parseColorHex(style.iconColorHex, 0xFFFFFFFFL)
    val radius = when (style.shape) {
        "circle" -> 18.dp
        "squircle" -> 12.dp
        else -> style.cornerRadiusDp.coerceIn(4, 18).dp
    }

    Box(
        modifier = GlanceModifier
            .size(34.dp)
            .cornerRadius(radius)
            .background(bg)
            .clickable(actionStartActivity(intent)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = contentDescription,
            modifier = GlanceModifier.size(18.dp),
            colorFilter = ColorFilter.tint(ColorProvider(fg))
        )
    }
}

private fun parseColorHex(hex: String, fallbackArgb: Long): Color {
    return runCatching {
        val clean = hex.removePrefix("#").trim()
        val rgb = clean.toLong(16)
        Color(0xFF000000L or rgb)
    }.getOrElse { Color(fallbackArgb) }
}
