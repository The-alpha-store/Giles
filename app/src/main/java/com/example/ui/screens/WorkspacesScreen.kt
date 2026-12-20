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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.ui.components.accentColorFor
import com.example.ui.components.itemVisualStyle
import com.example.ui.components.spaceIconFor
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import java.util.Locale

@Composable
fun WorkspacesScreen(
    spaces: List<OrbynSpace>,
    allItems: List<OrbynItem>,
    activeSpaceId: String,
    filterQuery: String,
    onFilterChange: (String) -> Unit,
    onSelectSpace: (String) -> Unit,
    onNewSpaceClick: () -> Unit,
    onDeleteSpace: (OrbynSpace) -> Unit,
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

    val filteredOtherSpaces = remember(spaces, activeSpace, filterQuery) {
        val q = filterQuery.trim().lowercase(Locale.US)
        spaces.filter { sp ->
            if (sp.id == activeSpace?.id) return@filter false
            if (q.isEmpty()) true else {
                sp.name.lowercase(Locale.US).contains(q) ||
                    sp.tags.any { it.lowercase(Locale.US).contains(q) } ||
                    sp.notes.any { it.title.lowercase(Locale.US).contains(q) }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Spaces", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(stringResource(R.string.spaces_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(onClick = onNewSpaceClick, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("New Space", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }

            item {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Row(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (filterQuery.isEmpty()) Text(stringResource(R.string.search_placeholder_spaces), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            BasicTextField(
                                value = filterQuery,
                                onValueChange = onFilterChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(ext.electricViolet),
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

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.section_active_space).uppercase(Locale.US), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                        Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                            Icon(spaceIconFor(activeSpace.iconKey), contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                                        }
                                        Column {
                                            Text(activeSpace.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                            Text("${linkedItems.size} linked · ${activeSpace.notes.size} notes", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = { showAddNoteDialog = true }) { Text("+ Note", color = ext.cyanPulse) }
                                        IconButton(onClick = { onDeleteSpace(activeSpace) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Space", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    activeSpace.tags.forEach { tag ->
                                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                            Text(tag, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                        }
                                    }
                                }

                                HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    linkedItems.forEach { file ->
                                        val (icon, tint) = itemVisualStyle(file)
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onOpenFile(file) }.padding(vertical = 6.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                                            Text(file.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text(file.sizeLabel, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            IconButton(onClick = { onUnlinkItemFromSpace(file.id, activeSpace.id) }) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Unlink ${file.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    activeSpace.notes.forEach { note ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(Icons.Outlined.StickyNote2, contentDescription = null, tint = ext.cyanPulse, modifier = Modifier.size(18.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(note.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                                Text(note.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Delete note", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    if (linkedItems.isEmpty() && activeSpace.notes.isEmpty()) {
                                        Text(
                                            text = "No linked files yet. Use Explorer's options menu → Add Space, or tap + Note above.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (filteredOtherSpaces.isNotEmpty()) {
                item { Text(stringResource(R.string.section_all_spaces).uppercase(Locale.US), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(filteredOtherSpaces, key = { it.id }) { space ->
                    val color = accentColorFor(space.accentKind)
                    val summary = "${space.linkedItemIds.size} linked · ${space.notes.size} notes"
                    Surface(onClick = { onSelectSpace(space.id) }, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                Icon(spaceIconFor(space.iconKey), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(space.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text(summary, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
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
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Add Space note", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = noteTitle, onValueChange = { noteTitle = it }, label = { Text("Note filename (e.g. Checklist.md)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = noteContent, onValueChange = { noteContent = it }, label = { Text("Content") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onAddNote(activeSpace.id, noteTitle, noteContent); showAddNoteDialog = false },
                    enabled = noteTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.electricViolet),
                ) { Text("Save", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showAddNoteDialog = false }) { Text("Cancel") } },
        )
    }
}
