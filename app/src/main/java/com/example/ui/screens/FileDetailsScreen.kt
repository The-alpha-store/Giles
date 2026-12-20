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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileMove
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OrbynFileEngine
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.data.PreviewKind
import com.example.ui.components.MetadataLine
import com.example.ui.components.accentColorFor
import com.example.ui.components.itemVisualStyle
import com.example.ui.components.spaceIconFor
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

    LaunchedEffect(item.id, item.modifiedMillis) {
        sha256 = withContext(Dispatchers.IO) {
            runCatching { fileEngine.computeSha256(item) }.getOrDefault("Unavailable")
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Contextual Detail Header
        Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f), modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable(onClick = onBack)
                            .testTag("details_back_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "File Details",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = if (item.isLocal) item.parentPath else item.sourceLabel,
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable(onClick = onShare)
                            .testTag("details_share_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.cd_share),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // REAL File-Type Previewer based on actual item type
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

                // File Identity + Bookmark + Primary Operations
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${item.sizeLabel} · ${item.mimeType} · ${item.sourceLabel}",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                onClick = onToggleBookmark,
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, ext.borderSubtle),
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (item.isBookmarked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                                        contentDescription = stringResource(R.string.cd_bookmark),
                                        tint = if (item.isBookmarked) ext.cyanPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DetailActionButton("Open", Icons.Outlined.OpenInNew, ext.electricViolet, onOpenExternal, Modifier.weight(1f))
                            DetailActionButton("Move", Icons.Outlined.DriveFileMove, ext.cobaltBlue, onMoveClick, Modifier.weight(1f))
                            DetailActionButton("Space", Icons.Outlined.Workspaces, ext.cyanPulse, onSpaceClick, Modifier.weight(1f))
                            DetailActionButton("Delete", Icons.Outlined.Delete, MaterialTheme.colorScheme.error, onDeleteClick, Modifier.weight(1f))
                        }
                    }
                }

                // Real Metadata + SHA-256 Checksum
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.section_metadata).uppercase(Locale.US),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, ext.borderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MetadataLine("Location", if (item.isLocal) "Internal${item.parentPath}" else item.sourceLabel)
                                HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)
                                MetadataLine("Size", "${item.sizeLabel} (${item.sizeBytes} bytes)")
                                HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)
                                MetadataLine("Modified", item.modifiedDateFull)
                                HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)
                                MetadataLine("Access", item.accessLabel, valueColor = ext.success)
                                HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("SHA-256", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(sha256, style = MonoSmallStyle, color = ext.cyanPulse)
                                }
                            }
                        }
                    }
                }

                // Connected Spaces
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.section_connected_spaces).uppercase(Locale.US),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (connectedSpaces.isEmpty()) {
                            Text(
                                text = "Not linked to any Space yet. Tap Space above to organize non-destructively.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                connectedSpaces.forEach { sp ->
                                    val color = accentColorFor(sp.accentKind)
                                    Surface(
                                        onClick = { onOpenSpace(sp.id) },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, ext.borderSubtle),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(spaceIconFor(sp.iconKey), contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                                            Text(sp.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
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
}

@Composable
private fun RealTextEditorCard(
    item: OrbynItem,
    fileEngine: OrbynFileEngine,
    onSave: (String) -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    var content by remember(item.id, item.modifiedMillis) { mutableStateOf("") }
    var loading by remember(item.id, item.modifiedMillis) { mutableStateOf(true) }
    var isEditing by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id, item.modifiedMillis) {
        loading = true
        content = withContext(Dispatchers.IO) {
            runCatching { fileEngine.readTextContent(item) }.getOrDefault("Unable to read file contents.")
        }
        loading = false
    }

    val lineCount = remember(content) { if (content.isEmpty()) 0 else content.lines().size }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.codeSurface,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MonoSmallStyle, color = ext.cyanPulse, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("UTF-8 · $lineCount lines", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isEditing) {
                    TextButton(
                        onClick = {
                            onSave(content)
                            isEditing = false
                        },
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, tint = ext.success, modifier = Modifier.size(16.dp))
                        Text("  Save", color = ext.success, style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    TextButton(onClick = { isEditing = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, tint = ext.cyanPulse, modifier = Modifier.size(16.dp))
                        Text("  Edit", color = ext.cyanPulse, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)
            if (loading) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ext.electricViolet, modifier = Modifier.size(28.dp))
                }
            } else if (isEditing) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    textStyle = MonoSmallStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    minLines = 8,
                    maxLines = 18,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
            } else {
                Text(
                    text = content.ifEmpty { "(Empty file — tap Edit to write content)" },
                    style = MonoSmallStyle.copy(lineHeight = MonoSmallStyle.lineHeight * 1.25f),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(14.dp),
                )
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
                if (pfd == null) error("Cannot open PDF file")
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        pageCount = renderer.pageCount
                        if (renderer.pageCount > 0) {
                            val idx = pageIndex.coerceIn(0, renderer.pageCount - 1)
                            renderer.openPage(idx).use { page ->
                                val scale = 2
                                val bmp = Bitmap.createBitmap(
                                    (page.width * scale).coerceAtMost(1600),
                                    (page.height * scale).coerceAtMost(2200),
                                    Bitmap.Config.ARGB_8888,
                                )
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmap = bmp
                            }
                        }
                    }
                }
            }.onFailure { err ->
                errorMsg = err.message ?: "Unable to render PDF"
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(item.name, style = MonoSmallStyle, color = ext.cobaltBlue, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (pageCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous page")
                        }
                        Text("${pageIndex + 1} / $pageCount", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Next page")
                        }
                    }
                }
            }
            when {
                errorMsg != null -> Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                bitmap != null -> Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = "PDF page ${pageIndex + 1}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)),
                )
                else -> Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ext.cobaltBlue)
                }
            }
        }
    }
}

