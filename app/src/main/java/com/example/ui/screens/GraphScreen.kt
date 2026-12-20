package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccentKind
import com.example.data.FileCategory
import com.example.data.OrbynDataState
import com.example.data.OrbynFileEngine
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.data.PreviewKind
import com.example.data.StorageVolumeInfo
import com.example.data.StorageVolumeKind
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class RadialNode(
    val id: String,
    val label: String,
    val isSpace: Boolean,
    val normX: Float,
    val normY: Float,
    val color: Color,
    val subtitle: String,
)

/**
 * Enhanced Storage Pipeline & Knowledge Graph screen.
 * Combines the glowing node-based Pipeline Canvas (with animated pulse flows,
 * glowing cube/shield/API graphics, center + orb, and floating mini toolbar)
 * with the interactive multi-color Radial Space-to-file Knowledge Graph.
 */
@Composable
fun GraphScreen(
    dataState: OrbynDataState,
    selectedNodeId: String?,
    onSelectNode: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVolume: (StorageVolumeInfo) -> Unit,
    onOpenSpace: (String) -> Unit,
    onOpenSpacesHub: () -> Unit,
    onOpenFile: (String) -> Unit,
    onOpenConsole: () -> Unit,
    onMountSafFolder: () -> Unit,
    onGrantAllFilesAccess: () -> Unit,
    onReindexAndScan: () -> Unit,
    onScanDuplicates: () -> Unit,
    onCreateNewSpace: () -> Unit,
    onQuickCreateAction: () -> Unit,
    onShareReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    // 0=Pipeline, 1=Sources, 2=Index, 3=Security, 4=Radial
    var activeTab by remember { mutableIntStateOf(0) }
    var animatePulses by remember { mutableStateOf(true) }

    val stageTabs = listOf("Pipeline", "Sources", "Index", "Security", "Radial")

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Search Bar Pill + Settings Gear (matching attached screenshot)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onOpenSearch,
                    shape = RoundedCornerShape(14.dp),
                    color = ext.glassSurface,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier.weight(1f).height(46.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Text("Search storage pipeline, files…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(14.dp),
                    color = ext.glassSurface,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier.size(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Title Header
            Text(
                text = if (activeTab == 4) "Space Knowledge Graph" else "ORBYN Storage Pipeline",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Underlined Stage Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                stageTabs.forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Surface(
                        onClick = { activeTab = idx },
                        color = Color.Transparent,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 48.dp else 0.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) ext.emeraldPulse else Color.Transparent),
                            )
                        }
                    }
                }
            }

            if (activeTab == 4) {
                RadialKnowledgeGraphCanvas(
                    spaces = dataState.spaces,
                    items = dataState.indexedItems,
                    selectedNodeId = selectedNodeId,
                    onSelectNode = onSelectNode,
                    onOpenSpace = onOpenSpace,
                    onOpenSpacesHub = onOpenSpacesHub,
                    onOpenFile = onOpenFile,
                )
            } else {
                StoragePipelineCanvas(
                    dataState = dataState,
                    highlightStage = activeTab,
                    animatePulses = animatePulses,
                    onOpenVolume = onOpenVolume,
                    onMountSafFolder = onMountSafFolder,
                    onReindexAndScan = onReindexAndScan,
                    onGrantAllFilesAccess = onGrantAllFilesAccess,
                    onScanDuplicates = onScanDuplicates,
                    onOpenConsole = onOpenConsole,
                    onQuickCreateAction = onQuickCreateAction,
                )
            }

            // Floating Mini Action Toolbar Pill (matching exact bottom strip in attached image)
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    tonalElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ToolbarIconBtn(Icons.Outlined.Refresh, "Re-index storage", ext.emeraldPulse, onReindexAndScan)
                        ToolbarIconBtn(Icons.Outlined.CleaningServices, "Scan duplicates", ext.amberWarning, onScanDuplicates)
                        ToolbarIconBtn(Icons.Outlined.SdStorage, "Mount SD / SAF", ext.cyanPulse, onMountSafFolder)
                        ToolbarIconBtn(Icons.Outlined.Workspaces, "New Space", ext.electricViolet, onCreateNewSpace)
                        ToolbarIconBtn(Icons.Outlined.Terminal, "Open console", ext.emeraldPulse, onOpenConsole)
                        ToolbarIconBtn(
                            Icons.Outlined.Hub,
                            "Toggle Pipeline / Radial",
                            if (activeTab == 4) ext.electricViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                            { activeTab = if (activeTab == 4) 0 else 4 },
                        )
                        ToolbarIconBtn(
                            Icons.Outlined.AutoAwesome,
                            "Toggle pulse animation",
                            if (animatePulses) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                            { animatePulses = !animatePulses },
                        )
                        ToolbarIconBtn(Icons.Outlined.Share, "Share JSON storage report", ext.cyanPulse, onShareReport)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun StoragePipelineCanvas(
    dataState: OrbynDataState,
    highlightStage: Int,
    animatePulses: Boolean,
    onOpenVolume: (StorageVolumeInfo) -> Unit,
    onMountSafFolder: () -> Unit,
    onReindexAndScan: () -> Unit,
    onGrantAllFilesAccess: () -> Unit,
    onScanDuplicates: () -> Unit,
    onOpenConsole: () -> Unit,
    onQuickCreateAction: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val emerald = ext.emeraldPulse
    val cyan = ext.cyanPulse
    val amber = ext.amberWarning
    val violet = ext.electricViolet

    val internalVol = dataState.volumes.firstOrNull { it.kind == StorageVolumeKind.INTERNAL }
    val sdVol = dataState.volumes.firstOrNull { it.kind == StorageVolumeKind.SD_CARD || it.kind == StorageVolumeKind.USB }
    val mediaCount = dataState.indexedItems.count { !it.isFolder && it.category in setOf(FileCategory.IMAGES, FileCategory.VIDEOS, FileCategory.AUDIO) }
    val archiveCount = dataState.indexedItems.count { !it.isFolder && it.category == FileCategory.ARCHIVES }

    val transition = rememberInfiniteTransition(label = "pipeline_pulse")
    val pulsePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 2600, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse_phase",
    )
    val t = if (animatePulses) pulsePhase else 0.5f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(500.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(ext.ambientGlow.copy(alpha = 0.25f), MaterialTheme.colorScheme.surfaceContainerLowest),
                    radius = 900f,
                ),
            )
            .border(1.dp, ext.borderSubtle, RoundedCornerShape(24.dp))
            .testTag("pipeline_canvas"),
    ) {
        // Background glowing orthogonal-curve connectors & live pulses
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle ambient dot grid
            val step = 28.dp.toPx()
            var gx = step
            while (gx < w) {
                var gy = step
                while (gy < h) {
                    drawCircle(ext.borderSubtle.copy(alpha = 0.24f), radius = 1.dp.toPx(), center = Offset(gx, gy))
                    gy += step
                }
                gx += step
            }

            // Anchor ports between Node Cards
            val leftTopOut = Offset(w * 0.44f, h * 0.16f)
            val rightTopOut = Offset(w * 0.56f, h * 0.16f)
            val centerInLeft = Offset(w * 0.27f, h * 0.48f)
            val centerInRight = Offset(w * 0.73f, h * 0.48f)
            val centerOutBottom = Offset(w * 0.50f, h * 0.62f)
            val leftBotIn = Offset(w * 0.42f, h * 0.78f)
            val rightBotIn = Offset(w * 0.58f, h * 0.78f)
            val plusHub = Offset(w * 0.50f, h * 0.90f)

            // Draw rounded glowing orthogonal-ish Bézier pipelines
            drawFlowCurve(leftTopOut, centerInLeft, emerald, t, 0f)
            drawFlowCurve(rightTopOut, centerInRight, cyan, t, 0.33f)
            drawVerticalSplitCurve(centerOutBottom, leftBotIn, emerald.copy(alpha = 0.8f), t, 0.55f)
            drawVerticalSplitCurve(centerOutBottom, rightBotIn, Color.White.copy(alpha = 0.75f), t, 0.75f)
            drawSimpleGlowCurve(Offset(w * 0.24f, h * 0.88f), plusHub, emerald.copy(alpha = 0.55f))
            drawSimpleGlowCurve(Offset(w * 0.76f, h * 0.88f), plusHub, cyan.copy(alpha = 0.55f))

            // Glowing port flares on edges
            listOf(leftTopOut to emerald, rightTopOut to cyan, centerInLeft to emerald, centerInRight to emerald, leftBotIn to cyan, rightBotIn to Color.White).forEach { (pt, c) ->
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.6f), Color.Transparent), center = pt, radius = 14.dp.toPx()), 14.dp.toPx(), pt)
                drawCircle(c, 3.5.dp.toPx(), pt)
            }
        }

        // Top Row — Source Nodes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PipelineNodeCard(
                code = "SRC-01",
                title = "Internal",
                typeLabel = if (internalVol?.needsPermission == true) "Locked" else "${internalVol?.usedPercent ?: 0}% used",
                statusLabel = "$mediaCount media",
                tagLabel = if (internalVol?.isWritable == true) "R/W Live" else "Grant Perm",
                accent = emerald,
                highlighted = highlightStage == 1,
                headerArt = { drawMediaStackArt(emerald, cyan, amber) },
                onClick = { internalVol?.let(onOpenVolume) ?: onGrantAllFilesAccess() },
                modifier = Modifier.width(150.dp),
            )
            PipelineNodeCard(
                code = "SRC-02",
                title = if (sdVol != null) sdVol.label.take(11) else "SD / SAF",
                typeLabel = if (sdVol != null) OrbynFileEngine.formatFileSize(sdVol.freeBytes) + " free" else "${dataState.safFolders.size} mounted",
                statusLabel = if (sdVol != null) "Detected" else "Tap mount",
                tagLabel = if (sdVol != null && sdVol.isWritable) "SD R/W" else "Mount SAF",
                accent = cyan,
                highlighted = highlightStage == 1,
                headerArt = { drawCircuitMatrixArt(cyan, emerald) },
                onClick = { if (sdVol != null) onOpenVolume(sdVol) else onMountSafFolder() },
                modifier = Modifier.width(150.dp),
            )
        }

        // Center Hero Node — ORBYN Index Hub (glowing wireframe cube from screenshot)
        PipelineNodeCard(
            code = if (dataState.isScanning) "IDX-RUN" else "IDX-03",
            title = "Index Engine",
            typeLabel = "${dataState.indexedFileCount} files",
            statusLabel = OrbynFileEngine.formatFileSize(dataState.storage.totalIndexedBytes),
            tagLabel = if (dataState.isScanning) "Scanning…" else "SHA-256 Ready",
            accent = emerald,
            highlighted = highlightStage == 2 || highlightStage == 0,
            headerHeight = 82.dp,
            headerArt = { drawGlowingCubeArt(emerald, cyan) },
            onClick = onReindexAndScan,
            modifier = Modifier
                .align(Alignment.Center)
                .width(172.dp),
        )

        // Bottom Row — Security Shield & Console/Export Nodes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 38.dp)
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PipelineNodeCard(
                code = "SEC-04",
                title = "Vault Shield",
                typeLabel = if (dataState.permissionStatus.hasAllFilesAccess) "Full OS" else "Scoped",
                statusLabel = "${dataState.duplicates.size} dup sets",
                tagLabel = if (dataState.permissionStatus.hasAllFilesAccess) "Clean" else "Unlock",
                accent = if (dataState.permissionStatus.hasAllFilesAccess) cyan else amber,
                highlighted = highlightStage == 3,
                headerArt = { drawShieldArt(if (dataState.permissionStatus.hasAllFilesAccess) cyan else amber, emerald) },
                onClick = { if (dataState.permissionStatus.hasAllFilesAccess) onScanDuplicates() else onGrantAllFilesAccess() },
                modifier = Modifier.width(150.dp),
            )
            PipelineNodeCard(
                code = "CLI-05",
                title = "Console API",
                typeLabel = "${dataState.volumes.size} volumes",
                statusLabel = "$archiveCount archives",
                tagLabel = "Run Shell",
                accent = violet,
                highlighted = highlightStage == 3,
                headerArt = { drawRadarRingArt(cyan, emerald) },
                onClick = onOpenConsole,
                modifier = Modifier.width(150.dp),
            )
        }

        // Bottom Floating '+' Action Orb (exact match to screenshot)
        Surface(
            onClick = onQuickCreateAction,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, emerald.copy(alpha = 0.7f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .size(48.dp)
                .testTag("pipeline_add_orb"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(listOf(emerald.copy(alpha = 0.28f), Color.Transparent))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add storage node or action", tint = emerald, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun PipelineNodeCard(
    code: String,
    title: String,
    typeLabel: String,
    statusLabel: String,
    tagLabel: String,
    accent: Color,
    highlighted: Boolean,
    headerArt: DrawScope.() -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    headerHeight: androidx.compose.ui.unit.Dp = 62.dp,
) {
    val ext = OrbynThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
        border = BorderStroke(if (highlighted) 1.5.dp else 1.dp, if (highlighted) accent.copy(alpha = 0.8f) else accent.copy(alpha = 0.35f)),
        tonalElevation = 6.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(code, style = MonoSmallStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold), color = accent)
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeight)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) { headerArt() }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(typeLabel, style = MonoSmallStyle.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(statusLabel, style = MonoSmallStyle.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            }
            Surface(shape = CircleShape, color = accent.copy(alpha = 0.16f)) {
                Text(
                    tagLabel,
                    style = MonoSmallStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
    }
}

private fun DrawScope.drawFlowCurve(start: Offset, end: Offset, color: Color, t: Float, phaseOffset: Float) {
    val midX = (start.x + end.x) / 2f
    val path = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(midX, start.y + 40f, midX, end.y - 40f, end.x, end.y)
    }
    drawPath(path, color = color.copy(alpha = 0.18f), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, color = color.copy(alpha = 0.72f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
    val p = (t + phaseOffset) % 1f
    val pulsePt = sampleCubic(start, Offset(midX, start.y + 40f), Offset(midX, end.y - 40f), end, p)
    drawCircle(Color.White, 2.8.dp.toPx(), pulsePt)
    drawCircle(color.copy(alpha = 0.55f), 6.dp.toPx(), pulsePt)
}

private fun DrawScope.drawVerticalSplitCurve(start: Offset, end: Offset, color: Color, t: Float, phaseOffset: Float) {
    val ctrl1 = Offset(start.x, start.y + 55f)
    val ctrl2 = Offset(end.x, end.y - 55f)
    val path = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, end.x, end.y)
    }
    drawPath(path, color = color.copy(alpha = 0.16f), style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, color = color.copy(alpha = 0.65f), style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
    val p = (t + phaseOffset) % 1f
    val pt = sampleCubic(start, ctrl1, ctrl2, end, p)
    drawCircle(Color.White, 2.6.dp.toPx(), pt)
}

private fun DrawScope.drawSimpleGlowCurve(start: Offset, end: Offset, color: Color) {
    val path = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(start.x, end.y, end.x, end.y)
    }
    drawPath(path, color = color, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
}

private fun sampleCubic(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    return Offset(
        x = uuu * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + ttt * p3.x,
        y = uuu * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + ttt * p3.y,
    )
}

private fun DrawScope.drawMediaStackArt(emerald: Color, cyan: Color, amber: Color) {
    drawRect(Brush.linearGradient(listOf(emerald.copy(alpha = 0.25f), cyan.copy(alpha = 0.16f))))
    drawRoundRect(amber.copy(alpha = 0.5f), Offset(size.width * 0.14f, size.height * 0.2f), Size(size.width * 0.42f, size.height * 0.62f), CornerRadius(8f, 8f))
    drawRoundRect(cyan.copy(alpha = 0.55f), Offset(size.width * 0.30f, size.height * 0.16f), Size(size.width * 0.42f, size.height * 0.66f), CornerRadius(8f, 8f))
    drawRoundRect(emerald.copy(alpha = 0.72f), Offset(size.width * 0.44f, size.height * 0.24f), Size(size.width * 0.42f, size.height * 0.60f), CornerRadius(8f, 8f))
}

private fun DrawScope.drawCircuitMatrixArt(cyan: Color, emerald: Color) {
    drawRect(Brush.radialGradient(listOf(cyan.copy(alpha = 0.3f), Color.Transparent)))
    for (i in 1..6) {
        val x = size.width * i / 7f
        drawLine(cyan.copy(alpha = 0.25f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
    }
    drawCircle(emerald.copy(alpha = 0.55f), size.minDimension * 0.28f, Offset(size.width / 2f, size.height / 2f), style = Stroke(2.dp.toPx()))
    drawCircle(cyan, 4.dp.toPx(), Offset(size.width / 2f, size.height / 2f))
}

private fun DrawScope.drawGlowingCubeArt(emerald: Color, cyan: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    drawRect(Brush.radialGradient(listOf(emerald.copy(alpha = 0.38f), Color.Transparent), Offset(cx, cy), size.width * 0.65f))
    // Matrix dots
    for (r in 1..3) {
        for (c in 1..5) {
            drawCircle(emerald.copy(alpha = 0.28f), 1.5.dp.toPx(), Offset(size.width * c / 6f, size.height * r / 4f))
        }
    }
    val d = size.minDimension * 0.32f
    val top = Offset(cx, cy - d)
    val left = Offset(cx - d * 0.95f, cy - d * 0.4f)
    val right = Offset(cx + d * 0.95f, cy - d * 0.4f)
    val center = Offset(cx, cy + d * 0.12f)
    val bLeft = Offset(cx - d * 0.95f, cy + d * 0.48f)
    val bRight = Offset(cx + d * 0.95f, cy + d * 0.48f)
    val bottom = Offset(cx, cy + d * 1.02f)

    val topFace = Path().apply { moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(center.x, center.y); lineTo(left.x, left.y); close() }
    drawPath(topFace, emerald.copy(alpha = 0.32f))
    val cubeStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    drawPath(topFace, emerald, style = cubeStroke)
    listOf(left to bLeft, right to bRight, center to bottom, bLeft to bottom, bRight to bottom).forEach { (a, b) ->
        drawLine(cyan, a, b, strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawShieldArt(primary: Color, secondary: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    drawRect(Brush.radialGradient(listOf(primary.copy(alpha = 0.32f), Color.Transparent), Offset(cx, cy), size.width * 0.6f))
    val s = size.minDimension * 0.36f
    val shield = Path().apply {
        moveTo(cx, cy - s)
        lineTo(cx + s * 0.85f, cy - s * 0.55f)
        lineTo(cx + s * 0.72f, cy + s * 0.3f)
        quadraticTo(cx, cy + s * 1.05f, cx, cy + s * 1.05f)
        quadraticTo(cx, cy + s * 1.05f, cx - s * 0.72f, cy + s * 0.3f)
        lineTo(cx - s * 0.85f, cy - s * 0.55f)
        close()
    }
    drawPath(shield, secondary.copy(alpha = 0.2f))
    drawPath(shield, primary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    drawLine(secondary, Offset(cx - s * 0.25f, cy + s * 0.02f), Offset(cx - s * 0.05f, cy + s * 0.25f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(secondary, Offset(cx - s * 0.05f, cy + s * 0.25f), Offset(cx + s * 0.32f, cy - s * 0.2f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawRadarRingArt(cyan: Color, emerald: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    drawRect(Brush.radialGradient(listOf(cyan.copy(alpha = 0.3f), Color.Transparent), Offset(cx, cy), size.width * 0.6f))
    drawCircle(cyan.copy(alpha = 0.5f), size.minDimension * 0.38f, Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
    drawCircle(emerald.copy(alpha = 0.75f), size.minDimension * 0.24f, Offset(cx, cy), style = Stroke(2.dp.toPx()))
    drawCircle(cyan, 4.dp.toPx(), Offset(cx, cy))
}

@Composable
private fun RadialKnowledgeGraphCanvas(
    spaces: List<OrbynSpace>,
    items: List<OrbynItem>,
    selectedNodeId: String?,
    onSelectNode: (String) -> Unit,
    onOpenSpace: (String) -> Unit,
    onOpenSpacesHub: () -> Unit,
    onOpenFile: (String) -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val textMeasurer = rememberTextMeasurer()

    val emerald = ext.emeraldPulse
    val violet = ext.electricViolet
    val cobalt = ext.cobaltBlue
    val cyan = ext.cyanPulse
    val amber = ext.amberWarning
    val red = ext.dangerRed

    val graphData = remember(spaces, items, emerald, violet, cobalt, cyan, amber, red) {
        val itemMap = items.associateBy { it.id }
        val nodes = mutableListOf<RadialNode>()
        val edges = mutableListOf<Pair<String, String>>()
        val visibleSpaces = spaces.take(5)

        visibleSpaces.forEachIndexed { idx, space ->
            val angle = (2.0 * PI * idx / visibleSpaces.size.coerceAtLeast(1)) - PI / 2.0
            val r = if (visibleSpaces.size == 1) 0f else 0.22f
            val color = when (space.accentKind) {
                AccentKind.EMERALD -> emerald
                AccentKind.VIOLET -> violet
                AccentKind.COBALT -> cobalt
                AccentKind.CYAN -> cyan
                AccentKind.AMBER -> amber
            }
            nodes.add(
                RadialNode(
                    id = space.id,
                    label = space.shortName,
                    isSpace = true,
                    normX = 0.5f + (r * cos(angle)).toFloat(),
                    normY = 0.5f + (r * sin(angle)).toFloat(),
                    color = color,
                    subtitle = "Space · ${space.linkedItemIds.size} linked · ${space.notes.size} notes",
                ),
            )
        }

        val linkedIds = visibleSpaces.flatMap { it.linkedItemIds }.distinct().take(8)
        linkedIds.forEachIndexed { idx, fileId ->
            val file = itemMap[fileId] ?: return@forEachIndexed
            val angle = (2.0 * PI * idx / linkedIds.size.coerceAtLeast(1)) - PI / 3.0
            val r = 0.41f
            val c = when (file.previewKind) {
                PreviewKind.PDF -> red
                PreviewKind.IMAGE -> emerald
                PreviewKind.CODE -> cobalt
                PreviewKind.AUDIO -> cyan
                PreviewKind.ARCHIVE -> amber
                else -> violet
            }
            nodes.add(
                RadialNode(
                    id = file.id,
                    label = file.name.substringBeforeLast('.').take(12),
                    isSpace = false,
                    normX = 0.5f + (r * cos(angle)).toFloat(),
                    normY = 0.5f + (r * sin(angle)).toFloat(),
                    color = c,
                    subtitle = "${file.sizeLabel} · ${file.sourceLabel}",
                ),
            )
        }

        visibleSpaces.forEach { sp ->
            sp.linkedItemIds.forEach { fid ->
                if (nodes.any { it.id == fid }) edges.add(sp.id to fid)
            }
        }
        nodes to edges
    }

    val (nodes, edges) = graphData
    val selectedNode = nodes.firstOrNull { it.id == selectedNodeId } ?: nodes.firstOrNull()
    val onSurface = MaterialTheme.colorScheme.onSurface
    val labelStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = onSurface)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, ext.borderSubtle),
            modifier = Modifier.fillMaxWidth().height(400.dp).testTag("graph_canvas"),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(nodes) {
                        detectTapGestures { tap ->
                            val hit = nodes.minByOrNull { hypot(tap.x - it.normX * size.width, tap.y - it.normY * size.height) }
                            if (hit != null && hypot(tap.x - hit.normX * size.width, tap.y - hit.normY * size.height) <= 95f) {
                                onSelectNode(hit.id)
                            }
                        }
                    },
            ) {
                val centerCanvas = Offset(size.width * 0.5f, size.height * 0.5f)
                drawCircle(Brush.radialGradient(listOf(violet.copy(alpha = 0.16f), Color.Transparent), centerCanvas, size.minDimension * 0.55f), size.minDimension * 0.55f, centerCanvas)
                drawCircle(ext.borderSubtle.copy(alpha = 0.45f), size.minDimension * 0.22f, centerCanvas, style = Stroke(1.dp.toPx()))
                drawCircle(ext.borderSubtle.copy(alpha = 0.35f), size.minDimension * 0.41f, centerCanvas, style = Stroke(1.dp.toPx()))

                val posById = nodes.associate { it.id to Offset(it.normX * size.width, it.normY * size.height) }
                edges.forEach { (fromId, toId) ->
                    val start = posById[fromId] ?: return@forEach
                    val end = posById[toId] ?: return@forEach
                    val highlighted = fromId == selectedNode?.id || toId == selectedNode?.id
                    val endColor = nodes.firstOrNull { it.id == toId }?.color ?: cyan
                    drawLine(
                        brush = Brush.linearGradient(listOf(if (highlighted) emerald else emerald.copy(alpha = 0.32f), if (highlighted) endColor else endColor.copy(alpha = 0.32f)), start, end),
                        start = start,
                        end = end,
                        strokeWidth = if (highlighted) 2.5.dp.toPx() else 1.2.dp.toPx(),
                    )
                }
                nodes.forEach { node ->
                    val c = posById[node.id] ?: return@forEach
                    val isSelected = node.id == selectedNode?.id
                    val r = if (node.isSpace) 23.dp.toPx() else 14.dp.toPx()
                    drawCircle(Brush.radialGradient(listOf(node.color.copy(alpha = if (isSelected) 0.55f else 0.25f), Color.Transparent), c, r + 14.dp.toPx()), r + 14.dp.toPx(), c)
                    drawCircle(node.color, r, c)
                    drawCircle(if (isSelected) Color.White else node.color.copy(alpha = 0.8f), r, c, style = Stroke(if (isSelected) 2.dp.toPx() else 1.dp.toPx()))
                    val measured = textMeasurer.measure(node.label, style = labelStyle)
                    drawText(measured, topLeft = Offset((c.x - measured.size.width / 2f).coerceIn(8f, size.width - measured.size.width - 8f), c.y + r + 5.dp.toPx()))
                }
            }
        }
        if (selectedNode != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ext.glassSurface,
                border = BorderStroke(1.dp, selectedNode.color.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(selectedNode.label, style = MaterialTheme.typography.titleMedium)
                        Text(selectedNode.subtitle, style = MonoSmallStyle, color = selectedNode.color)
                    }
                    Button(
                        onClick = { if (selectedNode.isSpace) onOpenSpace(selectedNode.id) else onOpenFile(selectedNode.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = selectedNode.color, contentColor = Color(0xFF041A11)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Open")
                    }
                }
            }
        }
    }
}
