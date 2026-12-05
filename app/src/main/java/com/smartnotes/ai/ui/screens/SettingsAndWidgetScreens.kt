package com.smartnotes.ai.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartnotes.ai.data.local.WidgetButtonStyle
import com.smartnotes.ai.data.local.WidgetPrefs
import com.smartnotes.ai.viewmodel.SmartNotesViewModel

private val COLOR_SWATCHES = listOf("#1A73E8", "#16A34A", "#7C3AED", "#EA580C", "#E11D48", "#0EA5E9", "#111318", "#FFFFFF")

@Composable
fun SettingsScreen(
    viewModel: SmartNotesViewModel,
    onOpenWidgetCustomizer: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val widgetPrefs by viewModel.widgetPrefs.collectAsStateWithLifecycle()
    var proxyInput by remember(settings.bixbyProxyBaseUrl) { mutableStateOf(settings.bixbyProxyBaseUrl) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings & Privacy", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }

        // Home Screen Notes Widget Option Inside Settings
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenWidgetCustomizer() }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Home Screen Notes Widget", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Customize Edit, Add (+), and Voice button colors, icon colors, shape, corner radius, theme, transparency, and notebook filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Active: ${widgetPrefs.sizePreset} · ${widgetPrefs.layoutMode} · ${widgetPrefs.themeMode} · ${widgetPrefs.transparencyPercent}% opacity",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // One UI Appearance & Privacy
        item {
            Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("One UI Dark Theme", fontWeight = FontWeight.SemiBold)
                            Text("Switch between Daylight and Night surfaces", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = settings.darkTheme,
                            onCheckedChange = { enabled -> viewModel.updateSettings { it.copy(darkTheme = enabled) } }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow Bixby to read note content", fontWeight = FontWeight.SemiBold)
                            Text("Required for Notebook Q&A and summaries", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = settings.allowBixbyNoteAccess,
                            onCheckedChange = { enabled -> viewModel.updateSettings { it.copy(allowBixbyNoteAccess = enabled) } }
                        )
                    }
                }
            }
        }

        // Secure Gemini Backend Proxy URL (Never embeds API key in APK)
        item {
            Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Secure Gemini Backend Proxy", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Point to your server-side Gemini proxy URL. No API key is stored in the APK.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = proxyInput,
                        onValueChange = { proxyInput = it },
                        placeholder = { Text("https://your-backend.example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = { viewModel.updateSettings { it.copy(bixbyProxyBaseUrl = proxyInput) } }) {
                        Text("Save Backend URL")
                    }
                }
            }
        }

        // Android System Permissions
        item {
            Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Android Notification Access (Smart Finance)", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Enable Smart Notes AI Expense Detector so Kotak & ICICI payment alerts can be categorized directly from phone notifications.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }) {
                        Text("Open Notification Access Settings")
                    }
                }
            }
        }

        // Data Controls
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.restoreSampleData() }) { Text("Restore Sample Data") }
                OutlinedButton(onClick = { viewModel.clearAllUserData() }) { Text("Clear Local Data") }
            }
            Spacer(Modifier.height(72.dp))
        }
    }
}

