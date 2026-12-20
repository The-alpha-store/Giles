package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OrbynFileEngine
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.data.PreviewKind
import com.example.ui.components.accentColorFor
import com.example.ui.components.fileTypeVisuals
import com.example.ui.screens.viewers.ApkInstallerCard
import com.example.ui.screens.viewers.ArchiveViewerCard
import com.example.ui.screens.viewers.AudioPlayerCard
import com.example.ui.screens.viewers.ImageViewerCard
import com.example.ui.screens.viewers.OfficeDocumentViewerCard
import com.example.ui.screens.viewers.PdfViewerCard
import com.example.ui.screens.viewers.TextDocumentViewerCard
import com.example.ui.screens.viewers.VideoPlayerCard
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun FileDetailsScreen(
    item: OrbynItem,
    fileEngine: OrbynFileEngine,
    connectedSpaces: List<OrbynSpace>,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenExternal: () -> Unit,
    onMoveClick: () -> Unit,
    onSpaceClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onSaveText: (String) -> Unit,
    onExtractArchive: () -> Unit,
    onOpenSpace: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    var sha256 by remember(item.id) { mutableStateOf("Calculating…") }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Details, 1 = JSON, 2 = Spaces
    var forceTextMode by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id, item.modifiedMillis) {
        sha256 = withContext(Dispatchers.IO) {
            runCatching { fileEngine.computeSha256(item) }.getOrDefault("Unavailable")
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${item.previewKind.label} · ${item.sizeLabel} · ${item.accessLabel}",
                    style = MonoSmallStyle,
                    color = if (item.isWritable) ext.emeraldPulse else ext.amberWarning,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggleBookmark) {
                Icon(
                    if (item.isBookmarked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Bookmark",
                    tint = if (item.isBookmarked) ext.amberWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Outlined.Share, contentDescription = "Share", tint = ext.emeraldPulse)
            }
        }
        HorizontalDivider(color = ext.borderSubtle)

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Full Native In-App Viewer / Installer
                item {
                    when {
                        forceTextMode -> TextDocumentViewerCard(item, fileEngine, onSaveText)
                        item.previewKind == PreviewKind.APK -> ApkInstallerCard(
                            item = item,
                            fileEngine = fileEngine,
                            onOpenExternal = onOpenExternal,
                            onExtractArchive = onExtractArchive,
                            onToast = onToast,
                        )
                        item.previewKind == PreviewKind.IMAGE -> ImageViewerCard(item)
                        item.previewKind == PreviewKind.AUDIO -> AudioPlayerCard(item)
                        item.previewKind == PreviewKind.VIDEO -> VideoPlayerCard(item, onOpenExternal)
                        item.previewKind == PreviewKind.PDF -> PdfViewerCard(item)
                        item.previewKind == PreviewKind.DOCUMENT -> OfficeDocumentViewerCard(
                            item = item,
                            fileEngine = fileEngine,
                            onOpenExternal = onOpenExternal,
                            onExtractArchive = onExtractArchive,
                            onToast = onToast,
                        )
                        item.previewKind == PreviewKind.ARCHIVE -> ArchiveViewerCard(
                            item = item,
                            fileEngine = fileEngine,
                            onExtractAll = onExtractArchive,
                            onToast = onToast,
                        )
                        item.previewKind == PreviewKind.CODE -> TextDocumentViewerCard(item, fileEngine, onSaveText)
                        else -> GenericUnknownFileCard(
                            item = item,
                            onOpenExternal = onOpenExternal,
                            onOpenAsText = { forceTextMode = true },
                        )
                    }
                }

                // Action Row
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenExternal,
                            colors = ButtonDefaults.buttonColors(containerColor = ext.emeraldPulse, contentColor = Color(0xFF041F14)),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Open Externally")
                        }
                        IconActionPill(Icons.AutoMirrored.Outlined.DriveFileMove, "Move", item.isWritable, ext.cyanPulse, onMoveClick)
                        IconActionPill(Icons.Outlined.Workspaces, "Space", true, ext.electricViolet, onSpaceClick)
                        IconActionPill(Icons.Outlined.DeleteOutline, "Delete", item.isWritable, ext.dangerRed, onDeleteClick)
                    }
                }

                // Tab Switcher: Details | JSON | Spaces
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Details", "JSON Inspector", "Spaces (${connectedSpaces.size})").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Surface(
                                onClick = { activeTab = idx },
                                shape = CircleShape,
                                color = if (selected) ext.emeraldPulse.copy(alpha = 0.16f) else ext.glassSurface,
                                border = BorderStroke(1.dp, if (selected) ext.emeraldPulse else ext.borderSubtle),
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (selected) ext.emeraldPulse else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                when (activeTab) {
                    0 -> item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ext.glassSurface,
                            border = BorderStroke(1.dp, ext.borderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                DetailMetaRow("Volume", item.sourceLabel)
                                DetailMetaRow("Location", item.fullPath)
                                DetailMetaRow("Size", "${item.sizeLabel} (${item.sizeBytes} B)")
                                DetailMetaRow("MIME Type", item.mimeType)
                                DetailMetaRow("Permissions", if (item.isWritable) "Read / Write (${item.accessLabel})" else "Read-only (${item.accessLabel})")
                                DetailMetaRow("Modified", item.modifiedDateFull)
                                HorizontalDivider(color = ext.borderSubtle)
                                Text("SHA-256 Digest", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(sha256, style = MonoSmallStyle.copy(fontSize = 10.5.sp), color = ext.emeraldPulse)
                            }
                        }
                    }

                    1 -> item {
                        val json = """{
  "name": "${item.name}",
  "volume": "${item.sourceLabel}",
  "kind": "${item.volumeKind.name}",
  "viewer": "${item.previewKind.name}",
  "path": "${item.fullPath}",
  "size_bytes": ${item.sizeBytes},
  "mime": "${item.mimeType}",
  "writable": ${item.isWritable},
  "modified": "${item.modifiedDateFull}",
  "sha256": "$sha256"
}"""
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, ext.emeraldPulse.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = json,
                                style = MonoSmallStyle.copy(fontSize = 11.5.sp, lineHeight = 17.sp),
                                color = ext.emeraldPulse,
                                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(16.dp),
                            )
                        }
                    }

                    else -> item {
                        if (connectedSpaces.isEmpty()) {
                            Text(
                                "Not linked to any Space yet. Tap Space above to organize non-destructively.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                connectedSpaces.forEach { sp ->
                                    val c = accentColorFor(sp.accentKind)
                                    Surface(
                                        onClick = { onOpenSpace(sp.id) },
                                        shape = CircleShape,
                                        color = c.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, c),
                                    ) {
                                        Text(sp.name, style = MaterialTheme.typography.labelMedium, color = c, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenericUnknownFileCard(
    item: OrbynItem,
    onOpenExternal: () -> Unit,
    onOpenAsText: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val (icon, tint) = fileTypeVisuals(item)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.glassSurface,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(34.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.mimeType.ifBlank { "application/octet-stream" }, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenAsText,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.cyanPulse, contentColor = Color(0xFF031B11)),
                    modifier = Modifier.weight(1f),
                ) { Text("View as Text") }
                Button(
                    onClick = onOpenExternal,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.emeraldPulse, contentColor = Color(0xFF031B11)),
                    modifier = Modifier.weight(1f),
                ) { Text("Open App") }
            }
        }
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MonoSmallStyle.copy(fontSize = 11.5.sp), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun IconActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val color = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = ext.glassSurface,
        border = BorderStroke(1.dp, ext.borderSubtle),
    ) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
        }
    }
}
