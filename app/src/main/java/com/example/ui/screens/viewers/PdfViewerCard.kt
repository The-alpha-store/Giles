package com.example.ui.screens.viewers

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.OrbynItem
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PdfViewerCard(item: OrbynItem) {
    val context = LocalContext.current
    val ext = OrbynThemeTokens.colors
    var pageIndex by remember(item.id) { mutableIntStateOf(0) }
    var pageCount by remember(item.id) { mutableIntStateOf(0) }
    var zoom by remember(item.id) { mutableFloatStateOf(1f) }
    var bitmap by remember(item.id, pageIndex, zoom) { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember(item.id) { mutableStateOf<String?>(null) }
    var showFullscreen by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id, pageIndex, zoom) {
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
                                val scale = (2f * zoom).coerceIn(1.5f, 3.2f)
                                val w = (page.width * scale).toInt().coerceAtMost(1800)
                                val h = (page.height * scale).toInt().coerceAtMost(2400)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(AndroidColor.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmap = bmp
                            }
                        }
                    }
                }
            }.onFailure { errorMsg = it.message ?: "Unable to render PDF" }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.glassSurface,
        border = BorderStroke(1.dp, ext.dangerRed.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("PDF Viewer", style = MonoSmallStyle, color = ext.dangerRed)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f) }) {
                        Icon(Icons.Outlined.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                    }
                    Text("${(zoom * 100).toInt()}%", style = MonoSmallStyle.copy(fontSize = 10.sp))
                    IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(2f) }) {
                        Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { showFullscreen = true }, enabled = pageCount > 0) {
                        Icon(Icons.Outlined.Fullscreen, contentDescription = "Fullscreen PDF reader", tint = ext.emeraldPulse, modifier = Modifier.size(20.dp))
                    }
                }
            }

            when {
                errorMsg != null -> Text(errorMsg!!, color = ext.dangerRed, style = MaterialTheme.typography.bodySmall)
                bitmap != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        Image(
                            bitmap = bitmap!!.asImageBitmap(),
                            contentDescription = "PDF page ${pageIndex + 1}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)),
                        )
                    }
                }
                else -> Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ext.emeraldPulse)
                }
            }

            if (pageCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous page")
                    }
                    Slider(
                        value = pageIndex.toFloat(),
                        onValueChange = { pageIndex = it.toInt().coerceIn(0, (pageCount - 1).coerceAtLeast(0)) },
                        valueRange = 0f..(pageCount - 1).coerceAtLeast(0).toFloat(),
                        enabled = pageCount > 1,
                        colors = SliderDefaults.colors(
                            thumbColor = ext.emeraldPulse,
                            activeTrackColor = ext.emeraldPulse,
                            inactiveTrackColor = ext.borderSubtle,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Text("${pageIndex + 1}/$pageCount", style = MonoSmallStyle.copy(fontSize = 10.5.sp))
                    IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next page")
                    }
                }
            }
        }
    }

    if (showFullscreen && pageCount > 0) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0F0D)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
                        Text("$pageCount pages · Scroll mode", style = MonoSmallStyle.copy(fontSize = 10.sp), color = ext.emeraldPulse)
                    }
                    IconButton(onClick = { showFullscreen = false }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close reader", tint = ext.emeraldPulse)
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(pageCount) { idx ->
                        PdfPageTile(item = item, pageIndex = idx)
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageTile(item: OrbynItem, pageIndex: Int) {
    val context = LocalContext.current
    var bmp by remember(item.id, pageIndex) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.id, pageIndex) {
        withContext(Dispatchers.IO) {
            runCatching {
                val pfd: ParcelFileDescriptor? = when {
                    item.absolutePath != null -> ParcelFileDescriptor.open(File(item.absolutePath), ParcelFileDescriptor.MODE_READ_ONLY)
                    item.contentUriString != null -> context.contentResolver.openFileDescriptor(Uri.parse(item.contentUriString), "r")
                    else -> null
                }
                pfd?.use { d ->
                    PdfRenderer(d).use { r ->
                        if (pageIndex in 0 until r.pageCount) {
                            r.openPage(pageIndex).use { page ->
                                val out = Bitmap.createBitmap(
                                    (page.width * 2).coerceAtMost(1400),
                                    (page.height * 2).coerceAtMost(1900),
                                    Bitmap.Config.ARGB_8888,
                                )
                                out.eraseColor(AndroidColor.WHITE)
                                page.render(out, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bmp = out
                            }
                        }
                    }
                }
            }
        }
    }

    Surface(shape = RoundedCornerShape(10.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
        if (bmp != null) {
            Box {
                Image(
                    bitmap = bmp!!.asImageBitmap(),
                    contentDescription = "Page ${pageIndex + 1}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth(),
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                ) {
                    Text(
                        "${pageIndex + 1}",
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = OrbynThemeTokens.colors.emeraldPulse)
            }
        }
    }
}
