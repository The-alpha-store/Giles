package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.ui.components.accentColorFor
import com.example.ui.components.fileTypeVisuals
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import java.util.Locale

@Composable
fun WorkspacesScreen(
    spaces: List<OrbynSpace>,
    allItems: List<OrbynItem>,
    activeSpaceId: String?,
    filterQuery: String,
    onFilterChange: (String) -> Unit,
    onSelectSpace: (String) -> Unit,
    onNewSpaceClick: () -> Unit,
    onDeleteSpace: (String) -> Unit,
    onOpenFile: (OrbynItem) -> Unit,
    onUnlinkItemFromSpace: (itemId: String, spaceId: String) -> Unit,
    onAddNote: (spaceId: String, title: String, content: String) -> Unit,
    onDeleteNote: (noteId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    var showAddNoteDialog by remember { mutableStateOf(false) }

    val activeSpace = remember(spaces, activeSpaceId) {
        spaces.firstOrNull { it.id == activeSpaceId } ?: spaces.firstOrNull()
    }
    val itemMap = remember(allItems) { allItems.associateBy { it.id } }

    val otherSpaces = remember(spaces, activeSpace, filterQuery) {
        val q = filterQuery.trim().lowercase(Locale.US)
        spaces.filter { sp ->
            if (sp.id == activeSpace?.id) return@filter false
            q.isEmpty() || sp.name.lowercase(Locale.US).contains(q) ||
                sp.tags.any { it.lowercase(Locale.US).contains(q) } ||
                sp.notes.any { it.title.lowercase(Locale.US).contains(q) }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Spaces", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Virtual collections across Internal, SD & SAF", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = onNewSpaceClick,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.emeraldPulse, contentColor = Color(0xFF031B11)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" New")
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(14.dp), color = ext.glassSurface, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Row(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = ext.emeraldPulse, modifier = Modifier.size(18.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (filterQuery.isEmpty()) Text("Filter spaces, tags, or notes…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            BasicTextField(
                                value = filterQuery,
                                onValueChange = onFilterChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(ext.emeraldPulse),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            if (activeSpace != null) {
                item {
                    val accent = accentColorFor(activeSpace.accentKind)
                    val linkedItems = activeSpace.linkedItemIds.mapNotNull { itemMap[it] }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ext.glassSurface,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                    Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Workspaces, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                                    }
                                    Column {
                                        Text(activeSpace.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${linkedItems.size} linked · ${activeSpace.notes.size} notes", style = MonoSmallStyle, color = accent)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { showAddNoteDialog = true }) { Text("+ Note", color = ext.emeraldPulse) }
                                    IconButton(onClick = { onDeleteSpace(activeSpace.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Space", tint = ext.dangerRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                activeSpace.tags.forEach { tag ->
                                    Surface(shape = CircleShape, color = accent.copy(alpha = 0.12f), border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))) {
                                        Text("#$tag", style = MonoSmallStyle, color = accent, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                    }
                                }
                            }

                            HorizontalDivider(color = ext.borderSubtle)

                            linkedItems.forEach { file ->
                                val (icon, tint) = fileTypeVisuals(file)
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onOpenFile(file) }.padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(file.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${file.sourceLabel} · ${file.sizeLabel}", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onUnlinkItemFromSpace(file.id, activeSpace.id) }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Unlink", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            activeSpace.notes.forEach { note ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Outlined.StickyNote2, contentDescription = null, tint = ext.amberWarning, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.labelLarge)
                                        Text(note.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Delete note", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            if (linkedItems.isEmpty() && activeSpace.notes.isEmpty()) {
                                Text("No linked items yet. Open any file menu → Link to Space, or add a note.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            if (otherSpaces.isNotEmpty()) {
                item { Text("ALL SPACES", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(otherSpaces, key = { it.id }) { space ->
                    val color = accentColorFor(space.accentKind)
                    Surface(
                        onClick = { onSelectSpace(space.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = ext.glassSurface,
                        border = BorderStroke(1.dp, ext.borderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(color.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Workspaces, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(space.name, style = MaterialTheme.typography.labelLarge)
                                Text("${space.linkedItemIds.size} linked · ${space.notes.size} notes", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showAddNoteDialog && activeSpace != null) {
        var noteTitle by remember { mutableStateOf("") }
        var noteContent by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = { Text("Add Space Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = noteTitle, onValueChange = { noteTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = noteContent, onValueChange = { noteContent = it }, label = { Text("Content") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onAddNote(activeSpace.id, noteTitle, noteContent); showAddNoteDialog = false }, enabled = noteTitle.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddNoteDialog = false }) { Text("Cancel") } },
        )
    }
}
