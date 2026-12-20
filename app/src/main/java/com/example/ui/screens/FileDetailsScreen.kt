package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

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
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    var sha256 by remember(item.id) { mutableStateOf("Calculating…") }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Details, 1 = JSON, 2 = Spaces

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
                Text("${item.sourceLabel} · ${item.sizeLabel} · ${item.accessLabel}", style = MonoSmallStyle, color = if (item.isWritable) ext.emeraldPulse else ext.amberWarning, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Real Native Preview
                item {
                    when (item.previewKind) {
                        PreviewKind.CODE -> RealTextEditorCard(item, fileEngine, onSaveText)
                        PreviewKind.PDF -> RealPdfPreviewCard(item)
                        PreviewKind.IMAGE -> RealImagePreviewCard(item)
                        PreviewKind.AUDIO -> RealAudioPlayerCard(item)
                        PreviewKind.VIDEO -> RealVideoInfoCard(item, onOpenExternal)
                        PreviewKind.ARCHIVE -> RealZipArchiveCard(item, fileEngine, onExtractArchive)
                        PreviewKind.NONE -> RealGenericPreviewCard(item, onOpenExternal)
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
                            Text(" Open")
                        }
                        IconActionPill(Icons.AutoMirrored.Outlined.DriveFileMove, "Move", item.isWritable, ext.cyanPulse, onMoveClick)
                        IconActionPill(Icons.Outlined.Workspaces, "Space", true, ext.electricViolet, onSpaceClick)
                        IconActionPill(Icons.Outlined.DeleteOutline, "Delete", item.isWritable, ext.dangerRed, onDeleteClick)
                    }
                }

                // Tab Switcher: Details | JSON | Spaces (inspired by Image 3 & 4 Inspector!)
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
                                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium), color = if (selected) ext.emeraldPulse else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                            }
                        }
                    }
                }

                when (activeTab) {
                    0 -> item {
                        Surface(shape = RoundedCornerShape(18.dp), color = ext.glassSurface, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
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
  "path": "${item.fullPath}",
  "size_bytes": ${item.sizeBytes},
  "mime": "${item.mimeType}",
  "writable": ${item.isWritable},
  "modified": "${item.modifiedDateFull}",
  "sha256": "$sha256"
}"""
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, ext.emeraldPulse.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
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
                            Text("Not linked to any Space yet. Tap Space above to organize non-destructively.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                connectedSpaces.forEach { sp ->
                                    val c = accentColorFor(sp.accentKind)
                                    Surface(onClick = { onOpenSpace(sp.id) }, shape = CircleShape, color = c.copy(alpha = 0.14f), border = BorderStroke(1.dp, c)) {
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

@Composable
private fun RealTextEditorCard(item: OrbynItem, fileEngine: OrbynFileEngine, onSave: (String) -> Unit) {
    val ext = OrbynThemeTokens.colors
    var content by remember(item.id, item.modifiedMillis) { mutableStateOf("") }
    var loading by remember(item.id, item.modifiedMillis) { mutableStateOf(true) }
    var isEditing by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id, item.modifiedMillis) {
        loading = true
        content = withContext(Dispatchers.IO) { runCatching { fileEngine.readTextContent(item) }.getOrDefault("Unable to read file.") }
        loading = false
    }

    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("UTF-8 · ${content.lines().size} lines", style = MonoSmallStyle, color = ext.emeraldPulse)
                if (item.isWritable) {
                    if (isEditing) {
                        TextButton(onClick = { onSave(content); isEditing = false }) {
                            Icon(Icons.Outlined.Save, contentDescription = null, tint = ext.emeraldPulse, modifier = Modifier.size(16.dp))
                            Text(" Save", color = ext.emeraldPulse)
                        }
                    } else {
                        TextButton(onClick = { isEditing = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, tint = ext.cyanPulse, modifier = Modifier.size(16.dp))
                            Text(" Edit", color = ext.cyanPulse)
                        }
                    }
                }
            }
            HorizontalDivider(color = ext.borderSubtle)
            if (loading) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = ext.emeraldPulse) }
            } else if (isEditing) {
                OutlinedTextField(value = content, onValueChange = { content = it }, textStyle = MonoSmallStyle.copy(color = MaterialTheme.colorScheme.onSurface), minLines = 8, maxLines = 18, modifier = Modifier.fillMaxWidth().padding(12.dp))
            } else {
                Text(content.ifEmpty { "(Empty file)" }, style = MonoSmallStyle.copy(fontSize = 11.5.sp, lineHeight = 16.sp), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(14.dp))
            }
        }
    }
}

@Composable
private fun RealPdfPreviewCard(item: OrbynItem) {
    val context = LocalContext.current
    val ext = OrbynThemeTokens.colors
    var pageIndex by remember(item.id) { mutableIntStateOf(0) }
    var pageCount by remember(item.id) { mutableIntStateOf(0) }
    var bitmap by remember(item.id, pageIndex) { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember(item.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(item.id, pageIndex) {
        withContext(Dispatchers.IO) {
            runCatching {
                val pfd: ParcelFileDescriptor? = when {
                    item.absolutePath != null -> ParcelFileDescriptor.open(File(item.absolutePath), ParcelFileDescriptor.MODE_READ_ONLY)
                    item.contentUriString != null -> context.contentResolver.openFileDescriptor(Uri.parse(item.contentUriString), "r")
                    else -> null
                }
                if (pfd == null) error("Cannot open PDF")
                pfd.use { d ->
                    PdfRenderer(d).use { renderer ->
                        pageCount = renderer.pageCount
                        if (renderer.pageCount > 0) {
                            renderer.openPage(pageIndex.coerceIn(0, renderer.pageCount - 1)).use { page ->
                                val bmp = Bitmap.createBitmap((page.width * 2).coerceAtMost(1400), (page.height * 2).coerceAtMost(2000), Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmap = bmp
                            }
                        }
                    }
                }
            }.onFailure { errorMsg = it.message ?: "Unable to render PDF" }
        }
    }

    Surface(shape = RoundedCornerShape(18.dp), color = ext.glassSurface, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("PDF Viewer", style = MonoSmallStyle, color = ext.dangerRed)
                if (pageCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) { Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous") }
                        Text("${pageIndex + 1}/$pageCount", style = MonoSmallStyle)
                        IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) { Icon(Icons.Outlined.ChevronRight, contentDescription = "Next") }
                    }
                }
            }
            when {
                errorMsg != null -> Text(errorMsg!!, color = ext.dangerRed, style = MaterialTheme.typography.bodySmall)
                bitmap != null -> Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = "PDF page", contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)))
                else -> Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = ext.emeraldPulse) }
            }
        }
    }
}

@Composable
private fun RealImagePreviewCard(item: OrbynItem) {
    val context = LocalContext.current
    val ext = OrbynThemeTokens.colors
    var bitmap by remember(item.id, item.modifiedMillis) { mutableStateOf<Bitmap?>(null) }
    var dims by remember(item.id) { mutableStateOf("Decoding…") }

    LaunchedEffect(item.id, item.modifiedMillis) {
        withContext(Dispatchers.IO) {
            runCatching {
                fun open() = if (item.absolutePath != null) File(item.absolutePath).inputStream() else item.contentUriString?.let { context.contentResolver.openInputStream(Uri.parse(it)) }
                val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                open()?.use { BitmapFactory.decodeStream(it, null, b) }
                dims = "${b.outWidth} × ${b.outHeight}"
                val opts = BitmapFactory.Options().apply { inSampleSize = calculateInSampleSize(b.outWidth, b.outHeight, 1280, 1280) }
                open()?.use { bitmap = BitmapFactory.decodeStream(it, null, opts) }
            }.onFailure { dims = "Decode failed" }
        }
    }

    Surface(shape = RoundedCornerShape(18.dp), color = ext.glassSurface, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (bitmap != null) {
                Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = item.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest))
            } else {
                Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = ext.emeraldPulse) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.extension, style = MonoSmallStyle, color = ext.emeraldPulse)
                Text(dims, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RealAudioPlayerCard(item: OrbynItem) {
    val context = LocalContext.current
    val ext = OrbynThemeTokens.colors
    var player by remember(item.id) { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember(item.id) { mutableStateOf(false) }
    var durationMs by remember(item.id) { mutableIntStateOf(0) }
    var positionMs by remember(item.id) { mutableIntStateOf(0) }
    var errorMsg by remember(item.id) { mutableStateOf<String?>(null) }

    DisposableEffect(item.id) {
        val mp = MediaPlayer()
        runCatching {
            if (item.absolutePath != null) mp.setDataSource(item.absolutePath)
            else if (item.contentUriString != null) mp.setDataSource(context, Uri.parse(item.contentUriString))
            else error("No audio source")
            mp.prepare()
            durationMs = mp.duration.coerceAtLeast(1)
            mp.setOnCompletionListener { isPlaying = false; positionMs = 0 }
            player = mp
        }.onFailure { errorMsg = it.message ?: "Cannot decode audio"; mp.release() }
        onDispose { runCatching { mp.stop() }; runCatching { mp.release() } }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying && player != null) {
            positionMs = runCatching { player!!.currentPosition }.getOrDefault(0)
            delay(200L)
        }
    }

    Surface(shape = RoundedCornerShape(18.dp), color = ext.glassSurface, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Audio Playback", style = MaterialTheme.typography.titleSmall, color = ext.cyanPulse)
                Text("${formatMs(positionMs)} / ${formatMs(durationMs)}", style = MonoSmallStyle)
            }
            if (errorMsg != null) {
                Text(errorMsg!!, color = ext.dangerRed, style = MaterialTheme.typography.bodySmall)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconButton(onClick = {
                        val mp = player ?: return@IconButton
                        if (mp.isPlaying) { mp.pause(); isPlaying = false } else { mp.start(); isPlaying = true }
                    }) {
                        Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = "Play or pause", tint = ext.emeraldPulse, modifier = Modifier.size(28.dp))
                    }
                    Slider(
                        value = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f,
                        onValueChange = { f -> val t = (f * durationMs).toInt(); positionMs = t; runCatching { player?.seekTo(t) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun RealVideoInfoCard(item: OrbynItem, onOpenExternal: () -> Unit) {
    val context = LocalContext.current
    val ext = OrbynThemeTokens.colors
    var meta by remember(item.id) { mutableStateOf("Reading video metadata…") }

    LaunchedEffect(item.id) {
        meta = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            runCatching {
                if (item.absolutePath != null) r.setDataSource(item.absolutePath)
                else if (item.contentUriString != null) r.setDataSource(context, Uri.parse(item.contentUriString))
                val dur = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH) ?: "?"
                val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT) ?: "?"
                "$w × $h · ${formatMs(dur.toInt())}"
            }.getOrDefault("Video · ${item.sizeLabel}").also { runCatching { r.release() } }
        }
    }

    Surface(shape = RoundedCornerShape(18.dp), color = ext.glassSurface, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Video File", style = MaterialTheme.typography.titleSmall)
                Text(meta, style = MonoSmallStyle, color = ext.cyanPulse)
            }
            Button(onClick = onOpenExternal, colors = ButtonDefaults.buttonColors(containerColor = ext.emeraldPulse, contentColor = Color(0xFF031B11))) { Text("Play") }
        }
    }
}

@Composable
private fun RealZipArchiveCard(item: OrbynItem, fileEngine: OrbynFileEngine, onExtract: () -> Unit) {
    val ext = OrbynThemeTokens.colors
    var entries by remember(item.id) { mutableStateOf<List<Pair<String, Long>>>(emptyList()) }
    var loading by remember(item.id) { mutableStateOf(true) }

    LaunchedEffect(item.id) {
        loading = true
        entries = withContext(Dispatchers.IO) { runCatching { fileEngine.listZipEntries(item) }.getOrDefault(emptyList()) }
        loading = false
    }

    Surface(shape = RoundedCornerShape(18.dp), color = ext.glassSurface, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ZIP Archive (${entries.size})", style = MaterialTheme.typography.titleSmall, color = ext.amberWarning)
                Button(onClick = onExtract, colors = ButtonDefaults.buttonColors(containerColor = ext.amberWarning, contentColor = Color(0xFF1A1000))) {
                    Icon(Icons.Outlined.Unarchive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Extract")
                }
            }
            if (loading) CircularProgressIndicator(color = ext.emeraldPulse, modifier = Modifier.size(22.dp))
            else entries.take(15).forEach { (name, size) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, style = MonoSmallStyle, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(OrbynFileEngine.formatFileSize(size), style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun RealGenericPreviewCard(item: OrbynItem, onOpenExternal: () -> Unit) {
    val ext = OrbynThemeTokens.colors
    val (icon, tint) = fileTypeVisuals(item)
    Surface(shape = RoundedCornerShape(18.dp), color = ext.glassSurface, border = BorderStroke(1.dp, ext.borderSubtle), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(34.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.mimeType, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onOpenExternal, colors = ButtonDefaults.buttonColors(containerColor = ext.emeraldPulse, contentColor = Color(0xFF031B11))) { Text("Open") }
        }
    }
}

private fun formatMs(ms: Int): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)
}

private fun calculateInSampleSize(w: Int, h: Int, reqW: Int, reqH: Int): Int {
    var s = 1
    if (h > reqH || w > reqW) {
        while ((h / 2) / s >= reqH && (w / 2) / s >= reqW) s *= 2
    }
    return s
}
