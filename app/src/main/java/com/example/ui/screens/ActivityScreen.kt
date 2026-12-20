package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActivityCategory
import com.example.data.ActivityEntry
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import java.util.Calendar

/**
 * Chronological Timeline screen inspired by Image 4 ("Timeline") with connected
 * vertical spine, glowing event dots, and Today / Yesterday / Earlier groups.
 */
@Composable
fun ActivityScreen(
    activities: List<ActivityEntry>,
    activeFilter: ActivityCategory,
    onSelectFilter: (ActivityCategory) -> Unit,
    onClearAll: () -> Unit,
    onEntryClick: (ActivityEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val grouped = remember(activities, activeFilter) {
        val filtered = if (activeFilter == ActivityCategory.ALL) activities else activities.filter { it.category == activeFilter }
        val cal = Calendar.getInstance()
        val todayStart = cal.apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val yesterdayStart = todayStart - 86_400_000L

        filtered.groupBy { entry ->
            when {
                entry.timestampMillis >= todayStart -> "Today"
                entry.timestampMillis >= yesterdayStart -> "Yesterday"
                else -> "Earlier"
            }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Timeline", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Real execution log of file ops, mounts & Spaces", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (activities.isNotEmpty()) {
                        TextButton(onClick = onClearAll, modifier = Modifier.testTag("activity_clear_button")) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = ext.dangerRed)
                            Text(" Clear", color = ext.dangerRed)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActivityCategory.entries.forEach { cat ->
                        val active = cat == activeFilter
                        Surface(
                            onClick = { onSelectFilter(cat) },
                            shape = CircleShape,
                            color = if (active) ext.emeraldPulse.copy(alpha = 0.16f) else ext.glassSurface,
                            border = BorderStroke(1.dp, if (active) ext.emeraldPulse else ext.borderSubtle),
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                color = if (active) ext.emeraldPulse else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            if (grouped.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ext.glassSurface,
                        border = BorderStroke(1.dp, ext.borderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(34.dp))
                            Text("No timeline events yet", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            } else {
                grouped.forEach { (groupLabel, list) ->
                    item(key = "header_$groupLabel") {
                        Text(
                            groupLabel.uppercase(),
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                            color = ext.emeraldPulse,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        )
                    }
                    items(list, key = { it.id }) { entry ->
                        val (icon, tint) = when (entry.category) {
                            ActivityCategory.EDITS -> Icons.Outlined.Description to ext.emeraldPulse
                            ActivityCategory.SPACES -> Icons.Outlined.Workspaces to ext.electricViolet
                            ActivityCategory.INDEX -> Icons.Outlined.Memory to ext.cyanPulse
                            ActivityCategory.ALL -> Icons.Outlined.History to ext.amberWarning
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Vertical connected spine + glowing dot
                            Column(
                                modifier = Modifier.width(18.dp).fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(modifier = Modifier.width(1.5.dp).height(14.dp).background(ext.borderSubtle))
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(tint))
                                Box(modifier = Modifier.width(1.5.dp).weight(1f).background(ext.borderSubtle))
                            }
                            Surface(
                                onClick = { onEntryClick(entry) },
                                shape = RoundedCornerShape(16.dp),
                                color = ext.glassSurface,
                                border = BorderStroke(1.dp, ext.borderSubtle),
                                modifier = Modifier.weight(1f).padding(bottom = 2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(entry.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(entry.detail, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(entry.timestampLabel, style = MonoSmallStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
