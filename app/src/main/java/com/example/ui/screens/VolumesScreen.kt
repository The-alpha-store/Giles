package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OrbynFileEngine
import com.example.data.StoragePermissionStatus
import com.example.data.StorageVolumeInfo
import com.example.data.StorageVolumeKind
import com.example.ui.components.OrbynBrandOrb
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens

/**
 * Volumes & Storage Integrations Hub inspired by Image 2 ("Integrations").
 * Shows every real detected volume (Internal, SD Card, USB OTG, Vault, SAF, System RO)
 * with paired source-bridge cards, real StatFs bars, permissions, and mount/unmount controls.
 */
@Composable
fun VolumesScreen(
    volumes: List<StorageVolumeInfo>,
    permissionStatus: StoragePermissionStatus,
    onOpenVolume: (StorageVolumeInfo) -> Unit,
    onGrantAllFilesAccess: () -> Unit,
    onMountSafFolder: () -> Unit,
    onUnmountSaf: (String, String) -> Unit,
    onRefreshVolumes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val connectedCount = volumes.count { !it.needsPermission }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Volumes & Storage", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("$connectedCount connected · ${volumes.size} detected", style = MonoSmallStyle, color = ext.emeraldPulse)
                    }
                    Row {
                        IconButton(onClick = onRefreshVolumes, modifier = Modifier.testTag("volumes_refresh")) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Rescan hardware volumes", tint = ext.emeraldPulse)
                        }
                        IconButton(onClick = onMountSafFolder, modifier = Modifier.testTag("volumes_mount_saf")) {
                            Icon(Icons.Outlined.Add, contentDescription = "Mount SAF folder", tint = ext.cyanPulse)
                        }
                    }
                }
            }

            // Permission Control Panel
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (permissionStatus.hasAllFilesAccess) ext.emeraldPulse.copy(alpha = 0.09f) else ext.amberWarning.copy(alpha = 0.12f),
                    border = BorderStroke(
                        1.dp,
                        if (permissionStatus.hasAllFilesAccess) ext.emeraldPulse.copy(alpha = 0.4f) else ext.amberWarning.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                Icons.Outlined.Security,
                                contentDescription = null,
                                tint = if (permissionStatus.hasAllFilesAccess) ext.emeraldPulse else ext.amberWarning,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (permissionStatus.hasAllFilesAccess) "Full Storage Access Active" else "All Files Access Not Granted",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    "Android API ${permissionStatus.sdkInt} · ${if (permissionStatus.hasAllFilesAccess) "Direct R/W enabled" else "Grant for /storage/emulated/0 & SD cards"}",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (!permissionStatus.hasAllFilesAccess) {
                            Button(
                                onClick = onGrantAllFilesAccess,
                                colors = ButtonDefaults.buttonColors(containerColor = ext.amberWarning, contentColor = Color(0xFF1A1000)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Open Android Storage Permission")
                            }
                        }
                    }
                }
            }

            // Paired Integration-Style Volume Cards
            items(volumes, key = { it.id }) { vol ->
                val accent = when (vol.kind) {
                    StorageVolumeKind.INTERNAL -> ext.emeraldPulse
                    StorageVolumeKind.SD_CARD -> ext.cyanPulse
                    StorageVolumeKind.USB -> ext.electricViolet
                    StorageVolumeKind.VAULT -> ext.cobaltBlue
                    StorageVolumeKind.SAF -> ext.emeraldPulse
                    StorageVolumeKind.SYSTEM_RO -> ext.amberWarning
                }
                val icon = when (vol.kind) {
                    StorageVolumeKind.SD_CARD -> Icons.Outlined.SdStorage
                    StorageVolumeKind.USB -> Icons.Outlined.Usb
                    StorageVolumeKind.SYSTEM_RO -> Icons.Outlined.Lock
                    StorageVolumeKind.SAF -> Icons.Outlined.FolderOpen
                    else -> Icons.Outlined.Storage
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ext.glassSurface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Visual Paired Bridge Banner (ORBYN <-> Volume) inspired by Image 2
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(accent.copy(alpha = 0.14f), MaterialTheme.colorScheme.surfaceContainerLowest, accent.copy(alpha = 0.14f)),
                                    ),
                                )
                                .border(1.dp, ext.borderSubtle, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cy = size.height / 2f
                                drawLine(
                                    brush = Brush.horizontalGradient(listOf(ext.emeraldPulse, accent)),
                                    start = Offset(size.width * 0.28f, cy),
                                    end = Offset(size.width * 0.72f, cy),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                                drawCircle(accent, radius = 4.dp.toPx(), center = Offset(size.width * 0.5f, cy))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                        .border(1.dp, ext.borderSubtle, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    OrbynBrandOrb(size = 24.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.18f))
                                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vol.label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(vol.description, style = MonoSmallStyle.copy(fontSize = 10.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (vol.isWritable) ext.emeraldPulse.copy(alpha = 0.14f) else ext.amberWarning.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    when {
                                        vol.needsPermission -> "LOCKED"
                                        vol.isWritable -> "R/W"
                                        else -> "RO"
                                    },
                                    style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = if (vol.isWritable) ext.emeraldPulse else ext.amberWarning,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (vol.totalBytes > 0L) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LinearProgressIndicator(
                                    progress = { vol.usedPercent / 100f },
                                    color = accent,
                                    trackColor = ext.borderSubtle,
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${OrbynFileEngine.formatFileSize(vol.usedBytes)} used (${vol.usedPercent}%)", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${OrbynFileEngine.formatFileSize(vol.freeBytes)} free", style = MonoSmallStyle, color = accent)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { if (vol.needsPermission) onGrantAllFilesAccess() else onOpenVolume(vol) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (vol.needsPermission) ext.amberWarning else accent.copy(alpha = 0.18f),
                                    contentColor = if (vol.needsPermission) Color(0xFF1A1000) else accent,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (vol.needsPermission) "Grant Access" else "Explore Volume")
                            }
                            if (vol.kind == StorageVolumeKind.SD_CARD && !vol.isWritable) {
                                Button(
                                    onClick = onMountSafFolder,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurface),
                                ) { Text("SAF Write") }
                            }
                            if (vol.kind == StorageVolumeKind.SAF && vol.safTreeUriString != null) {
                                IconButton(onClick = { onUnmountSaf(vol.safTreeUriString, vol.label) }) {
                                    Icon(Icons.Outlined.LinkOff, contentDescription = "Unmount ${vol.label}", tint = ext.dangerRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
