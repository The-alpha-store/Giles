package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccentKind
import com.example.data.FileCategory
import com.example.data.MountedSafFolder
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.data.OrbynThumbnailCache
import com.example.data.PreviewKind
import com.example.data.StorageBreakdown
import com.example.data.StorageVolumeKind
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlin.math.ceil

enum class OrbynTab(val route: String, val label: String) {
    HOME("home", "Home"),
    FILES("files", "Files"),
    GRAPH("graph", "Graph"),
    VOLUMES("volumes", "Volumes"),
    SPACES("spaces", "Spaces"),
    TIMELINE("timeline", "Timeline"),
}

@Composable
fun accentColorFor(kind: AccentKind): Color {
    val ext = OrbynThemeTokens.colors
    return when (kind) {
        AccentKind.EMERALD -> ext.emeraldPulse
        AccentKind.VIOLET -> ext.electricViolet
        AccentKind.COBALT -> ext.cobaltBlue
        AccentKind.CYAN -> ext.cyanPulse
        AccentKind.AMBER -> ext.amberWarning
    }
}

@Composable
fun OrbynAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = if (ext.isDark) {
                        listOf(ext.ambientGlow.copy(alpha = 0.42f), bg, bg)
                    } else {
                        listOf(ext.ambientGlow.copy(alpha = 0.35f), bg, bg)
                    },
                    center = Offset(300f, 120f),
                    radius = 1200f,
                ),
            ),
    ) {
        content()
    }
}

@Composable
fun OrbynBrandOrb(
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val emerald = ext.emeraldPulse
    val cyan = ext.cyanPulse
    val violet = ext.electricViolet
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(emerald.copy(alpha = 0.38f), Color.Transparent),
                center = c,
                radius = r,
            ),
            radius = r,
            center = c,
        )
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(emerald, cyan, violet, emerald),
                center = c,
            ),
            radius = r * 0.72f,
            center = c,
            style = Stroke(width = r * 0.22f, cap = StrokeCap.Round),
        )
        drawCircle(
            color = emerald.copy(alpha = 0.85f),
            radius = r * 0.24f,
            center = c,
        )
    }
}

@Composable
fun OrbynTopBar(
    userInitials: String,
    hasActivePermissionWarning: Boolean,
    onQuickCreate: () -> Unit,
    onOpenTimeline: () -> Unit,
    onOpenProfileSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OrbynBrandOrb(size = 28.dp)
            Text(
                text = "ORBYN",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                shape = CircleShape,
                color = if (hasActivePermissionWarning) ext.amberWarning.copy(alpha = 0.16f) else ext.emeraldPulse.copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    if (hasActivePermissionWarning) ext.amberWarning.copy(alpha = 0.5f) else ext.emeraldPulse.copy(alpha = 0.4f),
                ),
            ) {
                Text(
                    text = if (hasActivePermissionWarning) "LIMITED" else "OS R/W",
                    style = MonoSmallStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                    color = if (hasActivePermissionWarning) ext.amberWarning else ext.emeraldPulse,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = onQuickCreate,
                modifier = Modifier.testTag("topbar_create_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ext.emeraldPulse.copy(alpha = 0.14f))
                        .border(1.dp, ext.emeraldPulse.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Create or mount", tint = ext.emeraldPulse, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(
                onClick = onOpenTimeline,
                modifier = Modifier.testTag("topbar_timeline_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, ext.borderSubtle, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Notifications, contentDescription = "Timeline", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(
                onClick = onOpenProfileSettings,
                modifier = Modifier.testTag("topbar_profile_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(listOf(ext.emeraldPulse.copy(alpha = 0.85f), ext.cyanPulse.copy(alpha = 0.85f))),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = userInitials,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF042016),
                    )
                }
            }
        }
    }
}

