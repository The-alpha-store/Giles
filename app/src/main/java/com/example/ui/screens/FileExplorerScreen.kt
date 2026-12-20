package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FileCategory
import com.example.data.OrbynItem
import com.example.data.OrbynThumbnailCache
import com.example.data.PreviewKind
import com.example.data.StorageVolumeInfo
import com.example.data.StorageVolumeKind
import com.example.ui.ClipboardState
import com.example.ui.ExplorerUiState
import com.example.ui.components.fileTypeVisuals
import com.example.ui.components.OrbynFileRow
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import java.io.File

@Composable
fun FileExplorerScreen(
    explorerState: ExplorerUiState,
    activeVolume: StorageVolumeInfo,
    volumes: List<StorageVolumeInfo>,
    items: List<OrbynItem>,
    clipboard: ClipboardState,
    onSelectVolume: (StorageVolumeInfo) -> Unit,
    onNavigatePath: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onFilterChange: (String) -> Unit,
    onToggleViewMode: () -> Unit,
    onCycleSort: () -> Unit,
    onCycleTypeFilter: () -> Unit,
    onToggleHidden: () -> Unit,
    onToggleSelectMode: () -> Unit,
    onToggleItemSelected: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onCopySelected: () -> Unit,
    onCutSelected: () -> Unit,
    onPasteHere: () -> Unit,
    onClearClipboard: () -> Unit,
    onGrantAllFilesAccess: () -> Unit,
    onMountSafFolder: () -> Unit,
    onOpenItem: (OrbynItem) -> Unit,
    onMoreClick: (OrbynItem) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val canGoUp = explorerState.currentPath.isNotBlank() && explorerState.currentPath != activeVolume.rootPath
    val breadcrumbs = remember(activeVolume, explorerState.currentPath) {
        if (activeVolume.kind == StorageVolumeKind.SAF) {
            listOf(activeVolume.label to activeVolume.rootPath)
        } else {
            val root = activeVolume.rootPath.trimEnd('/')
            val rel = explorerState.currentPath.removePrefix(root).trim('/')
            val crumbs = mutableListOf(activeVolume.kind.shortLabel to activeVolume.rootPath)
            if (rel.isNotEmpty()) {
                var acc = root
                rel.split('/').filter { it.isNotBlank() }.forEach { seg ->
                    acc = "$acc/$seg"
                    crumbs.add(seg to acc)
                }
            }
            crumbs
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Volume Switcher Pills (Internal, SD Card, USB, Vault, SAF, System RO)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                volumes.forEach { vol ->
                    val selected = vol.id == activeVolume.id
                    val icon = when (vol.kind) {
                        StorageVolumeKind.SD_CARD -> Icons.Outlined.SdStorage
                        StorageVolumeKind.USB -> Icons.Outlined.Usb
                        StorageVolumeKind.SYSTEM_RO -> Icons.Outlined.Lock
                        StorageVolumeKind.SAF -> Icons.Outlined.FolderOpen
                        else -> Icons.Outlined.Storage
                    }
                    Surface(
                        onClick = { onSelectVolume(vol) },
                        shape = CircleShape,
                        color = if (selected) ext.emeraldPulse.copy(alpha = 0.16f) else ext.glassSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) ext.emeraldPulse else if (vol.needsPermission) ext.amberWarning.copy(alpha = 0.5f) else ext.borderSubtle,
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = if (selected) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                vol.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                color = if (selected) ext.emeraldPulse else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            if (!vol.isWritable && !vol.needsPermission) {
                                Text("RO", style = MonoSmallStyle.copy(fontSize = 9.sp), color = ext.amberWarning)
                            }
                        }
                    }
                }
            }

            // Breadcrumbs + Back Arrow + Multi-select Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (canGoUp) {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Up folder", tint = ext.emeraldPulse, modifier = Modifier.size(20.dp))
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    breadcrumbs.forEachIndexed { idx, (label, path) ->
                        val isLast = idx == breadcrumbs.lastIndex
                        Surface(
                            onClick = { onNavigatePath(path) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isLast) ext.emeraldPulse.copy(alpha = 0.14f) else Color.Transparent,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(
                                text = label,
                                style = MonoSmallStyle.copy(
                                    fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isLast) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        if (!isLast) {
                            Text("/", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Clipboard Paste Banner (supports cross-volume Internal <-> SD <-> Vault <-> SAF!)
            if (clipboard.isNotEmpty) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ext.emeraldPulse.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ext.emeraldPulse.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = null, tint = ext.emeraldPulse, modifier = Modifier.size(18.dp))
                            Text(
                                "${if (clipboard.isCut) "Cut" else "Copied"} ${clipboard.items.size} item(s)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onPasteHere, enabled = activeVolume.isWritable) {
                                Text("Paste here", color = if (activeVolume.isWritable) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = onClearClipboard) {
                                Icon(Icons.Outlined.Close, contentDescription = "Cancel clipboard", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Inline Filter + Toolbar Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.glassSurface,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier.weight(1f).height(44.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (explorerState.directoryFilter.isEmpty()) {
                                Text(
                                    if (explorerState.categoryFilter == FileCategory.ALL) "Filter folder…" else "Filtering ${explorerState.categoryFilter.label}…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = explorerState.directoryFilter,
                                onValueChange = onFilterChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(ext.emeraldPulse),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                IconButton(onClick = onToggleViewMode) {
                    Icon(
                        if (explorerState.isGridMode) Icons.Outlined.ViewList else Icons.Outlined.GridView,
                        contentDescription = "Toggle list or grid",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onToggleSelectMode) {
                    Icon(
                        Icons.Outlined.Checklist,
                        contentDescription = "Multi-select",
                        tint = if (explorerState.isSelectMode) ext.emeraldPulse else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Sort, Type, Hidden Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterMiniChip(Icons.AutoMirrored.Outlined.Sort, explorerState.sortMode.label, false, onCycleSort)
                FilterMiniChip(Icons.Outlined.FilterList, explorerState.categoryFilter.label, explorerState.categoryFilter != FileCategory.ALL, onCycleTypeFilter)
                FilterMiniChip(
                    if (explorerState.isGridMode) Icons.Outlined.GridView else Icons.Outlined.ViewList,
                    if (explorerState.isGridMode) "Thumbnails ON" else "Thumbnails",
                    explorerState.isGridMode,
                    onToggleViewMode,
                )
                FilterMiniChip(
                    if (explorerState.showHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    if (explorerState.showHidden) "Dotfiles ON" else "Dotfiles OFF",
                    explorerState.showHidden,
                    onToggleHidden,
                )
            }

            // Multi-select Action Bar
            if (explorerState.isSelectMode && explorerState.selectedIds.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, ext.emeraldPulse.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${explorerState.selectedIds.size} selected", style = MonoSmallStyle, color = ext.emeraldPulse)
                        Row {
                            TextButton(onClick = onCopySelected) { Text("Copy") }
                            TextButton(onClick = onCutSelected) { Text("Cut") }
                            IconButton(onClick = onDeleteSelected) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete selected", tint = ext.dangerRed, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            // Main Content
            when {
                activeVolume.needsPermission && explorerState.categoryFilter == FileCategory.ALL -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ext.amberWarning.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, ext.amberWarning.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.Security, contentDescription = null, tint = ext.amberWarning, modifier = Modifier.size(36.dp))
                            Text("Permission required for ${activeVolume.label}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Android requires All Files Access (or a mounted SAF folder) to browse and modify ${activeVolume.rootPath}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onGrantAllFilesAccess,
                                    colors = ButtonDefaults.buttonColors(containerColor = ext.amberWarning, contentColor = Color(0xFF1A1000)),
                                ) { Text("Grant Access") }
                                Button(
                                    onClick = onMountSafFolder,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurface),
                                ) { Text("Mount SAF") }
                            }
                        }
                    }
                }

                explorerState.isLoading -> {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ext.emeraldPulse)
                    }
                }

                items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                            Text("Folder is empty", style = MaterialTheme.typography.titleMedium)
                            Text("Tap + to create folders, files, or import.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                explorerState.isGridMode -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(146.dp),
                        contentPadding = PaddingValues(bottom = 128.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        gridItems(items, key = { it.id }) { item ->
                            val selected = item.id in explorerState.selectedIds
                            OrbynThumbnailGridCard(
                                item = item,
                                isSelected = selected,
                                showCheckbox = explorerState.isSelectMode,
                                onClick = {
                                    if (explorerState.isSelectMode) onToggleItemSelected(item.id) else onOpenItem(item)
                                },
                                onMoreClick = { onMoreClick(item) },
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 128.dp, top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(items, key = { it.id }) { item ->
                            OrbynFileRow(
                                item = item,
                                onClick = { onOpenItem(item) },
                                onMoreClick = { onMoreClick(item) },
                                isSelected = item.id in explorerState.selectedIds,
                                showCheckbox = explorerState.isSelectMode,
                                onToggleCheck = { onToggleItemSelected(item.id) },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onFabClick,
            containerColor = ext.emeraldPulse,
            contentColor = Color(0xFF042215),
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 108.dp)
                .testTag("explorer_fab"),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Create folder or import file")
        }
    }
}

@Composable
private fun FilterMiniChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) ext.emeraldPulse.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (active) ext.emeraldPulse else ext.borderSubtle),
        modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = null, tint = if (active) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            Text(label, style = MonoSmallStyle.copy(fontSize = 11.sp), color = if (active) ext.emeraldPulse else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun OrbynThumbnailGridCard(
    item: OrbynItem,
    isSelected: Boolean,
    showCheckbox: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val context = LocalContext.current
    val (icon, tint) = fileTypeVisuals(item)
    val shouldLoad = !item.isFolder && item.previewKind in setOf(
        PreviewKind.IMAGE,
        PreviewKind.VIDEO,
        PreviewKind.AUDIO,
        PreviewKind.PDF,
        PreviewKind.APK,
        PreviewKind.CODE,
    )

    var thumbBitmap by remember(item.id, item.modifiedMillis) {
        mutableStateOf(if (shouldLoad) OrbynThumbnailCache.peekBitmap(item, 280) else null)
    }
    var videoDuration by remember(item.id) {
        mutableStateOf(if (item.previewKind == PreviewKind.VIDEO) OrbynThumbnailCache.peekDuration(item) else null)
    }
    var textSnippet by remember(item.id, item.modifiedMillis) {
        mutableStateOf(if (item.previewKind == PreviewKind.CODE) OrbynThumbnailCache.peekSnippet(item) else null)
    }

    LaunchedEffect(item.id, item.modifiedMillis, shouldLoad) {
        if (shouldLoad && thumbBitmap == null && (item.previewKind != PreviewKind.CODE || textSnippet == null)) {
            val res = OrbynThumbnailCache.load(context, item, targetPx = 280, includeTextSnippet = item.previewKind == PreviewKind.CODE)
            if (res.bitmap != null) thumbBitmap = res.bitmap
            if (res.videoDurationLabel != null) videoDuration = res.videoDurationLabel
            if (res.textSnippet != null) textSnippet = res.textSnippet
        }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) ext.emeraldPulse.copy(alpha = 0.14f) else ext.glassSurface,
        border = BorderStroke(1.dp, if (isSelected) ext.emeraldPulse else ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            // Visual Thumbnail Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.22f)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(tint.copy(alpha = 0.16f), MaterialTheme.colorScheme.surfaceContainerLowest),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = thumbBitmap
                when {
                    bmp != null -> {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = item.name,
                            contentScale = if (item.previewKind == PreviewKind.APK) ContentScale.Fit else ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (item.previewKind == PreviewKind.APK) 18.dp else 0.dp),
                        )
                        if (item.previewKind == PreviewKind.VIDEO || item.previewKind == PreviewKind.AUDIO) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .border(1.dp, ext.emeraldPulse.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    item.previewKind == PreviewKind.CODE && !textSnippet.isNullOrBlank() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = textSnippet!!,
                                style = MonoSmallStyle.copy(fontSize = 9.sp, lineHeight = 12.sp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tint.copy(alpha = 0.16f))
                                .border(1.dp, tint.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
                        }
                    }
                }

                // Format pill badge (top-left)
                if (!item.isFolder && item.extension.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                    ) {
                        Text(
                            text = item.extension.take(5),
                            style = MonoSmallStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = if (item.previewKind == PreviewKind.APK) ext.emeraldPulse else Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }

                // Selection indicator (top-right)
                if (showCheckbox) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = if (isSelected) "Selected" else "Not selected",
                        tint = if (isSelected) ext.emeraldPulse else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                    )
                }

                // Video duration badge (bottom-right)
                if (!videoDuration.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                    ) {
                        Text(
                            text = videoDuration!!,
                            style = MonoSmallStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // Metadata footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.sizeLabel,
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        Icons.Outlined.MoreVert,
                        contentDescription = "More options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
