package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.AccentKind
import com.example.data.MountedSafFolder
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.data.StorageBreakdown
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import java.util.Locale

enum class OrbynTab(val route: String, val labelRes: Int) {
    HOME("home", R.string.nav_home),
    EXPLORE("explore", R.string.nav_explore),
    SPACES("spaces", R.string.nav_spaces),
    GRAPH("graph", R.string.nav_graph),
    ACTIVITY("activity", R.string.nav_activity),
}

@Composable
fun accentColorFor(kind: AccentKind): Color {
    val ext = OrbynThemeTokens.colors
    return when (kind) {
        AccentKind.VIOLET -> ext.electricViolet
        AccentKind.COBALT -> ext.cobaltBlue
        AccentKind.CYAN -> ext.cyanPulse
    }
}

fun spaceIconFor(iconKey: String): ImageVector = when (iconKey) {
    "school" -> Icons.Outlined.School
    "folder_shared" -> Icons.Outlined.FolderShared
    "science" -> Icons.Outlined.Science
    "business_center" -> Icons.Outlined.BusinessCenter
    else -> Icons.Outlined.Workspaces
}

@Composable
fun itemVisualStyle(item: OrbynItem): Pair<ImageVector, Color> {
    val ext = OrbynThemeTokens.colors
    if (item.isFolder) {
        return if (item.isHidden) {
            Icons.Outlined.FolderOff to MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            Icons.Rounded.Folder to ext.cobaltBlue
        }
    }
    return when (item.extension.uppercase(Locale.US)) {
        "KT", "KTS", "JAVA", "JSON", "XML", "PY", "JS", "TS", "HTML", "CSS" -> Icons.Outlined.Code to ext.electricViolet
        "SQL", "DB", "CSV" -> Icons.Outlined.Storage to ext.cyanPulse
        "PDF" -> Icons.Outlined.PictureAsPdf to ext.cobaltBlue
        "PNG", "JPG", "JPEG", "WEBP", "GIF" -> Icons.Outlined.Image to ext.cyanPulse
        "DOCX", "DOC", "TXT", "MD", "LOG" -> Icons.Outlined.Article to ext.cobaltBlue
        "MP3", "WAV", "M4A", "OGG", "FLAC" -> Icons.Outlined.GraphicEq to ext.electricViolet
        "MP4", "MKV", "MOV", "WEBM" -> Icons.Outlined.Movie to ext.electricViolet
        "ZIP", "BAK", "7Z", "TAR", "GZ" -> Icons.Outlined.Archive to ext.cyanPulse
        else -> Icons.Outlined.Description to ext.cobaltBlue
    }
}

@Composable
fun OrbynTopBar(
    userInitials: String,
    onOpenCommandSearch: () -> Unit,
    onOpenProfileSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.electricViolet),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewInAr,
                            contentDescription = stringResource(R.string.cd_brand_logo),
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.brand_orbyn),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(1.dp, ext.borderSubtle, CircleShape)
                            .clickable(onClick = onOpenCommandSearch)
                            .testTag("topbar_command_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = stringResource(R.string.cd_ai_command),
                            tint = ext.cyanPulse,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, ext.borderSubtle, CircleShape)
                            .clickable(onClick = onOpenProfileSettings)
                            .testTag("topbar_profile_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = userInitials,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)
        }
    }
}

