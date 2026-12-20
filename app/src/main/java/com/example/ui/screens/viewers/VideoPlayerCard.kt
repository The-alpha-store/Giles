package com.example.ui.screens.viewers

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.OrbynItem
import com.example.data.OrbynThumbnailCache
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun VideoPlayerCard(
    item: OrbynItem,
    onOpenExternal: () -> Unit,
) {
    val context = LocalContext.current
    val ext = OrbynThemeTokens.colors
    var metaText by remember(item.id) { mutableStateOf("Reading video info…") }
    var poster by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var started by remember(item.id) { mutableStateOf(false) }
    var showFullscreen by remember(item.id) { mutableStateOf(false) }
    var playbackError by remember(item.id) { mutableStateOf<String?>(null) }

    val videoUri = remember(item.id) {
        when {
            item.absolutePath != null -> Uri.fromFile(File(item.absolutePath))
            item.contentUriString != null -> Uri.parse(item.contentUriString)
            else -> null
        }
    }

    LaunchedEffect(item.id) {
        withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            runCatching {
                if (item.absolutePath != null) r.setDataSource(item.absolutePath)
                else if (item.contentUriString != null) r.setDataSource(context, Uri.parse(item.contentUriString))
                val dur = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH) ?: "?"
                val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT) ?: "?"
                metaText = "$w × $h · ${OrbynThumbnailCache.formatDurationShort(dur)}"
            }.onFailure {
                metaText = "${item.extension.ifBlank { "VIDEO" }} · ${item.sizeLabel}"
            }.also { runCatching { r.release() } }
            poster = OrbynThumbnailCache.load(context, item, targetPx = 640).bitmap
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.glassSurface,
        border = BorderStroke(1.dp, ext.electricViolet.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                if (!started || videoUri == null) {
                    if (poster != null) {
                        Image(
                            bitmap = poster!!.asImageBitmap(),
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable(enabled = videoUri != null) { started = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ext.emeraldPulse.copy(alpha = 0.92f),
                            modifier = Modifier.size(62.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = "Play video", tint = Color(0xFF041D13), modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                } else {
                    EmbeddedVideoSurface(
                        videoUri = videoUri,
                        autoStart = true,
                        onFullscreen = { showFullscreen = true },
                        onError = { playbackError = it },
                    )
                }
            }

            if (playbackError != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(playbackError!!, style = MaterialTheme.typography.bodySmall, color = ext.dangerRed, modifier = Modifier.weight(1f))
                    TextButton(onClick = onOpenExternal) { Text("External Player", color = ext.emeraldPulse) }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(metaText, style = MonoSmallStyle.copy(fontSize = 10.sp), color = ext.cyanPulse)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showFullscreen = true }, enabled = videoUri != null) {
                        Icon(Icons.Outlined.Fullscreen, contentDescription = null, tint = ext.emeraldPulse, modifier = Modifier.size(16.dp))
                        Text(" Full", style = MonoSmallStyle, color = ext.emeraldPulse)
                    }
                    TextButton(onClick = onOpenExternal) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(" Ext", style = MonoSmallStyle)
                    }
                }
            }
        }
    }

    if (showFullscreen && videoUri != null) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                EmbeddedVideoSurface(
                    videoUri = videoUri,
                    autoStart = true,
                    onFullscreen = { showFullscreen = false },
                    isFullscreen = true,
                    onError = { playbackError = it },
                )
                IconButton(
                    onClick = { showFullscreen = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f)),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close fullscreen", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun EmbeddedVideoSurface(
    videoUri: Uri,
    autoStart: Boolean,
    isFullscreen: Boolean = false,
    onFullscreen: () -> Unit,
    onError: (String) -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var showHud by remember { mutableStateOf(true) }

    DisposableEffect(videoUri) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
        }
    }

    LaunchedEffect(isPlaying, videoViewRef) {
        while (isPlaying && videoViewRef != null) {
            positionMs = runCatching { videoViewRef!!.currentPosition }.getOrDefault(0)
            delay(250L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable { showHud = !showHud },
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoURI(videoUri)
                    setOnPreparedListener { mp ->
                        mediaPlayerRef = mp
                        durationMs = mp.duration.coerceAtLeast(1)
                        mp.isLooping = false
                        if (autoStart) {
                            start()
                            isPlaying = true
                        }
                    }
                    setOnCompletionListener {
                        isPlaying = false
                        positionMs = 0
                    }
                    setOnErrorListener { _, what, _ ->
                        onError("Codec unsupported (err $what). Use External Player.")
                        true
                    }
                    videoViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize().align(Alignment.Center),
        )

        if (showHud) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Slider(
                    value = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                    onValueChange = { f ->
                        val t = (f * durationMs).toInt()
                        positionMs = t
                        runCatching { videoViewRef?.seekTo(t) }
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = ext.emeraldPulse,
                        activeTrackColor = ext.emeraldPulse,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${formatVidMs(positionMs)} / ${formatVidMs(durationMs)}",
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = Color.White,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            val next = (positionMs - 10_000).coerceAtLeast(0)
                            positionMs = next
                            runCatching { videoViewRef?.seekTo(next) }
                        }) {
                            Icon(Icons.Outlined.Replay10, contentDescription = "Back 10s", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = {
                            val vv = videoViewRef ?: return@IconButton
                            if (vv.isPlaying) {
                                vv.pause(); isPlaying = false
                            } else {
                                vv.start(); isPlaying = true
                            }
                        }) {
                            Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = "Play or pause", tint = ext.emeraldPulse, modifier = Modifier.size(26.dp))
                        }
                        IconButton(onClick = {
                            val next = (positionMs + 10_000).coerceAtMost(durationMs)
                            positionMs = next
                            runCatching { videoViewRef?.seekTo(next) }
                        }) {
                            Icon(Icons.Outlined.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = {
                            isMuted = !isMuted
                            val v = if (isMuted) 0f else 1f
                            runCatching { mediaPlayerRef?.setVolume(v, v) }
                        }) {
                            Icon(
                                if (isMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = "Mute",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (!isFullscreen) {
                            IconButton(onClick = onFullscreen) {
                                Icon(Icons.Outlined.Fullscreen, contentDescription = "Fullscreen", tint = ext.emeraldPulse, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatVidMs(ms: Int): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)
}