@Composable
fun OrbynBottomNavBar(
    currentTab: OrbynTab,
    onSelectTab: (OrbynTab) -> Unit,
    onOpenConsole: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ext.navSurface,
            border = BorderStroke(1.dp, ext.borderSubtle),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavItemCompact(
                    label = "Home",
                    selected = currentTab == OrbynTab.HOME,
                    selectedIcon = Icons.Rounded.Home,
                    icon = Icons.Outlined.Home,
                    onClick = { onSelectTab(OrbynTab.HOME) },
                    testTag = "nav_home",
                )
                NavItemCompact(
                    label = "Files",
                    selected = currentTab == OrbynTab.FILES,
                    selectedIcon = Icons.Rounded.Folder,
                    icon = Icons.Outlined.Folder,
                    onClick = { onSelectTab(OrbynTab.FILES) },
                    testTag = "nav_files",
                )
                // Spacer for glowing center Console orb
                Spacer(modifier = Modifier.width(64.dp))
                NavItemCompact(
                    label = "Graph",
                    selected = currentTab == OrbynTab.GRAPH,
                    selectedIcon = Icons.Rounded.Hub,
                    icon = Icons.Outlined.Hub,
                    onClick = { onSelectTab(OrbynTab.GRAPH) },
                    testTag = "nav_graph",
                )
                NavItemCompact(
                    label = "Volumes",
                    selected = currentTab == OrbynTab.VOLUMES,
                    selectedIcon = Icons.Rounded.Storage,
                    icon = Icons.Outlined.Storage,
                    onClick = { onSelectTab(OrbynTab.VOLUMES) },
                    testTag = "nav_volumes",
                )
            }
        }

        // Center glowing Console Orb (inspired by attached Orbyn & AgentOS shots)
        Surface(
            onClick = onOpenConsole,
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
                .offset(y = (-14).dp)
                .size(58.dp)
                .testTag("nav_console_orb"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(ext.emeraldPulse, ext.cyanPulse, ext.electricViolet),
                        ),
                        CircleShape,
                    )
                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = "Open storage command console",
                    tint = Color(0xFF031911),
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun NavItemCompact(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
) {
    val ext = OrbynThemeTokens.colors
    val tint = if (selected) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .then(
                if (selected) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, ext.emeraldPulse.copy(alpha = 0.16f)),
                        ),
                    )
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = tint,
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .width(if (selected) 20.dp else 0.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(if (selected) ext.emeraldPulse else Color.Transparent),
            )
        }
    }
}