@Composable
fun OrbynBottomNavBar(
    currentTab: OrbynTab,
    onSelectTab: (OrbynTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    Surface(
        color = ext.navSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OrbynTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val icon = when (tab) {
                        OrbynTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                        OrbynTab.EXPLORE -> if (selected) Icons.Rounded.FolderOpen else Icons.Outlined.FolderOpen
                        OrbynTab.SPACES -> if (selected) Icons.Rounded.Workspaces else Icons.Outlined.Workspaces
                        OrbynTab.GRAPH -> if (selected) Icons.Rounded.Hub else Icons.Outlined.Hub
                        OrbynTab.ACTIVITY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
                    }
                    val tint = if (selected) MaterialTheme.colorScheme.primary else ext.mutedSlate
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 4.dp)
                            .testTag("nav_${tab.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) ext.electricViolet.copy(alpha = 0.22f) else Color.Transparent
                                )
                                .padding(horizontal = 14.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = stringResource(tab.labelRes),
                                tint = tint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OrbynFileRow(
    item: OrbynItem,
    subtitle: String,
    selectMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val (icon, tint) = itemVisualStyle(item)
    val containerColor = if (item.isFolder) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = if (selected) ext.electricViolet else ext.borderSubtle

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("item_row_${item.name}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = if (onMoreClick != null) 2.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (selectMode) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = { onClick() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = ext.electricViolet,
                        uncheckedColor = ext.mutedSlate,
                    ),
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.isBookmarked) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Bookmarked",
                    tint = ext.cyanPulse,
                    modifier = Modifier.size(16.dp),
                )
            }
            if (onMoreClick != null) {
                IconButton(onClick = onMoreClick) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Options for ${item.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileContextBottomSheet(
    item: OrbynItem,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onAddSpace: () -> Unit,
    onArchiveOrExtract: () -> Unit,
    onProperties: () -> Unit,
    onDelete: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.sizeLabel} · ${if (item.isFolder) "Folder" else item.mimeType}",
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SheetActionTile("Copy", Icons.Outlined.ContentCopy, MaterialTheme.colorScheme.onSurface, onCopy, Modifier.weight(1f))
                SheetActionTile("Move", Icons.Outlined.DriveFileMove, MaterialTheme.colorScheme.onSurface, onMove, Modifier.weight(1f))
                SheetActionTile("Rename", Icons.Outlined.Edit, MaterialTheme.colorScheme.onSurface, onRename, Modifier.weight(1f))
                SheetActionTile("Share", Icons.Outlined.Share, MaterialTheme.colorScheme.onSurface, onShare, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SheetActionTile("Add Space", Icons.Outlined.Workspaces, ext.electricViolet, onAddSpace, Modifier.weight(1f))
                SheetActionTile(
                    if (item.extension.equals("ZIP", ignoreCase = true)) "Extract" else "Zip",
                    Icons.Outlined.Archive,
                    ext.cyanPulse,
                    onArchiveOrExtract,
                    Modifier.weight(1f),
                )
                SheetActionTile("Properties", Icons.Outlined.Info, ext.cobaltBlue, onProperties, Modifier.weight(1f))
                SheetActionTile("Delete", Icons.Outlined.Delete, MaterialTheme.colorScheme.error, onDelete, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SheetActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateActionBottomSheet(
    onDismiss: () -> Unit,
    onNewFolder: () -> Unit,
    onNewTextFile: () -> Unit,
    onImportFiles: () -> Unit,
    onMountSafFolder: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Add to workspace", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            CreateChoiceRow("New folder", "Create directory on device storage", Icons.Outlined.CreateNewFolder, ext.electricViolet, onNewFolder)
            CreateChoiceRow("New text / code file", "Create editable .md, .txt, .kt, .json, or .sql", Icons.Outlined.NoteAdd, ext.cyanPulse, onNewTextFile)
            CreateChoiceRow("Import files from device", "Copy selected files into this folder", Icons.Outlined.UploadFile, ext.cobaltBlue, onImportFiles)
            CreateChoiceRow("Mount external folder (SAF)", "Browse SD card, Downloads, or Drive", Icons.Outlined.FolderOpen, ext.success, onMountSafFolder)
        }
    }
}

@Composable
private fun CreateChoiceRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, OrbynThemeTokens.colors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun CreateFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Create folder", style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Folder name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("create_folder_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = OrbynThemeTokens.colors.electricViolet),
            ) { Text("Create", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun CreateTextFileDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, content: String) -> Unit,
) {
    var name by remember { mutableStateOf("notes.md") }
    var content by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("New text / code file", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Filename (e.g. notes.md, Main.kt)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Content") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name, content) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = OrbynThemeTokens.colors.electricViolet),
            ) { Text("Save file", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun RenameItemDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Rename item", style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("New name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onRename(name) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = OrbynThemeTokens.colors.electricViolet),
            ) { Text("Save", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun MoveItemDialog(
    item: OrbynItem,
    destinations: List<String>,
    onDismiss: () -> Unit,
    onMove: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Move ${item.name}", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                destinations.forEach { path ->
                    Surface(
                        onClick = { onMove(path) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, OrbynThemeTokens.colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.Folder, contentDescription = null, tint = OrbynThemeTokens.colors.cobaltBlue)
                            Text("Internal$path", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
fun AssignToSpaceDialog(
    item: OrbynItem,
    spaces: List<OrbynSpace>,
    onDismiss: () -> Unit,
    onSelectSpace: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Add to Space", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Original stays at ${item.sourceLabel}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                spaces.forEach { space ->
                    val linked = item.id in space.linkedItemIds
                    val color = accentColorFor(space.accentKind)
                    Surface(
                        onClick = { onSelectSpace(space.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (linked) color else OrbynThemeTokens.colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(spaceIconFor(space.iconKey), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(space.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text("${space.linkedItemIds.size} linked items", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (linked) Text("Linked", style = MonoSmallStyle, color = color)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
fun CreateSpaceDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, tags: String, accent: AccentKind) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("workspace, notes") }
    var accent by remember { mutableStateOf(AccentKind.VIOLET) }
    val ext = OrbynThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("New Space", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Space name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AccentKind.VIOLET to "Violet",
                        AccentKind.COBALT to "Cobalt",
                        AccentKind.CYAN to "Cyan",
                    ).forEach { (kind, label) ->
                        val color = accentColorFor(kind)
                        val active = accent == kind
                        Surface(
                            onClick = { accent = kind },
                            shape = CircleShape,
                            color = if (active) color.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (active) color else ext.borderSubtle),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) color else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name, tags, accent) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ext.electricViolet),
            ) { Text("Create Space", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun ItemPropertiesDialog(
    item: OrbynItem,
    sha256: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(item.name, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MetadataLine("Source", item.sourceLabel)
                MetadataLine("Path", item.parentPath)
                MetadataLine("Size", if (item.isFolder) item.sizeLabel else "${item.sizeLabel} (${item.sizeBytes} B)")
                MetadataLine("Type", if (item.isFolder) "Directory" else item.mimeType)
                MetadataLine("Modified", item.modifiedDateFull)
                MetadataLine("Access", item.accessLabel, valueColor = OrbynThemeTokens.colors.success)
                if (!item.isFolder) {
                    HorizontalDivider(thickness = 1.dp, color = OrbynThemeTokens.colors.borderSubtle)
                    Text("SHA-256", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(sha256, style = MonoSmallStyle, color = OrbynThemeTokens.colors.cyanPulse)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
fun MetadataLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MonoSmallStyle,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ProfileSettingsDialog(
    userName: String,
    isDarkTheme: Boolean,
    storage: StorageBreakdown,
    indexedCount: Int,
    safFolders: List<MountedSafFolder>,
    onUpdateUserName: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onMountSafFolder: () -> Unit,
    onUnmountSafFolder: (MountedSafFolder) -> Unit,
    onReindexNow: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    var nameDraft by remember(userName) { mutableStateOf(userName) }
    val initials = userName.trim().split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("").ifBlank { "OR" }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ext.electricViolet),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(initials, style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
                Column {
                    Text("Workspace Settings", style = MaterialTheme.typography.titleMedium)
                    Text("SQLite + Scoped SAF · Real I/O", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                contentDescription = null,
                                tint = ext.cyanPulse,
                            )
                            Column {
                                Text("Dark theme", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    if (isDarkTheme) "Midnight navy active" else "Light theme active",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(checked = isDarkTheme, onCheckedChange = { onToggleTheme() })
                    }
                }

                MetadataLine("Indexed files", "$indexedCount")
                MetadataLine(
                    "Device storage",
                    String.format(Locale.US, "%.1f / %.1f GB", storage.deviceUsedGb, storage.deviceTotalGb),
                )

                HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Mounted SAF folders", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = onMountSafFolder) { Text("+ Mount", color = ext.cyanPulse) }
                }
                if (safFolders.isEmpty()) {
                    Text(
                        "No external folders mounted yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    safFolders.forEach { mount ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(mount.displayName, style = MonoSmallStyle, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { onUnmountSafFolder(mount) }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }

                Surface(
                    onClick = onReindexNow,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, tint = ext.cyanPulse, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Re-index storage now", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameDraft.isNotBlank() && nameDraft.trim() != userName) {
                        onUpdateUserName(nameDraft)
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.electricViolet),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            ) {
                Text("Save", color = Color.White)
            }
        },
    )
}
