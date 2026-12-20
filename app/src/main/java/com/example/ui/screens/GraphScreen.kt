package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccentKind
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.data.PreviewKind
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class GraphNode(
    val id: String,
    val label: String,
    val isSpace: Boolean,
    val normX: Float,
    val normY: Float,
    val color: Color,
    val subtitle: String,
)

/**
 * Interactive multi-color radial Knowledge Graph inspired by both Image 4 (Orbyn Hub)
 * and Image 2 (Workflow pipeline node glows).
 */
@Composable
fun GraphScreen(
    spaces: List<OrbynSpace>,
    items: List<OrbynItem>,
    selectedNodeId: String?,
    onSelectNode: (String) -> Unit,
    onOpenSpace: (String) -> Unit,
    onOpenSpacesHub: () -> Unit,
    onOpenFile: (String) -> Unit,
    modifier: Modifier = Modifier,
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
        val nodes = mutableListOf<GraphNode>()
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
                GraphNode(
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
            val nodeColor = when (file.previewKind) {
                PreviewKind.PDF -> red
                PreviewKind.IMAGE -> emerald
                PreviewKind.CODE -> cobalt
                PreviewKind.AUDIO -> cyan
                PreviewKind.ARCHIVE -> amber
                else -> violet
            }
            nodes.add(
                GraphNode(
                    id = file.id,
                    label = file.name.substringBeforeLast('.').take(12),
                    isSpace = false,
                    normX = 0.5f + (r * cos(angle)).toFloat(),
                    normY = 0.5f + (r * sin(angle)).toFloat(),
                    color = nodeColor,
                    subtitle = "${file.sizeLabel} · ${file.sourceLabel}",
                ),
            )
        }

        visibleSpaces.forEach { sp ->
            sp.linkedItemIds.forEach { fid ->
                if (nodes.any { it.id == fid }) {
                    edges.add(sp.id to fid)
                }
            }
        }
        nodes to edges
    }

    val (nodes, edges) = graphData
    val selectedNode = nodes.firstOrNull { it.id == selectedNodeId } ?: nodes.firstOrNull()
    val onSurface = MaterialTheme.colorScheme.onSurface
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = onSurface,
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Knowledge Graph", style = MaterialTheme.typography.headlineMedium, color = onSurface)
                    Text("Interactive map of Spaces & linked files", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onOpenSpacesHub) {
                    Icon(Icons.Outlined.Workspaces, contentDescription = null, modifier = Modifier.size(16.dp), tint = emerald)
                    Text(" Spaces", color = emerald)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GraphLegendPill("${spaces.size} Spaces", violet)
                GraphLegendPill("${nodes.count { !it.isSpace }} Linked", emerald)
                GraphLegendPill("${edges.size} Edges", cyan)
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, ext.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
                    .testTag("graph_canvas"),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(nodes) {
                            detectTapGestures { tap ->
                                val hit = nodes.minByOrNull { node ->
                                    hypot(tap.x - node.normX * size.width, tap.y - node.normY * size.height)
                                }
                                if (hit != null && hypot(tap.x - hit.normX * size.width, tap.y - hit.normY * size.height) <= 95f) {
                                    onSelectNode(hit.id)
                                }
                            }
                        },
                ) {
                    val centerCanvas = Offset(size.width * 0.5f, size.height * 0.5f)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(violet.copy(alpha = 0.16f), Color.Transparent), center = centerCanvas, radius = size.minDimension * 0.55f),
                        radius = size.minDimension * 0.55f,
                        center = centerCanvas,
                    )

                    drawCircle(ext.borderSubtle.copy(alpha = 0.45f), size.minDimension * 0.22f, centerCanvas, style = Stroke(1.dp.toPx()))
                    drawCircle(ext.borderSubtle.copy(alpha = 0.35f), size.minDimension * 0.41f, centerCanvas, style = Stroke(1.dp.toPx()))

                    val posById = nodes.associate { it.id to Offset(it.normX * size.width, it.normY * size.height) }

                    edges.forEach { (fromId, toId) ->
                        val start = posById[fromId] ?: return@forEach
                        val end = posById[toId] ?: return@forEach
                        val highlighted = fromId == selectedNode?.id || toId == selectedNode?.id
                        val endColor = nodes.firstOrNull { it.id == toId }?.color ?: cyan
                        drawLine(
                            brush = Brush.linearGradient(
                                listOf(
                                    if (highlighted) emerald else emerald.copy(alpha = 0.32f),
                                    if (highlighted) endColor else endColor.copy(alpha = 0.32f),
                                ),
                                start = start,
                                end = end,
                            ),
                            start = start,
                            end = end,
                            strokeWidth = if (highlighted) 2.5.dp.toPx() else 1.2.dp.toPx(),
                        )
                    }

                    nodes.forEach { node ->
                        val c = posById[node.id] ?: return@forEach
                        val isSelected = node.id == selectedNode?.id
                        val r = if (node.isSpace) 23.dp.toPx() else 14.dp.toPx()

                        // Soft glow halo
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(node.color.copy(alpha = if (isSelected) 0.55f else 0.25f), Color.Transparent),
                                center = c,
                                radius = r + if (isSelected) 16.dp.toPx() else 10.dp.toPx(),
                            ),
                            radius = r + if (isSelected) 16.dp.toPx() else 10.dp.toPx(),
                            center = c,
                        )
                        drawCircle(node.color, r, c)
                        drawCircle(
                            color = if (isSelected) Color.White else node.color.copy(alpha = 0.8f),
                            radius = r,
                            center = c,
                            style = Stroke(width = if (isSelected) 2.dp.toPx() else 1.dp.toPx()),
                        )

                        val measured = textMeasurer.measure(node.label, style = labelStyle)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = (c.x - measured.size.width / 2f).coerceIn(8f, size.width - measured.size.width - 8f),
                                y = c.y + r + 5.dp.toPx(),
                            ),
                        )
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
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(selectedNode.label, style = MaterialTheme.typography.titleMedium, color = onSurface)
                            Text(selectedNode.subtitle, style = MonoSmallStyle, color = selectedNode.color)
                        }
                        Button(
                            onClick = { if (selectedNode.isSpace) onOpenSpace(selectedNode.id) else onOpenFile(selectedNode.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = selectedNode.color, contentColor = Color(0xFF041A11)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Open", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphLegendPill(label: String, color: Color) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, OrbynThemeTokens.colors.borderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(modifier = Modifier.size(8.dp), shape = CircleShape, color = color) {}
            Text(label, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
