package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DuplicateSet
import com.example.data.FileCategory
import com.example.data.OrbynDataState
import com.example.data.OrbynFileEngine
import com.example.data.OrbynItem
import com.example.data.StorageVolumeInfo
import com.example.data.StorageVolumeKind
import com.example.ui.components.ArcGaugeCard
import com.example.ui.components.DotMatrixDistributionChart
import com.example.ui.components.OrbynFileRow
import com.example.ui.components.accentColorFor
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    dataState: OrbynDataState,
    onOpenSearch: () -> Unit,
    onOpenVolume: (StorageVolumeInfo) -> Unit,
    onOpenVolumesHub: () -> Unit,
    onOpenSpaces: () -> Unit,
    onOpenSpace: (String) -> Unit,
    onOpenTimeline: () -> Unit,
    onOpenConsole: () -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenFile: (OrbynItem) -> Unit,
    onFileMoreClick: (OrbynItem) -> Unit,
    onGrantAllFilesAccess: () -> Unit,
    onMountSafFolder: () -> Unit,
    onQuickCreateFolder: () -> Unit,
    onQuickPickPhotos: () -> Unit,
    onQuickImport: () -> Unit,
    onQuickNewSpace: () -> Unit,
    onScanDuplicates: () -> Unit,
    onCleanDuplicateSet: (DuplicateSet) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val recentFiles = remember(dataState.indexedItems) {
        dataState.indexedItems.filter { !it.isFolder }.sortedByDescending { it.modifiedMillis }.take(6)
    }
    val internalVol = remember(dataState.volumes) {
        dataState.volumes.firstOrNull { it.kind == StorageVolumeKind.INTERNAL }
    }
    val sdVol = remember(dataState.volumes) {
        dataState.volumes.firstOrNull { it.kind == StorageVolumeKind.SD_CARD || it.kind == StorageVolumeKind.USB }
    }
    val vaultVol = remember(dataState.volumes) {
        dataState.volumes.firstOrNull { it.kind == StorageVolumeKind.VAULT }
    }
    val greeting = remember(dataState.userName) {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val salutation = when {
            h < 12 -> "Good morning"
            h < 18 -> "Good afternoon"
            else -> "Good evening"
        }
        "$salutation, ${dataState.userName}"
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Greeting + live index line
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${dataState.volumes.size} volumes detected · ${dataState.indexedFileCount} indexed files · ${String.format(Locale.US, "%.1f GB free", dataState.storage.deviceFreeGb)}",
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Glass search pill + console shortcut
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onOpenSearch,
                        shape = RoundedCornerShape(16.dp),
                        color = ext.glassSurface,
                        border = BorderStroke(1.dp, ext.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("home_search_bar"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = ext.emeraldPulse, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Search files, SD card, spaces…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenConsole,
                        shape = RoundedCornerShape(16.dp),
                        color = ext.emeraldPulse.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ext.emeraldPulse.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("home_console_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Terminal, contentDescription = "Open storage console", tint = ext.emeraldPulse, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }

            // Underlined section strip inspired by AgentOS
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    HeaderTab("Overview", true) {}
                    HeaderTab("Spaces", false, onOpenSpaces)
                    HeaderTab("Volumes", false, onOpenVolumesHub)
                    HeaderTab("Timeline", false, onOpenTimeline)
                    HeaderTab("Console", false, onOpenConsole)
                }
            }

            // All Files Access CTA when not yet granted
            if (!dataState.permissionStatus.hasAllFilesAccess) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ext.amberWarning.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ext.amberWarning.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("all_files_permission_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Outlined.Security, contentDescription = null, tint = ext.amberWarning, modifier = Modifier.size(22.dp))
                                Text(
                                    "Unlock Full Device & SD Card Access",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                "Enable All Files Access to read, edit, move, zip, and delete files across /storage/emulated/0 and removable SD cards directly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onGrantAllFilesAccess,
                                    colors = ButtonDefaults.buttonColors(containerColor = ext.amberWarning, contentColor = Color(0xFF1A1000)),
                                    modifier = Modifier.weight(1f).testTag("grant_all_files_button"),
                                ) { Text("Grant Access") }
                                Button(
                                    onClick = onMountSafFolder,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurface),
                                    modifier = Modifier.weight(1f),
                                ) { Text("Mount SAF") }
                            }
                        }
                    }
                }
            }

            // 3 Side-by-Side Arc Gauges (Internal, SD Card / Vault, Indexed)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ArcGaugeCard(
                        title = "Internal",
                        primaryValue = "${dataState.storage.usedPercent}%",
                        subtitle = String.format(Locale.US, "%.1f GB free", dataState.storage.deviceFreeGb),
                        progress = dataState.storage.usedPercent / 100f,
                        accent = if (dataState.storage.usedPercent > 88) ext.amberWarning else ext.emeraldPulse,
                        onClick = { internalVol?.let(onOpenVolume) ?: onOpenVolumesHub() },
                        modifier = Modifier.weight(1f),
                    )
                    ArcGaugeCard(
                        title = if (sdVol != null) "SD Card" else "SAF / Ext",
                        primaryValue = if (sdVol != null && sdVol.totalBytes > 0L) "${sdVol.usedPercent}%" else "${dataState.safFolders.size}",
                        subtitle = when {
                            sdVol != null -> OrbynFileEngine.formatFileSize(sdVol.freeBytes) + " free"
                            else -> "Tap to mount"
                        },
                        progress = if (sdVol != null && sdVol.totalBytes > 0L) sdVol.usedPercent / 100f else (dataState.safFolders.size.coerceAtMost(4) / 4f),
                        accent = ext.cyanPulse,
                        onClick = { if (sdVol != null) onOpenVolume(sdVol) else onMountSafFolder() },
                        modifier = Modifier.weight(1f),
                    )
                    ArcGaugeCard(
                        title = "Indexed",
                        primaryValue = "${dataState.indexedFileCount}",
                        subtitle = OrbynFileEngine.formatFileSize(dataState.storage.totalIndexedBytes),
                        progress = (dataState.indexedFileCount / 500f).coerceIn(0.08f, 1f),
                        accent = ext.electricViolet,
                        onClick = { vaultVol?.let(onOpenVolume) ?: onOpenVolumesHub() },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Dot-Matrix Category Distribution Chart Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ext.glassSurface,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    "Storage Distribution",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    "Live indexed count across ${dataState.volumes.size} volumes",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (dataState.isScanning) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ext.emeraldPulse)
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = ext.emeraldPulse.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        "${dataState.indexedFileCount} files",
                                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                                        color = ext.emeraldPulse,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                        DotMatrixDistributionChart(distribution = dataState.categoryDistribution)
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionTile("Folder", Icons.Outlined.CreateNewFolder, ext.amberWarning, onQuickCreateFolder)
                    QuickActionTile("Photos", Icons.Outlined.PhotoLibrary, ext.emeraldPulse, onQuickPickPhotos)
                    QuickActionTile("Import", Icons.Outlined.UploadFile, ext.cyanPulse, onQuickImport)
                    QuickActionTile("SD / SAF", Icons.Outlined.SdStorage, ext.cobaltBlue, onMountSafFolder)
                    QuickActionTile("Space", Icons.Outlined.Workspaces, ext.electricViolet, onQuickNewSpace)
                }
            }

            // Spaces Deck
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Spaces", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    TextButton(onClick = onOpenSpaces) { Text("View all", color = ext.emeraldPulse) }
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    dataState.spaces.forEach { sp ->
                        val accent = accentColorFor(sp.accentKind)
                        Surface(
                            onClick = { onOpenSpace(sp.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = ext.glassSurface,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            modifier = Modifier.width(172.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Outlined.AutoAwesomeMosaic, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                    }
                                    Text(sp.shortName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    "${sp.linkedItemIds.size} linked · ${sp.notes.size} notes",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // SHA-256 Duplicate Review Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ext.glassSurface,
                    border = BorderStroke(1.dp, if (dataState.duplicates.isNotEmpty()) ext.amberWarning.copy(alpha = 0.45f) else ext.borderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.CleaningServices, contentDescription = null, tint = ext.amberWarning, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("Duplicate Cleaner (SHA-256)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        if (dataState.duplicates.isEmpty()) "Verify exact byte-identical files" else "${dataState.totalDuplicateCount} duplicate(s) · ${OrbynFileEngine.formatFileSize(dataState.totalReclaimableBytes)} reclaimable",
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Button(
                                onClick = onScanDuplicates,
                                colors = ButtonDefaults.buttonColors(containerColor = ext.emeraldPulse.copy(alpha = 0.16f), contentColor = ext.emeraldPulse),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) { Text(if (dataState.isScanning) "…" else "Scan") }
                        }
                        dataState.duplicates.take(2).forEach { set ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${set.items.first().name} (${set.items.size}×)",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextButton(onClick = { onCleanDuplicateSet(set) }) {
                                    Text("Clean", color = ext.amberWarning)
                                }
                            }
                        }
                    }
                }
            }

            // Category Quick Filters
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        FileCategory.DOWNLOADS,
                        FileCategory.DOCUMENTS,
                        FileCategory.IMAGES,
                        FileCategory.VIDEOS,
                        FileCategory.AUDIO,
                        FileCategory.ARCHIVES,
                        FileCategory.APKS,
                    ).forEach { cat ->
                        val count = dataState.indexedItems.count { !it.isFolder && it.category == cat }
                        Surface(
                            onClick = { onOpenCategory(cat) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, ext.borderSubtle),
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(cat.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(count.toString(), style = MonoSmallStyle.copy(fontSize = 10.sp), color = ext.emeraldPulse)
                            }
                        }
                    }
                }
            }

            // Recent Files
            item {
                Text("Recent files", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }

            if (recentFiles.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ext.glassSurface,
                        border = BorderStroke(1.dp, ext.borderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = ext.emeraldPulse, modifier = Modifier.size(32.dp))
                            Text("No indexed files yet", style = MaterialTheme.typography.titleSmall)
                            Text("Grant All Files Access or import files to populate your workspace.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(recentFiles, key = { it.id }) { file ->
                    OrbynFileRow(
                        item = file,
                        onClick = { onOpenFile(file) },
                        onMoreClick = { onFileMoreClick(file) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderTab(label: String, active: Boolean, onClick: () -> Unit) {
    val ext = OrbynThemeTokens.colors
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                modifier = Modifier
                    .width(if (active) 36.dp else 0.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(if (active) ext.emeraldPulse else Color.Transparent),
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = ext.glassSurface,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = Modifier.width(84.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}
