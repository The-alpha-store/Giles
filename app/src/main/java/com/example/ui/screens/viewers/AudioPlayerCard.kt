package com.example.ui.screens.viewers

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OrbynItem
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.sin

private data class AudioTrackMeta(
    val title: String,
    val artist: String,
    val album: String,
    val bitrateLabel: String,
    val art: Bitmap?,
)

@Composable
fun AudioPlayerCard(item: OrbynItem) {
    val context = LocalContext.current
    val ext = OrbynThemeTokens.colors
    var player by remember(item.id) { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember(item.id) { mutableStateOf(false) }
    var isLooping by remember(item.id) { mutableStateOf(false) }
    var speed by remember(item.id) { mutableFloatStateOf(1f) }
    var durationMs by remember(item.id) { mutableIntStateOf(0) }
    var positionMs by remember(item.id) { mutableIntStateOf(0) }
    var errorMsg by remember(item.id) { mutableStateOf<String?>(null) }
    var meta by remember(item.id) {
        mutableStateOf(
            AudioTrackMeta(
                title = item.name.substringBeforeLast('.'),
                artist = "Unknown Artist",
                album = item.extension.ifBlank { "Audio" },
                bitrateLabel = item.sizeLabel,
                art = null,
            ),
        )
    }

    LaunchedEffect(item.id) {
        withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            runCatching {
                if (item.absolutePath != null) r.setDataSource(item.absolutePath)
                else if (item.contentUriString != null) r.setDataSource(context, Uri.parse(item.contentUriString))
                val title = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
                    ?: item.name.substringBeforeLast('.')
                val artist = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
                    ?: "Unknown Artist"
                val album = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }
                    ?: item.sourceLabel
                val bitrate = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
                val bitrateStr = if (bitrate != null && bitrate > 0) "${bitrate / 1000} kbps" else item.extension
                val artBytes = r.embeddedPicture
                val artBmp = artBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                meta = AudioTrackMeta(title, artist, album, bitrateStr, artBmp)
            }.also { runCatching { r.release() } }
        }
    }

    DisposableEffect(item.id) {
        val mp = MediaPlayer()
        runCatching {
            if (item.absolutePath != null) mp.setDataSource(item.absolutePath)
            else if (item.contentUriString != null) mp.setDataSource(context, Uri.parse(item.contentUriString))
            else error("No audio source")
            mp.prepare()
            durationMs = mp.duration.coerceAtLeast(1)
            mp.setOnCompletionListener {
                if (!mp.isLooping) {
                    isPlaying = false
                    positionMs = 0
                }
            }
            player = mp
        }.onFailure {
            errorMsg = it.message ?: "Cannot decode audio"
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
            delay(160L)
        }
    }

    fun applySpeed(next: Float) {
        speed = next
        val mp = player ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mp.playbackParams = PlaybackParams().setSpeed(next)
                if (!isPlaying) mp.pause()
            }
        }
    }

    val transition = rememberInfiniteTransition(label = "eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "eqPhase",
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ext.glassSurface,
        border = BorderStroke(1.dp, ext.cyanPulse.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(ext.cyanPulse.copy(alpha = 0.12f), Color.Transparent),
                    ),
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ext.cyanPulse.copy(alpha = 0.16f))
                        .border(1.dp, ext.cyanPulse.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (meta.art != null) {
                        Image(
                            bitmap = meta.art!!.asImageBitmap(),
                            contentDescription = meta.album,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(72.dp),
                        )
                    } else {
                        Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = ext.cyanPulse, modifier = Modifier.size(34.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(meta.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(meta.artist, style = MaterialTheme.typography.bodySmall, color = ext.cyanPulse, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${meta.album} · ${meta.bitrateLabel}", style = MonoSmallStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }

            // Live equalizer bars
            Row(
                modifier = Modifier.fillMaxWidth().height(24.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Bottom,
            ) {
                repeat(20) { idx ->
                    val h = if (isPlaying) {
                        (0.25f + 0.75f * ((sin(phase + idx * 0.55f) + 1f) / 2f)).coerceIn(0.15f, 1f)
                    } else {
                        0.18f
                    }
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height((22f * h).dp)
                            .clip(CircleShape)
                            .background(if (idx % 2 == 0) ext.emeraldPulse else ext.cyanPulse),
                    )
                }
            }

            if (errorMsg != null) {
                Text(errorMsg!!, color = ext.dangerRed, style = MaterialTheme.typography.bodySmall)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Slider(
                        value = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                        onValueChange = { f ->
                            val t = (f * durationMs).toInt()
                            positionMs = t
                            runCatching { player?.seekTo(t) }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = ext.emeraldPulse,
                            activeTrackColor = ext.emeraldPulse,
                            inactiveTrackColor = ext.borderSubtle,
                        ),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatAudioMs(positionMs), style = MonoSmallStyle.copy(fontSize = 10.sp), color = ext.emeraldPulse)
                        Text(formatAudioMs(durationMs), style = MonoSmallStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        isLooping = !isLooping
                        runCatching { player?.isLooping = isLooping }
                    }) {
                        Icon(
                            if (isLooping) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                            contentDescription = "Loop",
                            tint = if (isLooping) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = {
                        val next = (positionMs - 10_000).coerceAtLeast(0)
                        positionMs = next
                        runCatching { player?.seekTo(next) }
                    }) {
                        Icon(Icons.Outlined.Replay10, contentDescription = "Back 10 seconds")
                    }
                    Surface(
                        onClick = {
                            val mp = player ?: return@Surface
                            if (mp.isPlaying) {
                                mp.pause()
                                isPlaying = false
                            } else {
                                mp.start()
                                isPlaying = true
                            }
                        },
                        shape = CircleShape,
                        color = ext.emeraldPulse,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color(0xFF041D13),
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    IconButton(onClick = {
                        val next = (positionMs + 10_000).coerceAtMost(durationMs)
                        positionMs = next
                        runCatching { player?.seekTo(next) }
                    }) {
                        Icon(Icons.Outlined.Forward10, contentDescription = "Forward 10 seconds")
                    }
                    Surface(
                        onClick = {
                            val steps = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
                            val next = steps[(steps.indexOf(speed) + 1) % steps.size]
                            applySpeed(next)
                        },
                        shape = CircleShape,
                        color = ext.cyanPulse.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ext.cyanPulse.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            "${speed}x",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = ext.cyanPulse,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun formatAudioMs(ms: Int): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)
}
