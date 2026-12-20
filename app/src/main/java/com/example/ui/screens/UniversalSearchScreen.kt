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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FileCategory
import com.example.data.OrbynItem
import com.example.ui.SearchResultBundle
import com.example.ui.SearchUiState
import com.example.ui.components.accentColorFor
import com.example.ui.components.fileTypeVisuals
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens

@Composable
fun UniversalSearchScreen(
    searchState: SearchUiState,
    results: SearchResultBundle,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectFilter: (FileCategory) -> Unit,
    onToggleSemantic: () -> Unit,
    onOpenItem: (OrbynItem) -> Unit,
    onOpenSpace: (String) -> Unit,
    onMountSafFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val operators = listOf("modified:last-week", "type:pdf", "type:apk", "type:md", "size:>5mb")

    Column(modifier = modifier.fillMaxSize()) {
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
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ext.glassSurface,
                border = BorderStroke(1.dp, ext.emeraldPulse.copy(alpha = 0.55f)),
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = ext.emeraldPulse, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchState.query.isEmpty()) {
                            Text("Search all volumes, SD card, spaces…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        BasicTextField(
                            value = searchState.query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(ext.emeraldPulse),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (searchState.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            IconButton(onClick = onToggleSemantic) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = "Toggle smart keyword expansion",
                    tint = if (searchState.smartMatchEnabled) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FileCategory.entries.forEach { cat ->
                val active = searchState.activeFilter == cat
                Surface(
                    onClick = { onSelectFilter(cat) },
                    shape = CircleShape,
                    color = if (active) ext.emeraldPulse.copy(alpha = 0.16f) else ext.glassSurface,
                    border = BorderStroke(1.dp, if (active) ext.emeraldPulse else ext.borderSubtle),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(cat.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium), color = if (active) ext.emeraldPulse else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
        }
        HorizontalDivider(color = ext.borderSubtle, modifier = Modifier.padding(top = 6.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        operators.forEach { op ->
                            Surface(
                                onClick = { onQueryChange(op) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, ext.borderSubtle),
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text(op, style = MonoSmallStyle, color = ext.cyanPulse, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("INDEXED RESULTS", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${results.localMatches.size + results.mountedMatches.size + results.spaceMatches.size} hits · ${results.elapsedMs}ms", style = MonoSmallStyle, color = ext.emeraldPulse)
                    }
                }

                items(results.localMatches.take(80), key = { it.id }) { file ->
                    val (icon, tint) = fileTypeVisuals(file)
                    Surface(onClick = { onOpenItem(file) }, shape = RoundedCornerShape(16.dp), color = ext.glassSurface, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                Text(file.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text(file.sizeLabel, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (file.searchSnippet.isNotBlank()) {
                                Text(file.searchSnippet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Text("${file.sourceLabel} · ${file.parentPath}", style = MonoSmallStyle, color = ext.emeraldPulse, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                items(results.spaceMatches, key = { it.id }) { sp ->
                    val color = accentColorFor(sp.accentKind)
                    Surface(onClick = { onOpenSpace(sp.id) }, shape = RoundedCornerShape(14.dp), color = ext.glassSurface, border = BorderStroke(1.dp, color.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Workspaces, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sp.name, style = MaterialTheme.typography.labelLarge)
                                Text("Space · ${sp.linkedItemIds.size} linked", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                        }
                    }
                }

                if (results.mountedMatches.isNotEmpty()) {
                    items(results.mountedMatches.take(40), key = { it.id }) { saf ->
                        val (icon, tint) = fileTypeVisuals(saf)
                        Surface(onClick = { onOpenItem(saf) }, shape = RoundedCornerShape(14.dp), color = ext.glassSurface, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(saf.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("SAF · ${saf.sourceLabel} · ${saf.sizeLabel}", style = MonoSmallStyle, color = ext.cyanPulse)
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Surface(onClick = onMountSafFolder, shape = RoundedCornerShape(14.dp), color = ext.glassSurface, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = ext.cyanPulse)
                                Text("Mount SD Card or SAF folder to expand search", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                Text("Mount", color = ext.cyanPulse, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
