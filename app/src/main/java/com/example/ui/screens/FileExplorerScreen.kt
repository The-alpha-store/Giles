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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FileCategory
import com.example.data.MountedSafFolder
import com.example.data.OrbynItem
import com.example.data.StorageVolume
import com.example.ui.ExplorerUiState
import com.example.ui.components.OrbynFileRow
import com.example.ui.components.itemVisualStyle
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import java.util.Locale

@Composable
fun FileExplorerScreen(
    explorerState: ExplorerUiState,
    items: List<OrbynItem>,
    safFolders: List<MountedSafFolder>,
    freeSpaceLabel: String,
    onSelectVolume: (StorageVolume) -> Unit,
    onSelectSafMount: (MountedSafFolder) -> Unit,
    onMountSafFolder: () -> Unit,
    onNavigatePath: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onToggleViewMode: () -> Unit,
    onCycleSort: () -> Unit,
    onCycleTypeFilter: () -> Unit,
    onToggleHidden: () -> Unit,
    onToggleSelectMode: () -> Unit,
    onToggleItemSelected: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onOpenItem: (OrbynItem) -> Unit,
    onMoreClick: (OrbynItem) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val folderCount = remember(items) { items.count { it.isFolder } }
    val fileCount = remember(items) { items.count { !it.isFolder } }
    val pathSegments = remember(explorerState.volume, explorerState.currentPath) {
        if (explorerState.volume == StorageVolume.INTERNAL) {
            explorerState.currentPath.split("/").filter { it.isNotBlank() }
        } else {
            emptyList()
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))

            // Volume Switcher + Real Free Space
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        StorageVolume.entries.forEach { vol ->
                            val active = vol == explorerState.volume
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) ext.electricViolet else Color.Transparent)
                                    .clickable { onSelectVolume(vol) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (vol == StorageVolume.INTERNAL) "Internal" else "SAF",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Text(freeSpaceLabel, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(10.dp))

            // Breadcrumbs or SAF Mount Selector
            if (explorerState.volume == StorageVolume.INTERNAL) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Internal",
                        style = if (pathSegments.isEmpty() && explorerState.categoryFilter == FileCategory.ALL) MonoMediumStyle else MonoSmallStyle,
                        color = if (pathSegments.isEmpty() && explorerState.categoryFilter == FileCategory.ALL) ext.cyanPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onNavigatePath("/") }.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                    if (explorerState.categoryFilter != FileCategory.ALL) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Text(explorerState.categoryFilter.label, style = MonoMediumStyle, color = ext.cyanPulse, modifier = Modifier.padding(horizontal = 4.dp))
                    } else {
                        var built = ""
                        pathSegments.forEachIndexed { idx, seg ->
                            built += "/$seg"
                            val target = built
                            val isLast = idx == pathSegments.lastIndex
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Text(
                                text = seg,
                                style = if (isLast) MonoMediumStyle else MonoSmallStyle,
                                color = if (isLast) ext.cyanPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onNavigatePath(target) }.padding(horizontal = 4.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    safFolders.forEach { mount ->
                        val active = explorerState.safTreeUri == mount.uriString
                        Surface(
                            onClick = { onSelectSafMount(mount) },
                            shape = CircleShape,
                            color = if (active) ext.cobaltBlue.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (active) ext.cobaltBlue else ext.borderSubtle),
                        ) {
                            Text(mount.displayName, style = MonoSmallStyle, color = if (active) ext.cyanPulse else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                    Surface(
                        onClick = onMountSafFolder,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, ext.borderSubtle),
                    ) {
                        Text("+ Mount folder", style = MonoSmallStyle, color = ext.cyanPulse, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Filter + View Toggle
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.FilterList, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (explorerState.filterQuery.isEmpty()) {
                                Text("Filter current view…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BasicTextField(
                                value = explorerState.filterQuery,
                                onValueChange = onFilterChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(ext.electricViolet),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                Surface(
                    onClick = onToggleViewMode,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (explorerState.isGridMode) Icons.Outlined.GridView else Icons.Outlined.ViewList,
                            contentDescription = stringResource(R.string.cd_switch_view),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Sort, Type, Hidden Chips
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(onClick = onCycleSort, shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(if (explorerState.sortAscending) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(explorerState.sortMode.label, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
                Surface(
                    onClick = onCycleTypeFilter,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (explorerState.categoryFilter != FileCategory.ALL) ext.cyanPulse else ext.borderSubtle),
                ) {
                    Text("Type: ${explorerState.categoryFilter.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
                Surface(
                    onClick = onToggleHidden,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (explorerState.showHidden) ext.electricViolet else ext.borderSubtle),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(if (explorerState.showHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, contentDescription = null, tint = if (explorerState.showHidden) ext.electricViolet else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Text(if (explorerState.showHidden) "Hidden: On" else "Hidden: Off", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Summary + Multi-select
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (explorerState.isSelectMode && explorerState.selectedIds.isNotEmpty()) "${explorerState.selectedIds.size} selected" else "$folderCount folders · $fileCount files",
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (explorerState.isSelectMode && explorerState.selectedIds.isNotEmpty()) {
                        Row(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onDeleteSelected).padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete selected", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Text("Delete", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Text(
                        text = if (explorerState.isSelectMode) "Done" else "Select",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.cyanPulse,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onToggleSelectMode).padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            if (explorerState.volume == StorageVolume.MOUNTED && safFolders.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, tint = ext.cyanPulse, modifier = Modifier.size(44.dp))
                        Text("Mount any Android folder", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Grant scoped SAF access to browse SD card, Downloads, or Drive folders directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onMountSafFolder, colors = ButtonDefaults.buttonColors(containerColor = ext.electricViolet)) {
                            Text("Mount folder (SAF)", color = Color.White)
                        }
                    }
                }
            } else if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                        Text("Empty directory", style = MaterialTheme.typography.titleMedium)
                        Text("Tap + to create a folder, file, or import from device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else if (explorerState.isGridMode) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items, key = { it.id }) { item ->
                        ExplorerGridTile(
                            item = item,
                            selectMode = explorerState.isSelectMode,
                            selected = item.id in explorerState.selectedIds,
                            onClick = { if (explorerState.isSelectMode) onToggleItemSelected(item.id) else onOpenItem(item) },
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items, key = { it.id }) { item ->
                        val subtitle = if (item.isFolder) {
                            if (item.isHidden) "Hidden · ${item.sizeLabel}" else "${item.sizeLabel} · ${item.modifiedLabel}"
                        } else {
                            "${item.sizeLabel} · ${item.modifiedLabel} · ${item.extension.ifBlank { "FILE" }}"
                        }
                        OrbynFileRow(
                            item = item,
                            subtitle = subtitle,
                            selectMode = explorerState.isSelectMode,
                            selected = item.id in explorerState.selectedIds,
                            onClick = { if (explorerState.isSelectMode) onToggleItemSelected(item.id) else onOpenItem(item) },
                            onMoreClick = { onMoreClick(item) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onFabClick,
            containerColor = ext.electricViolet,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 92.dp)
                .testTag("explorer_fab"),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_create_new), modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun ExplorerGridTile(item: OrbynItem, selectMode: Boolean, selected: Boolean, onClick: () -> Unit) {
    val ext = OrbynThemeTokens.colors
    val (icon, tint) = itemVisualStyle(item)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (item.isFolder) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (selected) ext.electricViolet else ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                }
                if (selectMode) {
                    Checkbox(checked = selected, onCheckedChange = { onClick() }, colors = CheckboxDefaults.colors(checkedColor = ext.electricViolet))
                } else if (item.isBookmarked) {
                    Icon(Icons.Rounded.Star, contentDescription = "Bookmarked", tint = ext.cyanPulse, modifier = Modifier.size(16.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (item.isFolder) item.sizeLabel else "${item.sizeLabel} · ${item.extension}", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
