package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DuplicateSet
import com.example.data.FileCategory
import com.example.data.OrbynDataState
import com.example.data.OrbynFileEngine
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.ui.components.OrbynFileRow
import com.example.ui.components.accentColorFor
import com.example.ui.components.spaceIconFor
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    dataState: OrbynDataState,
    onOpenSearch: () -> Unit,
    onOpenExplorerRoot: () -> Unit,
    onOpenMountedFolder: () -> Unit,
    onMountSafFolder: () -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenSpaces: () -> Unit,
    onOpenSpace: (String) -> Unit,
    onOpenFile: (OrbynItem) -> Unit,
    onFileMoreClick: (OrbynItem) -> Unit,
    onQuickCreateFolder: () -> Unit,
    onQuickPickPhotos: () -> Unit,
    onQuickImport: () -> Unit,
    onQuickNewSpace: () -> Unit,
    onScanDuplicates: () -> Unit,
    onCleanDuplicateSet: (DuplicateSet) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    var showDuplicateDialog by remember { mutableStateOf(false) }

    val greeting = remember(dataState.userName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val part = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
        "$part, ${dataState.userName}"
    }

    val recentFiles = remember(dataState.items) {
        dataState.items
            .filter { !it.isFolder }
            .sortedByDescending { it.modifiedMillis }
            .take(5)
    }
    val recentSpaces = remember(dataState.spaces) { dataState.spaces.take(2) }

    // Real category counts from indexed files
    val categoryCounts = remember(dataState.items) {
        val files = dataState.items.filter { !it.isFolder }
        FileCategory.entries.associateWith { cat -> files.count { it.category == cat } }
    }

    val totalIdx = dataState.storage.totalIndexedBytes.coerceAtLeast(1L).toFloat()
    val mediaWeight = (dataState.storage.mediaBytes / totalIdx).coerceIn(0f, 1f)
    val docsWeight = (dataState.storage.docsBytes / totalIdx).coerceIn(0f, 1f)
    val otherWeight = (dataState.storage.otherBytes / totalIdx).coerceIn(0f, 1f)
    val barEmpty = (1f - (mediaWeight + docsWeight + otherWeight)).coerceAtLeast(0.01f)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Greeting & Real Index Status
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (dataState.isScanning) {
                                "Scanning device storage…"
                            } else {
                                "${dataState.indexedFileCount} files indexed · ${dataState.safFolders.size} SAF mounted"
                            },
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, ext.borderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = ext.success, modifier = Modifier.size(14.dp))
                            Text(stringResource(R.string.saf_badge), style = MaterialTheme.typography.labelSmall, color = ext.success)
                        }
                    }
                }
            }

            // Global Search Bar Trigger
            item {
                Surface(
                    onClick = onOpenSearch,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("home_search_bar"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Text(
                            text = stringResource(R.string.search_placeholder_home),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Outlined.Terminal, contentDescription = null, tint = ext.cyanPulse, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Real Storage Overview Card
            item {
                val st = dataState.storage
                Surface(
                    onClick = onOpenExplorerRoot,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Outlined.Smartphone, contentDescription = null, tint = ext.cyanPulse, modifier = Modifier.size(22.dp))
                                Column {
                                    Text("Device Storage", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = String.format(Locale.US, "%.1f GB used of %.1f GB", st.deviceUsedGb, st.deviceTotalGb),
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text("${st.usedPercent}%", style = MaterialTheme.typography.labelLarge, color = ext.cyanPulse)
                        }

                        // Real Workspace Breakdown Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (mediaWeight > 0f) Box(Modifier.weight(mediaWeight.coerceAtLeast(0.02f)).height(10.dp).background(ext.electricViolet))
                            if (docsWeight > 0f) Box(Modifier.weight(docsWeight.coerceAtLeast(0.02f)).height(10.dp).background(ext.cobaltBlue))
                            if (otherWeight > 0f) Box(Modifier.weight(otherWeight.coerceAtLeast(0.02f)).height(10.dp).background(ext.cyanPulse))
                            Spacer(Modifier.weight(barEmpty))
                        }

                        Text(
                            text = "Indexed workspace: ${OrbynFileEngine.formatFileSize(st.totalIndexedBytes)} · Free on device: ${String.format(Locale.US, "%.1f GB", st.deviceFreeGb)}",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (dataState.safFolders.isEmpty()) onMountSafFolder() else onOpenMountedFolder() }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = ext.cobaltBlue, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (dataState.safFolders.isEmpty()) "Mount external folder (SAF)" else dataState.safFolders.first().displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = if (dataState.safFolders.isEmpty()) "Connect" else "${dataState.safFolders.size} mounted",
                                style = MonoSmallStyle,
                                color = ext.cyanPulse,
                            )
                        }
                    }
                }
            }

            // Quick Actions (all real!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.section_quick_actions).uppercase(Locale.US), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickActionTile("Folder", Icons.Outlined.CreateNewFolder, ext.electricViolet, onQuickCreateFolder, Modifier.weight(1f))
                        QuickActionTile("Photos", Icons.Outlined.PhotoLibrary, ext.cobaltBlue, onQuickPickPhotos, Modifier.weight(1f))
                        QuickActionTile("Import", Icons.Outlined.Download, ext.cyanPulse, onQuickImport, Modifier.weight(1f))
                        QuickActionTile("Space", Icons.Outlined.Workspaces, ext.electricViolet, onQuickNewSpace, Modifier.weight(1f))
                    }
                }
            }

            // Real Categories Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.section_categories).uppercase(Locale.US), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CategoryCard("Downloads", categoryCounts[FileCategory.DOWNLOADS] ?: 0, Icons.Outlined.FolderZip, ext.cobaltBlue, { onOpenCategory(FileCategory.DOWNLOADS) }, Modifier.weight(1f))
                        CategoryCard("Documents", categoryCounts[FileCategory.DOCUMENTS] ?: 0, Icons.Outlined.Description, ext.electricViolet, { onOpenCategory(FileCategory.DOCUMENTS) }, Modifier.weight(1f))
                        CategoryCard("Images", categoryCounts[FileCategory.IMAGES] ?: 0, Icons.Outlined.Image, ext.cyanPulse, { onOpenCategory(FileCategory.IMAGES) }, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CategoryCard("Videos", categoryCounts[FileCategory.VIDEOS] ?: 0, Icons.Outlined.Movie, ext.electricViolet, { onOpenCategory(FileCategory.VIDEOS) }, Modifier.weight(1f))
                        CategoryCard("Audio", categoryCounts[FileCategory.AUDIO] ?: 0, Icons.Outlined.GraphicEq, ext.cobaltBlue, { onOpenCategory(FileCategory.AUDIO) }, Modifier.weight(1f))
                        CategoryCard("Archives", categoryCounts[FileCategory.ARCHIVES] ?: 0, Icons.Outlined.Archive, ext.cyanPulse, { onOpenCategory(FileCategory.ARCHIVES) }, Modifier.weight(1f))
                    }
                }
            }

            // Recent Spaces from SQLite
            if (recentSpaces.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.section_recent_spaces).uppercase(Locale.US), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "View all",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.cyanPulse,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onOpenSpaces).padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentSpaces.forEach { space ->
                                val preview = when {
                                    space.linkedItemIds.isNotEmpty() -> dataState.items.firstOrNull { it.id == space.linkedItemIds.first() }?.name ?: "${space.linkedItemIds.size} linked"
                                    space.notes.isNotEmpty() -> space.notes.first().title
                                    else -> space.tags.firstOrNull() ?: "Empty Space"
                                }
                                HomeSpaceCard(space, preview, { onOpenSpace(space.id) }, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Real Recent Files
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.section_recent_files).uppercase(Locale.US), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("By modified date", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (recentFiles.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, ext.borderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("No files indexed yet", style = MaterialTheme.typography.titleMedium)
                            Text("Tap Import or Photos above to add real files to your device workspace.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(recentFiles, key = { it.id }) { file ->
                    OrbynFileRow(
                        item = file,
                        subtitle = "${file.sizeLabel} · ${file.modifiedLabel} · ${file.sourceLabel}",
                        onClick = { onOpenFile(file) },
                        onMoreClick = { onFileMoreClick(file) },
                    )
                }
            }

            // Real SHA-256 Duplicate Detector Card
            item {
                val dupCount = dataState.totalDuplicateCount
                val reclaim = OrbynFileEngine.formatFileSize(dataState.totalReclaimableBytes)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CleaningServices,
                            contentDescription = null,
                            tint = if (dupCount > 0) ext.warning else ext.success,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (dupCount > 0) "$dupCount duplicate files found" else "No duplicate files detected",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (dupCount > 0) "$reclaim reclaimable (SHA-256 verified)" else "Tap Scan to verify local files",
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            onClick = { if (dupCount > 0) showDuplicateDialog = true else onScanDuplicates() },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = if (dupCount > 0) "Review" else "Scan",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDuplicateDialog && dataState.duplicates.isNotEmpty()) {
        val firstSet = dataState.duplicates.first()
        AlertDialog(
            onDismissRequest = { showDuplicateDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Byte-identical duplicates", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SHA-256: ${firstSet.hash.take(16)}… · Keeping oldest original (${firstSet.items.first().name}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    firstSet.items.forEachIndexed { idx, dupItem ->
                        Text(
                            text = if (idx == 0) "KEEP · ${dupItem.name}" else "DELETE · ${dupItem.name}",
                            style = MonoSmallStyle,
                            color = if (idx == 0) ext.success else MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDuplicateDialog = false
                        onCleanDuplicateSet(firstSet)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.electricViolet),
                ) {
                    Text("Clean ${OrbynFileEngine.formatFileSize(firstSet.reclaimableBytes)}", color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showDuplicateDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun QuickActionTile(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, OrbynThemeTokens.colors.borderSubtle),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

@Composable
private fun CategoryCard(title: String, count: Int, icon: ImageVector, tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, OrbynThemeTokens.colors.borderSubtle),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$count", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HomeSpaceCard(space: OrbynSpace, previewName: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = accentColorFor(space.accentKind)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, OrbynThemeTokens.colors.borderSubtle),
        modifier = modifier.height(104.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Icon(spaceIconFor(space.iconKey), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                Text("${space.linkedItemIds.size}", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(space.shortName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(previewName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
