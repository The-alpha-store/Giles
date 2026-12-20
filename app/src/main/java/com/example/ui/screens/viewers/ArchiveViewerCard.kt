package com.example.ui.screens.viewers

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OrbynFileEngine
import com.example.data.OrbynItem
import com.example.data.ZipEntryDetail
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun ArchiveViewerCard(
    item: OrbynItem,
    fileEngine: OrbynFileEngine,
    onExtractAll: () -> Unit,
    onToast: (String) -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val scope = rememberCoroutineScope()
    var entries by remember(item.id) { mutableStateOf<List<ZipEntryDetail>>(emptyList()) }
    var loading by remember(item.id) { mutableStateOf(true) }
    var search by remember(item.id) { mutableStateOf("") }
    var previewEntry by remember(item.id) { mutableStateOf<ZipEntryDetail?>(null) }
    var previewText by remember(item.id) { mutableStateOf<String?>(null) }
    var previewImage by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var previewLoading by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id) {
        loading = true
        entries = withContext(Dispatchers.IO) {
            runCatching { fileEngine.listZipEntriesDetailed(item, maxEntries = 500) }.getOrDefault(emptyList())
        }
        loading = false
    }

    val filtered = remember(entries, search) {
        if (search.isBlank()) entries else entries.filter { it.name.contains(search, ignoreCase = true) }
    }
    val totalUncompressed = remember(entries) { entries.sumOf { it.sizeBytes } }
    val fileCount = remember(entries) { entries.count { !it.isDirectory } }
    val folderCount = remember(entries) { entries.count { it.isDirectory } }

    fun inspectEntry(entry: ZipEntryDetail) {
        if (entry.isDirectory) return
        previewEntry = entry
        previewText = null
        previewImage = null
        previewLoading = true
        scope.launch {
            withContext(Dispatchers.IO) {
                val bytes = runCatching { fileEngine.readZipEntryBytes(item, entry.name, maxBytes = 256_000) }.getOrNull()
                val extUpper = entry.name.substringAfterLast('.', "").uppercase(Locale.US)
                if (bytes != null && extUpper in setOf("PNG", "JPG", "JPEG", "WEBP", "GIF", "BMP")) {
                    previewImage = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                } else if (bytes != null && (OrbynFileEngine.isTextLike(extUpper) || bytes.take(64).none { it == 0.toByte() })) {
                    previewText = String(bytes, Charsets.UTF_8)
                } else {
                    previewText = "Binary file (${OrbynFileEngine.formatFileSize(entry.sizeBytes)}). Tap Extract to open."
                }
            }
            previewLoading = false
        }
    }

    fun extractOne(entry: ZipEntryDetail) {
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { fileEngine.extractSingleZipEntry(item, entry.name) }
            }.onSuccess { f ->
                onToast("Extracted ${f.name}")
            }.onFailure { err ->
                onToast(err.message ?: "Failed to extract entry")
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.glassSurface,
        border = BorderStroke(1.dp, ext.amberWarning.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${item.extension.ifBlank { "ZIP" }} Archive Viewer",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ext.amberWarning,
                    )
                    Text(
                        "$fileCount files · $folderCount folders · ${OrbynFileEngine.formatFileSize(totalUncompressed)} raw",
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = onExtractAll,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.amberWarning, contentColor = Color(0xFF1A1000)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Unarchive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Extract All", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Search inside ZIP
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, ext.borderSubtle),
                modifier = Modifier.fillMaxWidth().height(38.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (search.isEmpty()) Text("Search entries inside archive…", style = MonoSmallStyle.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            textStyle = MonoSmallStyle.copy(fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(ext.emeraldPulse),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            if (loading) {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ext.emeraldPulse, modifier = Modifier.size(24.dp))
                }
            } else if (filtered.isEmpty()) {
                Text("No matching entries.", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    filtered.take(120).forEach { entry ->
                        Surface(
                            onClick = { inspectEntry(entry) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    if (entry.isDirectory) Icons.Outlined.Folder else Icons.AutoMirrored.Outlined.InsertDriveFile,
                                    contentDescription = null,
                                    tint = if (entry.isDirectory) ext.amberWarning else ext.cyanPulse,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        entry.name,
                                        style = MonoSmallStyle.copy(fontSize = 10.5.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!entry.isDirectory) {
                                        Text(
                                            "${OrbynFileEngine.formatFileSize(entry.sizeBytes)} raw",
                                            style = MonoSmallStyle.copy(fontSize = 9.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (!entry.isDirectory) {
                                    IconButton(onClick = { extractOne(entry) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Outlined.Download, contentDescription = "Extract entry", tint = ext.emeraldPulse, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    if (filtered.size > 120) {
                        Text("Showing first 120 of ${filtered.size} entries. Extract to browse all.", style = MonoSmallStyle.copy(fontSize = 9.5.sp), color = ext.amberWarning)
                    }
                }
            }
        }
    }

    previewEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { previewEntry = null },
            title = { Text(entry.name.substringAfterLast('/'), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(entry.name, style = MonoSmallStyle.copy(fontSize = 9.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(color = ext.borderSubtle)
                    when {
                        previewLoading -> Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ext.emeraldPulse)
                        }
                        previewImage != null -> Image(
                            bitmap = previewImage!!.asImageBitmap(),
                            contentDescription = entry.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        else -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp),
                        ) {
                            Text(
                                previewText.orEmpty(),
                                style = MonoSmallStyle.copy(fontSize = 10.5.sp, lineHeight = 15.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { extractOne(entry); previewEntry = null }) {
                    Text("Extract File")
                }
            },
            dismissButton = {
                TextButton(onClick = { previewEntry = null }) { Text("Close") }
            },
        )
    }
}
