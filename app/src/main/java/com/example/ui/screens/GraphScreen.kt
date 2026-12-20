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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.ui.components.accentColorFor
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

@Composable
fun GraphScreen(
    spaces: List<OrbynSpace>,
    items: List<OrbynItem>,
    selectedNodeId: String?,
    onSelectNode: (String) -> Unit,
    onOpenSpace: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val textMeasurer = rememberTextMeasurer()

    val violet = ext.electricViolet
    val cobalt = ext.cobaltBlue
    val cyan = ext.cyanPulse

    val graphData = remember(spaces, items, violet, cobalt, cyan) {
        val itemMap = items.associateBy { it.id }
        val nodes = mutableListOf<GraphNode>()
        val edges = mutableListOf<Pair<String, String>>()

        val visibleSpaces = spaces.take(5)
        visibleSpaces.forEachIndexed { idx, space ->
            val angle = (2.0 * PI * idx / visibleSpaces.size.coerceAtLeast(1)) - PI / 2.0
            val r = 0.24f
            val color = when (space.accentKind) {
                com.example.data.AccentKind.VIOLET -> violet
                com.example.data.AccentKind.COBALT -> cobalt
                com.example.data.AccentKind.CYAN -> cyan
            }
            nodes.add(
                GraphNode(
                    id = space.id,
                    label = space.shortName,
                    isSpace = true,
                    normX = 0.5f + (r * cos(angle)).toFloat(),
                    normY = 0.5f + (r * sin(angle)).toFloat(),
                    color = color,
                    subtitle = "Space · ${space.linkedItemIds.size} linked items",
                )
            )
        }

        val linkedIds = visibleSpaces.flatMap { it.linkedItemIds }.distinct().take(6)
        linkedIds.forEachIndexed { idx, fileId ->
            val file = itemMap[fileId] ?: return@forEachIndexed
            val angle = (2.0 * PI * idx / linkedIds.size.coerceAtLeast(1)) - PI / 3.0
            val r = 0.41f
            nodes.add(
                GraphNode(
                    id = file.id,
                    label = file.name.substringBeforeLast('.').take(12),
                    isSpace = false,
                    normX = 0.5f + (r * cos(angle)).toFloat(),
                    normY = 0.5f + (r * sin(angle)).toFloat(),
                    color = cyan,
                    subtitle = "${file.sizeLabel} · ${file.extension} · ${file.parentPath}",
                )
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
        fontWeight = FontWeight.Medium,
        color = onSurface,
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Knowledge Graph", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(stringResource(R.string.graph_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // Legend Chips
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LegendPill("Spaces (${spaces.size})", ext.electricViolet)
                LegendPill("Linked Files", ext.cyanPulse)
                LegendPill("${edges.size} Edges", ext.cobaltBlue)
            }

            // Interactive Canvas
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, ext.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .testTag("graph_canvas"),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(nodes) {
                            detectTapGestures { tap ->
                                val hit = nodes.minByOrNull { node ->
                                    val px = node.normX * size.width
                                    val py = node.normY * size.height
                                    hypot(tap.x - px, tap.y - py)
                                }
                                if (hit != null) {
                                    val px = hit.normX * size.width
                                    val py = hit.normY * size.height
                                    if (hypot(tap.x - px, tap.y - py) <= 90f) {
                                        onSelectNode(hit.id)
                                    }
                                }
                            }
                        },
                ) {
                    val posById = nodes.associate { it.id to Offset(it.normX * size.width, it.normY * size.height) }

                    // Ambient rings
                    drawCircle(
                        color = ext.borderSubtle.copy(alpha = 0.45f),
                        radius = size.minDimension * 0.24f,
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    drawCircle(
                        color = ext.borderSubtle.copy(alpha = 0.3f),
                        radius = size.minDimension * 0.41f,
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        style = Stroke(width = 1.dp.toPx()),
                    )

                    // Edges
                    edges.forEach { (fromId, toId) ->
                        val start = posById[fromId] ?: return@forEach
                        val end = posById[toId] ?: return@forEach
                        val highlighted = fromId == selectedNode?.id || toId == selectedNode?.id
                        drawLine(
                            color = if (highlighted) cyan.copy(alpha = 0.9f) else ext.borderSubtle,
                            start = start,
                            end = end,
                            strokeWidth = if (highlighted) 2.2.dp.toPx() else 1.2.dp.toPx(),
                        )
                    }

                    // Nodes
                    nodes.forEach { node ->
                        val center = posById[node.id] ?: return@forEach
                        val isSelected = node.id == selectedNode?.id
                        val radius = if (node.isSpace) 22.dp.toPx() else 13.dp.toPx()
                        if (isSelected) {
                            drawCircle(
                                color = node.color.copy(alpha = 0.26f),
                                radius = radius + 9.dp.toPx(),
                                center = center,
                            )
                        }
                        drawCircle(
                            color = node.color,
                            radius = radius,
                            center = center,
                        )
                        drawCircle(
                            color = if (isSelected) Color.White else ext.borderSubtle,
                            radius = radius,
                            center = center,
                            style = Stroke(width = if (isSelected) 2.dp.toPx() else 1.dp.toPx()),
                        )

                        val measured = textMeasurer.measure(node.label, style = labelStyle)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = (center.x - measured.size.width / 2f).coerceIn(8f, size.width - measured.size.width - 8f),
                                y = center.y + radius + 5.dp.toPx(),
                            ),
                        )
                    }
                }
            }

            // Selected Node Inspector
            if (selectedNode != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, selectedNode.color.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(selectedNode.label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(selectedNode.subtitle, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = {
                                if (selectedNode.isSpace) onOpenSpace(selectedNode.id) else onOpenFile(selectedNode.id)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.electricViolet),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("  Open", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendPill(label: String, color: Color) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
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