@Composable
fun OrbynNavigationRail(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val items = listOf(
        Triple("home", "Home", Icons.Rounded.Home),
        Triple("files", "Files", Icons.Rounded.Folder),
        Triple("spaces", "Spaces", Icons.Rounded.Workspaces),
        Triple("graph", "Graph", Icons.Rounded.Hub),
        Triple("volumes", "Volumes", Icons.Rounded.Storage),
        Triple("search", "Search", Icons.Outlined.Search),
        Triple("timeline", "Timeline", Icons.Outlined.History),
        Triple("console", "Console", Icons.Rounded.Terminal),
    )

    Surface(
        color = ext.navSurface,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = modifier
            .width(210.dp)
            .fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                OrbynBrandOrb(size = 32.dp)
                Text(
                    "Orbyn",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))

            items.forEach { (route, label, icon) ->
                val selected = currentRoute == route
                Surface(
                    onClick = { onNavigate(route) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) ext.emeraldPulse.copy(alpha = 0.16f) else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, ext.emeraldPulse.copy(alpha = 0.4f)) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            icon,
                            contentDescription = label,
                            tint = if (selected) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ext.emeraldPulse else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            HorizontalDivider(color = ext.borderSubtle)
            Surface(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Text("Settings", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Text(
                "Your storage.\nConnected.",
                style = MonoSmallStyle.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/** Semi-circular Canvas gauge inspired by AgentOS dashboard cards. */
@Composable
fun ArcGaugeCard(
    title: String,
    primaryValue: String,
    subtitle: String,
    progress: Float,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val clamped = progress.coerceIn(0f, 1f)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = ext.glassSurface,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 7.dp.toPx()
                    val diameter = (size.width - stroke).coerceAtMost(size.height * 1.9f)
                    val topLeft = Offset((size.width - diameter) / 2f, size.height - diameter / 2f - stroke / 2f)
                    val arcSize = Size(diameter, diameter)
                    drawArc(
                        color = ext.borderSubtle,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), accent)),
                        startAngle = 180f,
                        sweepAngle = 180f * clamped.coerceAtLeast(0.03f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = primaryValue,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            Text(
                text = subtitle,
                style = MonoSmallStyle.copy(fontSize = 9.5.sp),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Glowing dot-matrix bar chart showing real indexed category counts (inspired by Images 1 & 3). */
@Composable
fun DotMatrixDistributionChart(
    distribution: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val maxCount = (distribution.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    val palette = listOf(
        ext.emeraldPulse,
        ext.cyanPulse,
        ext.electricViolet,
        ext.amberWarning,
        ext.cobaltBlue,
        ext.dangerRed,
        ext.emeraldPulse,
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
        ) {
            if (distribution.isEmpty()) return@Canvas
            val cols = distribution.size
            val rows = 8
            val colWidth = size.width / cols
            val rowStep = size.height / rows
            val dotRadius = (rowStep * 0.28f).coerceAtMost(colWidth * 0.16f)

            distribution.forEachIndexed { cIdx, (_, count) ->
                val filledRows = if (count <= 0) 0 else ceil((count.toFloat() / maxCount) * rows).toInt().coerceIn(1, rows)
                val color = palette[cIdx % palette.size]
                val centerX = colWidth * cIdx + colWidth / 2f
                for (r in 0 until rows) {
                    val rowFromBottom = r
                    val y = size.height - (rowFromBottom + 0.5f) * rowStep
                    val isLit = rowFromBottom < filledRows
                    drawRoundRect(
                        color = if (isLit) color else ext.borderSubtle.copy(alpha = 0.45f),
                        topLeft = Offset(centerX - dotRadius * 1.4f, y - dotRadius * 0.85f),
                        size = Size(dotRadius * 2.8f, dotRadius * 1.7f),
                        cornerRadius = CornerRadius(dotRadius, dotRadius),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            distribution.forEachIndexed { idx, (label, count) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = count.toString(),
                        style = MonoSmallStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = palette[idx % palette.size],
                    )
                    Text(
                        text = label,
                        style = MonoSmallStyle.copy(fontSize = 9.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun fileTypeVisuals(item: OrbynItem): Pair<ImageVector, Color> {
    val ext = OrbynThemeTokens.colors
    return when {
        item.isFolder -> Icons.Rounded.Folder to ext.amberWarning
        item.previewKind == PreviewKind.APK || item.extension.equals("APK", ignoreCase = true) -> Icons.Outlined.Android to ext.emeraldPulse
        item.previewKind == PreviewKind.PDF -> Icons.Outlined.PictureAsPdf to ext.dangerRed
        item.previewKind == PreviewKind.DOCUMENT -> Icons.Outlined.Description to ext.cobaltBlue
        item.previewKind == PreviewKind.IMAGE -> Icons.Outlined.Image to ext.emeraldPulse
        item.previewKind == PreviewKind.VIDEO -> Icons.Outlined.VideoFile to ext.electricViolet
        item.previewKind == PreviewKind.AUDIO -> Icons.Outlined.AudioFile to ext.cyanPulse
        item.previewKind == PreviewKind.ARCHIVE -> Icons.Outlined.Archive to ext.amberWarning
        item.previewKind == PreviewKind.CODE -> Icons.Outlined.Code to ext.cobaltBlue
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile to MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun OrbynFileRow(
    item: OrbynItem,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    isSelected: Boolean = false,
    showCheckbox: Boolean = false,
    onToggleCheck: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val context = LocalContext.current
    val (icon, tint) = fileTypeVisuals(item)
    val supportsThumb = !item.isFolder && item.previewKind in setOf(
        PreviewKind.IMAGE,
        PreviewKind.VIDEO,
        PreviewKind.AUDIO,
        PreviewKind.PDF,
        PreviewKind.APK,
    )
    var thumbBitmap by remember(item.id, item.modifiedMillis) {
        mutableStateOf(if (supportsThumb) OrbynThumbnailCache.peekBitmap(item, 128) else null)
    }
    LaunchedEffect(item.id, item.modifiedMillis, supportsThumb) {
        if (supportsThumb && thumbBitmap == null) {
            thumbBitmap = OrbynThumbnailCache.load(context, item, targetPx = 128).bitmap
        }
    }

    Surface(
        onClick = { if (showCheckbox && onToggleCheck != null) onToggleCheck() else onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) ext.emeraldPulse.copy(alpha = 0.14f) else ext.glassSurface,
        border = BorderStroke(
            1.dp,
            if (isSelected) ext.emeraldPulse.copy(alpha = 0.55f) else ext.borderSubtle,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showCheckbox) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) ext.emeraldPulse else ext.borderStrong,
                    modifier = Modifier.size(24.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f))
                    .border(1.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = thumbBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = item.name,
                        contentScale = if (item.previewKind == PreviewKind.APK) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().padding(if (item.previewKind == PreviewKind.APK) 4.dp else 0.dp),
                    )
                    if (item.previewKind == PreviewKind.VIDEO) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.62f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        }
                    }
                } else {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${item.sizeLabel} · ${item.modifiedLabel}",
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!item.isWritable) {
                        Text(
                            text = "RO",
                            style = MonoSmallStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = ext.amberWarning,
                        )
                    }
                    if (item.isBookmarked) {
                        Icon(Icons.Outlined.Bookmark, contentDescription = "Bookmarked", tint = ext.emeraldPulse, modifier = Modifier.size(12.dp))
                    }
                }
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("file_more_${item.name.take(12)}"),
            ) {
                Icon(
                    Icons.Outlined.MoreVert,
                    contentDescription = "More options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateActionBottomSheet(
    activeVolumeLabel: String,
    isWritable: Boolean,
    onDismiss: () -> Unit,
    onNewFolder: () -> Unit,
    onNewTextFile: () -> Unit,
    onImportFiles: () -> Unit,
    onMountSafFolder: () -> Unit,
    onOpenConsole: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Create or Connect", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "Target: $activeVolumeLabel (${if (isWritable) "Read/Write" else "Read-only — files import to Vault"})",
                style = MonoSmallStyle,
                color = if (isWritable) ext.emeraldPulse else ext.amberWarning,
            )
            Spacer(modifier = Modifier.height(4.dp))
            SheetActionRow(Icons.Outlined.CreateNewFolder, "New folder", ext.amberWarning, enabled = isWritable, onClick = onNewFolder)
            SheetActionRow(Icons.Outlined.NoteAdd, "New text / code file", ext.cobaltBlue, enabled = isWritable, onClick = onNewTextFile)
            SheetActionRow(Icons.Outlined.UploadFile, "Import files from device", ext.emeraldPulse, onClick = onImportFiles)
            SheetActionRow(Icons.Outlined.FolderOpen, "Mount SD Card / SAF folder", ext.cyanPulse, onClick = onMountSafFolder)
            SheetActionRow(Icons.Outlined.Terminal, "Open storage command console", ext.electricViolet, onClick = onOpenConsole)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileContextBottomSheet(
    item: OrbynItem,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onMove: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onAddSpace: () -> Unit,
    onArchiveOrExtract: () -> Unit,
    onProperties: () -> Unit,
    onDelete: () -> Unit,
    onOpenOrInstall: (() -> Unit)? = null,
) {
    val ext = OrbynThemeTokens.colors
    val isZip = item.extension.equals("ZIP", ignoreCase = true)
    val isApk = item.previewKind == PreviewKind.APK || item.extension.equals("APK", ignoreCase = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(item.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${item.sourceLabel} · ${item.sizeLabel} · ${item.accessLabel}", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            if (isApk && onOpenOrInstall != null) {
                SheetActionRow(Icons.Outlined.Android, "Install / Inspect APK", ext.emeraldPulse, onClick = onOpenOrInstall)
            }
            SheetActionRow(Icons.Outlined.ContentCopy, "Copy to clipboard (cross-volume)", ext.emeraldPulse, onClick = onCopy)
            SheetActionRow(Icons.Outlined.ContentCut, "Cut / Move via clipboard", ext.cyanPulse, enabled = item.isWritable, onClick = onCut)
            SheetActionRow(Icons.AutoMirrored.Outlined.DriveFileMove, "Move to folder…", ext.cobaltBlue, enabled = item.isWritable, onClick = onMove)
            SheetActionRow(Icons.Outlined.DriveFileRenameOutline, "Rename", MaterialTheme.colorScheme.onSurface, enabled = item.isWritable, onClick = onRename)
            SheetActionRow(Icons.Outlined.Share, "Share via Android", ext.emeraldPulse, enabled = !item.isFolder, onClick = onShare)
            SheetActionRow(Icons.Outlined.Workspaces, "Link to Space", ext.electricViolet, onClick = onAddSpace)
            SheetActionRow(
                if (isZip) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                if (isZip) "Extract ZIP archive" else "Compress to .zip",
                ext.amberWarning,
                onClick = onArchiveOrExtract,
            )
            SheetActionRow(Icons.Outlined.Info, "Properties & SHA-256", MaterialTheme.colorScheme.onSurfaceVariant, onClick = onProperties)
            HorizontalDivider(color = ext.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
            SheetActionRow(Icons.Outlined.DeleteOutline, "Delete permanently", ext.dangerRed, enabled = item.isWritable, onClick = onDelete)
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val effectiveTint = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = effectiveTint, modifier = Modifier.size(21.dp))
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            )
        }
    }
}

@Composable
fun CreateFolderDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Folder") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Folder name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("folder_name_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name.trim()) },
                enabled = name.isNotBlank(),
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun CreateTextFileDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var name by remember { mutableStateOf("note.md") }
    var content by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Text / Code File") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Filename") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Initial content") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onCreate(name.trim(), content) }, enabled = name.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun CreateSpaceDialog(onDismiss: () -> Unit, onCreate: (String, List<String>, AccentKind) -> Unit) {
    var name by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("docs,notes") }
    var accent by remember { mutableStateOf(AccentKind.EMERALD) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Space") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Space name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AccentKind.entries.forEach { k ->
                        val c = accentColorFor(k)
                        Surface(
                            onClick = { accent = k },
                            shape = CircleShape,
                            color = c.copy(alpha = if (accent == k) 0.35f else 0.14f),
                            border = BorderStroke(if (accent == k) 2.dp else 1.dp, c),
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(k.name.take(3), style = MonoSmallStyle, color = c)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onCreate(name.trim(), parsed, accent)
                },
                enabled = name.isNotBlank(),
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun RenameItemDialog(currentName: String, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename") },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = {
            Button(onClick = { onRename(name.trim()) }, enabled = name.isNotBlank() && name != currentName) { Text("Rename") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun MoveItemDialog(
    item: OrbynItem,
    destinations: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onMove: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move '${item.name}'") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                destinations.forEach { (label, absPath) ->
                    Surface(
                        onClick = { onMove(absPath) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.Folder, contentDescription = null, tint = OrbynThemeTokens.colors.emeraldPulse, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(absPath, style = MonoSmallStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AssignToSpaceDialog(
    item: OrbynItem,
    spaces: List<OrbynSpace>,
    onDismiss: () -> Unit,
    onSelectSpace: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Link to Space") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                spaces.forEach { sp ->
                    val alreadyLinked = item.id in sp.linkedItemIds
                    Surface(
                        onClick = { onSelectSpace(sp.id); onDismiss() },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(sp.name, style = MaterialTheme.typography.labelLarge)
                            if (alreadyLinked) {
                                Text("Linked", style = MonoSmallStyle, color = OrbynThemeTokens.colors.emeraldPulse)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
fun ItemPropertiesDialog(
    item: OrbynItem,
    sha256: String,
    onDismiss: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val json = remember(item, sha256) {
        """{
  "name": "${item.name}",
  "volume": "${item.sourceLabel}",
  "kind": "${item.volumeKind.name}",
  "size": "${item.sizeLabel} (${item.sizeBytes} B)",
  "mime": "${item.mimeType}",
  "permissions": "${item.accessLabel}",
  "modified": "${item.modifiedDateFull}",
  "path": "${item.fullPath}",
  "sha256": "$sha256"
}"""
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Inspector JSON") },
        text = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, ext.borderSubtle),
            ) {
                Text(
                    text = json,
                    style = MonoSmallStyle.copy(fontSize = 11.sp, lineHeight = 16.sp),
                    color = ext.emeraldPulse,
                    modifier = Modifier
                        .padding(12.dp)
                        .horizontalScroll(rememberScrollState()),
                )
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
fun ProfileSettingsDialog(
    userName: String,
    isDarkTheme: Boolean,
    hasAllFilesAccess: Boolean,
    storage: StorageBreakdown,
    indexedCount: Int,
    safFolders: List<MountedSafFolder>,
    onUpdateUserName: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onGrantAllFilesAccess: () -> Unit,
    onMountSafFolder: () -> Unit,
    onUnmountSafFolder: (MountedSafFolder) -> Unit,
    onReindexNow: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    var nameDraft by remember(userName) { mutableStateOf(userName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ORBYN Settings") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (nameDraft.trim() != userName && nameDraft.isNotBlank()) {
                    TextButton(onClick = { onUpdateUserName(nameDraft.trim()) }) { Text("Save name") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DarkMode, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Obsidian dark mode", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = { onToggleTheme() },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF031911), checkedTrackColor = ext.emeraldPulse),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, if (hasAllFilesAccess) ext.emeraldPulse.copy(alpha = 0.45f) else ext.amberWarning.copy(alpha = 0.5f)),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (hasAllFilesAccess) "All Files Access: ACTIVE" else "All Files Access: NEEDED",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = if (hasAllFilesAccess) ext.emeraldPulse else ext.amberWarning,
                        )
                        Text("Indexed $indexedCount files · ${storage.usedPercent}% internal used", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!hasAllFilesAccess) {
                            Button(
                                onClick = onGrantAllFilesAccess,
                                colors = ButtonDefaults.buttonColors(containerColor = ext.amberWarning, contentColor = Color(0xFF1A1000)),
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Grant Full Storage Access") }
                        }
                    }
                }

                Text("Mounted SAF Folders (${safFolders.size})", style = MaterialTheme.typography.labelLarge)
                safFolders.forEach { sf ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(sf.displayName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { onUnmountSafFolder(sf) }) {
                            Icon(Icons.Outlined.LinkOff, contentDescription = "Unmount ${sf.displayName}", tint = ext.dangerRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onMountSafFolder,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("Mount SAF") }
                    Button(
                        onClick = onReindexNow,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurface),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Re-index")
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
    )
}
