package com.example.ui.screens.viewers

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
fun ImageViewerCard(item: OrbynItem) {
    val context = LocalContext.current
    val ext = OrbynThemeTokens.colors
    var bitmap by remember(item.id, item.modifiedMillis) { mutableStateOf<Bitmap?>(null) }
    var dims by remember(item.id) { mutableStateOf("Decoding…") }
    var errorMsg by remember(item.id) { mutableStateOf<String?>(null) }
    var rotationDeg by remember(item.id) { mutableFloatStateOf(0f) }
    var cropMode by remember(item.id) { mutableStateOf(false) }
    var showFullscreen by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id, item.modifiedMillis) {
        withContext(Dispatchers.IO) {
            runCatching {
                val maxEdge = 1600
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = when {
                        item.absolutePath != null -> ImageDecoder.createSource(File(item.absolutePath))
                        item.contentUriString != null -> ImageDecoder.createSource(context.contentResolver, Uri.parse(item.contentUriString))
                        else -> error("No image source")
                    }
                    var origW = 0
                    var origH = 0
                    val decoded = ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                        origW = info.size.width
                        origH = info.size.height
                        val m = maxOf(origW, origH).coerceAtLeast(1)
                        if (m > maxEdge) {
                            val s = maxEdge.toFloat() / m.toFloat()
                            decoder.setTargetSize(
                                (origW * s).toInt().coerceAtLeast(1),
                                (origH * s).toInt().coerceAtLeast(1),
                            )
                        }
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                    dims = "$origW × $origH"
                    bitmap = decoded
                } else {
                    fun open() = if (item.absolutePath != null) File(item.absolutePath).inputStream()
                    else item.contentUriString?.let { context.contentResolver.openInputStream(Uri.parse(it)) }
                    val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    open()?.use { BitmapFactory.decodeStream(it, null, b) }
                    dims = "${b.outWidth} × ${b.outHeight}"
                    var sample = 1
                    while ((b.outWidth / 2) / sample >= maxEdge && (b.outHeight / 2) / sample >= maxEdge) sample *= 2
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    open()?.use { bitmap = BitmapFactory.decodeStream(it, null, opts) }
                }
            }.onFailure {
                errorMsg = it.message ?: "Unable to decode image"
                dims = "Error"
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.glassSurface,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    errorMsg != null -> Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = ext.dangerRed)
                    bitmap != null -> {
                        ZoomableImageSurface(
                            bitmap = bitmap!!,
                            contentDescription = item.name,
                            rotationDeg = rotationDeg,
                            cropMode = cropMode,
                            onSingleTap = { showFullscreen = true },
                        )
                    }
                    else -> CircularProgressIndicator(color = ext.emeraldPulse)
                }

                // Floating Controls Overlay
                if (bitmap != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.62f)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { rotationDeg = (rotationDeg + 90f) % 360f }) {
                            Icon(Icons.Outlined.RotateRight, contentDescription = "Rotate 90°", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { cropMode = !cropMode }) {
                            Icon(
                                if (cropMode) Icons.Outlined.FitScreen else Icons.Outlined.CropFree,
                                contentDescription = "Fit or fill",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { showFullscreen = true }) {
                            Icon(Icons.Outlined.Fullscreen, contentDescription = "Fullscreen", tint = ext.emeraldPulse, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${item.extension.ifBlank { "IMG" }} · Pinch or double-tap to zoom",
                    style = MonoSmallStyle.copy(fontSize = 10.sp),
                    color = ext.emeraldPulse,
                )
                Text(dims, style = MonoSmallStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showFullscreen && bitmap != null) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            var fsScale by remember { mutableFloatStateOf(1f) }
            var fsRotation by remember { mutableFloatStateOf(rotationDeg) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF040706)),
            ) {
                ZoomableImageSurface(
                    bitmap = bitmap!!,
                    contentDescription = item.name,
                    rotationDeg = fsRotation,
                    cropMode = false,
                    externalScale = fsScale,
                    onScaleChanged = { fsScale = it },
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
                        Text("$dims · ${item.sizeLabel}", style = MonoSmallStyle.copy(fontSize = 10.sp), color = ext.emeraldPulse)
                    }
                    Row {
                        IconButton(onClick = { fsScale = (fsScale - 0.5f).coerceAtLeast(1f) }) {
                            Icon(Icons.Outlined.ZoomOut, contentDescription = "Zoom out", tint = Color.White)
                        }
                        IconButton(onClick = { fsScale = (fsScale + 0.5f).coerceAtMost(5f) }) {
                            Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom in", tint = Color.White)
                        }
                        IconButton(onClick = { fsRotation = (fsRotation + 90f) % 360f }) {
                            Icon(Icons.Outlined.RotateRight, contentDescription = "Rotate", tint = Color.White)
                        }
                        IconButton(onClick = { showFullscreen = false }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close", tint = ext.emeraldPulse)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableImageSurface(
    bitmap: Bitmap,
    contentDescription: String,
    rotationDeg: Float,
    cropMode: Boolean,
    externalScale: Float? = null,
    onScaleChanged: ((Float) -> Unit)? = null,
    onSingleTap: (() -> Unit)? = null,
) {
    var internalScale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val scale = externalScale ?: internalScale

    fun setScale(v: Float) {
        val clamped = v.coerceIn(1f, 5f)
        if (onScaleChanged != null) onScaleChanged(clamped) else internalScale = clamped
        if (clamped <= 1.01f) offset = Offset.Zero
    }

    val state = rememberTransformableState { zoomChange, panChange, _ ->
        val next = (scale * zoomChange).coerceIn(1f, 5f)
        setScale(next)
        if (next > 1.01f) {
            offset += panChange
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(onSingleTap) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.2f) setScale(1f) else setScale(2.5f)
                    },
                    onTap = { onSingleTap?.invoke() },
                )
            }
            .transformable(state = state),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = if (cropMode) ContentScale.Crop else ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                    rotationZ = rotationDeg,
                ),
        )
    }
}