@Composable
fun WidgetCustomizerScreen(
    viewModel: SmartNotesViewModel,
    onBack: () -> Unit
) {
    val saved by viewModel.widgetPrefs.collectAsStateWithLifecycle()
    val notebooks by viewModel.notebooks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()

    var draft by remember(saved) { mutableStateOf(saved) }
    var activeButtonTab by remember { mutableStateOf("edit") }
    val standardSizes = listOf("4x1", "2x2", "4x2", "4x3", "4x4")
    var showCustomSizeEditor by remember(saved.sizePreset) {
        mutableStateOf(saved.sizePreset !in standardSizes)
    }
    val parsedCols = draft.sizePreset.substringBefore("x").toIntOrNull()?.coerceIn(2, 5) ?: 4
    val parsedRows = draft.sizePreset.substringAfter("x").toIntOrNull()?.coerceIn(1, 5) ?: 3

    val activeBtnStyle = when (activeButtonTab) {
        "add" -> draft.addButton
        "voice" -> draft.voiceButton
        else -> draft.editButton
    }

    fun updateActiveButton(transform: (WidgetButtonStyle) -> WidgetButtonStyle) {
        draft = when (activeButtonTab) {
            "add" -> draft.copy(addButton = transform(draft.addButton))
            "voice" -> draft.copy(voiceButton = transform(draft.voiceButton))
            else -> draft.copy(editButton = transform(draft.editButton))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                    Text("Widget Customizer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Button(onClick = {
                    viewModel.saveWidgetPrefs(draft)
                    onBack()
                }) { Text("Apply") }
            }
        }

        // Live One UI Home Screen Widget Preview
        item {
            val isDark = draft.themeMode == "dark"
            val surfaceBg = parseHexColor(draft.backgroundColorHex, if (isDark) Color(0xFF17191F) else Color.White)
                .copy(alpha = draft.transparencyPercent.coerceIn(20, 100) / 100f)
            val textColor = if (isDark) Color(0xFFF4F5F7) else Color(0xFF111318)
            val subTextColor = if (isDark) Color(0xFF9BA1AE) else Color(0xFF5C6270)

            val isStripPreview = draft.sizePreset.endsWith("x1")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(surfaceBg)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                if (isStripPreview) {
                    val latest = notes.firstOrNull()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Smart Notes AI", color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(
                                latest?.title?.ifBlank { "Untitled Note" } ?: "Tap + to create a note",
                                color = subTextColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PreviewWidgetAction(Icons.Outlined.Edit, draft.editButton)
                            PreviewWidgetAction(Icons.Outlined.Add, draft.addButton)
                            PreviewWidgetAction(Icons.Outlined.Mic, draft.voiceButton)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Smart Notes AI", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("${draft.sizePreset} · ${draft.layoutMode}", color = subTextColor, fontSize = 12.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PreviewWidgetAction(Icons.Outlined.Edit, draft.editButton)
                                PreviewWidgetAction(Icons.Outlined.Add, draft.addButton)
                                PreviewWidgetAction(Icons.Outlined.Mic, draft.voiceButton)
                            }
                        }
                        val previewCount = when {
                            draft.sizePreset.endsWith("x2") -> 2
                            draft.layoutMode == "compact" -> 2
                            else -> 3
                        }
                        notes.take(previewCount).forEach { n ->
                            Column {
                                Text(
                                    n.title.ifBlank { "Untitled Note" },
                                    color = textColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (draft.layoutMode == "expanded") {
                                    Text(
                                        n.content.replace("\n", " ").take(65),
                                        color = subTextColor,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Theme, Size, Layout & Opacity
        item {
            Text("Theme, Size & Layout", fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = draft.themeMode == "light",
                        onClick = { draft = draft.copy(themeMode = "light", backgroundColorHex = "#FFFFFF") },
                        label = { Text("Light") }
                    )
                }
                item {
                    FilterChip(
                        selected = draft.themeMode == "dark",
                        onClick = { draft = draft.copy(themeMode = "dark", backgroundColorHex = "#17191F") },
                        label = { Text("Dark") }
                    )
                }
                items(standardSizes) { sz ->
                    FilterChip(
                        selected = !showCustomSizeEditor && draft.sizePreset == sz,
                        onClick = {
                            showCustomSizeEditor = false
                            draft = draft.copy(sizePreset = sz)
                        },
                        label = { Text(if (sz == "4x1") "4x1 (4:1)" else sz) }
                    )
                }
                item {
                    FilterChip(
                        selected = showCustomSizeEditor || draft.sizePreset !in standardSizes,
                        onClick = { showCustomSizeEditor = !showCustomSizeEditor },
                        label = { Text("Custom (${draft.sizePreset})") }
                    )
                }
                item {
                    FilterChip(
                        selected = draft.layoutMode == "compact",
                        onClick = { draft = draft.copy(layoutMode = if (draft.layoutMode == "compact") "expanded" else "compact") },
                        label = { Text("Layout: ${draft.layoutMode}") }
                    )
                }
            }
            if (showCustomSizeEditor || draft.sizePreset !in standardSizes) {
                Spacer(Modifier.height(6.dp))
                Text("Custom Size Layout: ${parsedCols} × ${parsedRows}", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Cols:", style = MaterialTheme.typography.bodySmall)
                    (2..5).forEach { c ->
                        FilterChip(
                            selected = parsedCols == c,
                            onClick = { draft = draft.copy(sizePreset = "${c}x${parsedRows}") },
                            label = { Text("$c") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Rows:", style = MaterialTheme.typography.bodySmall)
                    (1..5).forEach { r ->
                        FilterChip(
                            selected = parsedRows == r,
                            onClick = { draft = draft.copy(sizePreset = "${parsedCols}x${r}") },
                            label = { Text("$r") }
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Background Opacity: ${draft.transparencyPercent}%")
            Slider(
                value = draft.transparencyPercent.toFloat(),
                onValueChange = { draft = draft.copy(transparencyPercent = it.toInt()) },
                valueRange = 25f..100f
            )
        }

        // Notebook Source Selector
        item {
            Text("Notebook Source", fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = draft.sourceFilter == "all",
                        onClick = { draft = draft.copy(sourceFilter = "all") },
                        label = { Text("All Notes") }
                    )
                }
                items(notebooks, key = { it.id }) { nb ->
                    val token = "notebook:${nb.id}"
                    FilterChip(
                        selected = draft.sourceFilter == token,
                        onClick = { draft = draft.copy(sourceFilter = token) },
                        label = { Text(nb.name) }
                    )
                }
            }
        }

        // Custom Button Appearance (Edit, Add, Voice)
        item {
            Text("Quick Action Button Appearance", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("edit" to "Edit", "add" to "Add (+)", "voice" to "Voice").forEach { (key, label) ->
                    FilterChip(
                        selected = activeButtonTab == key,
                        onClick = { activeButtonTab = key },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Button Background Color", style = MaterialTheme.typography.labelLarge)
            ColorSwatchRow(activeBtnStyle.backgroundColorHex) { hex ->
                updateActiveButton { it.copy(backgroundColorHex = hex) }
            }
            Spacer(Modifier.height(8.dp))
            Text("Icon Color", style = MaterialTheme.typography.labelLarge)
            ColorSwatchRow(activeBtnStyle.iconColorHex) { hex ->
                updateActiveButton { it.copy(iconColorHex = hex) }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("circle", "squircle", "rounded").forEach { shape ->
                    FilterChip(
                        selected = activeBtnStyle.shape == shape,
                        onClick = { updateActiveButton { it.copy(shape = shape) } },
                        label = { Text(shape) }
                    )
                }
            }
            Text("Corner Radius: ${activeBtnStyle.cornerRadiusDp}dp")
            Slider(
                value = activeBtnStyle.cornerRadiusDp.toFloat(),
                onValueChange = { r -> updateActiveButton { it.copy(cornerRadiusDp = r.toInt()) } },
                valueRange = 4f..20f
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PreviewWidgetAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    style: WidgetButtonStyle
) {
    val bg = parseHexColor(style.backgroundColorHex, Color(0xFF1A73E8))
    val fg = parseHexColor(style.iconColorHex, Color.White)
    val radius = when (style.shape) {
        "circle" -> 18.dp
        "squircle" -> 12.dp
        else -> style.cornerRadiusDp.coerceIn(4, 18).dp
    }
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(radius))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ColorSwatchRow(selectedHex: String, onPick: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(COLOR_SWATCHES) { hex ->
            val color = parseHexColor(hex, Color(0xFF1A73E8))
            Box(
                modifier = Modifier
                    .size(if (selectedHex.equals(hex, ignoreCase = true)) 34.dp else 28.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selectedHex.equals(hex, ignoreCase = true)) 2.5.dp else 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .clickable { onPick(hex) }
            )
        }
    }
}

private fun parseHexColor(hex: String, fallback: Color): Color {
    return runCatching {
        Color(0xFF000000L or hex.removePrefix("#").trim().toLong(16))
    }.getOrElse { fallback }
}