@Composable
private fun RealImagePreviewCard(item: OrbynItem) {
    val context = LocalContext.current
    val ext = OrbynThemeTokens.colors
    var bitmap by remember(item.id, item.modifiedMillis) { mutableStateOf<Bitmap?>(null) }
    var dimensions by remember(item.id) { mutableStateOf("Loading…") }

    LaunchedEffect(item.id, item.modifiedMillis) {
        withContext(Dispatchers.IO) {
            runCatching {
                fun openStream() = when {
                    item.absolutePath != null -> File(item.absolutePath).inputStream()
                    item.contentUriString != null -> context.contentResolver.openInputStream(Uri.parse(item.contentUriString))
                    else -> null
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
                dimensions = "${bounds.outWidth} × ${bounds.outHeight}"

                val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 1280, 1280)
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                openStream()?.use { bitmap = BitmapFactory.decodeStream(it, null, opts) }
            }.onFailure {
                dimensions = "Unable to decode"
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.codeSurface),
                )
            } else {
                Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ext.cyanPulse)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.extension, style = MonoSmallStyle, color = ext.cyanPulse)
                Text(dimensions, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            when {
                item.absolutePath != null -> mp.setDataSource(item.absolutePath)
                item.contentUriString != null -> mp.setDataSource(context, Uri.parse(item.contentUriString))
                else -> error("No audio source")
            }
            mp.prepare()
            durationMs = mp.duration.coerceAtLeast(1)
            mp.setOnCompletionListener { isPlaying = false; positionMs = 0 }
            player = mp
        }.onFailure { err ->
            errorMsg = err.message ?: "Cannot decode audio"
            mp.release()
        }
        onDispose {
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying && player != null) {
            positionMs = runCatching { player!!.currentPosition }.getOrDefault(0)
            delay(200L)
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("${formatMs(positionMs)} / ${formatMs(durationMs)}", style = MonoSmallStyle, color = ext.cyanPulse)
            }
            if (errorMsg != null) {
                Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ext.electricViolet)
                            .clickable {
                                val mp = player ?: return@clickable
                                if (mp.isPlaying) {
                                    mp.pause()
                                    isPlaying = false
                                } else {
                                    mp.start()
                                    isPlaying = true
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Slider(
                        value = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f,
                        onValueChange = { frac ->
                            val target = (frac * durationMs).toInt()
                            positionMs = target
                            runCatching { player?.seekTo(target) }
                        },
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
    var metaText by remember(item.id) { mutableStateOf("Reading video metadata…") }

    LaunchedEffect(item.id) {
        metaText = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            runCatching {
                when {
                    item.absolutePath != null -> retriever.setDataSource(item.absolutePath)
                    item.contentUriString != null -> retriever.setDataSource(context, Uri.parse(item.contentUriString))
                }
                val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH) ?: "?"
                val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT) ?: "?"
                "${w} × ${h} · ${formatMs(dur.toInt())}"
            }.getOrDefault("Video file · ${item.sizeLabel}").also {
                runCatching { retriever.release() }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(metaText, style = MonoSmallStyle, color = ext.cyanPulse)
            }
            Button(
                onClick = onOpenExternal,
                colors = ButtonDefaults.buttonColors(containerColor = ext.electricViolet),
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(" Play", color = Color.White)
            }
        }
    }
}

@Composable
private fun RealZipArchiveCard(
    item: OrbynItem,
    fileEngine: OrbynFileEngine,
    onExtract: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    var entries by remember(item.id) { mutableStateOf<List<Pair<String, Long>>>(emptyList()) }
    var loading by remember(item.id) { mutableStateOf(true) }

    LaunchedEffect(item.id) {
        loading = true
        entries = withContext(Dispatchers.IO) {
            runCatching { fileEngine.listZipEntries(item) }.getOrDefault(emptyList())
        }
        loading = false
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("ZIP Archive", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("${entries.size} entries", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = onExtract,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.electricViolet),
                ) {
                    Icon(Icons.Outlined.Unarchive, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(" Extract", color = Color.White)
                }
            }
            HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)
            if (loading) {
                CircularProgressIndicator(color = ext.cyanPulse, modifier = Modifier.size(24.dp))
            } else {
                entries.take(12).forEach { (name, size) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(name, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(OrbynFileEngine.formatFileSize(size), style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (entries.size > 12) {
                    Text("… and ${entries.size - 12} more entries", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun RealGenericPreviewCard(item: OrbynItem, onOpenExternal: () -> Unit) {
    val ext = OrbynThemeTokens.colors
    val (icon, tint) = itemVisualStyle(item)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(34.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.mimeType, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onOpenExternal, colors = ButtonDefaults.buttonColors(containerColor = ext.electricViolet)) {
                Text("Open", color = Color.White)
            }
        }
    }
}

@Composable
private fun DetailActionButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, OrbynThemeTokens.colors.borderSubtle),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
        }
    }
}

private fun formatMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60)
}

private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
        val halfH = height / 2
        val halfW = width / 2
        while (halfH / inSampleSize >= reqHeight && halfW / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}
